package com.tebaldi.coincalc.service

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

val brands = listOf("Mastercard", "Visa", "American Express", "UnionPay", "JCB", "Discover", "Diners Club", "Elo")
val fallbacks = listOf("ask", "once", "always", "wait")
val badges = listOf("●●", "VISA", "AMEX", "UP", "JCB", "DISC", "DC", "ELO")

/** Values typed for one card. They do not follow the selection to another one. */
private val manual = listOf("tax", "spread", "rate", "pair", "fallback")
/** Products saved before the catalog. */
private val oldProducts = mapOf("nu" to "br.nubank.gold", "sapphire" to "us.chase.sapphire_preferred")

/** Issuing country, or empty while the user has not chosen one of the countries of this currency. */
private fun countryOf(code: String, p: Map<String, String>): String {
    val choices = markets[code].orEmpty().keys
    p["country"]?.takeIf { it in choices }?.let { return it }
    // The first country was the default when only the bank was saved.
    val legacy = p["bank"].orEmpty() !in listOf("", "other")
    return if (legacy || choices.size == 1) choices.firstOrNull().orEmpty() else ""
}

/** Networks with a known card. None in a country without data. */
fun networksFor(code: String, iso: String): List<String> {
    val known = Catalog.cards(code, iso).map { it.network }.toSet()
    return brands.filter { it in known }
}

/** Issuers with a known tariff. The most used ones come first. */
fun issuersFor(code: String, iso: String, network: String): List<String> {
    if (iso.isEmpty()) return emptyList()
    val order = markets[code]?.get(iso).orEmpty()
    return Catalog.cards(code, iso).filter { it.network == network }.map { it.issuer }.distinct()
        .sortedWith(compareBy({ order.indexOf(it).let { i -> if (i < 0) order.size else i } }, { it }))
}

/** The saved card, without the parts that are not available. The saved preference does not change,
 *  so it is valid again if the catalog includes that card later. */
fun selectedCard(code: String, p: Map<String, String>): Map<String, String> {
    val iso = countryOf(code, p)
    val available = networksFor(code, iso).ifEmpty { brands }
    val saved = p["brand"] ?: brands.first()
    val network = when {
        saved in available -> saved
        brands.first() in available -> brands.first()
        else -> available.first()
    }
    var bank = p["bank"].orEmpty()
    if (bank !in listOf("", "other") && (saved != network || bank !in issuersFor(code, iso, network))) {
        // Typed costs still apply to a card that is not in the list.
        bank = if (listOf("tax", "spread", "rate").any { !p[it].isNullOrEmpty() }) "other" else ""
    }
    val product = p["product"].orEmpty().let { oldProducts[it] ?: it }
        .takeIf { it in Catalog.products(code, iso, network, bank) }.orEmpty()
    return p + mapOf("country" to iso, "brand" to network, "bank" to bank, "product" to product)
}

/** The preferences after this choice, with what is still compatible. */
fun chooseCard(code: String, p: Map<String, String>, key: String, value: String): Map<String, String> {
    var card = selectedCard(code, p) - manual + (key to value)
    if (key == "country" && card["bank"] != "other") card = card - "bank" // other issuers, even with the same name
    return selectedCard(code, card).filterValues { it.isNotEmpty() }
}

fun cardNumber(text: String?, isRate: Boolean = false) =
    text?.trim()?.replace(',', '.')?.toDoubleOrNull()?.takeIf {
        it.isFinite() && if (isRate) it > 0 && it <= 1e12 else it in 0.0..1000.0
    }

