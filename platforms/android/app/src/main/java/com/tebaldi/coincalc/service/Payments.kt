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

/** The itemized purchase returned by the Rust core. */
class CardQuote(private val provider: String, result: String?) {
    private val lines = result?.split("\n")?.map { it.split("\t") }.orEmpty()
    private fun rows(name: String) = lines.filter { it[0] == name }.map { it.drop(1) }

    val status = lines.firstOrNull()?.get(1) ?: "unavailable"
    val display = if (status == "unavailable") null else rows("display").first()[0]
    val partial get() = status != "total"

    fun breakdown(lang: String, source: String, total: String): String {
        val (amount, base) = rows("purchase").first()
        val code = rows("total").first()[1]
        val rates = rows("rate")
        fun cost(key: String, percent: String, value: String) = tr(lang, key) + " · " +
            if (value.isEmpty()) tr(lang, "card_missing") else "$percent% · $value $code"
        return (listOfNotNull(provider, source.takeIf { rates.any { it[0] != "manual" } }) +
            rates.map { tr(lang, if (it[0] == "manual") "card_manual" else "card_reference") + " · 1 ${it[2]} = ${it[4]} ${it[3]}" } +
            "$amount $base → ${rows("converted").first()[0]} $code" +
            rows("markup").map { cost("card_spread", it[1], it[2]) } +
            rows("tax").map { cost("card_tax", it[1], it[3]) } +
            listOf(total, tr(lang, "card_updated"), tr(lang, "card_privacy"))
        ).joinToString("\n\n")
    }
}

fun cardQuote(
    base: String, code: String, expression: String, baseScale: Double, codeScale: Double, decimals: Int,
    rate: Double?, source: String, date: String, p: Map<String, String>,
): CardQuote? {
    if (base !in markets || code !in markets) return null
    val records = mutableListOf(listOf(baseScale, codeScale, decimals, base, code))
    var provider = code
    if (base != code) {
        val countries = markets.getValue(code)
        val iso = p["country"]?.takeIf { it in countries } ?: countries.keys.first()
        val brand = p["brand"] ?: brands.first()
        val nu = iso == "BR" && brand == "Mastercard" && p["bank"] == "Nubank" && p["product"] == "nu"
        val custom = if (p["pair"] == base) cardNumber(p["rate"], true) else null
        custom?.let { records += listOf("rate", "manual", "", base, code, it, "") }
        rate?.takeIf { it.isFinite() && it > 0 }?.let { records += listOf("rate", "reference", source, base, code, it, date) }
        val manualSpread = !p["spread"].isNullOrEmpty()
        val spread = when {
            manualSpread -> cardNumber(p["spread"])
            nu -> 4.0
            code == "BRL" && iso == "BR" && brand == "Mastercard" && p["bank"] == "Inter" -> 4.99
            code == "JPY" && iso == "JP" && p["bank"] == "Rakuten Card" &&
                brand in listOf("Visa", "Mastercard", "JCB", "American Express") -> 3.63
            code == "USD" && iso == "US" && p["bank"] == "Capital One" && brand in listOf("Visa", "Mastercard") -> 0.0
            code == "USD" && iso == "US" && p["bank"] == "Chase" && brand == "Visa" && p["product"] == "sapphire" -> 0.0
            else -> null
        }
        records += listOf("markup", "added", spread ?: "", if (manualSpread) "manual" else "profile", "")
        val iof = iso == "BR" && code == "BRL"
        val profileTax = iof && p["tax"].isNullOrEmpty()
        records += listOf("tax", if (iof) "br.iof.credit_intl" else "local",
            (if (profileTax) 3.5 else cardNumber(p["tax"])) ?: "", "converted_plus_markup",
            if (profileTax) "profile" else "manual", "")
        provider = listOfNotNull(brand, iso, p["bank"]?.takeIf { it.isNotEmpty() && it != "other" },
            if (nu) "PTAX · nubank.com.br/contratos" else null).joinToString(" · ")
    }
    return CardQuote(provider, NativeCore.run(12, expression, *records.map { it.joinToString("\t") }.toTypedArray()))
}
