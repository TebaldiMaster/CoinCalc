package com.tebaldi.coincalc.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tebaldi.coincalc.model.*
import com.tebaldi.coincalc.service.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoinCalcScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceView by remember { mutableStateOf("fiat") }
    var fiatSource by remember { mutableStateOf("wise") }
    var cryptoSource by remember { mutableStateOf("coingecko") }
    var withTax by remember { mutableStateOf(false) }
    var autoFallbackSource by remember { mutableStateOf(true) }
    var autoCheckUpdates by remember { mutableStateOf(true) }
    var autoUpdate by remember { mutableStateOf(false) }
    var decimals by remember { mutableIntStateOf(2) }
    var showKeypad by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val currencies = remember { mutableStateListOf("USD", "BRL") }
    val values = remember { mutableStateListOf("100", "") }
    val scales = remember { mutableStateMapOf<Int, String>() }
    var activeCol by remember { mutableIntStateOf(0) }
    var rates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var effectiveRates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var wiseFees by remember { mutableStateOf<Map<String, WiseFeeInfo>>(emptyMap()) }
    var loading by remember { mutableStateOf(false) }

    fun recalculate() {
        val activeCode = currencies[activeCol]
        val activeScale = getScaleFactor(activeCode, scales[activeCol])
        val rawAmt = MathEvaluator.evaluate(values[activeCol])
        val amount = rawAmt?.times(activeScale)
        for (i in currencies.indices) {
            if (i == activeCol) continue
            if (amount == null) { values[i] = ""; continue }
            val r = rates[currencies[i]]
            if (r == null) { values[i] = "—"; continue }
            val colScale = getScaleFactor(currencies[i], scales[i])
            val usedRate = if (fiatSource == "wise" && withTax) effectiveRates[currencies[i]] ?: r else r
            values[i] = MathEvaluator.formatAmount((amount * usedRate) / colScale, decimals)
        }
    }

    fun refresh() {
        scope.launch {
            loading = true
            try {
                val base = currencies[activeCol]
                val amt = (MathEvaluator.evaluate(values[activeCol]) ?: 1000.0) * getScaleFactor(base, scales[activeCol])
                val res = fetchCombinedRates(fiatSource, cryptoSource, currencies.toList(), base, amt, withTax, autoFallbackSource)
                res.usedFiatSource?.let { fiatSource = it }
                res.usedCryptoSource?.let { cryptoSource = it }
                rates = res.rates
                effectiveRates = res.effectiveRates
                wiseFees = res.wiseFees
                recalculate()
                val missing = currencies.filter { !res.rates.containsKey(it) }
                if (missing.isNotEmpty()) errorMsg = "CC-SRC-003: Sem cotação para ${missing.joinToString()}"
            } catch (e: Exception) {
                errorMsg = "CC-NET-001: ${e.message ?: "Erro ao atualizar"}"
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
                            FilterChip(
                                selected = sourceView == "fiat",
                                onClick = { sourceView = "fiat" },
                                label = { Text("Fiat", fontSize = 11.sp) },
                            )
                            Spacer(Modifier.width(4.dp))
                            FilterChip(
                                selected = sourceView == "crypto",
                                onClick = { sourceView = "crypto" },
                                label = { Text("Crypto", fontSize = 11.sp) },
                            )
                            Spacer(Modifier.width(6.dp))
                            var expanded by remember { mutableStateOf(false) }
                            val list = if (sourceView == "fiat") kFiatProviders else kCryptoProviders
                            val currentId = if (sourceView == "fiat") fiatSource else cryptoSource
                            Box {
                                TextButton(onClick = { expanded = true }) {
                                    Text(list.firstOrNull { it.id == currentId }?.name ?: currentId, maxLines = 1)
                                }
                                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                    list.forEach { p ->
                                        DropdownMenuItem(
                                            text = { Text(p.name) },
                                            onClick = {
                                                if (sourceView == "fiat") fiatSource = p.id else cryptoSource = p.id
                                                expanded = false
                                                refresh()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { refresh() }) { Icon(Icons.Default.Refresh, "Atualizar") }
                    IconButton(onClick = { showKeypad = !showKeypad }) { Icon(Icons.Default.Calculate, "Calculadora") }
                    IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, "Configurações") }
                }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier.padding(pad).padding(14.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (sourceView == "fiat" && fiatSource == "wise") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = withTax,
                        onCheckedChange = {
                            withTax = it
                            activeCol = 0
                            recalculate()
                            refresh()
                        }
                    )
                    Text("Com imposto (Wise)")
                }
            }
            if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            currencies.forEachIndexed { idx, code ->
                val cur = getCurrency(code)
                Card(
                    border = if (activeCol == idx) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = !isCrypto(code),
                                onClick = {
                                    if (isCrypto(code)) {
                                        currencies[idx] = "USD"; scales.remove(idx); sourceView = "fiat"
                                        recalculate(); refresh()
                                    }
                                },
                                label = { Text("Fiduciária", fontSize = 11.sp) }
                            )
                            Spacer(Modifier.width(4.dp))
                            FilterChip(
                                selected = isCrypto(code),
                                onClick = {
                                    if (!isCrypto(code)) {
                                        currencies[idx] = "BTC"; scales.remove(idx); sourceView = "crypto"
                                        recalculate(); refresh()
                                    }
                                },
                                label = { Text("Cripto", fontSize = 11.sp) }
                            )
                            Spacer(Modifier.weight(1f))
                            var pickOpen by remember { mutableStateOf(false) }
                            Box {
                                TextButton(onClick = { pickOpen = true }) {
                                    Text("${cur.flag} ${cur.code}", fontWeight = FontWeight.Bold)
                                }
                                DropdownMenu(expanded = pickOpen, onDismissRequest = { pickOpen = false }) {
                                    kCurrencies.filter { it.category == cur.category }.forEach { opt ->
                                        DropdownMenuItem(
                                            text = { Text("${opt.flag} ${opt.code} — ${opt.namePt}") },
                                            onClick = {
                                                currencies[idx] = opt.code
                                                scales.remove(idx)
                                                pickOpen = false
                                                recalculate(); refresh()
                                            }
                                        )
                                    }
                                }
                            }
                            if (currencies.size > 2) {
                                IconButton(onClick = {
                                    currencies.removeAt(idx); values.removeAt(idx)
                                    if (activeCol >= currencies.size) activeCol = 0
                                    recalculate()
                                }) { Icon(Icons.Default.Close, "Remover") }
                            }
                        }
                        if (cur.scales.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                cur.scales.forEach { sc ->
                                    val sel = (scales[idx] ?: cur.scales.first().name) == sc.name
                                    FilterChip(
                                        selected = sel,
                                        onClick = { scales[idx] = sc.name; recalculate() },
                                        label = { Text(sc.name, fontSize = 11.sp) }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = values[idx],
                            onValueChange = {
                                activeCol = idx
                                values[idx] = it
                                recalculate()
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val wf = wiseFees[cur.code]
                        if (fiatSource == "wise" && withTax && idx != activeCol && wf != null && (wf.fee > 0 || wf.feePct > 0)) {
                            val activeCur = getCurrency(currencies[activeCol])
                            val activeAmt = (MathEvaluator.evaluate(values[activeCol]) ?: 0.0) * getScaleFactor(activeCur.code, scales[activeCol])
                            val feeVal = if (wf.send == activeAmt && wf.fee > 0) wf.fee else activeAmt * (wf.feePct / 100.0)
                            Text(
                                text = "Tarifa/IOF aprox.: -${activeCur.symbol}${String.format("%.2f", feeVal)} (-${String.format("%.2f", wf.feePct)}%)",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            if (currencies.size < 4) {
                OutlinedButton(
                    onClick = {
                        val next = listOf("EUR", "GBP", "BTC", "PEARL").firstOrNull { !currencies.contains(it) } ?: "EUR"
                        currencies.add(next); values.add("")
                        refresh()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Adicionar moeda")
                }
            }
        }
    }

    errorMsg?.let { msg ->
        var replyEmail by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { errorMsg = null },
            title = { Text("Erro na conversão") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(msg)
                    OutlinedTextField(
                        value = replyEmail,
                        onValueChange = { replyEmail = it },
                        label = { Text("Seu e-mail para resposta (opcional)") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val body = "App: CoinCalc v0.4.2 (Android Kotlin)\nResposta: $replyEmail\nErro: $msg"
                    val uri = Uri.parse("mailto:36236888+TebaldiMaster@users.noreply.github.com?subject=${Uri.encode("[CoinCalc v0.4.2] Erro")}&body=${Uri.encode(body)}")
                    ctx.startActivity(Intent(Intent.ACTION_SENDTO, uri))
                    errorMsg = null
                }) { Text("Reportar erro") }
            },
            dismissButton = { TextButton(onClick = { errorMsg = null }) { Text("OK") } }
        )
    }

    if (showSettings) {
        var showAbout by remember { mutableStateOf(false) }
        var showChangelog by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Configurações · CoinCalc v0.4.2") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Casas decimais: $decimals")
                    Slider(value = decimals.toFloat(), onValueChange = { decimals = it.toInt(); recalculate() }, valueRange = 2f..10f, steps = 7)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = autoFallbackSource, onCheckedChange = { autoFallbackSource = it })
                        Text("Trocar fonte automaticamente")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = autoCheckUpdates, onCheckedChange = { autoCheckUpdates = it })
                        Text("Verificar atualizações automaticamente")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = autoUpdate,
                            enabled = autoCheckUpdates,
                            onCheckedChange = { autoUpdate = it },
                        )
                        Text(
                            "Atualizar automaticamente",
                            color = if (autoCheckUpdates) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        )
                    }
                    HorizontalDivider(Modifier.padding(vertical = 6.dp))
                    Card {
                        Column {
                            ListItem(
                                headlineContent = { Text("Sobre") },
                                supportingContent = { Text("CoinCalc · v0.4.2") },
                                modifier = Modifier.clickable { showAbout = true },
                            )
                            HorizontalDivider()
                            ListItem(
                                headlineContent = { Text("Enviar feedback") },
                                modifier = Modifier.clickable {
                                    val uri = Uri.parse("mailto:36236888+TebaldiMaster@users.noreply.github.com?subject=${Uri.encode("[CoinCalc v0.4.2] Feedback")}")
                                    ctx.startActivity(Intent(Intent.ACTION_SENDTO, uri))
                                },
                            )
                            HorizontalDivider()
                            ListItem(
                                headlineContent = { Text("Verificar atualizações") },
                                supportingContent = { Text("GitHub Releases: TebaldiMaster/CoinCalc") },
                                modifier = Modifier.clickable {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/TebaldiMaster/CoinCalc/releases")))
                                },
                            )
                            HorizontalDivider()
                            ListItem(
                                headlineContent = { Text("Licença") },
                                supportingContent = { Text("MIT License") },
                            )
                            HorizontalDivider()
                            ListItem(
                                headlineContent = { Text("Histórico de versões (Changelog)") },
                                modifier = Modifier.clickable { showChangelog = true },
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("OK") } }
        )
        if (showAbout) {
            AlertDialog(
                onDismissRequest = { showAbout = false },
                title = { Text("Sobre o CoinCalc") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("CoinCalc · Versão 0.4.2", fontWeight = FontWeight.Bold)
                        Row {
                            Text("Desenvolvedor: ")
                            Text(
                                "Tebaldi",
                                modifier = Modifier.clickable {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/TebaldiMaster")))
                                }
                            )
                        }
                        Text("Com o auxílio de Antigravity (Gemini 4 Hydrogen)", style = MaterialTheme.typography.bodySmall)
                        HorizontalDivider(Modifier.padding(vertical = 4.dp))
                        Text(
                            "GitHub: TebaldiMaster/CoinCalc",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable {
                                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/TebaldiMaster/CoinCalc")))
                            }
                        )
                        Text("Flathub: em breve", style = MaterialTheme.typography.bodySmall)
                        Text("Mobile (APK / iOS): em breve", style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = { TextButton(onClick = { showAbout = false }) { Text("OK") } }
            )
        }
        if (showChangelog) {
            AlertDialog(
                onDismissRequest = { showChangelog = false },
                title = { Text("Changelog") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        Text("v0.4.2: Correção de gráficos cripto (CoinGecko, Binance, Kraken, Yahoo) e diferenciação de erro de gráfico (CC-HIST-002).\nv0.4.1: Troca automática de fonte, atualizações separadas, Android Kotlin, Changelog no Ajuda.\nv0.4.0: 13 criptos + PEARL, fontes simultâneas, escalas, zoom.\nv0.3.1: Banco Central do Brasil, Bank of Canada, links no Sobre.\nv0.3.0: Flutter, Licença MIT, Privacidade.\nv0.2.0: Reporte de erros, logs, feedback.\nv0.1.0: Versão inicial.")
                    }
                },
                confirmButton = { TextButton(onClick = { showChangelog = false }) { Text("OK") } }
            )
        }
    }
}
