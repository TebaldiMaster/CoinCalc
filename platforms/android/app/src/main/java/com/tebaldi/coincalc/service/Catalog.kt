package com.tebaldi.coincalc.service

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val RELEASES = "https://github.com/TebaldiMaster/CoinCalc-Data/releases"

/** Terms of the issuer: another version of them needs authorization for each card.
 *  Everything else in a rule, like its taxes, follows the newest catalog. */
private val commercial = listOf("revision", "fx_model", "benefit", "valid_from", "valid_until", "scheduled_revisions", "history")

private fun JSONArray?.objects(): List<JSONObject> = this?.let { a -> List(a.length()) { a.getJSONObject(it) } }.orEmpty()

/** The card rule or tax with the terms of that [day]. `change_seen` is the date of a change near it, if the issuer gave none. */
fun onDay(rule: JSONObject, day: String): JSONObject {
    val history = rule.optJSONArray("history").objects()
    if (day.isEmpty() || history.isEmpty()) return rule
    fun near(change: JSONObject): Boolean {
        val days = (parseIsoDateOnly(day)!!.time - parseIsoDateOnly(change.getString("replaced_on"))!!.time) / 86_400_000.0
        val lastSeen = change.optString("last_seen")
        return days <= 31.5 && if (lastSeen.isEmpty()) days >= -31.5 else day > lastSeen
    }
    val entry = history.firstOrNull { day < it.getString("replaced_on") }
    return JSONObject().also { result ->
        listOfNotNull(rule, entry?.let { JSONObject().put("confirmed_since", JSONObject.NULL) }, entry).forEach { from -> from.keys().forEach { result.put(it, from.get(it)) } }
        result.put("change_seen", history.firstOrNull { it.optBoolean("end_detected") && near(it) }?.getString("replaced_on").orEmpty())
    }
}

/** Card catalog: the copy inside the app, the newest verified download and the tariff applied to each card.
 *
 *  The Rust core decides what is valid. Files in the local store are named by their SHA-256, and
 *  replacing `active.json` is what activates a download, so an interruption changes nothing.
 *  That file also lists the previous downloads, which can be restored. */
object Catalog {
    /** Another copy that can be used. [date] is the one of its publication. */
    class Copy(val digest: String, val version: String, val date: String, val fromApp: Boolean)

    private class CatalogFile(val sha: String, val bytes: String, val version: String)

    private class Bundle(
        val version: String = "",
        val digest: String = "",
        val files: MutableMap<String, CatalogFile> = mutableMapOf(),
        val content: JSONObject = JSONObject(), // the manifest and its signatures, as published
    ) {
        val texts = mutableMapOf<String, String>()
        /** Key to the publication of a file that a selective download did not replace. */
        val older = mutableMapOf<String, JSONObject>()
        private val parsed = mutableMapOf<String, JSONObject>()

        /** The publication, and the earlier ones that signed the files it did not replace. */
        fun saved(): JSONObject {
            val groups = older.entries.groupBy({ it.value.toString() }, { it.key })
            if (groups.isEmpty()) return content
            return JSONObject(content.toString()).put("older", JSONArray(groups.map { (text, keys) ->
                JSONObject().put("content", JSONObject(text)).put("keys", JSONArray(keys))
            }))
        }

        @Synchronized
        fun json(key: String): JSONObject = parsed.getOrPut(key) { JSONObject(texts[key] ?: "{}") }

        fun rules(ruleIds: Collection<String>) = files.keys.filter { it.startsWith("currencies/") }
            .flatMap { json(it).optJSONArray("rules").objects() }
            .filter { it.getString("rule_id") in ruleIds }

        /** These rules, as they are stored for the cards that use them. */
        fun terms(ruleIds: Collection<String>) = rules(ruleIds).associate { rule ->
            val version = files["currencies/${rule.getString("billing_currency")}"]?.version
            rule.getString("rule_id") to JSONObject().put("version", version).put("rule", rule)
        }
    }

    private val stateLock = Any()
    @Volatile private var dir: File? = null
    @Volatile private var current = Bundle()
    @Volatile private var bundled = Bundle()
    @Volatile private var packages: List<Bundle> = emptyList() // downloads, newest first
    private var highest = Bundle() // a download must be newer than this one, even while an older copy is in use
    private var choice = "" // digest of the download in use; empty is the copy inside the app
    @Volatile private var applied: Map<String, JSONObject> = emptyMap() // rule ID -> version and rule
    @Volatile private var revocations: List<JSONObject> = emptyList()
    private var notified: List<String> = emptyList() // incidents already shown