/** The itemized purchase returned by the Rust core. */
class CardQuote(
    private val provider: String, result: String?, hasContract: Boolean = false, private val issuer: String = "",
) {
    private val lines = result?.split("\n")?.map { it.split("\t") }.orEmpty()
    private fun rows(name: String) = lines.filter { it[0] == name }.map { it.drop(1) }

    val status = lines.firstOrNull()?.get(1) ?: "unavailable"
    val display = if (status == "unavailable") null else rows("display").first()[0]
    val partial get() = status != "total"

    /** The contract requires an official rate and none is in use. */
    val unofficial = hasContract && lines.any { it[0].isNotEmpty() } && rows("age").isEmpty() &&
        rows("rate").none { it[0] == "manual" }

    /** Why there is no total. */
    fun notice(lang: String, waiting: Boolean, date: (String) -> String): String {
        val missing = rows("missing").firstOrNull { it[0] == "rate" && it.size > 1 } ?: return tr(lang, "card_missing")
        val expired = if (missing[1] == "expired") " · ${tr(lang, "card_official")} · ${date(missing[2])}" else ""
        return tr(lang, if (waiting) "card_waiting" else "card_no_official") + expired
    }

    /** The card network converts to USD. The Central Bank table stands in for its rate. */
    private fun estimated(rate: List<String>) = rate[0] == "central_bank" && rate[3] == "USD"

    /** Changes of the card tariff and taxes, and why a percentage is unknown. */
    private fun validity(lang: String, date: (String) -> String): List<String> {
        fun line(target: String, reason: String, day: String, percent: String = "") =
            tr(lang, if (target == "markup") "card_spread" else "card_tax") +
                (if (percent.isEmpty()) "" else " · $percent%") + " · ${tr(lang, "card_$reason")} ${date(day)}"
        return rows("notice").map { line(it[0], it[1], it[2], it[3]) } +
            rows("missing").filter { it[0] != "rate" }.map { if (it[0] == "tax") it.drop(1) else it }
                .filter { it.size > 1 }.map { "${line(it[0], it[1], it[2])}. ${tr(lang, "card_enter_manual")}" }
    }

    /** The quote in use, with its origin, date and age, and the notices about the costs. */
    fun rateText(lang: String, date: (String) -> String): String = (rows("rate").flatMap {
        val label = when {
            it[0] == "manual" -> "card_manual"
            it[0] == "reference" -> "card_reference"
            estimated(it) -> "card_estimate"
            else -> "card_official"
        }
        listOfNotNull(
            "${tr(lang, label)} · 1 ${it[2]} = ${it[4]} ${it[3]}",
            if (it[0] == "manual") null
            else when {
                it[0] == "issuer" -> issuer
                it[1] == "ecb" -> "ECB"
                else -> kFiatProviders.firstOrNull { p -> p.id == it[1] }?.name ?: it[1]
            } + " · " +
                (if (it[5].isEmpty()) tr(lang, "card_missing") else date(it[5])),
        )
    } + rows("age").filter { it[0] != "0" }.map { "${tr(lang, "card_lag")} · ${it[0]}" } +
        validity(lang, date)).joinToString("\n")

    fun breakdown(lang: String, rateText: String, total: String): String {
        val (amount, base) = rows("purchase").first()
        val code = rows("total").first()[1]
        fun cost(key: String, percent: String, value: String) = tr(lang, key) + " · " +
            if (value.isEmpty()) tr(lang, "card_missing") else "$percent% · $value $code"
        return (listOf(provider, rateText).filter { it.isNotEmpty() } +
            "$amount $base → ${rows("converted").first()[0]} $code" +
            rows("markup").map { cost("card_spread", it[1], it[2]) } +
            rows("tax").map { cost("card_tax", it[1], it[3]) } +
            listOfNotNull(total, if (rows("rate").any(::estimated)) tr(lang, "card_estimate_help") else null,
                tr(lang, "card_updated"), tr(lang, "card_privacy"))
        ).joinToString("\n\n")
    }
}

/** The selected card in the catalog: its rules, and the lines that describe its costs to the core. */
private fun cardRecords(base: String, code: String, prefs: Map<String, String>, tolerance: Int = 3): Pair<List<JSONObject>, List<String>> {
    val p = selectedCard(code, prefs)
    val iso = p.getValue("country")
    val rules = Catalog.rules(code, iso, p.getValue("brand"), p.getValue("bank"), p.getValue("product"))
    val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())
    val allowed = if (p["fallback"] in listOf("once", "always")) 1 else 0
    val header = listOf(base, code, iso, now, tolerance, cardNumber(p["spread"]) ?: "", cardNumber(p["tax"]) ?: "", allowed)
    val result = NativeCore.run(15, header.joinToString("\t"), Catalog.purchaseData(rules.firstOrNull(), iso))
    return rules to result?.split("\n").orEmpty()
}

private fun usesPtax(records: List<String>) = records.any { it.startsWith("official\tcentral_bank\tbcb\t") }

/** Rate cache entry with the official quote for purchases in this currency. */
fun ptaxKey(base: String) = if (base == "USD") "official_bcb" else "official_bcb_table"

fun needsPtax(s: AndroidAppSettings): Boolean {
    val base = s.currencies.first()
    return base in markets && s.currencies.drop(1).any { code ->
        code in markets && code != base && usesPtax(cardRecords(base, code, s.cards[code].orEmpty()).second)
    }
}

/** [ptax] is the stored official quote. [tolerance] is in business days, for a card tariff not confirmed again. */
fun cardQuote(
    base: String, code: String, expression: String, baseScale: Double, codeScale: Double, decimals: Int,
    rate: Double?, source: String, date: String, prefs: Map<String, String>, ptax: CachedQuote?,
    tolerance: Int = 3,
): CardQuote? {
    if (base !in markets || code !in markets) return null
    val records = mutableListOf(listOf(baseScale, codeScale, decimals, base, code).joinToString("\t"))
    fun add(vararg fields: Any) { records += fields.joinToString("\t") }
    var provider = code
    val p = selectedCard(code, prefs)
    val bank = p.getValue("bank")
    if (base != code) {
        val (rules, costs) = cardRecords(base, code, p, tolerance)
        records += costs
        val custom = if (p["pair"] == base) cardNumber(p["rate"], true) else null
        custom?.let { add("rate", "manual", "", base, code, it, "") }
        if (ptax != null && usesPtax(costs)) {
            ptax.rates["BRL"]?.let { add("rate", "central_bank", "bcb", "USD", "BRL", it, ptax.updatedAt) }
            ptax.rates[base]?.takeIf { base != "USD" }?.let {
                add("rate", "central_bank", "bcb", base, "USD", String.format(Locale.US, "%.8g", 1 / it), ptax.updatedAt)
            }
        }
        rate?.takeIf { it.isFinite() && it > 0 }?.let { add("rate", "reference", source, base, code, it, date) }
        provider = listOfNotNull(p["brand"], p["country"]?.takeIf { it.isNotEmpty() }, bank.takeIf { it.isNotEmpty() && it != "other" },
            rules.singleOrNull()?.getString("product_name"),
            if (rules.isNotEmpty() && bank == "Nubank") "PTAX · nubank.com.br/contratos" else null).joinToString(" · ")
    }
    val result = NativeCore.run(12, expression, *records.toTypedArray())
    return CardQuote(provider, result, records.any { it.startsWith("official\t") }, bank)
}
