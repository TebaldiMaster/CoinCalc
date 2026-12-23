package com.tebaldi.coincalc.service

import java.math.BigDecimal
import java.math.MathContext
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

val brands = listOf("Mastercard", "Visa", "American Express", "UnionPay", "JCB", "Discover", "Diners Club", "Elo")
val fallbacks = listOf("ask", "once", "always", "wait")
val badges = listOf("●●", "VISA", "AMEX", "UP", "JCB", "DISC", "DC", "ELO")

/** What a currency or a card can change. The first value is the default. */
val cardPreferences = mapOf("update" to listOf("always", "click", "ask"), "fallback" to fallbacks)
/** Values typed for one card. */
private val manual = listOf("tax", "spread", "rate", "pair")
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
        bank = ""
    }
    val product = p["product"].orEmpty().let { oldProducts[it] ?: it }
        .takeIf { it in Catalog.products(code, iso, network, bank) }.orEmpty()
    return p + mapOf("country" to iso, "brand" to network, "bank" to bank, "product" to product)
}

/** The preferences after this choice, with what is still compatible. */
fun chooseCard(code: String, p: Map<String, String>, key: String, value: String): Map<String, String> {
    var card = selectedCard(code, p) + (key to value)
    if (key == "country" && card["bank"] != "other") card = card - "bank" // other issuers, even with the same name
    return selectedCard(code, card).filterValues { it.isNotEmpty() }
}

/** Stable key of the selected card, for what the user saved about it. */
fun cardId(code: String, p: Map<String, String>): String {
    val card = selectedCard(code, p)
    val bank = card.getValue("bank")
    val issuer = Catalog.cards(code, card.getValue("country")).firstOrNull { it.network == card["brand"] && it.issuer == bank }
        ?.rule?.getString("issuer_id") ?: bank
    return listOf(code, card["country"], card["brand"], issuer, card["product"]).joinToString("/")
}

/** The value of the most specific scope that has one, and that scope. "" is the global one. */
fun preference(saved: Map<String, Map<String, String>>, key: String, vararg scopes: String): Pair<String, String> {
    val choices = cardPreferences.getValue(key)
    val scope = (scopes.toList() + "").firstOrNull { saved[it]?.get(key) in choices } ?: return choices.first() to ""
    return saved.getValue(scope).getValue(key) to scope
}

/** An empty value inherits again. */
fun withPreference(saved: Map<String, Map<String, String>>, scope: String, key: String, value: String) =
    saved + (scope to saved[scope].orEmpty().let { if (value.isEmpty()) it - key else it + (key to value) })

/** What was typed for a card was saved with the selection. Moves it to the key of that card. */
fun migrateCards(s: AndroidAppSettings): AndroidAppSettings {
    var next = s
    for ((code, saved) in s.cards) {
        val moved = manual + "fallback"
        val old = saved.filter { (key, value) ->
            key in moved && value.isNotEmpty() && !(key == "fallback" && value == "ask") // it was the default, not a choice
        }
        var card = saved - moved.toSet()
        if (card == saved) continue
        val typed = listOf("tax", "spread", "rate").any { it in old }
        // Typed costs still apply to a card that is not in the list.
        if (typed && !card["bank"].isNullOrEmpty() && selectedCard(code, card)["bank"] == "") card = card + ("bank" to "other")
        next = next.copy(cards = next.cards + (code to card))
        if (old.isNotEmpty()) next = next.copy(cardPrefs = next.cardPrefs + (cardId(code, card) to old))
    }
    return next
}

fun cardNumber(text: String?, isRate: Boolean = false) =
    text?.trim()?.replace(',', '.')?.toDoubleOrNull()?.takeIf {
        it.isFinite() && if (isRate) it > 0 && it <= 1e12 else it in 0.0..1000.0
    }

/** The itemized purchase returned by the Rust core. */
/** Where the percentage of a tax comes from, since when it applies and when it was checked. */
fun taxSource(lang: String, tax: Catalog.Tax, date: (String) -> String) = listOfNotNull(
    tr(lang, "cost_tax_source"), tax.code, tax.sites.ifEmpty { tr(lang, "card_missing") },
    tax.since.takeIf { it.isNotEmpty() }?.let { "${tr(lang, "cost_since")} ${date(it)}" },
    tax.checked.takeIf { it.isNotEmpty() }?.let { "${tr(lang, "cost_checked")} ${date(it)}" },
).joinToString(" · ")

