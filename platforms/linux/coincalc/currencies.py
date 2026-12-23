"""Currency definitions (fiat + crypto), sub-unit scales, flags, and search helpers."""

import random
from collections.abc import Collection
from dataclasses import dataclass


@dataclass(frozen=True)
class CurrencyInfo:
    code: str
    flag: str
    symbol: str
    name_pt: str
    name_en: str
    keywords: str = ""
    popular: bool = False
    category: str = "fiat"  # "fiat" | "crypto"
    coingecko_id: str = ""
    scales: tuple[tuple[str, float], ...] = ()  # e.g. (("BTC", 1.0), ("mBTC", 1e-3), ("sat", 1e-8))


CURRENCIES: list[CurrencyInfo] = [
    # --- Fiat currencies ---
    CurrencyInfo("BRL", "🇧🇷", "R$", "Real Brasileiro", "Brazilian Real", "brasil brazil", True),
    CurrencyInfo("USD", "🇺🇸", "$", "Dólar Americano", "US Dollar", "eua usa united states dolar", True),
    CurrencyInfo("EUR", "🇪🇺", "€", "Euro", "Euro", "europa europe", True),
    CurrencyInfo("GBP", "🇬🇧", "£", "Libra Esterlina", "British Pound", "uk reino unido england", True),
    CurrencyInfo("JPY", "🇯🇵", "¥", "Iene Japonês", "Japanese Yen", "japao japan", True),
    CurrencyInfo("CHF", "🇨🇭", "CHF", "Franco Suíço", "Swiss Franc", "suica switzerland", True),
    CurrencyInfo("CAD", "🇨🇦", "C$", "Dólar Canadense", "Canadian Dollar", "canada", True),
    CurrencyInfo("AUD", "🇦🇺", "A$", "Dólar Australiano", "Australian Dollar", "australia", True),
    CurrencyInfo("CNY", "🇨🇳", "¥", "Yuan Chinês", "Chinese Yuan", "china renminbi rmb"),
    CurrencyInfo("ARS", "🇦🇷", "$", "Peso Argentino", "Argentine Peso", "argentina"),
    CurrencyInfo("CLP", "🇨🇱", "$", "Peso Chileno", "Chilean Peso", "chile"),
    CurrencyInfo("UYU", "🇺🇾", "$U", "Peso Uruguaio", "Uruguayan Peso", "uruguai uruguay"),
    CurrencyInfo("PYG", "🇵🇾", "₲", "Guarani Paraguaio", "Paraguayan Guarani", "paraguai paraguay"),
    CurrencyInfo("COP", "🇨🇴", "$", "Peso Colombiano", "Colombian Peso", "colombia"),
    CurrencyInfo("MXN", "🇲🇽", "$", "Peso Mexicano", "Mexican Peso", "mexico"),
    CurrencyInfo("PEN", "🇵🇪", "S/", "Sol Peruano", "Peruvian Sol", "peru"),
    CurrencyInfo("KRW", "🇰🇷", "₩", "Won Sul-Coreano", "South Korean Won", "coreia korea"),
    CurrencyInfo("INR", "🇮🇳", "₹", "Rúpia Indiana", "Indian Rupee", "india"),
    CurrencyInfo("RUB", "🇷🇺", "₽", "Rublo Russo", "Russian Ruble", "russia"),
    CurrencyInfo("TRY", "🇹🇷", "₺", "Lira Turca", "Turkish Lira", "turquia turkey"),
    CurrencyInfo("ZAR", "🇿🇦", "R", "Rand Sul-Africano", "South African Rand", "africa do sul south africa"),
    CurrencyInfo("NZD", "🇳🇿", "NZ$", "Dólar Neozelandês", "New Zealand Dollar", "nova zelandia new zealand"),
    CurrencyInfo("SEK", "🇸🇪", "kr", "Coroa Sueca", "Swedish Krona", "suecia sweden"),
    CurrencyInfo("NOK", "🇳🇴", "kr", "Coroa Norueguesa", "Norwegian Krone", "noruega norway"),
    CurrencyInfo("DKK", "🇩🇰", "kr", "Coroa Dinamarquesa", "Danish Krone", "dinamarca denmark"),
    CurrencyInfo("PLN", "🇵🇱", "zł", "Złoty Polonês", "Polish Zloty", "polonia poland"),
    CurrencyInfo("CZK", "🇨🇿", "Kč", "Coroa Tcheca", "Czech Koruna", "tchequia czech"),
    CurrencyInfo("HUF", "🇭🇺", "Ft", "Florim Húngaro", "Hungarian Forint", "hungria hungary"),
    CurrencyInfo("ILS", "🇮🇱", "₪", "Novo Shekel Israelense", "Israeli New Shekel", "israel"),
    CurrencyInfo("AED", "🇦🇪", "د.إ", "Dirham dos Emirados", "UAE Dirham", "dubai emirados uae"),
    CurrencyInfo("SAR", "🇸🇦", "﷼", "Riyal Saudita", "Saudi Riyal", "arabia saudita saudi"),
    CurrencyInfo("SGD", "🇸🇬", "S$", "Dólar de Singapura", "Singapore Dollar", "singapura singapore"),
    CurrencyInfo("HKD", "🇭🇰", "HK$", "Dólar de Hong Kong", "Hong Kong Dollar", "hong kong"),
    CurrencyInfo("TWD", "🇹🇼", "NT$", "Novo Dólar Taiwanês", "New Taiwan Dollar", "taiwan"),
    CurrencyInfo("THB", "🇹🇭", "฿", "Baht Tailandês", "Thai Baht", "tailandia thailand"),
    CurrencyInfo("IDR", "🇮🇩", "Rp", "Rúpia Indonésia", "Indonesian Rupiah", "indonesia"),
    CurrencyInfo("MYR", "🇲🇾", "RM", "Ringgit Malaio", "Malaysian Ringgit", "malasia malaysia"),
    CurrencyInfo("PHP", "🇵🇭", "₱", "Peso Filipino", "Philippine Peso", "filipinas philippines"),
    # --- Cryptocurrencies (12 established >2y + Pearl) ---
    CurrencyInfo(
        "BTC", "₿", "₿", "Bitcoin", "Bitcoin", "btc crypto satoshi", True, "crypto", "bitcoin",
        (("BTC", 1.0), ("mBTC", 1e-3), ("sat", 1e-8)),
    ),
    CurrencyInfo(
        "ETH", "Ξ", "Ξ", "Ethereum", "Ethereum", "eth ether gwei", True, "crypto", "ethereum",
        (("ETH", 1.0), ("mETH", 1e-3), ("Gwei", 1e-9)),
    ),
    CurrencyInfo(
        "SOL", "◎", "SOL", "Solana", "Solana", "sol lamport", True, "crypto", "solana",
        (("SOL", 1.0), ("mSOL", 1e-3), ("lamport", 1e-9)),
    ),
    CurrencyInfo("BNB", "🟡", "BNB", "BNB", "BNB", "binance bnb", False, "crypto", "binancecoin"),
    CurrencyInfo("XRP", "✕", "XRP", "XRP (Ripple)", "XRP (Ripple)", "ripple xrp", False, "crypto", "ripple"),
    CurrencyInfo("ADA", "🔵", "ADA", "Cardano", "Cardano", "cardano ada", False, "crypto", "cardano"),
    CurrencyInfo(
        "LTC", "Ł", "Ł", "Litecoin", "Litecoin", "litecoin ltc litoshi", False, "crypto", "litecoin",
        (("LTC", 1.0), ("mLTC", 1e-3), ("litoshi", 1e-8)),
    ),
    CurrencyInfo("LINK", "⬡", "LINK", "Chainlink", "Chainlink", "chainlink link", False, "crypto", "chainlink"),
    CurrencyInfo("USDT", "💵", "USDT", "Tether (USDT)", "Tether (USDT)", "tether usdt stablecoin", True, "crypto", "tether"),
    CurrencyInfo("USDC", "💲", "USDC", "USD Coin (USDC)", "USD Coin (USDC)", "circle usdc stablecoin", True, "crypto", "usd-coin"),
    CurrencyInfo("DAI", "◈", "DAI", "DAI", "DAI", "maker dai stablecoin", False, "crypto", "dai"),
    CurrencyInfo("EURC", "💶", "EURC", "Euro Coin (EURC)", "Euro Coin (EURC)", "euro eurc stablecoin", False, "crypto", "euro-coin"),
    CurrencyInfo("PEARL", "🦪", "PEARL", "Pearl (AI PoUW)", "Pearl (AI PoUW)", "pearl prl ai pouw", True, "crypto", "pearl-2"),
]

