"""Card terms for each issuer. The Rust core calculates and itemizes the purchase."""
from dataclasses import dataclass, field
from datetime import datetime, timezone
from decimal import Decimal
from math import isfinite

from .catalog import catalog, on_day
from .markets import MARKETS
from .native_core import run
from .i18n import tr

NETWORKS = ("Mastercard", "Visa", "American Express", "UnionPay", "JCB", "Discover", "Diners Club", "Elo")
FALLBACKS = ("ask", "once", "always", "wait")
BADGES = ("●●", "VISA", "AMEX", "UP", "JCB", "DISC", "DC", "ELO")
LANGS = ("pt_BR", "en", "es", "de", "fr", "ja")


# What a currency or a card can change. The first value is the default.
PREFERENCES = {"update": ("always", "click", "ask"), "fallback": FALLBACKS}
# Values typed for one card.
MANUAL = ("tax", "spread", "rate", "pair")
# Products saved before the catalog.
OLD_PRODUCTS = {"nu": "br.nubank.gold", "sapphire": "us.chase.sapphire_preferred"}


def country(code, prefs):
    """Issuing country, or empty while the user has not chosen one of the countries of this currency."""
    choices = MARKETS.get(code, {})
    if prefs.get("country") in choices:
        return prefs["country"]
    # The first country was the default when only the bank was saved.
    legacy = prefs.get("bank") not in (None, "", "other")
    return next(iter(choices), "") if legacy or len(choices) == 1 else ""


def networks(code, iso):
    """Networks with a known card. None in a country without data."""
    known = {network for network, *_ in catalog().cards(code, iso)}
    return [n for n in NETWORKS if n in known]


def issuers(code, iso, network):
    """Issuers with a known tariff. The most used ones come first."""
    if not iso:
        return []
    order = MARKETS[code][iso][1]
    known = {bank for name, bank, _ in catalog().cards(code, iso) if name == network}
    return sorted(known, key=lambda bank: (order.index(bank) if bank in order else len(order), bank))


def selected(code, prefs):
    """The saved card, without the parts that are not available. The saved preference does not change,
    so it is valid again if the catalog includes that card later."""
    card = dict(prefs)
    iso = card["country"] = country(code, prefs)
    available = networks(code, iso) or NETWORKS
    network = card["brand"] = prefs.get("brand", NETWORKS[0])
    bank = prefs.get("bank", "")
    if network not in available:
        card["brand"] = NETWORKS[0] if NETWORKS[0] in available else available[0]
    if bank not in ("", "other") and (network not in available or bank not in issuers(code, iso, network)):
        bank = ""
    card["bank"] = bank
    product = OLD_PRODUCTS.get(prefs.get("product"), prefs.get("product"))
    card["product"] = product if product in catalog().products(code, iso, card["brand"], bank) else ""
    return card


def choose(code, prefs, key, value):
    """The preferences after this choice, with what is still compatible."""
    card = selected(code, prefs) | {key: value}
    if key == "country" and card["bank"] != "other":  # another country has other issuers, even with the same name
        card["bank"] = ""
    return {k: v for k, v in selected(code, card).items() if v}


def card_id(code, prefs):
    """Stable key of the selected card, for what the user saved about it."""
    card = selected(code, prefs)
    issuer = next((rule["issuer_id"] for network, bank, rule in catalog().cards(code, card["country"])
                   if (network, bank) == (card["brand"], card["bank"])), card["bank"])
    return "/".join((code, card["country"], card["brand"], issuer, card["product"]))


def preference(saved, key, *scopes):
    """The value of the most specific scope that has one, and that scope. "" is the global one."""
    for scope in (*scopes, ""):
        if (value := saved.get(scope, {}).get(key)) in PREFERENCES[key]:
            return value, scope
    return PREFERENCES[key][0], ""


def set_preference(saved, scope, key, value):
    """An empty value inherits again."""
    saved.setdefault(scope, {})[key] = value
    if not value:
        del saved[scope][key]


def migrate(cards, saved):
    """What was typed for a card was saved with the selection. Moves it to the key of that card."""
    for code, card in cards.items():
        old = {key: value for key in (*MANUAL, "fallback") if (value := card.pop(key, ""))}
        if old.get("fallback") == "ask":  # it was the default, not a choice
            del old["fallback"]
        if not old:
            continue
        if any(key in old for key in ("tax", "spread", "rate")) and card.get("bank") and not selected(code, card)["bank"]:
            card["bank"] = "other"  # typed costs still apply to a card that is not in the list
        saved[card_id(code, card)] = old


