package com.tebaldi.coincalc.model

data class CurrencyScale(val name: String, val factor: Double)

data class CurrencyInfo(
    val code: String,
    val flag: String,
    val symbol: String,
    val namePt: String,
    val nameEn: String,
    val category: String = "fiat",
    val coingeckoId: String = "",
    val scales: List<CurrencyScale> = emptyList(),
)

val kCurrencies = listOf(
    CurrencyInfo("BRL", "🇧🇷", "R$", "Real Brasileiro", "Brazilian Real"),
    CurrencyInfo("USD", "🇺🇸", "$", "Dólar Americano", "US Dollar"),
    CurrencyInfo("EUR", "🇪🇺", "€", "Euro", "Euro"),
    CurrencyInfo("GBP", "🇬🇧", "£", "Libra Esterlina", "British Pound"),
    CurrencyInfo("JPY", "🇯🇵", "¥", "Iene Japonês", "Japanese Yen"),
    CurrencyInfo("CHF", "🇨🇭", "CHF", "Franco Suíço", "Swiss Franc"),
    CurrencyInfo("CAD", "🇨🇦", "C$", "Dólar Canadense", "Canadian Dollar"),
    CurrencyInfo("AUD", "🇦🇺", "A$", "Dólar Australiano", "Australian Dollar"),
    CurrencyInfo("CNY", "🇨🇳", "¥", "Yuan Chinês", "Chinese Yuan"),
    CurrencyInfo("ARS", "🇦🇷", "$", "Peso Argentino", "Argentine Peso"),
    CurrencyInfo("MXN", "🇲🇽", "$", "Peso Mexicano", "Mexican Peso"),
    CurrencyInfo("BTC", "₿", "₿", "Bitcoin", "Bitcoin", "crypto", "bitcoin",
        listOf(CurrencyScale("BTC", 1.0), CurrencyScale("mBTC", 1e-3), CurrencyScale("sat", 1e-8))),
    CurrencyInfo("ETH", "Ξ", "Ξ", "Ethereum", "Ethereum", "crypto", "ethereum",
        listOf(CurrencyScale("ETH", 1.0), CurrencyScale("mETH", 1e-3), CurrencyScale("Gwei", 1e-9))),
    CurrencyInfo("SOL", "◎", "SOL", "Solana", "Solana", "crypto", "solana",
        listOf(CurrencyScale("SOL", 1.0), CurrencyScale("mSOL", 1e-3), CurrencyScale("lamport", 1e-9))),
    CurrencyInfo("BNB", "🟡", "BNB", "BNB", "BNB", "crypto", "binancecoin"),
    CurrencyInfo("XRP", "✕", "XRP", "XRP (Ripple)", "XRP (Ripple)", "crypto", "ripple"),
    CurrencyInfo("ADA", "🔵", "ADA", "Cardano", "Cardano", "crypto", "cardano"),
    CurrencyInfo("LTC", "Ł", "Ł", "Litecoin", "Litecoin", "crypto", "litecoin",
        listOf(CurrencyScale("LTC", 1.0), CurrencyScale("mLTC", 1e-3), CurrencyScale("litoshi", 1e-8))),
    CurrencyInfo("LINK", "⬡", "LINK", "Chainlink", "Chainlink", "crypto", "chainlink"),
    CurrencyInfo("USDT", "💵", "USDT", "Tether (USDT)", "Tether (USDT)", "crypto", "tether"),
    CurrencyInfo("USDC", "💲", "USDC", "USD Coin (USDC)", "USD Coin (USDC)", "crypto", "usd-coin"),
    CurrencyInfo("DAI", "◈", "DAI", "DAI", "DAI", "crypto", "dai"),
    CurrencyInfo("EURC", "💶", "EURC", "Euro Coin (EURC)", "Euro Coin (EURC)", "crypto", "euro-coin"),
    CurrencyInfo("PEARL", "🦪", "PEARL", "Pearl (AI PoUW)", "Pearl (AI PoUW)", "crypto", "pearl-2"),
)

fun getCurrency(code: String): CurrencyInfo =
    kCurrencies.firstOrNull { it.code == code } ?: CurrencyInfo(code, "🏳️", code, code, code)

fun isCrypto(code: String): Boolean = getCurrency(code).category == "crypto"

fun getScaleFactor(code: String, scaleName: String?): Double {
    val cur = getCurrency(code)
    if (cur.scales.isEmpty() || scaleName == null) return 1.0
    return cur.scales.firstOrNull { it.name == scaleName }?.factor ?: 1.0
}
