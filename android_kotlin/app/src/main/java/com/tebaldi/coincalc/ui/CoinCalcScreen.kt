@file:Suppress("DEPRECATION")

package com.tebaldi.coincalc.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextInputService
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.tebaldi.coincalc.model.*
import com.tebaldi.coincalc.service.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoinCalcScreen() {
    val ctx = LocalContext.current
    val store = remember { SettingsStore(ctx) }
    val scope = rememberCoroutineScope()
    val keyboardCtrl = LocalSoftwareKeyboardController.current

    var settings by remember {
        val loaded = store.load()
        val withDates = if (loaded.chartCustomStart.isEmpty() || loaded.chartCustomEnd.isEmpty()) {
            val (ds, de) = defaultCustomDatesIso()
            loaded.copy(
                chartCustomStart = loaded.chartCustomStart.ifEmpty { ds },
                chartCustomEnd = loaded.chartCustomEnd.ifEmpty { de },
            )
        } else loaded
        SessionLogger.setFormat(withDates.language, withDates.timeFormat)
        mutableStateOf(withDates)
    }
    LaunchedEffect(Unit) { SessionLogger.init(ctx, settings.persistLogs) }

    fun persist(next: AndroidAppSettings) {
        SessionLogger.setFormat(next.language, next.timeFormat)
        settings = next
        store.save(next)
    }

    val isSystemDark = isSystemInDarkTheme()
    val isGlass = settings.theme == "glass"
    val darkPalette = isGlass || settings.theme == "dark" || (settings.theme == "system" && isSystemDark)
    val accent = Color(settings.accentColor)
    val customBg = if (settings.bgColorMode == "custom") Color(settings.bgColor) else null
    val customFg = if (settings.fontColorMode == "custom") Color(settings.fontColor) else null

    val bgBase = customBg ?: when {
        isGlass -> Color(0xFF060508)
        darkPalette -> Color(0xFF111318)
        else -> Color(0xFFF6F7FB)
    }
    val effectiveDark = if (settings.autoContrast && customBg != null) {
        bgBase.luminance() < 0.45f
    } else {
        darkPalette
    }
    val cardBg = when {
        isGlass && effectiveDark -> Color.White.copy(alpha = 0.08f)
        isGlass && !effectiveDark -> Color.White.copy(alpha = 0.78f)
        effectiveDark -> Color(0xFF1B1F27)
        else -> Color.White
    }
    val cardBorder = if (effectiveDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.20f)
    val buttonBorder = if (effectiveDark) Color.White.copy(alpha = 0.38f) else Color.Black.copy(alpha = 0.32f)

    val defaultFg = if (effectiveDark) Color(0xFFF5F5F7) else Color(0xFF181A20)
    val rawFg = customFg ?: defaultFg
    val fgRatio = (maxOf(rawFg.luminance(), bgBase.luminance()) + 0.05f) /
        (minOf(rawFg.luminance(), bgBase.luminance()) + 0.05f)
    val fgColor = if (settings.autoContrast && fgRatio < 4.2f) defaultFg else rawFg
    val opaqueSurface = if (effectiveDark) Color(0xFF1B1F27) else Color(0xFFFFFFFF)
    val colorScheme = if (effectiveDark) {
        darkColorScheme(
            primary = accent,
            background = bgBase,
            surface = bgBase,
            surfaceContainer = opaqueSurface,
            surfaceContainerLow = opaqueSurface,
            surfaceContainerHigh = opaqueSurface,
            surfaceContainerHighest = opaqueSurface,
            surfaceVariant = cardBg,
            onBackground = fgColor,
            onSurface = fgColor,
            onSurfaceVariant = fgColor.copy(alpha = 0.74f),
            outline = buttonBorder,
        )
    } else {
        lightColorScheme(
            primary = accent,
            background = bgBase,
            surface = bgBase,
            surfaceContainer = opaqueSurface,
            surfaceContainerLow = opaqueSurface,
            surfaceContainerHigh = opaqueSurface,
            surfaceContainerHighest = opaqueSurface,
            surfaceVariant = cardBg,
            onBackground = fgColor,
            onSurface = fgColor,
            onSurfaceVariant = fgColor.copy(alpha = 0.74f),
            outline = buttonBorder,
        )
    }

    val baseDensity = LocalDensity.current
    val zoomedDensity = remember(baseDensity, settings.zoomPercent) {
        Density(baseDensity.density, baseDensity.fontScale * (settings.zoomPercent / 100f))
    }

    MaterialTheme(colorScheme = colorScheme) {
        CompositionLocalProvider(
            LocalDensity provides zoomedDensity,
            LocalContentColor provides fgColor,
        ) {
            val lang = settings.language
            val values = remember(settings.currencies.size) {
                mutableStateListOf<String>().apply {
                    repeat(settings.currencies.size) { i ->
                        add(if (i == settings.activeColumn) settings.lastAmount else "")
                    }
                }
            }
            var rates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
            var effectiveRates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
            var wiseFees by remember { mutableStateOf<Map<String, WiseFeeInfo>>(emptyMap()) }
            var updatedAt by remember { mutableStateOf("") }
            var isOffline by remember { mutableStateOf(false) }
            var loading by remember { mutableStateOf(false) }
            var history by remember { mutableStateOf<List<HistoryPoint>>(emptyList()) }
            var chartSourceOverride by remember { mutableStateOf<String?>(null) }
            var probingChart by remember { mutableStateOf(false) }
            var probeOptions by remember { mutableStateOf<List<Pair<String, List<HistoryPoint>>>>(emptyList()) }
            var showKeypad by remember { mutableStateOf(false) }
            var showHelpDrawer by remember { mutableStateOf(false) }
            var showSettings by remember { mutableStateOf(false) }
            var pickerColumnIdx by remember { mutableStateOf<Int?>(null) }
            var errorCode by remember { mutableStateOf<String?>(null) }
            var errorMsg by remember { mutableStateOf<String?>(null) }
            var copiedToast by remember { mutableStateOf(false) }
            var lastAddedFiat by remember { mutableStateOf<String?>(null) }

            var pendingUpdate by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
            var autoUpdateErrorMsg by remember { mutableStateOf("") }
            var showUpdatePopup by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
            var showAutoUpdateFailPopup by remember { mutableStateOf<Pair<ReleaseUpdateInfo, String>?>(null) }
            var showInstallPermDialog by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }

            fun getPairRate(src: String, tgt: String, rMap: Map<String, Double> = rates): Double? {
                if (src == tgt) return 1.0
                if (rMap.isEmpty()) return null
                val rs = rMap[src]
                val rt = rMap[tgt]
                return if (rs != null && rt != null && rs > 0.0) rt / rs else null
            }

            fun recalculate(curSettings: AndroidAppSettings = settings, rMap: Map<String, Double> = rates) {
                if (values.size != curSettings.currencies.size) {
                    values.clear()
                    repeat(curSettings.currencies.size) { i ->
                        values.add(if (i == curSettings.activeColumn) curSettings.lastAmount else "")
                    }
                }
                val active = curSettings.activeColumn.coerceIn(0, curSettings.currencies.lastIndex)
                val activeCode = curSettings.currencies[active]
                val activeScale = getScaleFactor(activeCode, curSettings.columnScales[active])
                val rawAmt = MathEvaluator.evaluate(values[active])
                val amount = rawAmt?.times(activeScale)
                for (i in curSettings.currencies.indices) {
                    if (i == active) continue
                    if (amount == null) {
                        values[i] = ""
                        continue
                    }
                    val r = getPairRate(activeCode, curSettings.currencies[i], rMap)
                    if (r == null) {
                        values[i] = "—"
                        continue
                    }
                    val colScale = getScaleFactor(curSettings.currencies[i], curSettings.columnScales[i])
                    val usedRate = if (curSettings.fiatSource == "wise" && curSettings.wiseWithTax) {
                        effectiveRates[curSettings.currencies[i]] ?: r
                    } else r
                    values[i] = MathEvaluator.formatAmount((amount * usedRate) / colScale, curSettings.decimals)
                }
            }

            fun refreshHistory(curSettings: AndroidAppSettings = settings) {
                if (curSettings.mode != "advanced" || curSettings.currencies.size > 2) return
                val base = curSettings.currencies[0]
                val target = curSettings.currencies[1]
                if (base == target) {
                    persist(curSettings.copy(mode = "simple"))
                    history = emptyList()
                    return
                }
                if (curSettings.chartPeriod == "custom" &&
                    validateCustomDateRange(curSettings.chartCustomStart, curSettings.chartCustomEnd) != null
                ) {
                    history = emptyList()
                    return
                }
                val hasCrypto = isCrypto(base) || isCrypto(target)
                val rawSrc = if (hasCrypto) curSettings.cryptoSource else curSettings.fiatSource
                val src = chartSourceOverride ?: effectiveChartSource(rawSrc, hasCrypto)
                val manualMode = curSettings.chartFallbackMode != "auto"
                val info = getProviderInfo(src)

                scope.launch {
                    if (manualMode) {
                        if (!info.supportedPeriods.contains(curSettings.chartPeriod)) {
                            history = emptyList()
                            probingChart = true
                            probeOptions = emptyList()
                            val opts = probeAvailableChartSources(
                                base = base,
                                target = target,
                                period = curSettings.chartPeriod,
                                customStart = curSettings.chartCustomStart,
                                customEnd = curSettings.chartCustomEnd,
                                excludeSource = src,
                            )
                            probingChart = false
                            probeOptions = opts
                            return@launch
                        }
                        var lastErr: String? = null
                        val pts = runCatching {
                            fetchHistory(src, base, target, curSettings.chartPeriod, curSettings.chartCustomStart, curSettings.chartCustomEnd)
                        }.onFailure { lastErr = it.message }.getOrNull()
                        if (pts != null && pts.size >= 2) {
                            history = pts
                            probingChart = false
                            probeOptions = emptyList()
                            return@launch
                        }
                        history = emptyList()
                        probingChart = true
                        probeOptions = emptyList()
                        val opts = probeAvailableChartSources(
                            base = base,
                            target = target,
                            period = curSettings.chartPeriod,
                            customStart = curSettings.chartCustomStart,
                            customEnd = curSettings.chartCustomEnd,
                            excludeSource = src,
                        )
                        probingChart = false
                        probeOptions = opts
                        if (opts.isEmpty() && lastErr != null) {
                            SessionLogger.log("HIST_ERR", "source=$src pair=$base->$target err=$lastErr")
                        }
                        return@launch
                    }

                    val pool = if (hasCrypto) listOf("coingecko", "binance", "kraken", "yahoo_crypto")
                    else listOf("yahoo", "frankfurter", "awesome", "bcb", "boc")
                    val candidates = listOf(src) + pool.filter { it != src }
                    var lastErr: String? = null
                    for (cand in candidates) {
                        if (!getProviderInfo(cand).supportedPeriods.contains(curSettings.chartPeriod)) continue
                        val pts = runCatching {
                            fetchHistory(cand, base, target, curSettings.chartPeriod, curSettings.chartCustomStart, curSettings.chartCustomEnd)
                        }.onFailure { lastErr = it.message }.getOrNull()
                        if (pts != null && pts.size >= 2) {
                            history = pts
                            probingChart = false
                            probeOptions = emptyList()
                            return@launch
                        }
                    }
                    history = emptyList()
                    errorCode = "CC-HIST-002"
                    errorMsg = "${tr(lang, "chart_error_summary")}\n${lastErr ?: "No data for $base->$target"}"
                    SessionLogger.log("HIST_ERR", "source=$src pair=$base->$target err=$lastErr")
                }
            }

            fun pickCalculableFiat(used: Set<String>, availRates: Map<String, Double> = rates): String {
                val preferred = listOf("EUR", "GBP", "JPY", "CHF", "CAD", "AUD", "USD", "BRL")
                val pool = preferred + kCurrencies.filter { it.category == "fiat" && it.code !in preferred }.map { it.code }
                if (availRates.isNotEmpty()) {
                    pool.firstOrNull { it !in used && availRates.containsKey(it) }?.let { return it }
                }
                return pool.firstOrNull { it !in used } ?: "EUR"
            }

            fun refresh(curSettings: AndroidAppSettings = settings) {
                scope.launch {
                    loading = true
                    SessionLogger.log("FETCH", "fiat=${curSettings.fiatSource} crypto=${curSettings.cryptoSource}")
                    try {
                        val active = curSettings.activeColumn.coerceIn(0, curSettings.currencies.lastIndex)
                        val base = curSettings.currencies[active]
                        val amt = (MathEvaluator.evaluate(values.getOrNull(active) ?: "1000") ?: 1000.0) *
                            getScaleFactor(base, curSettings.columnScales[active])
                        val res = fetchCombinedRates(
                            curSettings.fiatSource,
                            curSettings.cryptoSource,
                            curSettings.currencies,
                            base,
                            amt,
                            curSettings.wiseWithTax,
                            curSettings.autoFallbackSource,
                        )
                        var updatedSettings = curSettings
                        res.usedFiatSource?.let { if (it != updatedSettings.fiatSource) updatedSettings = updatedSettings.copy(fiatSource = it) }
                        res.usedCryptoSource?.let { if (it != updatedSettings.cryptoSource) updatedSettings = updatedSettings.copy(cryptoSource = it) }

                        var missing = updatedSettings.currencies.filter { !res.rates.containsKey(it) }
                        val justAdded = lastAddedFiat
                        if (justAdded != null && justAdded in missing && !isCrypto(justAdded)) {
                            val replacement = pickCalculableFiat(updatedSettings.currencies.toSet(), res.rates)
                            if (res.rates.containsKey(replacement)) {
                                updatedSettings = updatedSettings.copy(
                                    currencies = updatedSettings.currencies.map { if (it == justAdded) replacement else it },
                                )
                                missing = updatedSettings.currencies.filter { !res.rates.containsKey(it) }
                            }
                        }
                        lastAddedFiat = null
                        if (updatedSettings != settings) persist(updatedSettings)

                        rates = res.rates
                        effectiveRates = res.effectiveRates
                        wiseFees = res.wiseFees
                        updatedAt = res.updatedAt
                        isOffline = false
                        store.saveCachedRates(updatedSettings.fiatSource, res.base, res.rates, res.updatedAt)
                        recalculate(updatedSettings, res.rates)
                        if (missing.isNotEmpty()) {
                            errorCode = "CC-SRC-003"
                            errorMsg = "Sem cotação na fonte selecionada: ${missing.joinToString()}"
                        } else if (errorCode == "CC-NET-001" || errorCode == "CC-SRC-003") {
                            errorCode = null
                            errorMsg = null
                        }
                    } catch (e: Exception) {
                        SessionLogger.log("FETCH_ERR", e.message ?: "Network failure")
                        isOffline = true
                        errorCode = "CC-NET-001"
                        errorMsg = e.message ?: "Falha de conexão"
                    } finally {
                        loading = false
                        refreshHistory()
                    }
                }
            }

            fun startApkUpdateInstall(upd: ReleaseUpdateInfo) {
                val hasPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                    ctx.packageManager.canRequestPackageInstalls()
                if (!hasPerm) {
                    showInstallPermDialog = upd
                    return
                }
                if (upd.apkDownloadUrl.isEmpty()) {
                    val url = upd.releaseUrl.ifEmpty { "https://github.com/TebaldiMaster/CoinCalc/releases/latest" }
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    return
                }
                scope.launch {
                    runCatching {
                        val apkFile = downloadApkToCache(upd.apkDownloadUrl, ctx.cacheDir)
                        val contentUri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", apkFile)
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(contentUri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        ctx.startActivity(intent)
                    }.onFailure { err ->
                        val msg = err.message ?: "APK download failed"
                        autoUpdateErrorMsg = msg
                        showAutoUpdateFailPopup = upd to msg
                    }
                }
            }

            LaunchedEffect(Unit) {
                store.loadCachedRates(settings.fiatSource)?.let { cached ->
                    rates = cached.rates
                    updatedAt = cached.updatedAt
                    isOffline = true
                    recalculate(settings, cached.rates)
                }
                refresh(settings)
                if (settings.autoCheckUpdates) {
                    val upd = checkLatestGitHubRelease("0.5.1")
                    if (upd.status == "update_available") {
                        pendingUpdate = upd
                        if (settings.autoUpdate) {
                            val hasPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                                ctx.packageManager.canRequestPackageInstalls()
                            if (hasPerm && upd.apkDownloadUrl.isNotEmpty()) {
                                startApkUpdateInstall(upd)
                            } else {
                                val msg = tr(lang, "update_perm_body")
                                autoUpdateErrorMsg = msg
                                showAutoUpdateFailPopup = upd to msg
                            }
                        } else if (upd.latestVersion != settings.dismissedUpdateVersion) {
                            showUpdatePopup = upd
                        }
                    }
                }
            }

            fun applyKeypad(token: String) {
                val active = settings.activeColumn.coerceIn(0, settings.currencies.lastIndex)
                val curTxt = values[active]
                val nextTxt = when (token) {
                    "C" -> ""
                    "⌫" -> curTxt.dropLast(1)
                    "=" -> {
                        val v = MathEvaluator.evaluate(curTxt)
                        if (v != null) MathEvaluator.formatAmount(v, settings.decimals) else curTxt
                    }
                    else -> curTxt + token
                }
                values[active] = nextTxt
                persist(settings.copy(lastAmount = nextTxt))
                recalculate()
            }

            fun formatCurrencyButton(cur: CurrencyInfo): String {
                val name = if (lang == "pt_BR") cur.namePt else cur.nameEn
                return when (settings.currencyDisplayMode) {
                    "code" -> cur.code
                    "name" -> name
                    else -> "${cur.code} — $name"
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgBase)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showKeypad = false },
            ) {
                if (isGlass) {
                    // Ambient Semifusa-style aurora glow orbs
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFE14B6A).copy(alpha = 0.28f), Color.Transparent),
                                center = Offset(size.width * 0.5f, size.height * 0.08f),
                                radius = size.width * 0.85f,
                            ),
                            radius = size.width * 0.85f,
                            center = Offset(size.width * 0.5f, size.height * 0.08f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.22f), Color.Transparent),
                                center = Offset(size.width * 0.92f, size.height * 0.48f),
                                radius = size.width * 0.65f,
                            ),
                            radius = size.width * 0.65f,
                            center = Offset(size.width * 0.92f, size.height * 0.48f),
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF3584E4).copy(alpha = 0.20f), Color.Transparent),
                                center = Offset(size.width * 0.1f, size.height * 0.88f),
                                radius = size.width * 0.7f,
                            ),
                            radius = size.width * 0.7f,
                            center = Offset(size.width * 0.1f, size.height * 0.88f),
                        )
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentColor = fgColor,
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                                titleContentColor = fgColor,
                                actionIconContentColor = fgColor,
                            ),
                            title = {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, cardBorder),
                                    color = cardBg,
                                    contentColor = fgColor,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        FilterChip(
                                            selected = settings.sourceView == "fiat",
                                            onClick = { persist(settings.copy(sourceView = "fiat")) },
                                            label = { Text(tr(lang, "cat_fiat"), fontSize = 11.sp) },
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        FilterChip(
                                            selected = settings.sourceView == "crypto",
                                            onClick = { persist(settings.copy(sourceView = "crypto")) },
                                            label = { Text(tr(lang, "cat_crypto"), fontSize = 11.sp) },
                                        )
                                        var expanded by remember { mutableStateOf(false) }
                                        val list = if (settings.sourceView == "fiat") kFiatProviders else kCryptoProviders
                                        val currentId = if (settings.sourceView == "fiat") settings.fiatSource else settings.cryptoSource
                                        Box {
                                            TextButton(onClick = { expanded = true }) {
                                                Text(
                                                    list.firstOrNull { it.id == currentId }?.name ?: currentId,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = expanded,
                                                onDismissRequest = { expanded = false },
                                                containerColor = opaqueSurface,
                                                tonalElevation = 0.dp,
                                            ) {
                                                list.forEach { p ->
                                                    DropdownMenuItem(
                                                        text = { Text(p.name) },
                                                        onClick = {
                                                            val next = if (settings.sourceView == "fiat") {
                                                                settings.copy(fiatSource = p.id)
                                                            } else {
                                                                settings.copy(cryptoSource = p.id)
                                                            }
                                                            expanded = false
                                                            chartSourceOverride = null
                                                            persist(next)
                                                            refresh(next)
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            actions = {
                                IconButton(onClick = { refresh() }) {
                                    Icon(Icons.Default.Refresh, "Refresh")
                                }
                                IconButton(onClick = { showKeypad = !showKeypad }) {
                                    Icon(Icons.Default.Calculate, "Calculator")
                                }
                                IconButton(
                                    onClick = {
                                        val nextMode = if (settings.mode == "simple") "advanced" else "simple"
                                        val next = settings.copy(mode = nextMode)
                                        persist(next)
                                        refreshHistory(next)
                                    },
                                ) {
                                    Icon(
                                        if (settings.mode == "advanced") Icons.Default.ShowChart else Icons.Default.Timeline,
                                        tr(lang, "show_charts"),
                                    )
                                }
                                IconButton(onClick = { showHelpDrawer = !showHelpDrawer }) {
                                    Icon(
                                        if (showHelpDrawer) Icons.Default.Help else Icons.Default.HelpOutline,
                                        tr(lang, "help_tooltip"),
                                    )
                                }
                                IconButton(onClick = { showSettings = true }) {
                                    Icon(Icons.Default.Settings, tr(lang, "settings"))
                                }
                            },
                        )
                    },
                ) { pad ->
                    Column(
                        modifier = Modifier
                            .padding(pad)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AnimatedVisibility(visible = showHelpDrawer) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cardBg,
                                contentColor = fgColor,
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(tr(lang, "shortcuts"), fontWeight = FontWeight.Bold, color = accent)
                                    Text(
                                        tr(lang, "shortcuts_mobile_note"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = fgColor.copy(alpha = 0.85f),
                                    )
                                }
                            }
                        }

                        if (settings.sourceView == "fiat" && settings.fiatSource == "wise") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = settings.wiseWithTax,
                                    onCheckedChange = { checked ->
                                        val next = settings.copy(wiseWithTax = checked, activeColumn = 0)
                                        persist(next)
                                        recalculate(next)
                                        refresh(next)
                                    },
                                )
                                Text(tr(lang, "with_tax"), color = fgColor)
                            }
                        }

                        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                        settings.currencies.forEachIndexed { idx, code ->
                            val cur = getCurrency(code)
                            val isActive = settings.activeColumn == idx
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = cardBg,
                                contentColor = fgColor,
                                border = BorderStroke(
                                    width = if (isActive) 1.6.dp else 1.dp,
                                    color = if (isActive) accent else cardBorder,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        FilterChip(
                                            selected = !isCrypto(code),
                                            onClick = {
                                                if (isCrypto(code)) {
                                                    val newList = settings.currencies.toMutableList().apply { set(idx, "USD") }
                                                    val next = settings.copy(
                                                        currencies = newList,
                                                        columnScales = settings.columnScales - idx,
                                                        sourceView = "fiat",
                                                        mode = if (settings.mode == "advanced" && newList.size == 2 && newList[0] == newList[1]) "simple" else settings.mode,
                                                    )
                                                    persist(next)
                                                    recalculate(next)
                                                    refresh(next)
                                                }
                                            },
                                            label = { Text(tr(lang, "cat_fiat"), fontSize = 11.sp) },
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        FilterChip(
                                            selected = isCrypto(code),
                                            onClick = {
                                                if (!isCrypto(code)) {
                                                    val newList = settings.currencies.toMutableList().apply { set(idx, "BTC") }
                                                    val next = settings.copy(
                                                        currencies = newList,
                                                        columnScales = settings.columnScales - idx,
                                                        sourceView = "crypto",
                                                    )
                                                    persist(next)
                                                    recalculate(next)
                                                    refresh(next)
                                                }
                                            },
                                            label = { Text(tr(lang, "cat_crypto"), fontSize = 11.sp) },
                                        )
                                        Spacer(Modifier.weight(1f))
                                        if (settings.currencies.size > 2) {
                                            IconButton(
                                                onClick = {
                                                    val newList = settings.currencies.toMutableList().apply { removeAt(idx) }
                                                    val newActive = settings.activeColumn.coerceIn(0, newList.lastIndex)
                                                    val next = settings.copy(currencies = newList, activeColumn = newActive)
                                                    persist(next)
                                                    recalculate(next)
                                                    refresh(next)
                                                },
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }

                                    // Bordered currency selector button (clearly clickable in dark/glass & light modes)
                                    OutlinedButton(
                                        onClick = { pickerColumnIdx = idx },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.3.dp, buttonBorder),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (isGlass) Color.White.copy(alpha = 0.05f) else Color.Transparent,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(cur.flag, fontSize = 18.sp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            formatCurrencyButton(cur),
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }

                                    if (cur.scales.isNotEmpty()) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            cur.scales.forEach { sc ->
                                                val sel = (settings.columnScales[idx] ?: cur.scales.first().name) == sc.name
                                                FilterChip(
                                                    selected = sel,
                                                    onClick = {
                                                        val next = settings.copy(columnScales = settings.columnScales + (idx to sc.name))
                                                        persist(next)
                                                        recalculate(next)
                                                    },
                                                    label = { Text(sc.name, fontSize = 11.sp) },
                                                )
                                            }
                                        }
                                    }

                                    val interactionSource = remember { MutableInteractionSource() }
                                    val useInternalCalc = settings.mobileInputMode == "calculator"
                                    LaunchedEffect(interactionSource, useInternalCalc, idx) {
                                        interactionSource.interactions.collect { inter ->
                                            if (inter is PressInteraction.Release) {
                                                val switched = settings.activeColumn != idx
                                                if (switched) {
                                                    persist(settings.copy(activeColumn = idx, lastAmount = values.getOrNull(idx) ?: ""))
                                                }
                                                if (useInternalCalc) {
                                                    keyboardCtrl?.hide()
                                                    showKeypad = true
                                                }
                                            }
                                        }
                                    }

                                    CompositionLocalProvider(
                                        LocalTextInputService provides if (useInternalCalc) null else LocalTextInputService.current,
                                    ) {
                                        OutlinedTextField(
                                            value = values.getOrNull(idx) ?: "",
                                            onValueChange = { txt ->
                                                if (!useInternalCalc) {
                                                    values[idx] = txt
                                                    val next = settings.copy(activeColumn = idx, lastAmount = txt)
                                                    persist(next)
                                                    recalculate(next)
                                                }
                                            },
                                            readOnly = useInternalCalc,
                                            singleLine = true,
                                            interactionSource = interactionSource,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                                            textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }

                                    val currentValTxt = values.getOrNull(idx) ?: ""
                                    if (isActive && MathEvaluator.isMathExpression(currentValTxt)) {
                                        MathEvaluator.evaluate(currentValTxt)?.let { evalRes ->
                                            Text(
                                                text = "= ${MathEvaluator.formatAmount(evalRes, settings.decimals)}",
                                                color = accent,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                            )
                                        }
                                    }

                                    // Math symbol bar when OS keyboard mode is selected
                                    if (!useInternalCalc && isActive) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                                            listOf("+", "-", "×", "÷", "(", ")", "%", "=").forEach { op ->
                                                OutlinedButton(
                                                    onClick = { applyKeypad(op) },
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                    modifier = Modifier.weight(1f).height(34.dp),
                                                ) {
                                                    Text(op, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    val wf = wiseFees[cur.code]
                                    if (settings.fiatSource == "wise" && settings.wiseWithTax && idx != settings.activeColumn && wf != null && (wf.fee > 0 || wf.feePct > 0)) {
                                        val activeCur = getCurrency(settings.currencies[settings.activeColumn])
                                        val activeAmt = (MathEvaluator.evaluate(values.getOrNull(settings.activeColumn) ?: "0") ?: 0.0) *
                                            getScaleFactor(activeCur.code, settings.columnScales[settings.activeColumn])
                                        val feeVal = if (wf.send == activeAmt && wf.fee > 0) wf.fee else activeAmt * (wf.feePct / 100.0)
                                        Text(
                                            text = "${tr(lang, "fee_info")}: -${activeCur.symbol}${MathEvaluator.formatAmount(feeVal, 2)} (-${MathEvaluator.formatAmount(wf.feePct, 2)}%)",
                                            fontSize = 12.sp,
                                            color = accent,
                                        )
                                    }

                                    // Unit rate & Copy actions
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        val neighborIdx = if (idx == 0) 1 else 0
                                        val neighborCode = settings.currencies.getOrNull(neighborIdx)
                                        val unitRate = neighborCode?.let { getPairRate(code, it) }
                                        Text(
                                            text = if (unitRate != null && neighborCode != null && code != neighborCode) {
                                                "1 $code = ${MathEvaluator.formatAmount(unitRate, settings.decimals)} $neighborCode"
                                            } else "",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = {
                                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("value", values.getOrNull(idx) ?: ""))
                                                copiedToast = true
                                            },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                val activeCode = settings.currencies[settings.activeColumn]
                                                val srcVal = values.getOrNull(settings.activeColumn) ?: ""
                                                val tgtVal = values.getOrNull(idx) ?: ""
                                                val pName = getProviderInfo(if (isCrypto(code)) settings.cryptoSource else settings.fiatSource).name
                                                val summary = "$srcVal $activeCode = $tgtVal $code ($pName)"
                                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("summary", summary))
                                                copiedToast = true
                                            },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(Icons.Default.CopyAll, contentDescription = "Copy Summary", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            // Internal keypad expands ONLY directly below the currently focused field
                            AnimatedVisibility(visible = showKeypad && isActive) {
                                CalculatorKeypadCard(
                                    cardBg = cardBg,
                                    cardBorder = cardBorder,
                                    accent = accent,
                                    fgColor = fgColor,
                                    collapseLabel = tr(lang, "collapse_keypad"),
                                    onKey = { tok -> applyKeypad(tok) },
                                    onCollapse = { showKeypad = false },
                                )
                            }

                            if (idx < settings.currencies.lastIndex) {
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    IconButton(
                                        onClick = {
                                            val list = settings.currencies.toMutableList()
                                            val tmp = list[idx]
                                            list[idx] = list[idx + 1]
                                            list[idx + 1] = tmp
                                            val newScales = settings.columnScales.toMutableMap()
                                            val sa = newScales[idx]
                                            val sb = newScales[idx + 1]
                                            if (sb != null) newScales[idx] = sb else newScales.remove(idx)
                                            if (sa != null) newScales[idx + 1] = sa else newScales.remove(idx + 1)
                                            val keptAmount = values.getOrNull(idx) ?: settings.lastAmount
                                            val next = settings.copy(
                                                currencies = list,
                                                columnScales = newScales,
                                                activeColumn = idx,
                                                lastAmount = keptAmount,
                                            )
                                            persist(next)
                                            recalculate(next)
                                            refresh(next)
                                            refreshHistory(next)
                                        },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(Icons.Default.SwapVert, contentDescription = "Swap", tint = fgColor)
                                    }
                                }
                            }
                        }

                        if (settings.currencies.size < 4) {
                            OutlinedButton(
                                onClick = {
                                    val nextFiat = pickCalculableFiat(settings.currencies.toSet())
                                    lastAddedFiat = nextFiat
                                    val next = settings.copy(currencies = settings.currencies + nextFiat)
                                    persist(next)
                                    values.add("")
                                    refresh(next)
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, buttonBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Default.Add, null)
                                Spacer(Modifier.width(6.dp))
                                Text(tr(lang, "add_currency"))
                            }
                        }

                        // Status bar
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (updatedAt.isNotEmpty()) {
                                    "${tr(lang, "last_update")} ${formatAppDateTime(updatedAt, lang, settings.dateFormat, settings.timeFormat)}"
                                } else "",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (copiedToast) {
                                LaunchedEffect(copiedToast) {
                                    kotlinx.coroutines.delay(1400)
                                    copiedToast = false
                                }
                                Text(tr(lang, "copied"), fontSize = 11.sp, color = accent, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                            }
                            if (isOffline) {
                                AssistChip(onClick = {}, label = { Text(tr(lang, "offline_cache"), fontSize = 10.sp) })
                            }
                        }

                        if (settings.mode == "advanced" && settings.currencies.size >= 2) {
                            val b = settings.currencies[0]
                            val t = settings.currencies[1]
                            val hasCrypto = isCrypto(b) || isCrypto(t)
                            val rawSrc = if (hasCrypto) settings.cryptoSource else settings.fiatSource
                            val effInfo = getProviderInfo(chartSourceOverride ?: effectiveChartSource(rawSrc, hasCrypto))

                            HistoryChartCard(
                                baseCode = b,
                                targetCode = t,
                                currencyCount = settings.currencies.size,
                                providerInfo = effInfo,
                                period = settings.chartPeriod,
                                customStart = settings.chartCustomStart,
                                customEnd = settings.chartCustomEnd,
                                dateFormat = settings.dateFormat,
                                timeFormat = settings.timeFormat,
                                history = history,
                                probingChart = probingChart,
                                probeOptions = probeOptions,
                                chartFallbackMode = settings.chartFallbackMode,
                                decimals = settings.decimals,
                                lang = lang,
                                accentColor = accent,
                                isGlass = isGlass,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                onPeriodSelected = { p ->
                                    val next = settings.copy(chartPeriod = p)
                                    persist(next)
                                    refreshHistory(next)
                                },
                                onCustomDatesApplied = { sIso, eIso ->
                                    val next = settings.copy(chartCustomStart = sIso, chartCustomEnd = eIso)
                                    persist(next)
                                    refreshHistory(next)
                                },
                                onApplyProbedSource = { chosenId, pts ->
                                    chartSourceOverride = chosenId
                                    history = pts
                                    probeOptions = emptyList()
                                },
                            )
                        }
                    }
                }

                // Searchable currency selector modal
                pickerColumnIdx?.let { colIdx ->
                    val targetCat = if (isCrypto(settings.currencies[colIdx])) "crypto" else "fiat"
                    var query by remember { mutableStateOf("") }
                    val items = remember(query, targetCat) { searchCurrencies(query, targetCat) }
                    Dialog(onDismissRequest = { pickerColumnIdx = null }) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (darkPalette) Color(0xFF14161D) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    placeholder = { Text(tr(lang, "search_currency")) },
                                    leadingIcon = { Icon(Icons.Default.Search, null) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
                                    items(items, key = { it.code }) { opt ->
                                        val name = if (lang == "pt_BR") opt.namePt else opt.nameEn
                                        ListItem(
                                            leadingContent = { Text(opt.flag, fontSize = 20.sp) },
                                            headlineContent = { Text("${opt.code} — $name", fontWeight = FontWeight.Medium) },
                                            modifier = Modifier.clickable {
                                                val newList = settings.currencies.toMutableList().apply { set(colIdx, opt.code) }
                                                val newMode = if (settings.mode == "advanced" && newList.size == 2 && newList[0] == newList[1]) {
                                                    "simple"
                                                } else settings.mode
                                                val next = settings.copy(
                                                    currencies = newList,
                                                    columnScales = settings.columnScales - colIdx,
                                                    mode = newMode,
                                                )
                                                pickerColumnIdx = null
                                                persist(next)
                                                recalculate(next)
                                                refresh(next)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Error dialog
                errorMsg?.let { msg ->
                    var replyEmail by remember { mutableStateOf("") }
                    AlertDialog(
                        onDismissRequest = { errorMsg = null },
                        title = { Text("${tr(lang, "error_title")} (${errorCode ?: "CC-ERR"})") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(msg)
                                OutlinedTextField(
                                    value = replyEmail,
                                    onValueChange = { replyEmail = it },
                                    label = { Text(tr(lang, "reply_hint")) },
                                    singleLine = true,
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    val cleanReply = replyEmail.replace(Regex("[\r\n]"), "").trim().take(120)
                                    val body = "App: CoinCalc v0.5.1 (Android Kotlin)\n" +
                                        (if (cleanReply.isNotEmpty()) "Resposta: $cleanReply\n" else "") +
                                        "Código: ${errorCode ?: "-"}\nErro: $msg\n\nLog:\n${SessionLogger.recent()}"
                                    val uri = Uri.parse(
                                        "mailto:36236888+TebaldiMaster@users.noreply.github.com?subject=${Uri.encode("[CoinCalc v0.5.1] ${errorCode ?: "ERR"}")}&body=${Uri.encode(body)}",
                                    )
                                    ctx.startActivity(Intent(Intent.ACTION_SENDTO, uri))
                                    errorMsg = null
                                },
                            ) { Text(tr(lang, "report_error")) }
                        },
                        dismissButton = { TextButton(onClick = { errorMsg = null }) { Text("OK") } },
                    )
                }

                // Startup Update Available popup
                showUpdatePopup?.let { upd ->
                    val summary = upd.summary.ifEmpty { tr(lang, "update_summary_fallback") }
                    AlertDialog(
                        onDismissRequest = { showUpdatePopup = null },
                        title = { Text(tr(lang, "update_popup_title")) },
                        text = { Text("${tr(lang, "update_popup_body")} v0.5.1 → ${upd.latestVersion}\n\n$summary") },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showUpdatePopup = null
                                    startApkUpdateInstall(upd)
                                },
                            ) { Text(tr(lang, "update_now")) }
                        },
                        dismissButton = {
                            Row {
                                TextButton(
                                    onClick = {
                                        persist(settings.copy(dismissedUpdateVersion = upd.latestVersion))
                                        showUpdatePopup = null
                                    },
                                ) { Text(tr(lang, "update_cancel")) }
                                TextButton(
                                    onClick = {
                                        persist(settings.copy(dismissedUpdateVersion = ""))
                                        showUpdatePopup = null
                                    },
                                ) { Text(tr(lang, "update_remind_later")) }
                            }
                        },
                    )
                }

                // Auto-update failure popup
                showAutoUpdateFailPopup?.let { (upd, errDetail) ->
                    AlertDialog(
                        onDismissRequest = { showAutoUpdateFailPopup = null },
                        title = { Text("${tr(lang, "update_auto_failed_title")} (${upd.latestVersion})") },
                        text = { Text("${tr(lang, "update_auto_failed_body")}\n\n$errDetail") },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showAutoUpdateFailPopup = null
                                    startApkUpdateInstall(upd)
                                },
                            ) { Text(tr(lang, "update_retry")) }
                        },
                        dismissButton = {
                            Row {
                                TextButton(
                                    onClick = {
                                        showAutoUpdateFailPopup = null
                                        errorCode = "CC-NET-001"
                                        errorMsg = "${tr(lang, "update_auto_failed_title")}: $errDetail"
                                    },
                                ) { Text(tr(lang, "report_error")) }
                                TextButton(onClick = { showAutoUpdateFailPopup = null }) { Text("OK") }
                            }
                        },
                    )
                }

                // First-time guided Unknown App Sources permission dialog on Android
                showInstallPermDialog?.let { upd ->
                    AlertDialog(
                        onDismissRequest = { showInstallPermDialog = null },
                        title = { Text(tr(lang, "update_perm_title")) },
                        text = { Text(tr(lang, "update_perm_body")) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showInstallPermDialog = null
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                            Uri.parse("package:${ctx.packageName}"),
                                        )
                                        ctx.startActivity(intent)
                                    }
                                },
                            ) { Text(tr(lang, "update_perm_btn")) }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showInstallPermDialog = null
                                    val u = upd.releaseUrl.ifEmpty { "https://github.com/TebaldiMaster/CoinCalc/releases/latest" }
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
                                },
                            ) { Text(tr(lang, "update_open_release")) }
                        },
                    )
                }

                // Full Settings dialog (Geral, Aparência, Ajuda)
                if (showSettings) {
                    SettingsScreenDialog(
                        settings = settings,
                        pendingUpdate = pendingUpdate,
                        autoUpdateError = autoUpdateErrorMsg,
                        onUpdateSettings = { next ->
                            val needRefresh = next.fiatSource != settings.fiatSource ||
                                next.cryptoSource != settings.cryptoSource ||
                                next.autoFallbackSource != settings.autoFallbackSource
                            val needHistory = next.mode != settings.mode ||
                                next.chartPeriod != settings.chartPeriod ||
                                next.chartFallbackMode != settings.chartFallbackMode
                            persist(next)
                            recalculate(next)
                            if (needRefresh) refresh(next)
                            else if (needHistory) refreshHistory(next)
                        },
                        onTriggerUpdate = { upd -> startApkUpdateInstall(upd) },
                        onClose = { showSettings = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun CalculatorKeypadCard(
    cardBg: Color,
    cardBorder: Color,
    accent: Color,
    fgColor: Color,
    collapseLabel: String,
    onKey: (String) -> Unit,
    onCollapse: () -> Unit,
) {
    val rows = listOf(
        listOf("C", "(", ")", "⌫"),
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "−"),
        listOf("0", ".", "=", "+"),
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        contentColor = fgColor,
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { r ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    r.forEach { k ->
                        val isEq = k == "="
                        FilledTonalButton(
                            onClick = { onKey(k) },
                            colors = if (isEq) {
                                ButtonDefaults.filledTonalButtonColors(containerColor = accent, contentColor = Color.White)
                            } else {
                                ButtonDefaults.filledTonalButtonColors()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(46.dp),
                        ) {
                            Text(k, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = onCollapse,
                border = BorderStroke(1.dp, cardBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(40.dp),
            ) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = collapseLabel, tint = fgColor)
                Spacer(Modifier.width(6.dp))
                Text(collapseLabel, color = fgColor, fontWeight = FontWeight.Medium)
            }
        }
    }
}
