package com.tebaldi.coincalc.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.tebaldi.coincalc.service.tr

/** Item keys: rates, official, wise or the currency of a card, which has its name in [labels]. */
class UpdateQuestion(
    val now: List<String>, val ask: List<String>, val labels: Map<String, String>,
    val start: (List<String>) -> Unit, val cancel: () -> Unit,
)

/** One window for everything that needs authorization. Cancelling it updates nothing. */
@Composable
fun UpdateQuestionDialog(lang: String, question: UpdateQuestion, onAnswer: (List<String>?) -> Unit) {
    // Sending the amount is never chosen in advance.
    var chosen by remember(question) { mutableStateOf(question.ask - "wise") }
    val name = { key: String ->
        when (key) {
            "rates" -> tr(lang, "prefs_quotes")
            "official" -> tr(lang, "card_official")
            "wise" -> tr(lang, "wise_ask_title")
            else -> question.labels[key].orEmpty()
        }
    }
    AlertDialog(
        onDismissRequest = { onAnswer(null) },
        title = { Text(tr(lang, "update_ask_title")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (question.ask.size > 1) CheckRow(tr(lang, "update_ask_all"), chosen.size == question.ask.size) {
                    chosen = if (it) question.ask else emptyList()
                }
                question.ask.forEach { key ->
                    CheckRow(name(key), key in chosen) { chosen = if (it) chosen + key else chosen - key }
                    if (key == "wise") Text(tr(lang, "wise_ask_body"), style = MaterialTheme.typography.bodySmall)
                }
                if (question.now.isNotEmpty()) {
                    Text(tr(lang, "update_ask_auto"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                    question.now.forEach { Text(name(it)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onAnswer(chosen) }) { Text(tr(lang, "update_ask_yes")) } },
        dismissButton = { TextButton(onClick = { onAnswer(null) }) { Text(tr(lang, "update_cancel")) } },
    )
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Checkbox, onValueChange = onChange),
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
fun UpdateProgressDialog(lang: String, labels: List<String>, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(tr(lang, "updating")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                labels.forEach { Text(it) }
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton(onClick = onCancel) { Text(tr(lang, "update_cancel")) } },
    )
}
