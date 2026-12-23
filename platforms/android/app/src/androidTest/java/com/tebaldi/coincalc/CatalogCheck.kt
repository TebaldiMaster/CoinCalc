package com.tebaldi.coincalc

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import com.tebaldi.coincalc.model.*
import com.tebaldi.coincalc.service.*
import org.json.JSONObject
import java.io.File

/** Downloads, authorizes and restores catalogs signed by the throwaway key of `scripts/test-catalog.sh`. */
class CatalogCheck : Instrumentation() {
    private val out = StringBuilder()
    private var failed = 0
    override fun onCreate(arguments: Bundle?) { super.onCreate(arguments); start() }
    private fun eq(name: String, got: Any?, want: Any?) {
        if (got != want) failed++
        out.append(if (got == want) "ok   " else "FAIL ").append(name).append(": ").append(got)
        if (got != want) out.append(" (expected ").append(want).append(")")
        out.append("\n")
    }
    private fun field(name: String) = Catalog::class.java.getDeclaredField(name).apply { isAccessible = true }
    private fun restart() {
        val empty = field("current").get(Catalog)!!.javaClass.declaredConstructors.first { it.parameterCount == 4 }.apply { isAccessible = true }
            .newInstance("", "", mutableMapOf<String, Any>(), JSONObject())
        field("dir").set(Catalog, null); field("current").set(Catalog, empty); field("bundled").set(Catalog, empty)
        field("highest").set(Catalog, empty); field("choice").set(Catalog, ""); field("packages").set(Catalog, emptyList<Any>())
        field("applied").set(Catalog, emptyMap<String, Any>()); field("revocations").set(Catalog, emptyList<Any>())
        Catalog.load(targetContext)
    }
    private fun release(n: Int, name: String) =
        context.assets.open("releases/$n/$name").use { it.readBytes().decodeToString() }
    private fun sha(n: Int, key: String) =
        JSONObject(release(n, "manifest.json")).getJSONObject("files").getJSONObject(key).getString("sha256")
    private val requests = mutableListOf<String>()
    private fun from(n: Int, change: (String, String) -> String = { _, t -> t }): (String) -> String = { url ->
        requests += url
        val name = url.substringAfterLast('/')
        change(name, runCatching { release(n, name) }.getOrElse { // a file that this release did not change
            targetContext.assets.open("catalog/${name.replaceFirst('-', '/')}").use { it.readBytes().decodeToString() }
        })
    }
    private fun markup(bank: String, product: String) =
        Catalog.rules("BRL", "BR", "Mastercard", bank, product).firstOrNull()?.getJSONObject("fx_model")
            ?.let { if (it.isNull("markup_pct")) it.getString("markup_mode") else it.getString("markup_pct") }
    private fun nu() = markup("Nubank", "br.nubank.gold")
    private fun inter() = markup("Inter", "br.inter.gold")
    private fun ids() = Catalog.rules("BRL", "BR", "Mastercard", "Nubank", "br.nubank.gold").map { it.getString("rule_id") }
    private fun copies() = Catalog.backups().map { it.version.replace(Regex("^2099\\.01\\.0(.)-r1$"), "$1") }
    private fun revoked() = (field("revocations").get(Catalog) as List<*>).size

