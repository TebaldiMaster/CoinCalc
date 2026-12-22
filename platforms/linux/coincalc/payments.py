"""Card terms for each issuer. The Rust core calculates and itemizes the purchase."""
from dataclasses import dataclass
from datetime import datetime, timezone
from decimal import Decimal
from math import isfinite

from .markets import MARKETS
from .native_core import run
from .i18n import tr

NETWORKS = ("Mastercard", "Visa", "American Express", "UnionPay", "JCB", "Discover", "Diners Club")
FALLBACKS = ("ask", "once", "always", "wait")
BADGES = ("●●", "VISA", "AMEX", "UP", "JCB", "DISC", "DC")
LANGS = ("pt_BR", "en", "es", "de", "fr", "ja")


def country(code, prefs):
    choices = MARKETS.get(code, {})
    return prefs.get("country", "") if prefs.get("country") in choices else next(iter(choices), "")


def issuers(code, iso, network):
    candidates = MARKETS[code][iso][1]
    if code == "JPY" and iso == "JP" and network in ("American Express", "JCB"):
        return ["Rakuten Card"]
    if network == "American Express":
        return [i for i in candidates if i in {"American Express", "Bradesco", "Banco do Brasil", "Santander", "Swisscard", "ICBC"}]
    if network in ("Visa", "Mastercard"):
        return [i for i in candidates if i != "American Express" and not (network == "Visa" and i in ("Nubank", "Inter"))]
    return [i for i in candidates if network in i]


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

    def rows(self, name):
        return [line[1:] for line in self.lines if line[0] == name]

    @property
    def status(self):
        return self.lines[0][1] if self.lines else "unavailable"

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
            if row[0] != "rate" and reason:
                lines.append(f"{line(target, *reason)}. {tr(lang, 'card_enter_manual')}")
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
                lines.append(f"{provider_name(source)} · {date_text(date) or tr(lang, 'card_missing')}")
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


def _profile(code, prefs):
    """Known markup of the selected card, or None."""
    iso = country(code, prefs)
    network = prefs.get("brand", NETWORKS[0])
    bank, product = prefs.get("bank", ""), prefs.get("product")
    if code == "BRL" and iso == "BR" and network == "Mastercard":
        if bank == "Nubank" and product == "nu":
            return 4.0
        if bank == "Inter":
            return 4.99
    if code == "JPY" and iso == "JP" and bank == "Rakuten Card" and network in ("Mastercard", "Visa", "American Express", "JCB"):
        return 3.63
    if code == "USD" and iso == "US":
        if bank == "Capital One" and network in ("Mastercard", "Visa"):
            return 0.0
        if bank == "Chase" and network == "Visa" and product == "sapphire":
            return 0.0
    return None


def official_steps(base, code, prefs):
    """Quotes that the card contract requires, in conversion order. Empty without a known contract."""
    if base == code or base not in MARKETS or code not in MARKETS or _profile(code, prefs) is None:
        return []
    network = prefs.get("brand", NETWORKS[0]).lower().replace(" ", "_")
    if prefs.get("bank") == "Inter":
        return [("issuer", "inter", base, code)]
    if prefs.get("bank") != "Nubank":
        return [("network", network, base, code)]
    ptax = ("central_bank", "bcb", "USD", "BRL")
    return [ptax] if base == "USD" else [("central_bank", "bcb", base, "USD"), ptax]


def ptax_key(base):
    """Rate cache entry with the official quote for purchases in this currency."""
    return "official_bcb" if base == "USD" else "official_bcb_table"


def needs_ptax(base, cards, codes):
    return any(step[1] == "bcb" for code in codes for step in official_steps(base, code, cards.get(code, {})))


def card_cost(base, code, expression, base_scale, code_scale, decimals, rate, source, date, prefs, ptax=None,
              tolerance=3):
    """`ptax` is the stored official quote, as saved in the rate cache.
    `tolerance` is in business days, for a card tariff that could not be confirmed again."""
    if base not in MARKETS or code not in MARKETS:
        return None
    records = []
    details = [code]
    steps = official_steps(base, code, prefs)
    if base != code:
        now = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M")
        iso = country(code, prefs)
        bank = prefs.get("bank", "")
        custom = number(prefs.get("rate")) if prefs.get("pair") == base else None
        if custom:
            records.append(("rate", "manual", "", base, code, custom, ""))
        if ptax:
            records.append(("rate", "central_bank", "bcb", "USD", "BRL", ptax["rates"]["BRL"], ptax["updated_at"]))
            if base != "USD" and ptax["rates"].get(base):
                records.append(("rate", "central_bank", "bcb", base, "USD", f"{1 / ptax['rates'][base]:.8g}", ptax["updated_at"]))
        if rate and rate > 0 and isfinite(rate):
            records.append(("rate", "reference", source, base, code, rate, date))
        if steps:
            allowed = int(prefs.get("fallback") in ("once", "always"))
            records += [("official", *step) for step in steps]
            records.append(("validity", iso, now, 3, allowed))
        else:
            records = [r for r in records if r[1] != "central_bank"]
        known = lambda value: "" if value is None else value
        iof = iso == "BR" and code == "BRL"
        tax_id = "br.iof.credit_intl" if iof else "local"
        profile = _profile(code, prefs)
        terms = []
        if not prefs.get("spread") and profile is not None:
            terms.append(("term", "markup", profile, "", "", ""))
        if not prefs.get("tax") and iof:
            terms.append(("term", tax_id, 3.5, "2025-05-23", "", ""))
        records.append(("markup", "added", known(number(prefs.get("spread"), 1000)),
                        "manual" if prefs.get("spread") else "profile", ""))
        records.append(("tax", tax_id, known(number(prefs.get("tax"), 1000)), "converted_plus_markup",
                        "manual" if prefs.get("tax") else "profile", ""))
        if terms:
            records += [("terms", iso, now, tolerance), *terms]
        details = [prefs.get("brand", NETWORKS[0]), iso, bank if bank != "other" else "",
                   "PTAX · nubank.com.br/contratos" if steps and bank == "Nubank" else ""]
    result = run(12, expression, *("\t".join(map(str, record)) for record in (
        (base_scale, code_scale, decimals, base, code), *records)))
    lines = tuple(line.split("\t") for line in result.split("\n")) if result else ()
    unofficial = bool(steps and lines) and not any(
        line[0] == "age" or line[:2] == ["rate", "manual"] for line in lines)
    return Cost(" · ".join(filter(None, details)), lines, unofficial)
