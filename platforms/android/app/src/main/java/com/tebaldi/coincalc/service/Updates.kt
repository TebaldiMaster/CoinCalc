package com.tebaldi.coincalc.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.net.ssl.SSLException

/** Keys to update now, and keys that need authorization first. [modes] has always, click or ask for each key. */
fun planUpdate(event: String, modes: Map<String, String>): Pair<List<String>, List<String>> =
    if (event == "open") modes.filterValues { it == "always" }.keys.toList() to emptyList()
    else modes.filterValues { it != "ask" }.keys.toList() to modes.filterValues { it == "ask" }.keys.toList()

/** [prefs] is the selection when the request started. */
class CardInUse(val code: String, val id: String, val label: String, val rules: List<String>, val prefs: Map<String, String>) {
    fun mode(saved: Map<String, Map<String, String>>) = preference(saved, "update", id, code).first
}

/** The card billed in this currency, or null while the selection does not identify its tariff. */
fun cardInUse(code: String, cards: Map<String, Map<String, String>>): CardInUse? {
    if (code !in markets) return null
    val prefs = cards[code].orEmpty()
    val card = selectedCard(code, prefs)
    val (iso, network, bank, product) = listOf("country", "brand", "bank", "product").map { card[it].orEmpty() }
    val rules = Catalog.rules(code, iso, network, bank, product).ifEmpty { return null }
    val label = listOfNotNull(code, bank, Catalog.products(code, iso, network, bank)[product]).joinToString(" · ")
    return CardInUse(code, cardId(code, prefs), label, rules.map { it.getString("rule_id") }, prefs)
}

/** Currency -> ID of its card, only for the complete ones. */
fun completeCards(cards: Map<String, Map<String, String>>) =
    cards.keys.mapNotNull { cardInUse(it, cards) }.associate { it.code to it.id }

/** Applies the newest terms to the cards of a request that are still selected. */
fun authorizeCards(inUse: List<CardInUse>, cards: Map<String, Map<String, String>>) {
    val pending = Catalog.pending(inUse.filter { cards[it.code].orEmpty() == it.prefs }.flatMap { it.rules })
    if (pending.isNotEmpty()) Catalog.authorize(pending)
}

/** offline if the source was not reached, or invalid if its answer cannot be used. */
fun failureKind(error: Throwable) = if (error is IOException && error !is SSLException) "offline" else "invalid"

/** [cards] get their newest terms at the end. With [user], it was started by the user: shows progress and can be cancelled. */
class Update(
    rates: Boolean = false, official: Boolean = false, tariffs: Boolean = false,
    cards: List<CardInUse> = emptyList(), user: Boolean = true,
) {
    var rates = rates; private set
    var official = official; private set
    var tariffs = tariffs; private set
    var cards = cards; private set
    var user = user; private set
    private var state = ""

    /** False if its data is already being applied. */
    @Synchronized fun cancel(): Boolean { if (state.isEmpty()) state = "cancelled"; return state == "cancelled" }

    /** After this the data is applied. False if the request was cancelled. */
    @Synchronized fun claim(): Boolean { if (state.isEmpty()) state = "claimed"; return state == "claimed" }
    @Synchronized private fun cancelled() = state == "cancelled"

    /** Joins an equivalent request that is still running. */
    fun replaces(old: Update): Boolean {
        val same = rates && old.rates || official && old.official || tariffs && old.tariffs
        if (!same || !old.cancel()) return false
        rates = rates || old.rates
        official = official || old.official
        tariffs = tariffs || old.tariffs
        user = user || old.user
        cards = cards + old.cards.filter { card -> cards.none { it.code == card.code } }
        return true
    }

    /** Answers by key, or null if cancelled. Nothing is applied before every answer arrived. */
    suspend fun run(
        jobs: Map<String, suspend () -> Any>,
        updateCatalog: (check: ((String) -> String) -> (String) -> String, ready: () -> Boolean) -> Boolean,
    ): Map<String, Result<Any>>? = coroutineScope {
        val answers = jobs.mapValues { (_, job) -> async { runCatching { job() } } }
        suspend fun ready(): Boolean {
            answers.values.forEach { it.await() }
            return claim()
        }
        val checked = { get: (String) -> String ->
            { url: String -> if (cancelled()) throw IllegalStateException("cancelled") else get(url) }
        }
        val catalog = if (tariffs) runCatching {
            withContext(Dispatchers.IO) { updateCatalog(checked) { runBlocking { ready() } } }
        } else null
        if (!ready()) return@coroutineScope null
        answers.mapValues { it.value.await() } + listOfNotNull(catalog?.let { "tariffs" to it })
    }
}
