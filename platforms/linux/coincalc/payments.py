"""Card terms for each issuer. The Rust core calculates and itemizes the purchase."""
from dataclasses import dataclass
from datetime import datetime, timezone
from decimal import Decimal
from math import isfinite

from .catalog import catalog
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


@dataclass(frozen=True)
class Cost:
    bank: str
    lines: tuple[list[str], ...]
    # The contract requires an official rate and none is in use.
    unofficial: bool = False
    issuer: str = ""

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
            target, *reason = row if row[0] == "markup" else row[1:]
            if row[0] != "rate":
                why = line(target, *reason) if reason else line(target, "missing", "").strip()
                lines.append(f"{why}. {tr(lang, 'card_enter_manual')}")
        return lines

    def rate_text(self, lang, provider_name, date_text):
        """The quote in use, with its origin, date and age, and the notices about the costs."""
        lines = []
        for kind, source, src, tgt, rate, date in self.rows("rate"):
            label = {"manual": "card_manual", "reference": "card_reference"}.get(kind, "card_official")
            if self._estimated(kind, tgt):
                label = "card_estimate"
            lines.append(f"{tr(lang, label)} · 1 {src} = {rate} {tgt}")
            if kind != "manual":
                name = self.issuer if kind == "issuer" else "ECB" if source == "ecb" else provider_name(source)
                lines.append(f"{name} · {date_text(date) or tr(lang, 'card_missing')}")
        lines += [f"{tr(lang, 'card_lag')} · {age}" for (age,) in self.rows("age") if age != "0"]
        return "\n".join(lines + self._validity(lang, date_text))

    def explain(self, lang, rate_text, total):
        t = lambda key: tr(lang, key)
        money = lambda text: f"{Decimal(text):,}"
        base, base_code = self.rows("purchase")[0]
        code = self.rows("total")[0][1]

        def line(key, percent, amount):
            return f"{t(key)} · {f'{percent}% · {money(amount)} {code}' if amount else t('card_missing')}"

        return "\n\n".join(filter(None, (
            self.bank,
            rate_text.replace("\n", "\n\n"),
            f"{money(base)} {base_code} → {money(self.rows('converted')[0][0])} {code}",
            *(line("card_spread", percent, amount) for _, percent, amount, *_ in self.rows("markup")),
            *(line("card_tax", percent, amount) for _, percent, _, amount, *_ in self.rows("tax")),
            total, t("card_estimate_help") if any(self._estimated(r[0], r[3]) for r in self.rows("rate")) else "",
            t("card_updated"), t("card_privacy"))))


def card_records(base, code, prefs, saved={}, tolerance=3, quote_days=3):
    """The selected card in the catalog: its rules, and the lines that describe its costs to the core.
    `saved` has the preferences and the typed costs of each card."""
    prefs = selected(code, prefs)
    iso = prefs["country"]
    rules = catalog().rules(code, iso, prefs["brand"], prefs["bank"], prefs["product"])
    card = card_id(code, prefs)
    known = lambda key: "" if (value := number(saved.get(card, {}).get(key), 1000)) is None else value
    now = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M")
    allowed = int(preference(saved, "fallback", card, code)[0] in ("once", "always"))
    result = run(15, "\t".join(map(str, (
        base, code, iso, now, tolerance, quote_days, known("spread"), known("tax"), allowed))),
                 catalog().purchase_data(rules[0] if rules else None, iso))
    return rules, result.split("\n") if result else []


def _uses_ptax(records):
    return any(record.startswith("official\tcentral_bank\tbcb\t") for record in records)


def ptax_key(base):
    """Rate cache entry with the official quote for purchases in this currency."""
    return "official_bcb" if base == "USD" else "official_bcb_table"


def needs_ptax(base, cards, codes):
    return base in MARKETS and any(
        _uses_ptax(card_records(base, code, cards.get(code, {}))[1]) for code in codes if code in MARKETS and code != base)


def card_cost(base, code, expression, base_scale, code_scale, decimals, rate, source, date, prefs, ptax=None,
              saved={}, tolerance=3, quote_days=3):
    """`ptax` is the stored official quote, as saved in the rate cache, and is valid for `quote_days`.
    `tolerance` is for a card tariff that could not be confirmed again. Both are in business days."""
    if base not in MARKETS or code not in MARKETS:
        return None
    records = []
    details = [code]
    prefs = selected(code, prefs)
    bank = prefs["bank"]
    if base != code:
        rules, records = card_records(base, code, prefs, saved, tolerance, quote_days)
        typed = saved.get(card_id(code, prefs), {})
        custom = number(typed.get("rate")) if typed.get("pair") == base else None
        if custom:
            records.append(f"rate\tmanual\t\t{base}\t{code}\t{custom}\t")
        if ptax and _uses_ptax(records):
            line = "rate\tcentral_bank\tbcb\t{}\t{}\t{}\t" + ptax["updated_at"]
            records.append(line.format("USD", "BRL", ptax["rates"]["BRL"]))
            if base != "USD" and ptax["rates"].get(base):
                records.append(line.format(base, "USD", f"{1 / ptax['rates'][base]:.8g}"))
        if rate and rate > 0 and isfinite(rate):
            records.append(f"rate\treference\t{source}\t{base}\t{code}\t{rate}\t{date}")
        details = [prefs["brand"], prefs["country"], bank if bank != "other" else "",
                   rules[0]["product_name"] if len(rules) == 1 else "",
                   "PTAX · nubank.com.br/contratos" if rules and bank == "Nubank" else ""]
    result = run(12, expression, "\t".join(map(str, (base_scale, code_scale, decimals, base, code))), *records)
    lines = tuple(line.split("\t") for line in result.split("\n")) if result else ()
    unofficial = any(r.startswith("official\t") for r in records) and bool(lines) and not any(
        line[0] == "age" or line[:2] == ["rate", "manual"] for line in lines)
    return Cost(" · ".join(filter(None, details)), lines, unofficial, bank)