class CardQuote(
    private val provider: String, result: String?, hasContract: Boolean = false, private val issuer: String = "",
    private val taxes: Map<String, Catalog.Tax> = emptyMap(),
    private val source: String = "", // sites with the terms of the card, and when they were checked
    private val checked: String = "",
    private val day: String = "", // date of the purchase, empty for today
    private val settlement: Boolean = false, // the contract uses the rate of a later day
    private val noDay: Boolean = false, // no quote was found for that date
    private val since: String = "", // first date on which the source showed this tariff
    private val changeSeen: String = "", // the tariff changed near that date, on a day that the issuer did not state
) {
    private val lines = result?.split("\n")?.map { it.split("\t") }.orEmpty()
    private fun rows(name: String) = lines.filter { it[0] == name }.map { it.drop(1) }

    val status = lines.firstOrNull()?.get(1) ?: "unavailable"
    val display = if (status == "unavailable") null else rows("display").first()[0]
    val partial get() = status != "total"

    /** The contract requires an official rate and none is in use. */
    val unofficial = hasContract && lines.any { it[0].isNotEmpty() } && rows("age").isEmpty() &&
        rows("rate").none { it[0] == "manual" }

    /** Date of the official quote in use. Empty without one. */
    val officialDate get() = rows("rate").firstOrNull { it[0] !in listOf("manual", "reference") }?.get(5).orEmpty()

    /** Why there is no total. */
    fun notice(lang: String, waiting: Boolean, date: (String) -> String): String {
        if (noDay) return tr(lang, "card_no_day")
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
                (if (percent.isEmpty()) "" else " · $percent%") + " · ${tr(lang, "card_$reason")}" + if (day.isEmpty()) "" else " ${date(day)}"
        val stored = (rows("markup") + rows("tax")).any { it[1].isNotEmpty() && "catalog" in it }
        return rows("notice").map { line(it[0], it[1], it[2], it[3]) } +
            rows("missing").filter { it[0] != "rate" }.map { if (it[0] == "tax") it.drop(1) else it }
                .map { "${line(it[0], it.getOrElse(1) { "missing" }, it.getOrElse(2) { "" })}. ${tr(lang, "card_enter_manual")}" } +
            listOfNotNull(
                tr(lang, "card_day_costs").takeIf { day.isNotEmpty() && stored && (since.isEmpty() || day < since) },
                tr(lang, "card_day_change").replace("{d}", date(changeSeen)).takeIf { changeSeen.isNotEmpty() },
                tr(lang, "card_day_settlement").takeIf { day.isNotEmpty() && settlement },
            )
    }

    /** The quote in use, with its origin, date and age. */
    private fun rates(lang: String, date: (String) -> String): List<String> = rows("rate").flatMap {
        val label = when {
            it[0] == "manual" -> "card_manual"
            it[0] == "reference" -> "card_reference"
            estimated(it) -> "card_estimate"
            else -> "card_official"
        }
        listOfNotNull(
            "${tr(lang, label)} · 1 ${it[2]} = ${shortRate(it[4])} ${it[3]}",
            if (it[0] == "manual") null
            else when {
                it[0] == "issuer" -> issuer
                it[1] == "ecb" -> "ECB"
                else -> kFiatProviders.firstOrNull { p -> p.id == it[1] }?.name ?: it[1]
            } + " · " + (if (it[5].isEmpty()) tr(lang, "card_missing") else date(it[5])),
        )
    } + rows("age").filter { it[0] != "0" }.map { "${tr(lang, "card_lag")} · ${it[0]}" }

    /** IOF or VAT, for example. A general one when the catalog does not have the tax. */
    private fun abbreviation(lang: String, tax: String) = taxes[tax]?.code ?: tr(lang, "cost_abbr_tax")

    /** The known parts, each with its abbreviation. Empty when there is only one. */
    private fun sum(lang: String): List<Pair<String, String>> {
        val parts = (listOf(tr(lang, "cost_abbr_rate") to rows("converted").first()[0]) +
            rows("markup").map { tr(lang, "cost_abbr_markup") to it[2] } +
            rows("tax").map { abbreviation(lang, it[0]) to it[3] }).filter { it.second.isNotEmpty() }
        val sameCurrency = rows("markup").first()[0] == "none"
        return if (rows("total").first()[0].isEmpty() || parts.size < 2 || sameCurrency) emptyList() else parts
    }

    private fun join(parts: List<Pair<String, String>>) = parts.joinToString(" + ") { (name, amount) -> "$name ${money(amount)}" }

    /** The line below the amount: the parts, or [total] when there is only one or a part is unknown. */
    fun legend(lang: String, total: String) = if (partial) total else join(sum(lang)).ifEmpty { total }

    /** Each known cost and benefit, and how they add up. The unknown ones are in the notices. */
    private fun costs(lang: String): List<String> {
        val code = rows("total").first()[1]
        val unknownMarkup = rows("missing").any { it[0] == "markup" }
        val converted = rows("converted").first()[0]
        val total = rows("total").first()[0]
        val sum = sum(lang).takeIf { it.isNotEmpty() }?.let { parts ->
            // Each part is rounded on its own, so the sum can differ from the total in the last place.
            val sign = if (parts.sumOf { BigDecimal(it.second) }.compareTo(BigDecimal(total)) == 0) "=" else "≈"
            "${tr(lang, "cost_calculation")} · ${join(parts)} $sign ${money(total)} $code"
        }
        fun taxName(tax: String): String {
            val name = taxes[tax]?.name ?: tr(lang, "cost_tax_local")
            val short = abbreviation(lang, tax)
            return if (name.startsWith(short)) name else "$short · $name"
        }
        fun line(label: String, percent: String, amount: String, origin: String, base: String, baseAmount: String, exempt: Boolean = false): String {
            val value = "$percent% ${tr(lang, "cost_on_$base")}" + (if (baseAmount.isEmpty()) "" else " (${money(baseAmount)} $code)") +
                if (exempt) " (${tr(lang, "cost_exempt")})" else ""
            return listOf(label, value, if (amount.isEmpty()) "" else "${money(amount)} $code", tr(lang, "cost_$origin"))
                .filter { it.isNotEmpty() }.joinToString(" · ")
        }
        return rows("markup").mapNotNull { (kind, percent, amount, origin) ->
            when {
                kind == "none" -> tr(lang, "cost_same_currency")
                kind == "embedded" && !unknownMarkup -> "${tr(lang, "cost_markup")} · ${tr(lang, "cost_embedded")}"
                percent.isNotEmpty() -> line("${tr(lang, "cost_abbr_markup")} · ${tr(lang, "cost_markup")}", percent, amount, origin, "principal_only", converted)
                else -> null
            }
        } + rows("tax").filter { it[1].isNotEmpty() }.map {
            val (tax, percent, base, amount, origin) = it
            line(taxName(tax), percent, amount, origin, base, it[6], origin == "catalog" && percent.toDouble() == 0.0)
        } + listOfNotNull(sum) + rows("benefit").filter { it[2].isNotEmpty() }.map { "${tr(lang, "cost_${it[0]}")} · ${money(it[2])} $code" } +
            rows("net").filter { it[0].isNotEmpty() }.map { "${tr(lang, "cost_net")} · ${money(it[0])} $code" }
    }

    /** [total] is the line with the result, or why there is none. */
    fun breakdown(lang: String, date: (String) -> String, total: String): String {
        val (amount, base) = rows("purchase").firstOrNull() ?: return ""
        val code = rows("total").first()[1]
        val converted = rows("converted").first()[0]
        return (listOf(provider, "${tr(lang, "cost_price")} · ${money(amount)} $base") + rates(lang, date) +
            (if (converted.isEmpty() || base == code) "" else "${tr(lang, "cost_abbr_rate")} · ${tr(lang, "cost_converted")} · ${money(converted)} $code") +
            costs(lang) + validity(lang, date) + total +
            (if (status == "subtotal") tr(lang, "cost_partial_help") else "") +
            (if (rows("rate").any(::estimated)) tr(lang, "card_estimate_help") else "") +
            (if (source.isEmpty()) "" else "${tr(lang, "cost_source")} · $source · ${tr(lang, "cost_checked")} ${date(checked)}") +
            rows("tax").filter { it[1].isNotEmpty() && it[4] == "catalog" }.mapNotNull { taxes[it[0]] }.map { taxSource(lang, it, date) } +
            tr(lang, "card_updated") + tr(lang, "card_privacy")
        ).filter { it.isNotEmpty() }.joinToString("\n\n")
    }
}

