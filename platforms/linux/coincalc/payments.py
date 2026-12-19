"""Directional quote factors. Unknown card terms always produce a subtotal."""
from dataclasses import dataclass
from math import isfinite

from .markets import MARKETS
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
    rate: float
    markup: float | None
    tax: float | None
    manual: bool
    bank: str

    @property
    def factor(self):
        return self.rate * (1 + (self.markup or 0)/100) * (1 + (self.tax or 0)/100)

    def explain(self, amount, code, lang, source, base_code, total, decimals):
        t = lambda key: tr(lang, key)
        base = amount * self.rate

        def line(key, percent, principal):
            value = t("card_missing") if percent is None else f"{percent:g}% · {principal * percent / 100:,.{decimals}f} {code}"
            return f"{t(key)} · {value}"

        return "\n\n".join(filter(None, (
            self.bank, source if not self.manual and base_code != code else "",
            f"{t('card_manual') if self.manual else t('card_reference')} · 1 {base_code} = {self.rate} {code}",
            f"{amount:,.{decimals}f} {base_code} → {base:,.{decimals}f} {code}",
            line("card_spread", self.markup, base),
            line("card_tax", self.tax, base * (1 + (self.markup or 0)/100)),
            total, t("card_updated"), t("card_privacy"))))


def card_cost(base, code, rate, prefs):
    if base not in MARKETS or code not in MARKETS:
        return None
    if base == code:
        return Cost(1.0, 0, 0, False, code)
    iso = country(code, prefs)
    network = prefs.get("brand", NETWORKS[0])
    bank = prefs.get("bank", "")
    nu = iso == "BR" and network == "Mastercard" and bank == "Nubank" and prefs.get("product") == "nu"
    custom = number(prefs.get("rate")) if prefs.get("pair") == base else None
    actual = custom or rate
    if not actual or actual <= 0 or not isfinite(actual):
        return None
    markup = number(prefs.get("spread"), 1000)
    tax = number(prefs.get("tax"), 1000)
    if not prefs.get("spread"):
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
    if iso == "BR" and code == "BRL" and not prefs.get("tax"):
        tax = 3.5
    details = [network, iso, bank if bank not in ("other", "") else ""]
    if nu:
        details.append("PTAX · nubank.com.br/contratos")
    return Cost(actual, markup, tax, bool(custom), " · ".join(filter(None, details)))
