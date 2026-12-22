@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.tebaldi.coincalc.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

@Composable
fun PaymentEditor(s: AndroidAppSettings, code: String, change: (AndroidAppSettings) -> Unit) {
    val marketsForCode = markets[code] ?: return
    val lang = s.language
    val card = s.cards[code].orEmpty()
    val brand = card["brand"] ?: brands.first()
    val iso = card["country"]?.takeIf { it in marketsForCode } ?: marketsForCode.keys.first()
    val locale = Locale.forLanguageTag(lang.replace('_','-'))
    fun save(next: Map<String,String>) = change(s.copy(cards = s.cards + (code to next)))
    fun choose(key: String, value: String) {
        val cleared = card - listOf("product","spread","tax","rate","pair","fallback")
        val next = if (key == "brand" || key == "country") cleared - "bank" else cleared
        save(next + (key to value))
    }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
        Text(tr(lang,"card_brand")+" · "+brand, style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            brands.forEachIndexed { i, item ->
                FilterChip(selected = brand == item, onClick = { if (brand != item) choose("brand", item) },
                    modifier = Modifier.semantics { contentDescription = item },
                    label = { Text(badges[i], fontSize = 11.sp) })
            }
        }
        CardMenu(tr(lang,"issuing_country"), marketsForCode.keys.associateWith {
            Locale("",it).getDisplayCountry(locale)
        }, iso) { choose("country", it) }
        val banks = mapOf("" to tr(lang,"card_unknown")) +
            issuersFor(code, iso, brand).associateWith { it } + ("other" to tr(lang,"card_other"))
        CardMenu(tr(lang,"card_bank"), banks, card["bank"].orEmpty()) { choose("bank", it) }
        if (card["bank"] == "Nubank") {
            CardMenu(tr(lang,"card_product"), mapOf("" to tr(lang,"card_unknown"),"nu" to tr(lang,"card_nu")),
                card["product"].orEmpty()) { choose("product", it) }
        }
        if (code == "USD" && iso == "US" && brand == "Visa" && card["bank"] == "Chase") {
            CardMenu(tr(lang,"card_product"), mapOf("" to tr(lang,"card_unknown"),"sapphire" to "Sapphire Preferred"),
                card["product"].orEmpty()) { choose("product", it) }
        }
        var advanced by remember(code) { mutableStateOf(false) }
        TextButton(onClick = { advanced = !advanced }) {
            Text(tr(lang,"card_adjust"))
            Icon(Icons.Default.ArrowDropDown, null)
        }
        if (advanced) {
            Text(tr(lang,"card_tip"), style = MaterialTheme.typography.bodySmall)
            listOf("rate","spread","tax").forEach { key ->
                val isRate = key == "rate"
                val value = if (!isRate || card["pair"] == s.currencies.first()) card[key].orEmpty() else ""
                OutlinedTextField(value = value, onValueChange = {
                    val next = card + (key to it)
                    save(if (isRate) next + ("pair" to s.currencies.first()) else next)
                }, label = { Text(tr(lang,"card_"+key)) },
                    isError = value.isNotEmpty() && cardNumber(value, isRate) == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
