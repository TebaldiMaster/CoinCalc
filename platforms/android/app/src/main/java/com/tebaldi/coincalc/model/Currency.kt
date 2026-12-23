package com.tebaldi.coincalc.model

import com.tebaldi.coincalc.service.MathEvaluator

data class CurrencyScale(val name: String, val factor: Double)

data class CurrencyInfo(
    val code: String,
    val flag: String,
    val symbol: String,
    val namePt: String,
    val nameEn: String,
    val keywords: String = "",
    val category: String = "fiat",
    val coingeckoId: String = "",
    val scales: List<CurrencyScale> = emptyList(),
)

val kCurrencies = listOf(
    // Fiat (28 major & global currencies)
    CurrencyInfo("BRL", "🇧🇷", "R$", "Real Brasileiro", "Brazilian Real", "brasil brazil"),
    CurrencyInfo("USD", "🇺🇸", "$", "Dólar Americano", "US Dollar", "eua usa united states dolar"),
    CurrencyInfo("EUR", "🇪🇺", "€", "Euro", "Euro", "europa europe"),
    CurrencyInfo("GBP", "🇬🇧", "£", "Libra Esterlina", "British Pound", "uk reino unido england"),
    CurrencyInfo("JPY", "🇯🇵", "¥", "Iene Japonês", "Japanese Yen", "japao japan"),
    CurrencyInfo("CHF", "🇨🇭", "CHF", "Franco Suíço", "Swiss Franc", "suica switzerland"),
    CurrencyInfo("CAD", "🇨🇦", "C$", "Dólar Canadense", "Canadian Dollar", "canada"),
    CurrencyInfo("AUD", "🇦🇺", "A$", "Dólar Australiano", "Australian Dollar", "australia"),
    CurrencyInfo("CNY", "🇨🇳", "¥", "Yuan Chinês", "Chinese Yuan", "china renminbi rmb"),
    CurrencyInfo("ARS", "🇦🇷", "$", "Peso Argentino", "Argentine Peso", "argentina"),
    CurrencyInfo("CLP", "🇨🇱", "$", "Peso Chileno", "Chilean Peso", "chile"),
    CurrencyInfo("UYU", "🇺🇾", "\$U", "Peso Uruguaio", "Uruguayan Peso", "uruguai uruguay"),
    CurrencyInfo("PYG", "🇵🇾", "₲", "Guarani Paraguaio", "Paraguayan Guarani", "paraguai paraguay"),
    CurrencyInfo("COP", "🇨🇴", "$", "Peso Colombiano", "Colombian Peso", "colombia"),
    CurrencyInfo("MXN", "🇲🇽", "$", "Peso Mexicano", "Mexican Peso", "mexico"),
    CurrencyInfo("PEN", "🇵🇪", "S/", "Sol Peruano", "Peruvian Sol", "peru"),
    CurrencyInfo("KRW", "🇰🇷", "₩", "Won Sul-Coreano", "South Korean Won", "coreia korea"),
    CurrencyInfo("INR", "🇮🇳", "₹", "Rúpia Indiana", "Indian Rupee", "india"),
    CurrencyInfo("RUB", "🇷🇺", "₽", "Rublo Russo", "Russian Ruble", "russia"),
    CurrencyInfo("TRY", "🇹🇷", "₺", "Lira Turca", "Turkish Lira", "turquia turkey"),
    CurrencyInfo("ZAR", "🇿🇦", "R", "Rand Sul-Africano", "South African Rand", "south africa"),
    CurrencyInfo("NZD", "🇳🇿", "NZ$", "Dólar Neozelandês", "New Zealand Dollar", "new zealand"),
    CurrencyInfo("SEK", "🇸🇪", "kr", "Coroa Sueca", "Swedish Krona", "suecia sweden"),
    CurrencyInfo("NOK", "🇳🇴", "kr", "Coroa Norueguesa", "Norwegian Krone", "noruega norway"),
    CurrencyInfo("DKK", "🇩🇰", "kr", "Coroa Dinamarquesa", "Danish Krone", "dinamarca denmark"),
    CurrencyInfo("PLN", "🇵🇱", "zł", "Złoty Polonês", "Polish Zloty", "polonia poland"),
    CurrencyInfo("SGD", "🇸🇬", "S$", "Dólar de Singapura", "Singapore Dollar", "singapura singapore"),
    CurrencyInfo("HKD", "🇭🇰", "HK$", "Dólar de Hong Kong", "Hong Kong Dollar", "hong kong"),
    // Crypto (13 coins)
    CurrencyInfo("BTC", "₿", "₿", "Bitcoin", "Bitcoin", "btc satoshi sat", "crypto", "bitcoin",
        listOf(CurrencyScale("BTC", 1.0), CurrencyScale("mBTC", 1e-3), CurrencyScale("sat", 1e-8))),
    CurrencyInfo("ETH", "Ξ", "Ξ", "Ethereum", "Ethereum", "eth gwei ether", "crypto", "ethereum",
        listOf(CurrencyScale("ETH", 1.0), CurrencyScale("mETH", 1e-3), CurrencyScale("Gwei", 1e-9))),
    CurrencyInfo("SOL", "◎", "SOL", "Solana", "Solana", "sol lamport", "crypto", "solana",
        listOf(CurrencyScale("SOL", 1.0), CurrencyScale("mSOL", 1e-3), CurrencyScale("lamport", 1e-9))),
    CurrencyInfo("BNB", "🟡", "BNB", "BNB", "BNB", "binance", "crypto", "binancecoin"),
    CurrencyInfo("XRP", "✕", "XRP", "XRP (Ripple)", "XRP (Ripple)", "ripple", "crypto", "ripple"),
    CurrencyInfo("ADA", "🔵", "ADA", "Cardano", "Cardano", "cardano", "crypto", "cardano"),
    CurrencyInfo("LTC", "Ł", "Ł", "Litecoin", "Litecoin", "litoshi", "crypto", "litecoin",
        listOf(CurrencyScale("LTC", 1.0), CurrencyScale("mLTC", 1e-3), CurrencyScale("litoshi", 1e-8))),
    CurrencyInfo("LINK", "⬡", "LINK", "Chainlink", "Chainlink", "link", "crypto", "chainlink"),
    CurrencyInfo("USDT", "💵", "USDT", "Tether (USDT)", "Tether (USDT)", "tether stable", "crypto", "tether"),
    CurrencyInfo("USDC", "💲", "USDC", "USD Coin (USDC)", "USD Coin (USDC)", "circle stable", "crypto", "usd-coin"),
    CurrencyInfo("DAI", "◈", "DAI", "DAI", "DAI", "maker stable", "crypto", "dai"),
    CurrencyInfo("EURC", "💶", "EURC", "Euro Coin (EURC)", "Euro Coin (EURC)", "euro stable", "crypto", "euro-coin"),
    CurrencyInfo("PEARL", "🦪", "PEARL", "Pearl (AI PoUW)", "Pearl (AI PoUW)", "pearl pouw ai", "crypto", "pearl-2"),
)