def number(text, limit=1e12):
    try:
        n = float(text.replace(",", "."))
        return n if isfinite(n) and 0 <= n <= limit else None
    except (AttributeError, ValueError):
        return None


def money(text):
    return f"{Decimal(text):,}"


def short_rate(text):
    """At most 8 significant digits. The calculation uses all of them."""
    return f"{Decimal(f'{Decimal(text):.8g}').normalize():f}"


def tax_source(lang, code, origin, date_text):
    """Where the percentage of a tax comes from, since when it applies and when it was checked."""
    sites, since, checked = origin
    return " · ".join(filter(None, (
        tr(lang, "cost_tax_source"), code, sites or tr(lang, "card_missing"),
        since and f"{tr(lang, 'cost_since')} {date_text(since)}", checked and f"{tr(lang, 'cost_checked')} {date_text(checked)}")))


@dataclass(frozen=True)
class Cost:
    bank: str
    lines: tuple[list[str], ...]
    # The contract requires an official rate and none is in use.
    unofficial: bool = False
    issuer: str = ""
    taxes: dict = field(default_factory=dict)  # name, code and origin
    source: str = ""  # sites with the terms of the card, and when they were checked
    checked: str = ""
    day: str = ""  # date of the purchase, empty for today
    settlement: bool = False  # the contract uses the rate of a later day
    no_day: bool = False  # no quote was found for that date
    since: str = ""  # first date on which the source showed this tariff
    change_seen: str = ""  # the tariff changed near that date, on a day that the issuer did not state

    def rows(self, name):
        return [line[1:] for line in self.lines if line[0] == name]

    @property
    def status(self):
        return self.lines[0][1] if self.lines else "unavailable"

    @property
    def official_date(self):
        """Date of the official quote in use. Empty without one."""
        return next((row[5] for row in self.rows("rate") if row[0] not in ("manual", "reference")), "")

    @property
    def display(self):
        return self.rows("display")[0][0] if self.status != "unavailable" else None

    def notice(self, lang, waiting, date_text):
        """Why there is no total."""
        if self.no_day:
            return tr(lang, "card_no_day")
        missing = next((row for row in self.rows("missing") if row[0] == "rate" and len(row) > 1), None)
        if not missing:
            return tr(lang, "card_missing")
        expired = f" · {tr(lang, 'card_official')} · {date_text(missing[2])}" if missing[1] == "expired" else ""
        return tr(lang, "card_waiting" if waiting else "card_no_official") + expired

    @staticmethod
    def _estimated(kind, target):
        """The card network converts to USD. The Central Bank table stands in for its rate."""
        return kind == "central_bank" and target == "USD"

    def _validity(self, lang, date_text):
        """Changes of the card tariff and taxes, and why a percentage is unknown."""
        def line(target, reason, date, percent=""):
            label = tr(lang, "card_spread" if target == "markup" else "card_tax")
            value = f" · {percent}%" if percent else ""
            return f"{label}{value} · {tr(lang, f'card_{reason}')} {date_text(date)}"

        lines = [line(*row) for row in self.rows("notice")]
        for row in self.rows("missing"):
            if row[0] != "rate":
                target, *reason = row if row[0] == "markup" else row[1:]
                why = line(target, *reason) if reason else line(target, "missing", "").strip()
                lines.append(f"{why}. {tr(lang, 'card_enter_manual')}")
        stored = any(row[1] and "catalog" in row for name in ("markup", "tax") for row in self.rows(name))
        if self.day and stored and (not self.since or self.day < self.since):
            lines.append(tr(lang, "card_day_costs"))
        if self.change_seen:
            lines.append(tr(lang, "card_day_change").format(d=date_text(self.change_seen)))
        if self.day and self.settlement:
            lines.append(tr(lang, "card_day_settlement"))
        return lines

    def _rates(self, lang, provider_name, date_text):
        """The quote in use, with its origin, date and age."""
        lines = []
        for kind, source, src, tgt, rate, date in self.rows("rate"):
            label = {"manual": "card_manual", "reference": "card_reference"}.get(kind, "card_official")
            if self._estimated(kind, tgt):
                label = "card_estimate"
            lines.append(f"{tr(lang, label)} · 1 {src} = {short_rate(rate)} {tgt}")
            if kind != "manual":
                name = self.issuer if kind == "issuer" else "ECB" if source == "ecb" else provider_name(source)
                lines.append(f"{name} · {date_text(date) or tr(lang, 'card_missing')}")
        return lines + [f"{tr(lang, 'card_lag')} · {age}" for (age,) in self.rows("age") if age != "0"]

    def _abbreviation(self, lang, tax):
        """IOF or VAT, for example. A general one when the catalog does not have the tax."""
        return self.taxes[tax][1] if tax in self.taxes else tr(lang, "cost_abbr_tax")

    def _sum(self, lang):
        """The known parts, each with its abbreviation. Empty when there is only one."""
        parts = [(tr(lang, "cost_abbr_rate"), self.rows("converted")[0][0]),
                 *((tr(lang, "cost_abbr_markup"), row[2]) for row in self.rows("markup")),
                 *((self._abbreviation(lang, row[0]), row[3]) for row in self.rows("tax"))]
        parts = [part for part in parts if part[1]]
        same_currency = self.rows("markup")[0][0] == "none"
        return parts if self.rows("total")[0][0] and len(parts) > 1 and not same_currency else []

    def legend(self, lang, total):
        """The line below the amount: the parts, or `total` when there is only one or a part is unknown."""
        parts = self._sum(lang) if self.status == "total" else []
        return " + ".join(f"{name} {money(amount)}" for name, amount in parts) or total

    def _costs(self, lang):
        """Each known cost and benefit, and how they add up. The unknown ones are in the notices."""
        t = lambda key: tr(lang, key)
        code = self.rows("total")[0][1]
        missing = [row[0] for row in self.rows("missing")]

        converted, total = self.rows("converted")[0][0], self.rows("total")[0][0]

        def line(label, percent, amount, origin, base, base_amount, exempt=False):
            value = f"{percent}% {t(f'cost_on_{base}')}" + (f" ({money(base_amount)} {code})" if base_amount else "")
            if exempt:
                value += f" ({t('cost_exempt')})"
            return " · ".join(filter(None, (label, value, amount and f"{money(amount)} {code}", t(f"cost_{origin}"))))

        lines = []
        for kind, percent, amount, origin, *_ in self.rows("markup"):
            if kind == "none":
                lines.append(t("cost_same_currency"))
            elif kind == "embedded" and "markup" not in missing:
                lines.append(f"{t('cost_markup')} · {t('cost_embedded')}")
            elif percent:
                lines.append(line(f"{t('cost_abbr_markup')} · {t('cost_markup')}", percent, amount, origin, "principal_only", converted))
        for tax, percent, base, amount, origin, _, base_amount in self.rows("tax"):
            if percent:
                name, short = self.taxes[tax][0] if tax in self.taxes else t("cost_tax_local"), self._abbreviation(lang, tax)
                if not name.startswith(short):
                    name = f"{short} · {name}"
                lines.append(line(name, percent, amount, origin, base, base_amount, origin == "catalog" and float(percent) == 0))
        if parts := self._sum(lang):
            # Each part is rounded on its own, so the sum can differ from the total in the last place.
            sign = "=" if sum(Decimal(amount) for _, amount in parts) == Decimal(total) else "≈"
            added = " + ".join(f"{name} {money(amount)}" for name, amount in parts)
            lines.append(f"{t('cost_calculation')} · {added} {sign} {money(total)} {code}")
        lines += [f"{t(f'cost_{kind}')} · {money(amount)} {code}" for kind, _, amount in self.rows("benefit") if amount]
        return lines + [f"{t('cost_net')} · {money(net)} {code}" for (net,) in self.rows("net") if net]

    def explain(self, lang, provider_name, date_text, total):
        """`total` is the line with the result, or why there is none."""
        t = lambda key: tr(lang, key)
        if not self.rows("purchase"):
            return ""
        base, base_code = self.rows("purchase")[0]
        code = self.rows("total")[0][1]
        converted = self.rows("converted")[0][0]
        return "\n\n".join(filter(None, (
            self.bank,
            f"{t('cost_price')} · {money(base)} {base_code}",
            *self._rates(lang, provider_name, date_text),
            converted and base_code != code and f"{t('cost_abbr_rate')} · {t('cost_converted')} · {money(converted)} {code}",
            *self._costs(lang),
            *self._validity(lang, date_text),
            total,
            self.status == "subtotal" and t("cost_partial_help"),
            any(self._estimated(r[0], r[3]) for r in self.rows("rate")) and t("card_estimate_help"),
            self.source and f"{t('cost_source')} · {self.source} · {t('cost_checked')} {date_text(self.checked)}",
            *(tax_source(lang, *self.taxes[tax][1:], date_text) for tax, percent, _, _, origin, *_ in self.rows("tax")
              if percent and origin == "catalog" and tax in self.taxes),
            t("card_updated"), t("card_privacy"))))