    /** The copy in use could not be read. The app uses its own one until the person chooses. */
    @Volatile var damaged = false; private set

    val version get() = current.version

    /** Date of publication. Empty if there is no usable copy. */
    val date: String get() = current.content.optString("manifest").let {
        if (it.isEmpty()) "" else JSONObject(it).getString("generated_at")
    }

    private fun accept(origin: String, installed: Bundle, content: JSONObject, download: Boolean = false): Bundle? {
        val lines = (NativeCore.run(13, origin, installed.version, installed.digest, content) ?: "rejected\tinvalid")
            .split("\n").map { it.split("\t") }
        if (lines[0][0] != "accepted") {
            SessionLogger.log("CATALOG_REJECTED", "$origin: ${lines[0][1]}")
            // An index older than the local one is not a failure of the server.
            check(!download || lines[0][1] == "regressive") { "Catalog rejected: ${lines[0][1]}" }
            return null
        }
        return Bundle(lines[0][1], lines[0][2], lines.drop(1).associate { it[1] to CatalogFile(it[2], it[3], it[4]) }.toMutableMap(), content)
    }

    /** A saved download. Every file comes from a publication with a trusted signature, or from the app. */
    private fun open(saved: JSONObject): Bundle? {
        val groups = saved.optJSONArray("older").objects()
        val next = accept("signed", Bundle(), JSONObject(saved.toString()).apply { remove("older") }) ?: return null
        groups.forEach { group ->
            val content = group.getJSONObject("content")
            val source = if (content.has("signatures")) accept("signed", Bundle(), content) else bundled
            val keys = group.getJSONArray("keys")
            (0 until keys.length()).map(keys::getString).filter { it.startsWith("currencies/") }.forEach { key ->
                source?.files?.get(key)?.let {
                    next.files[key] = it
                    next.older[key] = content
                }
            }
        }
        return next
    }

    private fun readFile(file: File) = if (file.exists()) file.readText() else ""

    private fun readJson(file: File) = runCatching { JSONObject(readFile(file)) }.getOrDefault(JSONObject())

    private fun write(file: File, text: String) {
        file.parentFile?.mkdirs()
        val temporary = File(file.path + ".tmp")
        temporary.outputStream().use {
            it.write(text.toByteArray())
            it.fd.sync()
        }
        check(temporary.renameTo(file)) { "Could not replace ${file.name}" }
    }

    private fun stored(sha: String) = File(dir, "files/$sha.json")

    @Synchronized
    fun load(context: Context) {
        if (dir != null) return
        dir = File(context.filesDir, "catalog")
        val state = readJson(File(dir, "state.json"))
        state.optJSONObject("applied")?.let { saved -> applied = saved.keys().asSequence().associateWith(saved::getJSONObject) }
        revocations = state.optJSONArray("revocations").objects()
        notified = state.optJSONArray("notified")?.let { a -> List(a.length()) { a.getString(it) } }.orEmpty()

        fun asset(name: String) = context.assets.open("catalog/$name").use { it.readBytes().decodeToString() }
        accept("bundled", Bundle(), JSONObject().put("manifest", asset("manifest.json")))?.let {
            bundled = it
            if (fill(it) { key -> asset("$key.json") }) current = it else it.texts.clear()
        }
        val active = File(dir, "active.json")
        val saved = readJson(active)
        // A package without a trusted signature is dropped.
        packages = saved.optJSONArray("packages").objects().mapNotNull(::open)
        fun afterApp(next: Bundle) = accept("signed", bundled, next.content) != null
        highest = packages.firstOrNull()?.takeIf(::afterApp) ?: bundled
        val chosen = packages.firstOrNull { it.digest == saved.optString("use") }
        damaged = current.texts.isEmpty() || active.exists() && chosen == null &&
            (saved.length() == 0 || saved.optString("use") != saved.optString("app"))
        // An updated app replaces a download that is older than its own copy.
        chosen?.takeIf { saved.optString("app") == bundled.digest || afterApp(it) }
            ?.let {
                choice = it.digest
                if (fill(it)) current = it else damaged = true
            }
        keepRevocations()
    }

    /** Reads every file from a package in memory, the store or [fetch]. False if one is not valid.
     *  Without [reuse], everything comes from [fetch]. */
    private fun fill(next: Bundle, reuse: Boolean = true, fetch: (String) -> String = { "" }): Boolean = next.files.all { (key, file) ->
        fun valid(text: String) = text.isNotEmpty() && NativeCore.run(14, file.sha, file.bytes, JSONObject.quote(text)) == "1"
        val known = listOf(current, bundled).firstOrNull { reuse && it.files[key]?.sha == file.sha && key in it.texts }
        val text = known?.texts?.get(key) ?: (if (reuse) readFile(stored(file.sha)) else "").takeIf(::valid) ?: fetch(key).takeIf(::valid)
        if (text == null) SessionLogger.log("CATALOG_REJECTED", "file $key") else next.texts[key] = text
        text != null
    }