fun getCurrency(code: String): CurrencyInfo =
    kCurrencies.firstOrNull { it.code == code } ?: CurrencyInfo(code, "🏳️", code, code, code)

fun isCrypto(code: String): Boolean = getCurrency(code).category == "crypto"

/** USD when no other column uses it, otherwise a random free currency, among the quoted ones when possible. */
fun fiatAfterCrypto(others: Collection<String>, rates: Set<String>): String {
    if ("USD" !in others) return "USD"
    val free = kCurrencies.filter { it.category == "fiat" && it.code !in others }.map { it.code }
    return free.filter { it in rates }.ifEmpty { free }.random()
}

fun searchCurrencies(query: String, category: String? = null): List<CurrencyInfo> {
    val q = query.trim().lowercase()
    return kCurrencies.filter { cur ->
        (category == null || cur.category == category) && (
            q.isEmpty() ||
                cur.code.lowercase().contains(q) ||
                cur.namePt.lowercase().contains(q) ||
                cur.nameEn.lowercase().contains(q) ||
                cur.keywords.lowercase().contains(q)
            )
    }
}

fun getScaleFactor(code: String, scaleName: String?): Double {
    val cur = getCurrency(code)
    if (cur.scales.isEmpty() || scaleName == null) return 1.0
    return cur.scales.firstOrNull { it.name == scaleName }?.factor ?: 1.0
}

/** The chosen unit, or with [auto] the smallest one when the amount is below its last decimal place. */
fun fittingUnit(code: String, unit: String?, amount: Double, decimals: Int, auto: Boolean = true): String? {
    val scales = getCurrency(code).scales
    if (scales.isEmpty()) return null
    val chosen = scales.firstOrNull { it.name == unit } ?: scales.first()
    val shown = Math.abs(amount) / chosen.factor
    return if (auto && shown > 0 && shown < Math.pow(10.0, -decimals.toDouble())) scales.last().name else chosen.name
}

fun rateText(rate: Double, code: String, decimals: Int, auto: Boolean = true): String {
    val unit = fittingUnit(code, code, rate, decimals, auto) ?: code
    return "${MathEvaluator.formatAmount(rate / getScaleFactor(code, unit), decimals)} $unit"
}