def card_records(base, code, prefs, saved={}, tolerance=3, quote_days=3, day=""):
    """The selected card in the catalog: its rules, and the lines that describe its costs to the core.
    `saved` has the preferences and the typed costs of each card."""
    prefs = selected(code, prefs)
    iso = prefs["country"]
    rules = catalog().rules(code, iso, prefs["brand"], prefs["bank"], prefs["product"])
    rules = [on_day(rule, day) for rule in rules]
    card = card_id(code, prefs)
    known = lambda key: "" if (value := number(saved.get(card, {}).get(key), 1000)) is None else value
    # At 10:59 UTC every market is on the same date, so the core uses what was in force on the day of the purchase.
    now = f"{day}T10:59" if day else datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M")
    allowed = int(preference(saved, "fallback", card, code)[0] in ("once", "always"))
    result = run(15, "\t".join(map(str, (
        base, code, iso, now, tolerance, quote_days, known("spread"), known("tax"), allowed))),
                 catalog().purchase_data(rules[0] if rules else None, iso, day))
    return rules, result.split("\n") if result else []


def _uses(records, bank):
    return any(record.startswith(f"official\tcentral_bank\t{bank}\t") for record in records)


def ptax_key(base):
    """Rate cache entry with the official quote for purchases in this currency."""
    return "official_bcb" if base == "USD" else "official_bcb_table"