    private fun writeState(applied: Map<String, JSONObject>) {
        // Not the lock of update: the interface must not wait for a download.
        synchronized(stateLock) {
            write(File(dir, "state.json"),
                JSONObject().put("applied", JSONObject(applied)).put("revocations", JSONArray(revocations))
                    .put("notified", JSONArray(notified)).toString())
        }
    }

    private fun activate(next: Bundle, downloads: List<Bundle>) {
        if (next !== bundled) next.files.forEach { (key, file) ->
            val text = next.texts.getValue(key)
            if (readFile(stored(file.sha)) != text) write(stored(file.sha), text)
        }
        write(File(dir, "active.json"), JSONObject().put("use", next.digest).put("app", bundled.digest)
            .put("packages", JSONArray(downloads.map { it.saved() })).toString())
        packages = downloads
        choice = next.digest
        current = next
        damaged = false
    }

    private fun saveState() {
        try {
            writeState(applied)
        } catch (e: Exception) { // still valid until the app closes
            SessionLogger.log("CATALOG_ERR", e.message ?: "")
        }
    }

    /** A revocation is permanent, even if a later catalog does not have it. */
    private fun keepRevocations() {
        fun identity(r: JSONObject) = listOf("target_type", "target_id", "revoked_from").map(r::getString)
        val known = revocations.map(::identity).toSet()
        val new = current.json("revocations").optJSONArray("revocations").objects().filter { identity(it) !in known }
        if (new.isNotEmpty()) {
            revocations = revocations + new
            saveState()
        }
    }

    /** Compares the published index and downloads what changed. True if the catalog changed.
     *  [method]: incremental gets the changed files, selective skips the currencies that are not in [codes]
     *  nor billed by a card already used, and full gets every file again.
     *  The requests have no data about the purchase or the cards.
     *  [backups] is how many previous downloads stay, besides the one in use and the copy inside the app.
     *  [ready] is called before the first change. If it returns false, nothing changes.
     *  Throws if the answer cannot be used. */
    @Synchronized
    fun update(get: (String) -> String, backups: Int = 3, ready: () -> Boolean = { true },
               method: String = "incremental", codes: Collection<String> = emptyList()): Boolean {
        if (dir == null) return false
        val latest = "$RELEASES/latest/download"
        val content = JSONObject().put("manifest", get("$latest/manifest.json")).put("signatures", get("$latest/manifest.sig.json"))
        val next = accept("signed", highest, content, download = true) ?: return false
        // The newest one stays unused after a restore, but is downloaded again if it was in use and got damaged.
        val repair = next.digest == choice && next.digest != current.digest
        val used = codes + applied.values.map { it.getJSONObject("rule").getString("billing_currency") }
        val old = next.files.filter { (key, file) -> (current.files[key] ?: file).sha != file.sha }.keys
        val skipped = old.filter { method == "selective" && it.startsWith("currencies/") && it.substringAfter('/') !in used }
        // The version in use can still have files that an earlier selective download skipped.
        val incomplete = next.digest == current.digest && old.size > skipped.size
        if (next.digest == highest.digest && !repair && !incomplete) return false
        skipped.forEach { key ->
            next.files[key] = current.files.getValue(key)
            next.older[key] = current.older[key] ?: current.content
        }
        val folder = "$RELEASES/download/data-v${next.version}"
        check(fill(next, method != "full") { key -> get("$folder/${key.replace('/', '-')}.json") }) { "Catalog rejected: file" }
        val previous = packages.filter { it.digest != next.digest && fill(it) }.take(backups)
        if (!ready()) return false
        activate(next, listOf(next) + previous)
        highest = next
        keepRevocations()
        val kept = packages.flatMap { it.files.values }.map { "${it.sha}.json" }.toSet()
        File(dir, "files").listFiles()?.filter { it.name !in kept }?.forEach { it.delete() }
        SessionLogger.log("CATALOG_OK", next.version)
        return true
    }

    private fun usable(): List<Bundle> {
        val downloads = packages.filter { it.digest != bundled.digest && fill(it) }
        // The copy inside the app was verified when it started.
        return (if (bundled.texts.isEmpty()) downloads else downloads + bundled)
            .filter { damaged || it.digest != current.digest }
    }

