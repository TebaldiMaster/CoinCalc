@file:OptIn(ExperimentalLayoutApi::class)
package com.tebaldi.coincalc.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.tebaldi.coincalc.service.AndroidAppSettings
import com.tebaldi.coincalc.service.Catalog
import com.tebaldi.coincalc.service.SessionLogger
import com.tebaldi.coincalc.service.formatAppDateTime
import com.tebaldi.coincalc.service.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

/** Window with a voluntary offer of feedback. The last of [actions] is the suggested one. */
@Composable
fun NoticeDialog(
    lang: String, title: String, body: String, actions: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit, onFeedback: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(body)
                TextButton(onClick = onFeedback) { Text(tr(lang, "failure_feedback")) }
            }
        },
        confirmButton = {
            FlowRow(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                actions.dropLast(1).forEach { (label, act) -> TextButton(onClick = act) { Text(label) } }
                Button(onClick = actions.last().second) { Text(actions.last().first) }
            }
        },
    )
}

/** Lists the copies that can be used. Only the chosen one is restored. */
@Composable
fun RestoreDialog(settings: AndroidAppSettings, copies: List<Catalog.Copy>, onClose: () -> Unit, onRestore: (String) -> Unit) {
    val lang = settings.language
    var chosen by remember(copies) { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(tr(lang, "catalog_restore_title")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (Catalog.damaged && copies.isNotEmpty()) Text(tr(lang, "catalog_damaged"))
                Text(tr(lang, if (copies.isEmpty()) "catalog_no_copy" else "catalog_restore_body"))
                copies.forEach { copy ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().selectable(
                            selected = chosen == copy.digest,
                            role = Role.RadioButton,
                            onClick = { chosen = copy.digest },
                        ),
                    ) {
                        RadioButton(selected = chosen == copy.digest, onClick = null, modifier = Modifier.padding(8.dp))
                        Column {
                            val origin = if (copy.fromApp) "catalog_from_app" else "catalog_from_download"
                            Text("${tr(lang, origin)} · ${copy.version}")
                            Text(
                                formatAppDateTime(copy.date, lang, settings.dateFormat, settings.timeFormat),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (copies.isNotEmpty()) TextButton(onClick = onClose) { Text(tr(lang, "update_cancel")) }
        },
        confirmButton = {
            if (copies.isEmpty()) TextButton(onClick = onClose) { Text("OK") }
            else TextButton(enabled = chosen != null, onClick = { chosen?.let(onRestore) }) { Text(tr(lang, "catalog_restore")) }
        },
    )
}

suspend fun restoreCatalog(digest: String): Boolean = withContext(Dispatchers.IO) {
    runCatching { Catalog.restore(digest) }.onFailure { SessionLogger.log("CATALOG_ERR", it.message ?: "") }.getOrDefault(false)
}
