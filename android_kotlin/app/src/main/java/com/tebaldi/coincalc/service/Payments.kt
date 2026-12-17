package com.tebaldi.coincalc.service

val brands = listOf("Mastercard", "Visa", "American Express", "UnionPay", "JCB", "Discover", "Diners Club")
val badges = listOf("●●", "VISA", "AMEX", "UP", "JCB", "DISC", "DC")

fun AndroidAppSettings.useWise() = !paying && fiatSource == "wise" && sourceView == "fiat" && wiseWithTax

fun issuersFor(code: String, country: String, brand: String) =
    markets[code]?.get(country).orEmpty().filter { bank ->
        when (brand) {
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
    val spread = cardNumber(p["spread"]) ?: if (nu && p["spread"].isNullOrEmpty()) 4.0 else null
    val tax = cardNumber(p["tax"]) ?: if (iso == "BR" && code == "BRL" && p["tax"].isNullOrEmpty()) 3.5 else null
    val provider = listOfNotNull(brand, iso, p["bank"]?.takeIf { it.isNotEmpty() && it != "other" },
        if (nu) "PTAX · nubank.com.br/contratos" else null).joinToString(" · ")
    return CardQuote(actual, spread, tax, custom != null, provider)
}