fun money(text: String) = DecimalFormat("#,##0.############################", DecimalFormatSymbols(Locale.US))
    .apply { minimumFractionDigits = BigDecimal(text).scale().coerceAtLeast(0) }.format(BigDecimal(text))

/** At most 8 significant digits. The calculation uses all of them. */
fun shortRate(text: String): String = BigDecimal(text).round(MathContext(8)).stripTrailingZeros().toPlainString()

/** The selected card in the catalog: its rules, and the lines that describe its costs to the core. */
private fun cardRecords(
    base: String, code: String, prefs: Map<String, String>, saved: Map<String, Map<String, String>> = emptyMap(),
    tolerance: Int = 3, quoteDays: Int = 3, day: String = "",
): Pair<List<JSONObject>, List<String>> {
    val p = selectedCard(code, prefs)
    val iso = p.getValue("country")
    val rules = Catalog.rules(code, iso, p.getValue("brand"), p.getValue("bank"), p.getValue("product"))
        .map { onDay(it, day) }
    // At 10:59 UTC every market is on the same date, so the core uses what was in force on the day of the purchase.
    val now = if (day.isNotEmpty()) "${day}T10:59" else SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())
    val id = cardId(code, p)
    val typed = saved[id].orEmpty()
    val allowed = if (preference(saved, "fallback", id, code).first in listOf("once", "always")) 1 else 0
    val header = listOf(base, code, iso, now, tolerance, quoteDays, cardNumber(typed["spread"]) ?: "",
        cardNumber(typed["tax"]) ?: "", allowed)
    val result = NativeCore.run(15, header.joinToString("\t"), Catalog.purchaseData(rules.firstOrNull(), iso, day))
    return rules to result?.split("\n").orEmpty()
}