    /** The other copies that can be used, newest download first and then the copy inside the app. */
    @Synchronized
    fun backups(): List<Copy> = usable().map {
        Copy(it.digest, it.version, JSONObject(it.content.getString("manifest")).getString("generated_at"), it === bundled)
    }

    /** Uses another copy until a newer catalog is published. False if that copy is not usable. */
    @Synchronized
    fun restore(digest: String): Boolean {
        val next = usable().firstOrNull { it.digest == digest } ?: return false
        // No card stays with terms newer than this copy. Older ones still need authorization to change.
        val newer = applied.filterValues { isNewer(it.getString("version"), next.version) }.keys
        val reverted = applied - newer + next.terms(newer)
        writeState(reverted)
        activate(next, packages)
        applied = reverted
        SessionLogger.log("CATALOG_RESTORED", next.version)
        return true
    }

    private fun isNewer(version: String, other: String): Boolean {
        fun numbers(text: String) = Regex("\\d+").findAll(text).map { it.value.toInt() }.toList()
        return numbers(version).zip(numbers(other)).firstOrNull { (a, b) -> a != b }?.let { (a, b) -> a > b } == true
    }

    private fun terms(rule: JSONObject, keys: List<String>) = keys.map { (rule.opt(it) ?: JSONObject.NULL).toString() }

    /** A card with the terms applied to it. */
    class Card(val network: String, val issuer: String, val rule: JSONObject)

    /** Cards billed in this currency. An empty [iso] means every issuing country. */
    fun cards(code: String, iso: String): List<Card> {
        val now = current
        fun names(list: String, id: String, name: String) = now.json("metadata").optJSONArray(list).objects()
            .associate { it.getString(id) to it.getString(name) }
        val issuers = names("issuers", "issuer_id", "brand_name")
        val networks = names("networks", "network_id", "display_name")
        val rules = now.json("currencies/$code").optJSONArray("rules").objects()
            .associateBy { it.getString("rule_id") }.toMutableMap()
        // A rule that left the catalog keeps the terms already applied.
        applied.forEach { (id, entry) ->
            val old = entry.getJSONObject("rule")
            if (old.getString("billing_currency") != code) return@forEach
            val newest = rules[id] ?: old
            rules[id] = JSONObject().also { rule ->
                newest.keys().forEach { rule.put(it, newest.get(it)) }
                commercial.forEach { rule.put(it, old.opt(it) ?: JSONObject.NULL) }
            }
        }
        return rules.values.filter { iso.isEmpty() || it.getString("market_iso") == iso }.map {
            Card(networks[it.getString("network_id")].orEmpty(), issuers[it.getString("issuer_id")].orEmpty(), it)
        }
    }

    private fun cardsOf(code: String, iso: String, network: String, bank: String) =
        cards(code, iso).filter { it.network == network && it.issuer == bank }.map { it.rule }

    private fun differ(rules: List<JSONObject>) =
        rules.map { terms(it, commercial.drop(1) + "tax_rule_ids") }.toSet().size > 1

    /** Product ID to name, only if the terms change between the cards of this issuer. */
    fun products(code: String, iso: String, network: String, bank: String): Map<String, String> =
        cardsOf(code, iso, network, bank).takeIf(::differ).orEmpty()
            .associate { it.getString("product_id") to it.getString("product_name") }

    /** Rules of the selected card with the terms applied to it. Empty if unknown or if its products differ. */
    fun rules(code: String, iso: String, network: String, bank: String, product: String): List<JSONObject> {
        val found = cardsOf(code, iso, network, bank).filter { product.isEmpty() || it.getString("product_id") == product }
        if (differ(found)) return emptyList()
        val firstUse = found.map { it.getString("rule_id") }.filter { it !in applied }
        if (firstUse.isNotEmpty()) authorize(firstUse)
        return found
    }

    /** Rules whose newest terms are not the ones applied. */
    fun pending(ruleIds: Collection<String>): List<String> = current.rules(ruleIds).filter { rule ->
        applied[rule.getString("rule_id")]?.let {
            terms(it.getJSONObject("rule"), commercial) != terms(rule, commercial)
        } == true
    }.map { it.getString("rule_id") }

    /** Applies the newest downloaded terms to these cards only. */
    fun authorize(ruleIds: Collection<String>) {
        applied = applied + current.terms(ruleIds)
        saveState()
    }

