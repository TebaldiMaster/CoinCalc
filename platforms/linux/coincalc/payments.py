"""Card terms for each issuer. The Rust core calculates and itemizes the purchase."""
from dataclasses import dataclass
from decimal import Decimal
from math import isfinite

from .markets import MARKETS
from .native_core import run
from .i18n import tr

NETWORKS = ("Mastercard", "Visa", "American Express", "UnionPay", "JCB", "Discover", "Diners Club")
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

    def rows(self, name):
        return [line[1:] for line in self.lines if line[0] == name]

    @property
    def status(self):
        return self.lines[0][1] if self.lines else "unavailable"

    @property
    def display(self):
        return self.rows("display")[0][0] if self.status != "unavailable" else None

    def explain(self, lang, source, total):
        t = lambda key: tr(lang, key)
        money = lambda text: f"{Decimal(text):,}"
        base, base_code = self.rows("purchase")[0]
        code = self.rows("total")[0][1]
        rates = self.rows("rate")

        def line(key, percent, amount):
            return f"{t(key)} · {f'{percent}% · {money(amount)} {code}' if amount else t('card_missing')}"

        return "\n\n".join(filter(None, (
            self.bank, source if any(r[0] != "manual" for r in rates) else "",
            *(f"{t('card_manual' if kind == 'manual' else 'card_reference')} · 1 {src} = {rate} {tgt}"
              for kind, _, src, tgt, rate, _ in rates),
            f"{money(base)} {base_code} → {money(self.rows('converted')[0][0])} {code}",
            *(line("card_spread", percent, amount) for _, percent, amount, *_ in self.rows("markup")),
            *(line("card_tax", percent, amount) for _, percent, _, amount, *_ in self.rows("tax")),
            total, t("card_updated"), t("card_privacy"))))


def card_cost(base, code, expression, base_scale, code_scale, decimals, rate, source, date, prefs):
    if base not in MARKETS or code not in MARKETS:
        return None
    records = []
    details = [code]
    if base != code:
        iso = country(code, prefs)
        network = prefs.get("brand", NETWORKS[0])
        bank = prefs.get("bank", "")
        nu = iso == "BR" and network == "Mastercard" and bank == "Nubank" and prefs.get("product") == "nu"
        custom = number(prefs.get("rate")) if prefs.get("pair") == base else None
        if custom:
            records.append(("rate", "manual", "", base, code, custom, ""))
        if rate and rate > 0 and isfinite(rate):
            records.append(("rate", "reference", source, base, code, rate, date))
        markup, markup_origin = number(prefs.get("spread"), 1000), "manual"
        if not prefs.get("spread"):
            markup_origin = "profile"
            if nu:
                markup = 4.0
            elif code == "BRL" and iso == "BR" and network == "Mastercard" and bank == "Inter":
                markup = 4.99
            elif code == "JPY" and iso == "JP" and bank == "Rakuten Card" and network in ("Mastercard", "Visa", "American Express", "JCB"):
                markup = 3.63
            elif code == "USD" and iso == "US" and bank == "Capital One" and network in ("Mastercard", "Visa"):
                markup = 0.0
            elif code == "USD" and iso == "US" and bank == "Chase" and network == "Visa" and prefs.get("product") == "sapphire":
                markup = 0.0
        tax, tax_id, tax_origin = number(prefs.get("tax"), 1000), "local", "manual"
        if iso == "BR" and code == "BRL":
            tax_id = "br.iof.credit_intl"
            if not prefs.get("tax"):
                tax, tax_origin = 3.5, "profile"
        known = lambda value: "" if value is None else value
        records.append(("markup", "added", known(markup), markup_origin, ""))
        records.append(("tax", tax_id, known(tax), "converted_plus_markup", tax_origin, ""))
        details = [network, iso, bank if bank != "other" else "", "PTAX · nubank.com.br/contratos" if nu else ""]
    result = run(12, expression, *("\t".join(map(str, record)) for record in (
        (base_scale, code_scale, decimals, base, code), *records)))
    lines = tuple(line.split("\t") for line in result.split("\n")) if result else ()
    return Cost(" · ".join(filter(None, details)), lines)
