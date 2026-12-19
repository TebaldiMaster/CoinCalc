package com.tebaldi.coincalc.service

val brands = listOf("Mastercard", "Visa", "American Express", "UnionPay", "JCB", "Discover", "Diners Club")
val badges = listOf("●●", "VISA", "AMEX", "UP", "JCB", "DISC", "DC")



fun issuersFor(code: String, country: String, brand: String) =
    markets[code]?.get(country).orEmpty().filter { bank ->
        if (code == "JPY" && country == "JP" && brand in listOf("American Express", "JCB")) bank == "Rakuten Card"
        else when (brand) {
            "American Express" -> bank in setOf("American Express", "Bradesco", "Banco do Brasil", "Santander", "Swisscard", "ICBC")
            "Mastercard", "Visa" -> bank != "American Express" && !(brand == "Visa" && bank in setOf("Inter", "Nubank"))
            else -> brand in bank
        }
    }

fun cardNumber(text: String?, isRate: Boolean = false) =
    text?.trim()?.replace(',', '.')?.toDoubleOrNull()?.takeIf {
        it.isFinite() && if (isRate) it > 0 && it <= 1e12 else it in 0.0..1000.0
    }

data class CardQuote(val rate: Double, val spread: Double?, val tax: Double?, val manual: Boolean, val provider: String) {
    val factor get() = rate * (1 + (spread ?: 0.0) / 100) * (1 + (tax ?: 0.0) / 100)
    val partial get() = spread == null || tax == null

    fun breakdown(lang: String, base: String, code: String, amount: Double, source: String, total: String, decimals: Int): String {
        val converted = amount * rate
        fun money(n: Double) = MathEvaluator.formatAmount(n, decimals) + " " + code
        fun cost(percent: Double?, principal: Double) = if (percent == null) tr(lang, "card_missing")
            else "$percent% · ${money(principal * percent / 100)}"
        return listOfNotNull(
            provider,
            if (!manual && base != code) source else null,
            tr(lang, if (manual) "card_manual" else "card_reference") + " · 1 $base = $rate $code",
            MathEvaluator.formatAmount(amount, decimals) + " $base → " + money(converted),
            tr(lang, "card_spread") + " · " + cost(spread, converted),
            tr(lang, "card_tax") + " · " + cost(tax, converted * (1 + (spread ?: 0.0) / 100)),
            total, tr(lang, "card_updated"), tr(lang, "card_privacy")
        ).joinToString("\n\n")
    }
}

fun cardQuote(base: String, code: String, rate: Double?, p: Map<String,String>): CardQuote? {
    if (base !in markets || code !in markets) return null
    if (base == code) return CardQuote(1.0, 0.0, 0.0, false, code)
    val countries = markets.getValue(code)
    val iso = p["country"]?.takeIf { it in countries } ?: countries.keys.first()
    val brand = p["brand"] ?: brands.first()
    val nu = iso == "BR" && brand == "Mastercard" && p["bank"] == "Nubank" && p["product"] == "nu"
    val custom = if (p["pair"] == base) cardNumber(p["rate"], true) else null
    val actual = custom ?: rate?.takeIf { it.isFinite() && it > 0 } ?: return null
    val spread = cardNumber(p["spread"]) ?: when {
        !p["spread"].isNullOrEmpty() -> null
        nu -> 4.0
        code == "BRL" && iso == "BR" && brand == "Mastercard" && p["bank"] == "Inter" -> 4.99
        code == "JPY" && iso == "JP" && p["bank"] == "Rakuten Card" &&
            brand in listOf("Visa", "Mastercard", "JCB", "American Express") -> 3.63
        code == "USD" && iso == "US" && p["bank"] == "Capital One" && brand in listOf("Visa", "Mastercard") -> 0.0
        code == "USD" && iso == "US" && p["bank"] == "Chase" && brand == "Visa" && p["product"] == "sapphire" -> 0.0
        else -> null
    }
    val tax = cardNumber(p["tax"]) ?: if (iso == "BR" && code == "BRL" && p["tax"].isNullOrEmpty()) 3.5 else null
    val provider = listOfNotNull(brand, iso, p["bank"]?.takeIf { it.isNotEmpty() && it != "other" },
        if (nu) "PTAX · nubank.com.br/contratos" else null).joinToString(" · ")
    return CardQuote(actual, spread, tax, custom != null, provider)
}
