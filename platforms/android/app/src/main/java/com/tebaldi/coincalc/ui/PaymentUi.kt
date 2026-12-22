@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.tebaldi.coincalc.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tebaldi.coincalc.service.*
import java.util.Locale

@Composable
fun SelectorPair(labels: List<String>, selected: Int, change: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        labels.forEachIndexed { index, text ->
            FilterChip(selected = index == selected, onClick = { if (selected != index) change(index) },
                label = { Text(text, fontSize = 11.sp) })
        }
    }
}

@Composable
fun CardMenu(label: String, options: Map<String,String>, current: String, change: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(options[current] ?: options.values.first(), modifier = Modifier.weight(1f))
                Icon(Icons.Default.ArrowDropDown, null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (value, title) ->
                    DropdownMenuItem(text = { Text(title) }, onClick = {
                        expanded = false
                        if (value != current) change(value)
                    })
                }
            }
        }
    }
}

/** Menu for the first scope. The others are where it can inherit from, before the global one. */
@Composable
fun PreferenceMenu(s: AndroidAppSettings, key: String, scopes: List<String>, change: (AndroidAppSettings) -> Unit) {
    val lang = s.language
    val (inherited, origin) = preference(s.cardPrefs, key, *scopes.drop(1).toTypedArray())
    val choices = cardPreferences.getValue(key).associateWith { tr(lang, "card_${key}_$it") }
    val inherit = "${tr(lang, "card_inherit")} (${origin.ifEmpty { "Global" }}) · ${choices[inherited]}"
    CardMenu(tr(lang, "card_$key"), mapOf("" to inherit) + choices, s.cardPrefs[scopes.first()]?.get(key).orEmpty()) {
        change(s.copy(cardPrefs = withPreference(s.cardPrefs, scopes.first(), key, it)))
    }
}

@Composable
fun PaymentEditor(s: AndroidAppSettings, code: String, change: (AndroidAppSettings) -> Unit) {
    val marketsForCode = markets[code] ?: return
    val lang = s.language
    val saved = s.cards[code].orEmpty()
    val card = selectedCard(code, saved)
    val brand = card.getValue("brand")
    val iso = card.getValue("country")
    val bank = card.getValue("bank")
    val locale = Locale.forLanguageTag(lang.replace('_','-'))
    val id = cardId(code, saved)
    val typed = s.cardPrefs[id].orEmpty()
    fun choose(key: String, value: String) = change(s.copy(cards = s.cards + (code to chooseCard(code, saved, key, value))))
    Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
        Text(tr(lang,"card_brand")+" · "+brand, style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val available = networksFor(code, iso).ifEmpty { brands }
            brands.forEachIndexed { i, item ->
                FilterChip(selected = brand == item, enabled = item in available, onClick = { if (brand != item) choose("brand", item) },
                    modifier = Modifier.semantics { contentDescription = item },
                    label = { Text(badges[i], fontSize = 11.sp) })
            }
        }
        val countries = marketsForCode.keys.associateWith { Locale("",it).getDisplayCountry(locale) }
        CardMenu(tr(lang,"issuing_country"),
            if (countries.size > 1) mapOf("" to tr(lang,"card_unknown")) + countries else countries, iso) { choose("country", it) }
        val banks = mapOf("" to tr(lang,"card_unknown")) +
            issuersFor(code, iso, brand).associateWith { it } + ("other" to tr(lang,"card_other"))
        CardMenu(tr(lang,"card_bank"), banks, bank) { choose("bank", it) }
        val products = Catalog.products(code, iso, brand, bank)
        if (products.isNotEmpty()) {
            CardMenu(tr(lang,"card_product"), mapOf("" to tr(lang,"card_unknown")) + products,
                card.getValue("product")) { choose("product", it) }
        }
        var advanced by remember(code, bank == "other") { mutableStateOf(bank == "other") }
        TextButton(onClick = { advanced = !advanced }) {
            Text(tr(lang,"card_adjust"))
            Icon(Icons.Default.ArrowDropDown, null)
        }
        if (advanced) {
            Text(tr(lang,"card_tip"), style = MaterialTheme.typography.bodySmall)
            listOf("rate","spread","tax").forEach { key ->
                val isRate = key == "rate"
                val value = if (!isRate || typed["pair"] == s.currencies.first()) typed[key].orEmpty() else ""
                OutlinedTextField(value = value, onValueChange = {
                    val next = withPreference(s.cardPrefs, id, key, it)
                    change(s.copy(cardPrefs = if (isRate) withPreference(next, id, "pair", s.currencies.first()) else next))
                }, label = { Text(tr(lang,"card_"+key)) },
                    isError = value.isNotEmpty() && cardNumber(value, isRate) == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        }
        var showPrefs by remember(code) { mutableStateOf(false) }
        TextButton(onClick = { showPrefs = !showPrefs }) {
            Text(tr(lang,"card_prefs"))
            Icon(Icons.Default.ArrowDropDown, null)
        }
        if (showPrefs) {
            Text("$code · ${tr(lang,"card_prefs_all")}", style = MaterialTheme.typography.titleSmall)
            cardPreferences.keys.forEach { PreferenceMenu(s, it, listOf(code), change) }
            if (bank !in listOf("", "other")) {
                Text(listOfNotNull(bank, products[card["product"]]).joinToString(" · "), style = MaterialTheme.typography.titleSmall)
                cardPreferences.keys.forEach { PreferenceMenu(s, it, listOf(id, code), change) }
            }
        }
    }
}

/** What was charged, and a button with the explanation, which is Markdown. */
@Composable
fun CostSummary(text: String, title: String, details: String) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f))
        if (details.isNotEmpty()) IconButton(onClick = { open = true }) { Icon(Icons.Default.HelpOutline, title) }
    }
    if (open && details.isNotEmpty()) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(title) },
        text = { MarkdownBlockView(details, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { open = false }) { Text("OK") } },
    )
}