    override fun onStart() {
        try {
            val home = File(targetContext.filesDir, "catalog").apply { deleteRecursively() }
            restart()
            val original = Catalog.version
            val before = nu()
            val interBefore = inter()
            val fiat = searchCurrencies("", "fiat")
            eq("currencies with cards", fiat.map { it.code }.toSet(), markets.keys)
            eq("names in English only", fiat.filter { currencyName(it, "ja") == it.nameEn }, emptyList<CurrencyInfo>())
            eq("currency names", listOf("pt_BR", "en", "es", "de", "fr", "ja").map { currencyName(getCurrency("USD"), it) },
                listOf("Dólar Americano", "US Dollar", "Dólar estadounidense", "US-Dollar", "Dollar des États-Unis", "米ドル"))
            eq("search by name", searchCurrencies("韓国").map { it.code }, listOf("KRW"))
            eq("old preference", selectedCard("BRL", mapOf("bank" to "Nubank", "product" to "nu"))["product"], "br.nubank.gold")
            eq("no known tariff", listOf("Itaú" in issuersFor("BRL", "BR", "Mastercard"), selectedCard("BRL", mapOf("bank" to "Itaú"))["bank"]),
                listOf(false, ""))
            val moved = migrateCards(AndroidAppSettings(cards = mapOf("BRL" to mapOf("bank" to "Itaú", "spread" to "5"),
                "USD" to mapOf("bank" to "Itaú", "fallback" to "ask"), "GBP" to mapOf("country" to "GB", "fallback" to "wait"))))
            eq("typed costs moved", moved.cardPrefs, mapOf("BRL/BR/Mastercard/other/" to mapOf("spread" to "5"),
                "GBP/GB/Mastercard//" to mapOf("fallback" to "wait")))
            eq("choices kept", listOf(moved.cards["BRL"], moved.cards["USD"], migrateCards(moved) == moved),
                listOf(mapOf("bank" to "other"), mapOf("bank" to "Itaú"), true))
            val gold = cardId("BRL", mapOf("bank" to "Nubank", "product" to "nu"))
            eq("card key", gold, "BRL/BR/Mastercard/br.nubank/br.nubank.gold")
            var saved = withPreference(withPreference(emptyMap(), "", "update", "click"), "BRL", "update", "ask")
            eq("inherited", listOf(preference(saved, "update", gold, "BRL"), preference(saved, "update", "EUR//", "EUR")),
                listOf("ask" to "BRL", "click" to ""))
            saved = withPreference(saved, gold, "update", "always")
            eq("own choice", preference(saved, "update", gold, "BRL"), "always" to gold)
            eq("inherits again", preference(withPreference(saved, gold, "update", ""), "update", gold, "BRL"), "ask" to "BRL")
            val wise = AndroidAppSettings(wiseWithTax = true)
            eq("amount to Wise", listOf(wise.sharesAmount(false, null), wise.sharesAmount(true, null)) +
                wise.copy(wiseShare = "ask").let { listOf(it.sharesAmount(false, null), it.asksToShare(false, null), it.asksToShare(true, null),
                    it.sharesAmount(false, true), it.asksToShare(false, false)) } + wise.copy(wiseShare = "never").sharesAmount(false, true),
                listOf(true, false, false, true, false, true, false, false))
            eq("country not guessed", listOf("BRL", "EUR").map { selectedCard(it, emptyMap())["country"] }, listOf("BR", ""))
            eq("compatible choices", listOf("Santander", "Nubank").map { chooseCard("BRL", mapOf("bank" to it), "brand", "Visa") },
                listOf(mapOf("country" to "BR", "brand" to "Visa", "bank" to "Santander"), mapOf("country" to "BR", "brand" to "Visa")))
            eq("card menu", listOf("Nubank", "Inter").map { Catalog.products("BRL", "BR", "Mastercard", it).size }, listOf(4, 0))
            // The same text is expected in the tests of the other apps.
            val black = mapOf("bank" to "Nubank", "product" to "br.nubank.ultravioleta_black")
            val manual = mapOf(cardId("BRL", black) to mapOf("rate" to "5.5", "pair" to "USD"))
            val costs = cardQuote("USD", "BRL", "1000", 1.0, 1.0, 2, 5.6, "erapi", "2026-12-22", black, null, manual)!!
            eq("help", costs.breakdown("pt_BR", { it }, "total").split("\n\n").take(10), listOf(
                "Mastercard · BR · Nubank · Ultravioleta Black",
                "Preço · 1,000.00 USD",
                "Cotação informada · 1 USD = 5.5 BRL",
                "COT · Valor convertido pela cotação · 5,500.00 BRL",
                "ACR · Acréscimo · 3.5% sobre o valor convertido (5,500.00 BRL) · 192.50 BRL · taxa armazenada",
                "IOF (Imposto sobre Operações Financeiras) · 3.5% sobre o valor convertido com acréscimo (5,692.50 BRL) · 199.24 BRL · taxa armazenada",
                "Cálculo · COT 5,500.00 + ACR 192.50 + IOF 199.24 = 5,891.74 BRL",
                "Benefício: imposto devolvido depois pelo emissor · 199.24 BRL",
                "Valor líquido após a devolução · 5,692.50 BRL",
                "total",
            ))
            eq("tax source", costs.breakdown("pt_BR", { it }, "").split("\n\n").first { it.startsWith("Fonte do imposto") }, "Fonte do imposto · IOF · legis.senado.gov.br · vigente desde 2025-05-23 · conferida em 2026-12-21")
            // An earlier purchase uses the quote and the tax of its date, never the ones of today.
            val common = mapOf("country" to "BR", "brand" to "Mastercard", "bank" to "Nubank", "product" to "br.nubank.gold")
            fun past(day: String, closing: String?) = cardQuote("USD", "BRL", "100", 1.0, 1.0, 2, null, "", "", common,
                closing?.let { CachedQuote("USD", mapOf("BRL" to 5.0), "$it 13:00:00") }, day = day)!!
            eq("earlier purchase", listOf(past("2026-02-17", "2026-02-13").status, past("2022-07-28", "2022-07-28").status), listOf("total", "subtotal"))
            eq("legend", listOf(costs.legend("pt_BR", "total"), past("2022-07-28", "2022-07-28").legend("en", "subtotal")), listOf("COT 5,500.00 + ACR 192.50 + IOF 199.24", "subtotal"))
            eq("IOF of the date", listOf("2022-12-30", "2024-06-03", "2025-05-22", "2025-05-23").map { d ->
                past(d, d).breakdown("en", { it }, "").split("\n").first { it.startsWith("IOF") }.split(" · ")[1].substringBefore("%")
            }, listOf("6.38", "4.38", "3.38", "3.5"))
            val changed = org.json.JSONObject("""{"fx_model":"new","history":[{"fx_model":"old","replaced_on":"2026-06-10","end_detected":true,"last_seen":"2026-05-20"}]}""")
            eq("tariff of the date", listOf("2026-05-20", "2026-06-09", "2026-06-10", "2026-08-01", "").map { d ->
                onDay(changed, d).let { it.getString("fx_model") + it.optString("change_seen") }
            }, listOf("old", "old2026-06-10", "new2026-06-10", "new", "new"))
            eq("later check", listOf("2024-12-09", "2026-02-13").map { "may have been different on that date" in past(it, it).breakdown("en", { d -> d }, "") }, listOf(true, false))
            eq("no quote for the date", listOf(null, "2026-12-21", "2026-01-05").map { past("2026-02-17", it).notice("en", false) { it }.take(30) }.distinct(),
                listOf("No rate for the purchase date."))
            eq("Wise taxes", listOf("BRL" to "USD", "USD" to "BRL", "AED" to "USD", "USD" to "AED",
                "MXN" to "USD", "USD" to "MXN", "INR" to "USD", "USD" to "INR", "MXN" to "BRL", "PHP" to "USD", "USD" to "PHP", "TRY" to "USD", "USD" to "EUR")
                .map { getWiseTaxMeta(it.first, it.second, "en").shortTag.substringAfter(" + ", "") },
                listOf("IOF", "IOF", "VAT", "", "IVA", "", "GST", "", "IVA", "VAT", "", "", ""))
            // Wise publishes 22.14 + 2.66 of VAT for 2,000 PHP; its quote has only 22.14.
            eq("tax on the fee", addFeeTax("PHP", 22.14, 1977.86, 1.0).toList().map { "%.2f".format(java.util.Locale.US, it) }, listOf("24.80", "1975.20"))
            eq("tax in the quote", addFeeTax("BRL", 45.11, 168.86, 0.17), 45.11 to 168.86)
            val php = wiseCosts("PHP", "USD", 2000.0, 0.0162, WiseFeeInfo(24.7968, 1.24, 2000.0, 0.01599914592), "pt_BR", "")!!.second
            eq("Wise parts", listOf("Tarifa da Wise · 22.14 PHP", "VAT · 12% sobre a tarifa da Wise (22.14 PHP) · 2.66 PHP · taxa armazenada", "Cálculo · (2,000.00 - 24.80) PHP × 0.0162 ≈ 32.00 USD", "Fonte do imposto · VAT · wise.com · conferida em 2026-12-22").filter { it !in php }, emptyList<String>())
            eq("Wise help", wiseCosts("BRL", "USD", 250.0, 0.176958, WiseFeeInfo(0.0, 4.511, 1000.0, 0.16897559), "pt_BR", "")!!.first,
                "Taxas da Wise + IOF: -11.28 BRL / -2.00 USD (-4.51%)")
            eq("bundled copy only", copies(), emptyList<String>())
            eq("tampered", runCatching { Catalog.update(from(1) { n, s -> if (n == "taxes.json") "$s " else s }) }.exceptionOrNull()?.message, "Catalog rejected: file")
            eq("interrupted", runCatching { Catalog.update(from(1) { n, s -> if (n == "taxes.json") error("network") else s }) }.isFailure, true)
            eq("unsigned", runCatching { Catalog.update(from(1) { n, s -> if (n == "manifest.sig.json") "{}" else s }) }.isFailure, true)
            eq("version kept", Catalog.version, original)
            requests.clear()
            eq("update 1", Catalog.update(from(1)), true)
            eq("only the changed files", requests.map { it.substringAfterLast('/') },
                listOf("manifest.json", "manifest.sig.json", "currencies-BRL.json", "revocations.json", "taxes.json"))
            eq("terms wait for authorization", listOf(nu(), inter()), listOf(before, interBefore))
            eq("pending", Catalog.pending(ids()).size, ids().size)
            eq("updates 2 and 3", listOf(Catalog.update(from(2)), Catalog.update(from(3))), listOf(true, true))
            eq("older refused before a restart", Catalog.update(from(2)), false)
            Catalog.authorize(ids())
            eq("authorized", listOf(nu(), inter(), copies()), listOf("3.50", interBefore, listOf("2", "1", original)))
            restart()
            eq("restarted", listOf(Catalog.version, nu(), inter(), revoked()), listOf("2099.01.03-r1", "3.50", interBefore, 1))
            eq("unknown copy", Catalog.restore("0".repeat(64)), false)
            eq("restore 1", Catalog.restore(Catalog.backups()[1].digest), true)
            for (moment in listOf("now", "restarted")) {
                eq("$moment: terms go back", listOf(Catalog.version, nu(), inter(), revoked()), listOf("2099.01.01-r1", "1.50", interBefore, 1))
                eq("$moment: 3 not reapplied, 2 refused", listOf(Catalog.update(from(3)), Catalog.update(from(2))), listOf(false, false))
                restart()
            }
            File(home, "files/${sha(2, "currencies/BRL")}.json").writeText("{}"); restart()
            eq("damaged copy not listed", copies(), listOf("3", original))
            eq("restore bundled", Catalog.restore(Catalog.backups().last().digest), true); restart()
            eq("bundled in use", listOf(Catalog.version, nu(), Catalog.update(from(3))), listOf(original, before, false))
            Catalog.restore(Catalog.backups().first().digest); restart()
            eq("back to 3 without its terms", listOf(Catalog.version, nu()), listOf("2099.01.03-r1", before))
            File(home, "files/${sha(3, "taxes")}.json").writeText("{}"); restart()
            eq("damaged copy in use", listOf(Catalog.version, Catalog.damaged, original in copies()), listOf(original, true, true))
            eq("downloaded again", listOf(Catalog.update(from(3)), Catalog.version, Catalog.damaged), listOf(true, "2099.01.03-r1", false))
            File(home, "active.json").writeText("{"); restart()
            eq("unreadable list", listOf(Catalog.damaged, copies()), listOf(true, listOf(original)))
            eq("choice after damage", listOf(Catalog.restore(Catalog.backups()[0].digest), Catalog.damaged), listOf(true, false)); restart()
            eq("choice kept", listOf(Catalog.version, Catalog.damaged), listOf(original, false))
            home.deleteRecursively(); restart()
            eq("one copy", listOf(1, 2, 3).map { Catalog.update(from(it), 1) } + copies(), listOf(true, true, true, "2", original))
            home.deleteRecursively(); restart()
            fun files(n: Int, method: String, code: String): Pair<Boolean, List<String>> {
                requests.clear()
                val changed = Catalog.update(from(n), method = method, codes = listOf(code))
                return changed to requests.drop(2).map { it.substringAfterLast('/') }.filter { it.startsWith("currencies") }
            }
            // Reading a card with rules() would put its currency in use.
            fun newest() = Catalog.cards("BRL", "BR").first { it.issuer == "Nubank" && it.rule.getString("product_id") == "br.nubank.gold" }
                .rule.getJSONObject("fx_model").getString("markup_pct")
            val brl = listOf("currencies-BRL.json")
            eq("selective skips", files(1, "selective", "USD"), true to emptyList<String>())
            restart()
            eq("skipped file is kept", listOf(Catalog.version, newest(), Catalog.damaged), listOf("2099.01.01-r1", before, false))
            eq("currency comes into use", files(1, "selective", "BRL") to newest(), true to brl to "1.50")
            eq("nothing new", files(1, "selective", "BRL"), false to emptyList<String>())
            files(2, "selective", "USD"); restart()
            eq("kept from an earlier download", listOf(Catalog.version, newest(), Catalog.damaged), listOf("2099.01.02-r1", "1.50", false))
            eq("incremental completes it", files(2, "incremental", "USD") to newest(), true to brl to "2.50")
            nu()
            eq("used card", files(3, "selective", "USD") to listOf(nu(), newest(), Catalog.pending(ids()).size), true to brl to listOf("2.50", "2.50", ids().size))
            home.deleteRecursively(); restart()
            files(1, "full", "USD")
            eq("full", requests.toSet().size, 2 + JSONObject(release(1, "manifest.json")).getJSONObject("files").length())
            home.deleteRecursively(); restart()
            Catalog.update(from(3))
            val current = field("current").get(Catalog)!!
            @Suppress("UNCHECKED_CAST")
            val texts = current.javaClass.getDeclaredField("texts").apply { isAccessible = true }.get(current) as MutableMap<String, String>
            val parsed = current.javaClass.getDeclaredField("parsed").apply { isAccessible = true }.get(current) as MutableMap<*, *>
            fun feeTax(change: String): String {
                val tax = JSONObject("""{"tax_rule_id": "ph.vat.wise_fee", "market_iso": "PH", "rate_pct": "12.00", "status": "active", "valid_from": null}""")
                JSONObject(change).let { c -> c.keys().forEach { tax.put(it, c.get(it)) } }
                texts["taxes"] = JSONObject().put("rules", org.json.JSONArray().put(tax)).toString()
                parsed.clear()
                return Catalog.wiseFeeTax("PHP")
            }
            eq("Wise fee tax", listOf("{}", """{"scheduled_revisions": [{"rate_pct": "14.00", "valid_from": "2020-01-01"}]}""",
                """{"scheduled_revisions": [{"rate_pct": "14.00", "valid_from": "2999-01-01"}]}""", """{"valid_until": "2020-01-01"}""",
                """{"status": "revoked"}""").map(::feeTax), listOf("12.00", "14.00", "12.00", "", ""))
            eq("tax not in force", getWiseTaxMeta("PHP", "USD", "en").shortTag, "Wise fees")
            fun incidents(vararg ids: String) {
                texts["incidents"] = JSONObject(mapOf("incidents" to org.json.JSONArray(ids.map { JSONObject(mapOf("incident_id" to it,
                    "error_code" to "CC-DATA-010", "prompt_error_dialog" to (it != "silent"), "affected_rule_ids" to org.json.JSONArray(ids()))) }))).toString()
                parsed.clear()
            }
            fun shown() = Catalog.incident(ids())?.getString("incident_id")
            incidents("silent", "a")
            eq("incident once", listOf(Catalog.incident(listOf("other")), shown(), shown()), listOf(null, "a", null))
            incidents(); shown(); incidents("a")
            eq("incident came back", shown(), "a")
            eq("causes", listOf(java.net.UnknownHostException(), java.net.SocketTimeoutException(), javax.net.ssl.SSLHandshakeException(""),
                IllegalStateException("HTTP 404"), org.json.JSONException("")).map(::failureKind), listOf("offline", "offline", "invalid", "invalid", "invalid"))
            val modes = mapOf("rates" to "always", "BRL" to "click", "EUR" to "ask")
            eq("when to update", listOf(planUpdate("open", modes), planUpdate("select", modes)),
                listOf(listOf("rates") to emptyList<String>(), listOf("rates", "BRL") to listOf("EUR")))
            val cards = mapOf("BRL" to mapOf("bank" to "Nubank", "product" to "nu"))
            val card = cardInUse("BRL", cards)!!
            eq("complete cards", listOf(card.label, cardInUse("BRL", emptyMap()), cardInUse("BRL", mapOf("BRL" to mapOf("bank" to "Nubank")))),
                listOf("BRL · Nubank · Gold", null, null))
            home.deleteRecursively(); restart()
            nu(); inter() // the first use keeps the terms of that moment
            fun run(update: Update, vararg jobs: Pair<String, suspend () -> Any>) = kotlinx.coroutines.runBlocking {
                update.run(mapOf(*jobs)) { checked, ready -> Catalog.update(checked(from(1)), 3, ready) }
            }
            val late = Update(tariffs = true, cards = listOf(card))
            eq("cancelled at the end", listOf(run(late, "rates" to { late.cancel() }), Catalog.version, copies()),
                listOf(null, original, emptyList<String>()))
            val old = Update(tariffs = true, cards = listOf(card), user = false)
            val joined = Update(rates = true, tariffs = true)
            requests.clear()
            eq("joined", listOf(joined.replaces(old), joined.cards.size, run(old), requests.size), listOf(true, 1, null, 0))
            val answers = run(joined, "rates" to { error("offline") })!!
            eq("one failure", listOf(answers["rates"]!!.isFailure, answers["tariffs"]!!.getOrNull(), joined.cancel()), listOf(true, true, false))
            authorizeCards(joined.cards, mapOf("BRL" to mapOf("bank" to "Inter")))
            eq("selection changed", nu(), before)
            authorizeCards(joined.cards, cards)
            eq("only the chosen card", listOf(nu(), inter()), listOf("1.50", interBefore))
            home.deleteRecursively()
        } catch (e: Throwable) { failed++; out.append(e.stackTraceToString()) }
        finish(if (failed == 0) Activity.RESULT_OK else Activity.RESULT_CANCELED, Bundle().apply { putString("stream", "$out${if (failed == 0) "COINCALC_CATALOG_OK" else "$failed failed"}\n") })
    }
}