private fun uses(records: List<String>, bank: String) = records.any { it.startsWith("official\tcentral_bank\t$bank\t") }

/** Rate cache entry with the official quote for purchases in this currency. */
fun ptaxKey(base: String) = if (base == "USD") "official_bcb" else "official_bcb_table"

fun needsOfficial(s: AndroidAppSettings, bank: String = "bcb"): Boolean {
    val base = s.currencies.first()
    return base in markets && s.currencies.drop(1).any { code ->
        code in markets && code != base && uses(cardRecords(base, code, s.cards[code].orEmpty()).second, bank)
    }
}

/** [saved] has the preferences and the typed costs of each card. [ptax] is the stored official quote, valid for [quoteDays].
 *  [tolerance] is for a card tariff not confirmed again. Both are in business days.
 *  With [day], the date of an earlier purchase, [rate] and [ptax] are the ones of that date. */
fun cardQuote(
    base: String, code: String, expression: String, baseScale: Double, codeScale: Double, decimals: Int,
    rate: Double?, source: String, date: String, prefs: Map<String, String>, ptax: CachedQuote?,
    saved: Map<String, Map<String, String>> = emptyMap(), tolerance: Int = 3, quoteDays: Int = 3,
    day: String = "",
): CardQuote? {
    if (base !in markets || code !in markets) return null
    val records = mutableListOf(listOf(baseScale, codeScale, decimals, base, code).joinToString("\t"))
    fun add(vararg fields: Any) { records += fields.joinToString("\t") }
    var provider = code
    var rule: JSONObject? = null
    val p = selectedCard(code, prefs)
    val bank = p.getValue("bank")
    if (base != code) {
        val (rules, costs) = cardRecords(base, code, p, saved, tolerance, quoteDays, day)
        records += costs
        rule = rules.firstOrNull()
        val typed = saved[cardId(code, p)].orEmpty()
        val custom = if (typed["pair"] == base) cardNumber(typed["rate"], true) else null
        custom?.let { add("rate", "manual", "", base, code, it, "") }
        if (ptax != null && uses(costs, "bcb")) {
            ptax.rates["BRL"]?.let { add("rate", "central_bank", "bcb", "USD", "BRL", it, ptax.updatedAt) }
            ptax.rates[base]?.takeIf { base != "USD" }?.let {
                add("rate", "central_bank", "bcb", base, "USD", String.format(Locale.US, "%.8g", 1 / it), ptax.updatedAt)
            }
        }
        if (day.isNotEmpty() && source == "frankfurter" && rate != null && uses(costs, "ecb")) { // Frankfurter publishes the ECB table
            add("rate", "central_bank", "ecb", base, code, rate, date)
        }
        rate?.takeIf { it.isFinite() && it > 0 }?.let { add("rate", "reference", source, base, code, it, date) }
        provider = listOfNotNull(p["brand"], p["country"]?.takeIf { it.isNotEmpty() }, bank.takeIf { it.isNotEmpty() && it != "other" },
            rules.singleOrNull()?.getString("product_name")).joinToString(" · ")
    }
    val result = NativeCore.run(12, expression, *records.toTypedArray())
    return CardQuote(provider, result, records.any { it.startsWith("official\t") }, bank, Catalog.taxes(day),
        rule?.let(Catalog::source).orEmpty(), rule?.getString("verified_at").orEmpty(), day,
        rule?.getJSONObject("fx_model")?.getString("quote_timing") == "settlement_date", day.isNotEmpty() && rate == null && base != code,
        rule?.run { if (isNull("confirmed_since")) getString("verified_at") else getString("confirmed_since") }.orEmpty(),
        rule?.optString("change_seen").orEmpty())
}