    /** An incident of these rules that was not shown yet and needs a window, or null. */
    fun incident(ruleIds: Collection<String>): JSONObject? {
        val listed = current.json("incidents").optJSONArray("incidents").objects()
            .filter { it.getBoolean("prompt_error_dialog") }
            .associateBy { "${it.getString("incident_id")} ${it.getString("error_code")}" }
        val found = listed.entries.firstOrNull { (key, incident) ->
            val affected = incident.getJSONArray("affected_rule_ids")
            key !in notified && (0 until affected.length()).any { affected.getString(it) in ruleIds }
        }
        // One that ended and comes back is shown again.
        val next = notified.filter { it in listed } + listOfNotNull(found?.key)
        if (next != notified) {
            notified = next
            saveState()
        }
        return found?.value
    }

    /** The tax with what is in force today or on an earlier [day], or null with nothing in force. */
    private fun taxTerms(rule: JSONObject, day: String = ""): JSONObject? {
        // shortcut: the day of the device, use the day of the country if a change matters by hours
        val on = day.ifEmpty { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        fun date(term: JSONObject, key: String, none: String) = if (term.isNull(key)) none else term.getString(key)
        val tax = onDay(rule, on)
        val term = (listOf(tax) + tax.optJSONArray("scheduled_revisions").objects())
            .filter { date(it, "valid_from", "") <= on && on <= date(it, "valid_until", "9999") }
            .maxByOrNull { date(it, "valid_from", "") } ?: return null
        return JSONObject().also { result -> listOf(tax, term).forEach { from -> from.keys().forEach { result.put(it, from.get(it)) } } }
    }

    /** A tax with its name in the language of its country, the sites that publish it, its first day in force and when the sites were checked. */
    class Tax(val code: String, val name: String, val percent: String, val sites: String, val since: String, val checked: String)

    private fun tax(terms: JSONObject): Tax {
        val ids = terms.getJSONArray("source_ids").let { a -> List(a.length()) { a.getString(it) } }
        val checked = current.json("metadata").optJSONArray("sources").objects().filter { it.getString("source_id") in ids }
            .minOfOrNull { it.getString("last_verified_at") }
        return Tax(terms.getString("tax_code"), "${terms.getString("tax_code")} (${terms.getString("name")})", terms.getString("rate_pct"),
            source(terms), if (terms.isNull("valid_from")) "" else terms.getString("valid_from"), checked.orEmpty())
    }

    /** Every tax, as it was today or on an earlier [day]. */
    fun taxes(day: String = "") = current.json("taxes").optJSONArray("rules").objects()
        .associate { it.getString("tax_rule_id") to tax(taxTerms(it, day) ?: it) }

    private fun wiseTerms(currency: String): JSONObject? {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        // A currency code starts with the code of its country.
        return current.json("taxes").optJSONArray("rules").objects().firstOrNull { t ->
            val id = t.getString("tax_rule_id")
            id.endsWith(".wise_fee") && t.getString("market_iso") == currency.take(2).uppercase() && t.getString("status") == "active" &&
                revocations.none { it.getString("target_id") == id && it.getString("revoked_from") <= today }
        }?.let { taxTerms(it) }
    }

    /** The tax that Wise adds to its fee when this currency is sent, or null without one in force. */
    fun wiseTax(currency: String) = wiseTerms(currency)?.let(::tax)

    /** Percent of that tax, or "". */
    fun wiseFeeTax(currency: String) = wiseTerms(currency)?.getString("rate_pct").orEmpty()

    /** Sites where the terms of this card or tax are published. */
    fun source(rule: JSONObject): String {
        val ids = rule.getJSONArray("source_ids").let { a -> List(a.length()) { a.getString(it) } }
        return current.json("metadata").optJSONArray("sources").objects().filter { it.getString("source_id") in ids }
            .map { it.getString("domain").removePrefix("www.") }.distinct().joinToString(", ")
    }

    /** What the core needs from the catalog to calculate a purchase, today or on an earlier [day]. */
    fun purchaseData(rule: JSONObject?, iso: String, day: String = ""): JSONObject {
        val now = current
        val market = now.json("metadata").optJSONArray("markets").objects().firstOrNull { it.getString("market_iso") == iso }
        return JSONObject()
            .put("rule", rule ?: JSONObject.NULL)
            .put("tax_rule_ids", market?.optJSONArray("default_tax_rule_ids") ?: JSONArray())
            .put("taxes", JSONArray(now.json("taxes").optJSONArray("rules").objects().map { onDay(it, day) }))
            .put("revocations", JSONArray(revocations))
            .put("feeds", now.json("rates/latest").optJSONObject("feeds") ?: JSONObject())
    }
}