CURRENCY_MAP: dict[str, CurrencyInfo] = {c.code: c for c in CURRENCIES}


def get_currency(code: str) -> CurrencyInfo:
    if code in CURRENCY_MAP:
        return CURRENCY_MAP[code]
    return CurrencyInfo(code, "🏳️", code, code, code)


def is_crypto(code: str) -> bool:
    return get_currency(code).category == "crypto"


def first_free_crypto(others: Collection[str]) -> str:
    """The window has at most four columns, so one of the four is always free."""
    return next(code for code in ("BTC", "ETH", "SOL", "ADA") if code not in others)


def fiat_after_crypto(others: Collection[str], rates: Collection[str]) -> str:
    """USD when no other column uses it, otherwise a random free currency, among the quoted ones when possible."""
    if "USD" not in others:
        return "USD"
    free = [c.code for c in CURRENCIES if c.category == "fiat" and c.code not in others]
    return random.choice([code for code in free if code in rates] or free)


def get_scale_factor(code: str, scale_name: str | None) -> float:
    cur = get_currency(code)
    if not cur.scales or not scale_name:
        return 1.0
    for name, factor in cur.scales:
        if name == scale_name:
            return factor
    return 1.0


def fitting_unit(code: str, unit: str | None, amount: float, decimals: int, auto: bool = True) -> str | None:
    """The chosen unit, or with `auto` the smallest one when the amount is below its last decimal place."""
    scales = get_currency(code).scales
    if not scales:
        return None
    if unit not in (name for name, _ in scales):
        unit = scales[0][0]
    return scales[-1][0] if auto and 0 < abs(amount) / get_scale_factor(code, unit) < 10 ** -decimals else unit


def rate_text(rate: float, code: str, decimals: int, auto: bool = True) -> str:
    unit = fitting_unit(code, code, rate, decimals, auto) or code
    return f"{rate / get_scale_factor(code, unit):.{decimals}f} {unit}"


def search_currencies(query: str, category: str | None = None) -> list[CurrencyInfo]:
    q = query.strip().lower()
    pool = [c for c in CURRENCIES if category is None or c.category == category]
    if not q:
        return pool
    return [
        c for c in pool
        if q in f"{c.code} {c.name_pt} {c.name_en} {c.keywords}".lower()
    ]
