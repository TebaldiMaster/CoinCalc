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

    def explain(self, amount, code, lang, source):
        t = lambda key: tr(lang, key)
        base = amount * self.rate
        partial = self.markup is None or self.tax is None
        label = t("card_partial" if partial else "card_total")
        amount_line = f"{label} · {amount * self.factor:,.2f} {code}"
        def line(key, percent, principal):
            value = t("card_missing") if percent is None else f"{percent:g}% · {principal * percent / 100:,.2f} {code}"
            return f"{t(key)} · {value}"
        return amount_line, "\n\n".join((
            self.bank, f"{t('card_manual') if self.manual else t('card_reference')} · {self.rate:g} · {base:,.2f} {code}",
            source if not self.manual else "", line("card_spread", self.markup, base),
            line("card_tax", self.tax, base * (1+(self.markup or 0)/100)),
            amount_line, t("card_updated")))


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
    if nu and not prefs.get("spread"):
        markup = 4.0
    if iso == "BR" and code == "BRL" and not prefs.get("tax"):
        tax = 3.5
    details = [network, iso, bank if bank not in ("other", "") else ""]
    if nu:
        details.append("PTAX · nubank.com.br/contratos")
    return Cost(actual, markup, tax, bool(custom), " · ".join(filter(None, details)))
