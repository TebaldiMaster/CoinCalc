@file:Suppress("DEPRECATION")

package com.tebaldi.coincalc.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextInputService
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    LaunchedEffect(Unit) {
        SessionLogger.init(ctx, settings.persistLogs, settings.deleteLogsAfter7Days)
    }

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
            val values = remember {
                mutableStateListOf<String>().apply {
                    repeat(settings.currencies.size) { i ->
                        add(if (i == 0) settings.lastAmount else "")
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
            var showHelpPopup by remember { mutableStateOf(false) }
            var showSettings by remember { mutableStateOf(false) }
            var pickerColumnIdx by remember { mutableStateOf<Int?>(null) }
            var errorCode by remember { mutableStateOf<String?>(null) }
            var errorMsg by remember { mutableStateOf<String?>(null) }
            var errorIsCrash by remember { mutableStateOf(false) }
            var errorExtraLogs by remember { mutableStateOf("") }
            var lastAddedFiat by remember { mutableStateOf<String?>(null) }
            var userSelectedChartPeriod by remember { mutableStateOf(false) }
            var pendingBottomChartSrc by remember { mutableStateOf<String?>(null) }
            var costHelp by remember { mutableStateOf<String?>(null) }
            var about by remember { mutableStateOf(false) }
            var scrollToChart by remember { mutableStateOf(false) }
            var requestId by remember { mutableIntStateOf(0) }
            var historyId by remember { mutableIntStateOf(0) }
            var feeBase by remember { mutableStateOf("") }
            var showCompactSourcesDialog by remember { mutableStateOf(false) }
            val scrollState = rememberScrollState()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(Unit) {
                SessionLogger.consumePendingCrash(ctx)?.let { crash ->
                    errorCode = crash.optString("code", "CC-CRASH-001")
                    errorIsCrash = true
                    val exc = crash.optString("exception", "")
                    val tb = crash.optString("traceback", "")
                    val lg = crash.optString("logs", "")
                    errorExtraLogs = listOf(exc, tb, lg).filter { it.isNotBlank() }.joinToString("\n\n")
                    errorMsg = tr(settings.language, "crash_dialog_body")
                }
            }

            fun showBottomToast(message: String) {
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
                }
            }

            fun getChartColorForCol(idx: Int): Long {
                settings.chartLineColors[idx]?.let { saved ->
                    if (kChartColorPresets.any { it.second == saved }) return saved
                }
                val taken = (1 until settings.currencies.size)
                    .filter { it != idx }
                    .mapNotNull { settings.chartLineColors[it] }
                    .toMutableSet()
                if (idx != 1 && 1 < settings.currencies.size && !settings.chartLineColors.containsKey(1)) {
                    taken.add(kChartColorPresets.first().second)
                }
                val fallback = kChartColorPresets.firstOrNull { it.second !in taken }?.second
                    ?: kChartColorPresets[(idx - 1).coerceAtLeast(0) % kChartColorPresets.size].second
                return fallback
            }

            fun colorLabelKey(col: Long): String = when (col) {
                0xFF3584E4L -> "color_blue"
                0xFF2EC27EL -> "color_emerald"
                0xFF9141ACL -> "color_purple"
                0xFFE66100L -> "color_orange"
                0xFFE01B24L -> "color_red"
                0xFFD14D72L -> "color_pink"
                0xFF38BDF8L -> "color_teal"
                0xFF2E3440L -> "color_graphite"
                0xFFCBD5E1L -> "color_light_gray"
                else -> "color_white"
            }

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

            fun recalculate(curSettings: AndroidAppSettings = settings, rMap: Map<String, Double> = rates, edited: Int = 0) {
                val codes = curSettings.currencies
                while (values.size > codes.size) values.removeAt(values.lastIndex)
                while (values.size < codes.size) values.add("")
                val base = codes.first()
                fun scale(i: Int) = getScaleFactor(codes[i], curSettings.columnScales[i])
                fun factor(i: Int): Double? {
                    val code = codes[i]
                    val raw = getPairRate(base, code, rMap)
                    if (curSettings.paying) return cardQuote(base, code, raw, curSettings.cards[code].orEmpty())?.factor
                    if (curSettings.useWise() && feeBase == base && !isCrypto(base) && !isCrypto(code))
                        return effectiveRates[code]?.takeIf { it > 0 } ?: raw
                    return raw
                }
                val value = MathEvaluator.evaluate(values[edited])?.times(scale(edited))
                val amount = if (edited == 0 || value == null) value else {
                    val ratio = factor(edited)?.takeIf { it > 0 } ?: return
                    value / ratio
                }
                if (edited != 0) values[0] = amount?.let { MathEvaluator.formatAmount(it / scale(0), curSettings.decimals) }.orEmpty()
                for (i in 1 until codes.size) {
                    if (i == edited) continue
                    val r = factor(i)
                    values[i] = when {
                        amount == null -> ""
                        r == null -> "—"
                        else -> MathEvaluator.formatAmount(amount * r / scale(i), curSettings.decimals)
                    }
                }
            }

            fun refreshHistory(curSettings: AndroidAppSettings = settings) {
                val id = ++historyId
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
                val baseSrc = if (curSettings.chartSourceSync == "manual" && curSettings.chartSource.isNotEmpty()) {
                    effectiveChartSource(curSettings.chartSource, hasCrypto)
                } else {
                    effectiveChartSource(rawSrc, hasCrypto)
                }
                val src = chartSourceOverride ?: baseSrc
                val manualMode = curSettings.chartFallbackMode != "auto"
                val info = getProviderInfo(src)
                val periodChangedByUser = userSelectedChartPeriod
                userSelectedChartPeriod = false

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
                            if (id != historyId) return@launch
                            probingChart = false
                            probeOptions = opts
                            return@launch
                        }
                        var lastErr: String? = null
                        val pts = runCatching {
                            fetchHistory(src, base, target, curSettings.chartPeriod, curSettings.chartCustomStart, curSettings.chartCustomEnd)
                        }.onFailure { lastErr = it.message }.getOrNull()
                        if (id != historyId) return@launch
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
                        if (id != historyId) return@launch
                        probingChart = false
                        probeOptions = opts
                        if (opts.isEmpty() && lastErr != null) {
                            SessionLogger.log("HIST_ERR", "source=$src pair=$base->$target err=$lastErr")
                        }
                        return@launch
                    }

                    val cascade = resolveChartCascade(
                        preferredSource = src,
                        requestedPeriod = curSettings.chartPeriod,
                        hasCrypto = hasCrypto,
                        base = base,
                        target = target,
                        customStart = curSettings.chartCustomStart,
                        customEnd = curSettings.chartCustomEnd,
                        userSelectedPeriod = periodChangedByUser,
                    )
                    if (id != historyId) return@launch
                    if (cascade.points.size >= 2) {
                        history = cascade.points
                        probingChart = false
                        probeOptions = emptyList()
                        if (cascade.usedSource != src) {
                            chartSourceOverride = cascade.usedSource
                        }
                        if (cascade.resolvedPeriod != curSettings.chartPeriod) {
                            persist(settings.copy(chartPeriod = cascade.resolvedPeriod))
                        }
                        return@launch
                    }
                    history = emptyList()
                    errorCode = "CC-HIST-002"
                    errorIsCrash = false
                    errorExtraLogs = ""
                    errorMsg = "${tr(lang, "chart_error_summary")}\n${cascade.errorDetail ?: "No data for $base->$target"}"
                    SessionLogger.log("HIST_ERR", "source=$src pair=$base->$target err=${cascade.errorDetail}")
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
                val id = ++requestId
                if (curSettings.fiatSource != "wise" || !curSettings.useWise() || feeBase != curSettings.currencies.first()) {
                    feeBase = ""
                    effectiveRates = emptyMap()
                    wiseFees = emptyMap()
                }
                scope.launch {
                    loading = true
                    SessionLogger.log("FETCH", "fiat=${curSettings.fiatSource} crypto=${curSettings.cryptoSource}")
                    try {
                        val active = 0
                        val base = curSettings.currencies[active]
                        val amt = (MathEvaluator.evaluate(values.getOrNull(active) ?: "1000") ?: 1000.0) *
                            getScaleFactor(base, curSettings.columnScales[active])
                        val res = fetchCombinedRates(
                            curSettings.fiatSource,
                            curSettings.cryptoSource,
                            curSettings.currencies,
                            base,
                            amt,
                            curSettings.useWise(),
                            curSettings.autoFallbackSource,
                        )
                        if (id != requestId) return@launch
                        var updatedSettings = settings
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
                        feeBase = base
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
                        if (id != requestId) return@launch
                        SessionLogger.log("FETCH_ERR", e.message ?: "Network failure")
                        isOffline = true
                        errorCode = "CC-NET-001"
                        errorMsg = e.message ?: "Falha de conexão"
                    } finally {
                        if (id == requestId) { loading = false; refreshHistory() }
                    }
                }
            }

            fun switchMode(next: AndroidAppSettings) {
                feeBase = ""
                effectiveRates = emptyMap()
                wiseFees = emptyMap()
                persist(next)
                recalculate(next)
                refresh(next)
            }

            LaunchedEffect(settings.lastAmount, settings.useWise()) {
                if (settings.useWise() && settings.lastAmount.isNotBlank()) {
                    kotlinx.coroutines.delay(500)
                    refresh()
                }
            }

            var confirmExperimental by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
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
                    val upd = checkLatestGitHubRelease(ANDROID_APP_VERSION, settings.updateChannel)
                    if (upd.status == "update_available") {
                        pendingUpdate = upd
                        if (settings.autoUpdate && !upd.experimental && upd.alternate == null) {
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
                recalculate(edited = active)
                persist(settings.copy(lastAmount = values.first()))
            }

            fun formatCurrencyButton(cur: CurrencyInfo): String {
                val name = if (lang == "pt_BR") cur.namePt else cur.nameEn
                return when (settings.currencyDisplayMode) {
                    "code" -> cur.code
                    "name" -> name
                    else -> "${cur.code} — $name"
                }
            }

            @Composable
            fun CurrencyCardBlock(idx: Int, code: String, modifier: Modifier = Modifier) {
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
                    modifier = modifier,
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val role = if (settings.paying == (idx == 0)) "target_cc" else "origin_cc"
                        Text(tr(lang, role) + if (idx == 0) "" else " $idx", fontWeight = FontWeight.SemiBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = !isCrypto(code),
                                onClick = {
                                    if (isCrypto(code)) {
                                        val replacement = pickCalculableFiat(settings.currencies.toSet(), rates)
                                        val newList = settings.currencies.toMutableList().apply { set(idx, replacement) }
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
                                        val taken = settings.currencies.filterIndexed { i, _ -> i != idx }.toSet()
                                        val cryptoCode = listOf("BTC", "ETH", "SOL", "ADA").firstOrNull { it !in taken } ?: "BTC"
                                        val newList = settings.currencies.toMutableList().apply { set(idx, cryptoCode) }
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
                                        val newActive = 0
                                        values.removeAt(idx)
                                        val nextColors = settings.chartLineColors
                                            .filterKeys { it != idx }
                                            .mapKeys { (k, _) -> if (k > idx) k - 1 else k }.filterKeys { it > 0 }
                                        val next = settings.copy(
                                            currencies = newList,
                                            activeColumn = newActive,
                                            chartLineColors = nextColors,
                                            lastAmount = values.first(),
                                            columnScales = settings.columnScales.filterKeys { it != idx }.mapKeys { if (it.key > idx) it.key - 1 else it.key },
                                        )
                                        persist(next)
                                        recalculate(next)
                                        refresh(next)
                                    },
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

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
                                        persist(settings.copy(activeColumn = idx))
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
                                        recalculate(edited = idx)
                                        persist(settings.copy(activeColumn = idx, lastAmount = values.first()))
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

                        val base = settings.currencies.first()
                        val amount = MathEvaluator.evaluate(values.first())?.times(getScaleFactor(base,settings.columnScales[0]))
                        if (idx > 0 && settings.paying && base in markets && code in markets) {
                            PaymentEditor(settings, code) { next -> persist(next); recalculate(next) }
                        }
                        if (idx > 0 && (settings.paying || settings.useWise()) && amount != null) {
                            val rate = getPairRate(base, code)
                            fun fmt(v: Double) = MathEvaluator.formatAmount(v, settings.decimals)
                            val lines = mutableListOf("${fmt(amount)} $base → $code")
                            var note = ""
                            if (settings.paying) {
                                val q = cardQuote(base, code, rate, settings.cards[code].orEmpty())
                                if (q == null) note = tr(lang, if (base in markets && code in markets) "card_missing" else "card_unavailable")
                                else {
                                    val gross = amount * q.rate
                                    fun cost(key: String, pct: Double?, n: Double) = tr(lang,key) + " · " +
                                        if (pct == null) tr(lang,"card_missing") else "$pct% · ${fmt(n * pct / 100)} $code"
                                    lines += q.provider
                                    lines += tr(lang, if (q.manual) "card_manual" else "card_reference") + " · ${q.rate} · ${fmt(gross)} $code"
                                    if (!q.manual) lines += "${settings.fiatSource} · $updatedAt"
                                    lines += cost("card_spread", q.spread, gross)
                                    lines += cost("card_tax", q.tax, gross * (1 + (q.spread ?: 0.0) / 100))
                                    note = tr(lang, if (q.partial) "card_partial" else "card_total") + " · ${fmt(amount * q.factor)} $code"
                                    lines += tr(lang,"card_updated")
                                }
                            } else if (!isCrypto(base) && !isCrypto(code)) {
                                val effective = effectiveRates[code]
                                if (feeBase == base && effective != null && rate != null && rate > 0) {
                                    val deduction = (1 - effective / rate).coerceAtLeast(0.0)
                                    val meta = getWiseTaxMeta(base, code, lang)
                                    note = "Wise · −${fmt(amount * deduction)} $base / −${fmt(amount * deduction * rate)} $code (${fmt(deduction * 100)}%)"
                                    if (wiseFees[code]?.send != amount) note = tr(lang,"card_total") + " · " + note
                                    lines += tr(lang,"wise_aggregate")
                                    lines += meta.localName
                                    lines += tr(lang,"card_net") + " · ${fmt(amount * effective)} $code"
                                } else {
                                    note = tr(lang,"card_partial")
                                    lines += tr(lang,"wise_costs")+" · "+tr(lang,"card_missing")
                                }
                            }
                            if (note.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text(note, fontSize = 12.sp, modifier = Modifier.weight(1f), color = accent)
                                    IconButton(onClick = { costHelp = (lines + note).joinToString("\n\n") }) {
                                        Icon(Icons.Default.HelpOutline, tr(lang,"card_costs"), tint = accent)
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            val neighborIdx = if (idx == 0) 1 else 0
                            val neighborCode = settings.currencies.getOrNull(neighborIdx)
                            val unitRate = if (settings.paying) {
                                val target = settings.currencies[if (idx == 0) 1 else idx]
                                cardQuote(base, target, getPairRate(base, target), settings.cards[target].orEmpty())?.rate?.let { if (idx == 0) it else 1 / it }
                            } else neighborCode?.let { getPairRate(code, it) }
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
                                    val raw = values.getOrNull(idx) ?: ""
                                    val evaluated = MathEvaluator.evaluate(raw)
                                    val toCopy = if (evaluated != null) MathEvaluator.formatAmount(evaluated, settings.decimals) else raw
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("value", toCopy))
                                    showBottomToast(tr(lang, "copied_result_toast"))
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = tr(lang, "copy_value"), modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    val raw = values.getOrNull(idx).orEmpty()
                                    val answer = MathEvaluator.evaluate(raw)?.let { MathEvaluator.formatAmount(it, settings.decimals) }
                                    val formulaTxt = if (answer != null) "$raw = $answer $code" else "$raw $code"
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("formula", formulaTxt))
                                    showBottomToast(tr(lang, "copied_formula_toast"))
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Text(
                                    text = "fx",
                                    fontFamily = FontFamily.Serif,
                                    fontStyle = FontStyle.Italic,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = fgColor,
                                )
                            }
                            IconButton(
                                onClick = {
                                    val activeCode = settings.currencies.first()
                                    val srcVal = values.first()
                                    val tgtVal = values.getOrNull(idx) ?: ""
                                    val pName = getProviderInfo(if (isCrypto(code)) settings.cryptoSource else settings.fiatSource).name
                                    val summary = "$srcVal $activeCode = $tgtVal $code ($pName)"
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("summary", summary))
                                    showBottomToast(tr(lang, "copied_summary_toast"))
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Default.CopyAll, contentDescription = tr(lang, "copy_formatted"), modifier = Modifier.size(16.dp))
                            }
                        }

                        if (settings.mode == "advanced" && idx >= 1) {
                            val currentColColor = getChartColorForCol(idx)
                            val takenColors = (1 until settings.currencies.size)
                                .filter { it != idx }
                                .map { getChartColorForCol(it) }
                                .toSet()
                            var colorMenuOpen by remember { mutableStateOf(false) }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = tr(lang, "chart_custom_color"),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.weight(1f))
                                Box {
                                    OutlinedButton(
                                        onClick = { colorMenuOpen = true },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, cardBorder),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(30.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(currentColColor)),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(tr(lang, colorLabelKey(currentColColor)), fontSize = 11.sp)
                                    }
                                    DropdownMenu(
                                        expanded = colorMenuOpen,
                                        onDismissRequest = { colorMenuOpen = false },
                                        containerColor = opaqueSurface,
                                        tonalElevation = 0.dp,
                                    ) {
                                        kChartColorPresets.forEach { (i18nKey, colHex) ->
                                            val isUsedElsewhere = colHex in takenColors
                                            DropdownMenuItem(
                                                enabled = !isUsedElsewhere,
                                                leadingIcon = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(colHex).copy(alpha = if (isUsedElsewhere) 0.35f else 1f)),
                                                    )
                                                },
                                                text = {
                                                    Text(
                                                        tr(lang, i18nKey),
                                                        color = if (isUsedElsewhere) fgColor.copy(alpha = 0.38f) else fgColor,
                                                    )
                                                },
                                                onClick = {
                                                    if (!isUsedElsewhere) {
                                                        colorMenuOpen = false
                                                        persist(settings.copy(chartLineColors = settings.chartLineColors + (idx to colHex)))
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            fun swapColumns(i: Int, j: Int) {
                val list = settings.currencies.toMutableList()
                val tmp = list[i]
                list[i] = list[j]
                list[j] = tmp
                val newScales = settings.columnScales.toMutableMap()
                val sa = newScales[i]
                val sb = newScales[j]
                if (sb != null) newScales[i] = sb else newScales.remove(i)
                if (sa != null) newScales[j] = sa else newScales.remove(j)
                val keptAmount = values.first()
                val next = settings.copy(
                    currencies = list,
                    columnScales = newScales,
                    activeColumn = i,
                    lastAmount = keptAmount,
                    chartLineColors = if (i == 0) settings.chartLineColors else settings.chartLineColors +
                        mapOf(i to getChartColorForCol(j), j to getChartColorForCol(i)),
                )
                persist(next)
                recalculate(next)
                refresh(next)
                refreshHistory(next)
            }

            val shortcutFocus = remember { FocusRequester() }
            LaunchedEffect(Unit) { shortcutFocus.requestFocus() }
            val cfg = LocalConfiguration.current
            val isCompactBar = cfg.screenWidthDp < 440
            val isLandscapeTwoCol = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE && cfg.screenWidthDp >= 480

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgBase)
                    .focusRequester(shortcutFocus)
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown && ev.isCtrlPressed) {
                            when (ev.key) {
                                Key.R -> { refresh(); true }
                                Key.G -> {
                                    val nextMode = if (settings.mode == "simple") "advanced" else "simple"
                                    val next = settings.copy(mode = nextMode)
                                    persist(next)
                                    refreshHistory(next)
                                    scrollToChart = nextMode == "advanced"
                                    true
                                }
                                Key.H -> { showHelpPopup = !showHelpPopup; true }
                                Key.S, Key.Comma -> { showSettings = !showSettings; true }
                                Key.Zero -> { persist(settings.copy(zoomPercent = 100)); true }
                                Key.Equals, Key.Plus -> {
                                    persist(settings.copy(zoomPercent = (settings.zoomPercent + 10).coerceAtMost(150)))
                                    true
                                }
                                Key.Minus -> {
                                    persist(settings.copy(zoomPercent = (settings.zoomPercent - 10).coerceAtLeast(70)))
                                    true
                                }
                                else -> false
                            }
                        } else false
                    }
                    .focusable()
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
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                                titleContentColor = fgColor,
                                actionIconContentColor = fgColor,
                            ),
                            title = {
                                if (isCompactBar) {
                                    OutlinedButton(
                                        onClick = { showCompactSourcesDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, cardBorder),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = cardBg),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    ) {
                                        Text(tr(lang, "sources_btn"), maxLines = 1, fontSize = 12.sp)
                                        Icon(Icons.Default.ArrowDropDown, null, modifier = Modifier.size(16.dp))
                                    }
                                } else {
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
                                            SelectorPair(listOf(tr(lang,"cat_fiat"), tr(lang,"cat_crypto")),
                                                if (settings.sourceView == "fiat") 0 else 1) {
                                                switchMode(settings.copy(sourceView = if (it == 0) "fiat" else "crypto"))
                                            }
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
                                        scrollToChart = nextMode == "advanced"
                                    },
                                ) {
                                    Icon(
                                        if (settings.mode == "advanced") Icons.Default.ShowChart else Icons.Default.Timeline,
                                        tr(lang, "show_charts"),
                                    )
                                }
                                IconButton(onClick = { showHelpPopup = true }) {
                                    Icon(
                                        Icons.Default.HelpOutline,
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
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {

                        Surface(shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, cardBorder),
                            color = cardBg, contentColor = fgColor) {
                            FlowRow(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                SelectorPair(listOf(tr(lang,"exchange_mode"), tr(lang,"pay_mode")),
                                    if (settings.paying) 1 else 0) {
                                    switchMode(settings.copy(paying = it == 1, activeColumn = 0))
                                }
                                if (!settings.paying && settings.sourceView == "fiat" && settings.fiatSource == "wise") {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable {
                                        switchMode(settings.copy(wiseWithTax = !settings.wiseWithTax))
                                    }.heightIn(min = 48.dp)) {
                                        Checkbox(checked = settings.wiseWithTax, onCheckedChange = {
                                            switchMode(settings.copy(wiseWithTax = it))
                                        })
                                        Text(tr(lang, "wise_costs"), fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        if (loading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

                        if (isLandscapeTwoCol) {
                            val pairs = settings.currencies.indices.chunked(2)
                            pairs.forEach { pair ->
                                val idxA = pair[0]
                                val idxB = pair.getOrNull(1)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    CurrencyCardBlock(idxA, settings.currencies[idxA], Modifier.weight(1f))
                                    if (idxB != null) {
                                        Box(modifier = Modifier.padding(top = 56.dp)) {
                                            IconButton(onClick = { swapColumns(idxA, idxB) }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Default.SwapHoriz, contentDescription = "Swap", tint = fgColor)
                                            }
                                        }
                                        CurrencyCardBlock(idxB, settings.currencies[idxB], Modifier.weight(1f))
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                                AnimatedVisibility(visible = showKeypad && (settings.activeColumn == idxA || settings.activeColumn == idxB)) {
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
                            }
                        } else {
                            settings.currencies.forEachIndexed { idx, code ->
                                CurrencyCardBlock(idx, code, Modifier.fillMaxWidth())

                                AnimatedVisibility(visible = showKeypad && settings.activeColumn == idx) {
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
                                            onClick = { swapColumns(idx, idx + 1) },
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Icon(Icons.Default.SwapVert, contentDescription = "Swap", tint = fgColor)
                                        }
                                    }
                                }
                            }
                        }

                        if (settings.currencies.size < 4) {
                            OutlinedButton(
                                onClick = {
                                    val nextFiat = pickCalculableFiat(settings.currencies.toSet())
                                    lastAddedFiat = nextFiat
                                    val newIdx = settings.currencies.size
                                    val nextColor = getChartColorForCol(newIdx)
                                    val next = settings.copy(
                                        currencies = settings.currencies + nextFiat,
                                        chartLineColors = settings.chartLineColors + (newIdx to nextColor),
                                    )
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
                            if (isOffline) {
                                AssistChip(onClick = {}, label = { Text(tr(lang, "offline_cache"), fontSize = 10.sp) })
                            }
                        }

                        if (settings.mode == "advanced" && settings.currencies.size >= 2) {
                            val b = settings.currencies[0]
                            val t = settings.currencies[1]
                            val hasCrypto = isCrypto(b) || isCrypto(t)
                            val rawSrc = if (hasCrypto) settings.cryptoSource else settings.fiatSource
                            val effSrc = chartSourceOverride ?: if (settings.chartSourceSync == "manual" && settings.chartSource.isNotEmpty()) {
                                effectiveChartSource(settings.chartSource, hasCrypto)
                            } else {
                                effectiveChartSource(rawSrc, hasCrypto)
                            }
                            val effInfo = getProviderInfo(effSrc)
                            val chartColor = Color(getChartColorForCol(1))

                            // Wait for the actual card and the scroll viewport to finish layout.
                            // A second measurement follows when the history replaces the loading view.
                            var chartHeight by remember { mutableIntStateOf(0) }
                            LaunchedEffect(scrollToChart, chartHeight, scrollState.maxValue, history.size) {
                                if (scrollToChart && chartHeight > 0) {
                                    withFrameNanos { }
                                    scrollState.scrollTo(scrollState.maxValue)
                                    if (history.size > 1 || settings.currencies.size > 2 || probeOptions.isNotEmpty()) {
                                        scrollToChart = false
                                    }
                                }
                            }
                            LaunchedEffect(scrollToChart) {
                                if (scrollToChart) {
                                    scrollState.interactionSource.interactions.collect {
                                        if (it is androidx.compose.foundation.interaction.DragInteraction.Start) scrollToChart = false
                                    }
                                }
                            }
                            Box(Modifier.fillMaxWidth().onSizeChanged { chartHeight = it.height }) {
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
                                accentColor = chartColor,
                                isGlass = isGlass,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                hasCryptoPair = hasCrypto,
                                onPeriodSelected = { p ->
                                    userSelectedChartPeriod = true
                                    val next = settings.copy(chartPeriod = p)
                                    persist(next)
                                    refreshHistory(next)
                                },
                                onCustomDatesApplied = { sIso, eIso ->
                                    userSelectedChartPeriod = true
                                    val next = settings.copy(chartCustomStart = sIso, chartCustomEnd = eIso)
                                    persist(next)
                                    refreshHistory(next)
                                },
                                onApplyProbedSource = { chosenId, pts ->
                                    chartSourceOverride = chosenId
                                    history = pts
                                    probeOptions = emptyList()
                                },
                                onBottomSourceSelected = { chosenId ->
                                    if (!settings.chartSyncPrompted && settings.chartFallbackMode != "auto") {
                                        pendingBottomChartSrc = chosenId
                                    } else {
                                        val isCry = hasCrypto
                                        chartSourceOverride = chosenId
                                        val next = if (settings.chartSourceSync == "auto") {
                                            if (isCry) settings.copy(cryptoSource = chosenId) else settings.copy(fiatSource = chosenId)
                                        } else {
                                            settings.copy(chartSource = chosenId)
                                        }
                                        persist(next)
                                        if (settings.chartSourceSync == "auto") refresh(next) else refreshHistory(next)
                                    }
                                },
                            )
                            }
                        }
                    }
                }

                // Searchable currency selector modal (dims duplicates already present in other columns)
                pickerColumnIdx?.let { colIdx ->
                    val targetCat = if (isCrypto(settings.currencies[colIdx])) "crypto" else "fiat"
                    val takenByOthers = remember(colIdx, settings.currencies) {
                        settings.currencies.filterIndexed { i, _ -> i != colIdx }.toSet()
                    }
                    var query by remember { mutableStateOf("") }
                    val items = remember(query, targetCat) { searchCurrencies(query, targetCat) }
                    Dialog(onDismissRequest = { pickerColumnIdx = null }) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = opaqueSurface,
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
                                        val isTaken = opt.code in takenByOthers
                                        val name = if (lang == "pt_BR") opt.namePt else opt.nameEn
                                        ListItem(
                                            leadingContent = { Text(opt.flag, fontSize = 20.sp) },
                                            headlineContent = { Text("${opt.code} — $name", fontWeight = FontWeight.Medium) },
                                            modifier = Modifier
                                                .alpha(if (isTaken) 0.38f else 1f)
                                                .let { mod ->
                                                    if (isTaken) mod else mod.clickable {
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
                                                    }
                                                },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Compact sources pop-up when portrait width is narrow
                if (showCompactSourcesDialog) {
                    var srcDropOpen by remember { mutableStateOf(false) }
                    val list = if (settings.sourceView == "fiat") kFiatProviders else kCryptoProviders
                    val curId = if (settings.sourceView == "fiat") settings.fiatSource else settings.cryptoSource
                    AlertDialog(
                        onDismissRequest = { showCompactSourcesDialog = false },
                        containerColor = opaqueSurface,
                        title = { Text(tr(lang, "sources_popup_title")) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SelectorPair(listOf(tr(lang,"cat_fiat"), tr(lang,"cat_crypto")),
                                    if (settings.sourceView == "fiat") 0 else 1) {
                                    switchMode(settings.copy(sourceView = if (it == 0) "fiat" else "crypto"))
                                }
                                Text(tr(lang, "source"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { srcDropOpen = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(list.firstOrNull { it.id == curId }?.name ?: curId, modifier = Modifier.weight(1f))
                                        Icon(Icons.Default.ArrowDropDown, null)
                                    }
                                    DropdownMenu(
                                        expanded = srcDropOpen,
                                        onDismissRequest = { srcDropOpen = false },
                                        containerColor = opaqueSurface,
                                        tonalElevation = 0.dp,
                                    ) {
                                        list.forEach { p ->
                                            DropdownMenuItem(
                                                text = { Text(p.name) },
                                                onClick = {
                                                    srcDropOpen = false
                                                    val next = if (settings.sourceView == "fiat") {
                                                        settings.copy(fiatSource = p.id)
                                                    } else {
                                                        settings.copy(cryptoSource = p.id)
                                                    }
                                                    chartSourceOverride = null
                                                    persist(next)
                                                    refresh(next)
                                                    showCompactSourcesDialog = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showCompactSourcesDialog = false }) { Text("OK") }
                        },
                    )
                }

                // Chart / Quotes sync prompt
                pendingBottomChartSrc?.let { chosenSrc ->
                    AlertDialog(
                        onDismissRequest = { pendingBottomChartSrc = null },
                        containerColor = opaqueSurface,
                        title = { Text(tr(lang, "chart_sync_prompt_title")) },
                        text = { Text(tr(lang, "chart_sync_prompt_body")) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    pendingBottomChartSrc = null
                                    val isCry = isCrypto(settings.currencies[0]) || isCrypto(settings.currencies[1])
                                    chartSourceOverride = chosenSrc
                                    val baseNext = settings.copy(chartSyncPrompted = true, chartSourceSync = "auto")
                                    val next = if (isCry) baseNext.copy(cryptoSource = chosenSrc) else baseNext.copy(fiatSource = chosenSrc)
                                    persist(next)
                                    refresh(next)
                                },
                            ) { Text(tr(lang, "chart_sync_yes")) }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    pendingBottomChartSrc = null
                                    chartSourceOverride = chosenSrc
                                    val next = settings.copy(
                                        chartSyncPrompted = true,
                                        chartSourceSync = "manual",
                                        chartSource = chosenSrc,
                                    )
                                    persist(next)
                                    refreshHistory(next)
                                },
                            ) { Text(tr(lang, "chart_sync_no")) }
                        },
                    )
                }

                // Help modal pop-up with collapsible Shortcuts
                if (showHelpPopup) {
                    var shortcutsOpen by remember { mutableStateOf(false) }
                    AlertDialog(
                        onDismissRequest = { showHelpPopup = false },
                        containerColor = opaqueSurface,
                        title = { Text(tr(lang, "help_tooltip")) },
                        text = {
                            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { showHelpPopup = false; about = true }, modifier = Modifier.fillMaxWidth()) {
                                    Text(tr(lang, "about"))
                                }
                                OutlinedButton(
                                    onClick = { shortcutsOpen = !shortcutsOpen },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(tr(lang, "shortcuts"), modifier = Modifier.weight(1f))
                                    Icon(
                                        if (shortcutsOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                    )
                                }
                                if (shortcutsOpen) {
                                    Text(tr(lang, "physical_keyboard"), style = MaterialTheme.typography.bodySmall)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = cardBg,
                                        border = BorderStroke(1.dp, cardBorder),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                "Ctrl+R • Ctrl+G • Ctrl+H • Ctrl+0 • Ctrl+S / Ctrl+, • Ctrl++ / Ctrl+-",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accent,
                                            )
                                            Text(
                                                tr(lang, "shortcuts_mobile_note"),
                                                fontSize = 12.sp,
                                                color = fgColor.copy(alpha = 0.85f),
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showHelpPopup = false }) { Text("OK") }
                        },
                    )
                }

                if (about) AppAbout(lang) { about = false }
                costHelp?.let { description ->
                    AlertDialog(onDismissRequest = { costHelp = null }, containerColor = opaqueSurface,
                        title = { Text(tr(lang, "card_costs")) },
                        text = { Text(description, Modifier.verticalScroll(rememberScrollState())) },
                        confirmButton = { TextButton(onClick = { costHelp = null }) { Text("OK") } })
                }

                // Error & Crash Recovery Dialog (Formspree + External GitHub Issue + Nested Failure Prompt)
                errorMsg?.let { msg ->
                    val errCode = errorCode ?: "CC-ERR"
                    var replyEmail by remember { mutableStateOf("") }
                    var contextMsg by remember { mutableStateOf("") }
                    var showContextInput by remember { mutableStateOf(false) }
                    var sendingReport by remember { mutableStateOf(false) }
                    var showFailIssuePrompt by remember { mutableStateOf(false) }

                    fun buildCurrentReportBody(): String {
                        val activeSrc = if (settings.sourceView == "crypto") settings.cryptoSource else settings.fiatSource
                        val summary = if (errorIsCrash) tr(lang, "crash_dialog_title") else msg.lineSequence().firstOrNull().orEmpty()
                        val fullDetails = listOf(msg, errorExtraLogs).filter { it.isNotBlank() }.joinToString("\n\n")
                        return buildErrorReportBody(
                            code = errCode,
                            summary = summary,
                            details = fullDetails,
                            source = activeSrc,
                            currencies = settings.currencies.joinToString(", "),
                            userContext = contextMsg,
                            replyEmail = replyEmail,
                        )
                    }

                    AlertDialog(
                        onDismissRequest = { if (!sendingReport) errorMsg = null },
                        containerColor = opaqueSurface,
                        title = {
                            Text(
                                if (errorIsCrash) "${tr(lang, "crash_dialog_title")} ($errCode)"
                                else "${tr(lang, "error_title")} ($errCode)",
                            )
                        },
                        text = {
                            Column(
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(msg)
                                OutlinedTextField(
                                    value = replyEmail,
                                    onValueChange = { replyEmail = it },
                                    label = { Text(tr(lang, "reply_hint")) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                TextButton(
                                    onClick = { showContextInput = !showContextInput },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                ) {
                                    Icon(
                                        if (showContextInput) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr(lang, "error_write_context"), fontSize = 12.sp)
                                }
                                AnimatedVisibility(visible = showContextInput) {
                                    OutlinedTextField(
                                        value = contextMsg,
                                        onValueChange = { contextMsg = it },
                                        placeholder = { Text(tr(lang, "error_context_placeholder")) },
                                        minLines = 3,
                                        maxLines = 5,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                TextButton(
                                    enabled = !sendingReport,
                                    onClick = { errorMsg = null },
                                ) { Text("OK") }
                                OutlinedButton(
                                    enabled = !sendingReport,
                                    onClick = {
                                        val subj = errorSubjectLine(errCode)
                                        val body = buildCurrentReportBody()
                                        openExternalGithubIssue(ctx, subj, body, "report bug")
                                        errorMsg = null
                                    },
                                ) { Text(tr(lang, "error_open_github_issue"), fontSize = 12.sp) }
                                Button(
                                    enabled = !sendingReport,
                                    onClick = {
                                        sendingReport = true
                                        val subj = errorSubjectLine(errCode)
                                        val body = buildCurrentReportBody()
                                        scope.launch {
                                            val (ok, _) = sendFormspreeReport(
                                                reportType = "Bug / Error",
                                                subject = subj,
                                                messageBody = body,
                                                replyEmail = replyEmail,
                                            )
                                            sendingReport = false
                                            if (ok) {
                                                errorMsg = null
                                                showBottomToast(tr(lang, "feedback_sent"))
                                            } else {
                                                showFailIssuePrompt = true
                                            }
                                        }
                                    },
                                ) {
                                    Text(
                                        if (sendingReport) tr(lang, "feedback_sending")
                                        else tr(lang, "error_send_report"),
                                    )
                                }
                            }
                        },
                    )

                    if (showFailIssuePrompt) {
                        AlertDialog(
                            onDismissRequest = {
                                showFailIssuePrompt = false
                                errorMsg = null
                            },
                            containerColor = opaqueSurface,
                            title = { Text(tr(lang, "error_title")) },
                            text = { Text(tr(lang, "feedback_send_failed_body")) },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        val subj = errorSubjectLine(errCode)
                                        openExternalGithubIssue(ctx, subj, buildCurrentReportBody(), "report bug")
                                        showFailIssuePrompt = false
                                        errorMsg = null
                                    },
                                ) { Text(tr(lang, "yes_btn")) }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        showFailIssuePrompt = false
                                        errorMsg = null
                                    },
                                ) { Text(tr(lang, "update_cancel")) }
                            },
                        )
                    }
                }

                // Startup Update Available popup (formatted diff preview + collapsible "Ver tudo", adaptive actions, NO Warnings)
                confirmExperimental?.let { release ->
                    AlertDialog(onDismissRequest = { confirmExperimental = null },
                        title = { Text(release.latestVersion) }, text = { Text(tr(lang, "channel_warn")) },
                        confirmButton = { TextButton(onClick = { confirmExperimental = null; startApkUpdateInstall(release) }) {
                            Text(tr(lang, "update_now"))
                        } }, dismissButton = { TextButton(onClick = { confirmExperimental = null }) {
                            Text(tr(lang, "update_cancel"))
                        } })
                }
                showUpdatePopup?.let { upd ->
                    val fullDiff = remember(upd.latestVersion, lang) {
                        extractVersionDiffMarkdown(trChangelogText(lang), ANDROID_APP_VERSION, upd.latestVersion, upd.summary)
                    }
                    val (previewMd, cleanedFull) = remember(fullDiff) { splitUpdatePreviewAndFull(fullDiff, 7) }
                    val hasMore = previewMd != cleanedFull
                    var expandedAll by remember(upd.latestVersion) { mutableStateOf(false) }

                    AlertDialog(
                        onDismissRequest = { showUpdatePopup = null },
                        containerColor = opaqueSurface,
                        title = { Text(tr(lang, "update_popup_title")+" · "+tr(lang, if (upd.experimental) "channel_exp" else "channel_stable")) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                upd.alternate?.let { alt ->
                                    TextButton(onClick = { showUpdatePopup = alt.copy(alternate = upd.copy(alternate = null)) }) {
                                        Text(tr(lang, if (alt.experimental) "channel_exp" else "channel_stable")+" · "+alt.latestVersion)
                                    }
                                }
                                Text(
                                    "${tr(lang, "update_popup_body")} v$ANDROID_APP_VERSION → ${upd.latestVersion}",
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 260.dp)
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    MarkdownBlockView(markdown = if (expandedAll || !hasMore) cleanedFull else previewMd)
                                }
                                if (hasMore) {
                                    TextButton(
                                        onClick = { expandedAll = !expandedAll },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    ) {
                                        Text(tr(lang, if (expandedAll) "update_see_less" else "update_see_all"))
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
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
                                Button(
                                    onClick = {
                                        showUpdatePopup = null
                                        if (upd.experimental) confirmExperimental = upd else startApkUpdateInstall(upd)
                                    },
                                ) { Text(tr(lang, "update_now")) }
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
                                    if (upd.experimental) confirmExperimental = upd else startApkUpdateInstall(upd)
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
                        onTriggerUpdate = { upd -> if (upd.experimental || upd.alternate != null) showUpdatePopup = upd else startApkUpdateInstall(upd) },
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