def needs_official(base, cards, codes, bank="bcb"):
    return base in MARKETS and any(
        _uses(card_records(base, code, cards.get(code, {}))[1], bank) for code in codes if code in MARKETS and code != base)


def card_cost(base, code, expression, base_scale, code_scale, decimals, rate, source, date, prefs, ptax=None,
              saved={}, tolerance=3, quote_days=3, day=""):
    """`ptax` is the stored official quote, as saved in the rate cache, and is valid for `quote_days`.
    `tolerance` is for a card tariff that could not be confirmed again. Both are in business days.
    With `day`, the date of an earlier purchase, `rate` and `ptax` are the ones of that date."""
    if base not in MARKETS or code not in MARKETS:
        return None
    records = []
    details = [code]
    rules = []
    prefs = selected(code, prefs)
    bank = prefs["bank"]
    if base != code:
        rules, records = card_records(base, code, prefs, saved, tolerance, quote_days, day)
        typed = saved.get(card_id(code, prefs), {})
        custom = number(typed.get("rate")) if typed.get("pair") == base else None
        if custom:
            records.append(f"rate\tmanual\t\t{base}\t{code}\t{custom}\t")
        if ptax and _uses(records, "bcb"):
            line = "rate\tcentral_bank\tbcb\t{}\t{}\t{}\t" + ptax["updated_at"]
            records.append(line.format("USD", "BRL", ptax["rates"]["BRL"]))
            if base != "USD" and ptax["rates"].get(base):
                records.append(line.format(base, "USD", f"{1 / ptax['rates'][base]:.8g}"))
        if day and source == "frankfurter" and rate and _uses(records, "ecb"):  # Frankfurter publishes the ECB table
            records.append(f"rate\tcentral_bank\tecb\t{base}\t{code}\t{rate}\t{date}")
        if rate and rate > 0 and isfinite(rate):
            records.append(f"rate\treference\t{source}\t{base}\t{code}\t{rate}\t{date}")
        details = [prefs["brand"], prefs["country"], bank if bank != "other" else "",
                   rules[0]["product_name"] if len(rules) == 1 else ""]
    result = run(12, expression, "\t".join(map(str, (base_scale, code_scale, decimals, base, code))), *records)
    lines = tuple(line.split("\t") for line in result.split("\n")) if result else ()
    unofficial = any(r.startswith("official\t") for r in records) and bool(lines) and not any(
        line[0] == "age" or line[:2] == ["rate", "manual"] for line in lines)
    return Cost(" · ".join(filter(None, details)), lines, unofficial, bank, catalog().taxes(day),
                *((catalog().source(rules[0]), rules[0]["verified_at"]) if rules else ("", "")), day,
                bool(rules) and rules[0]["fx_model"]["quote_timing"] == "settlement_date",
                bool(day and not rate) and base != code, (rules[0].get("confirmed_since") or rules[0]["verified_at"]) if rules else "",
                rules[0].get("change_seen", "") if rules else "")
