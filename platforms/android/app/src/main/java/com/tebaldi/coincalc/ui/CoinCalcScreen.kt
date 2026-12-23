@file:Suppress("DEPRECATION")

package com.tebaldi.coincalc.ui

import android.app.DatePickerDialog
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.focusable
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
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
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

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
            // One list for the whole screen: an update that is running keeps writing to it when a currency is added or removed.
            val values = remember {
                mutableStateListOf<String>().apply {
                    repeat(settings.currencies.size) { i ->
                        add(if (i == settings.activeColumn) settings.lastAmount else "")
                    }
                }
            }
            var rates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
            var quoteBase by remember { mutableStateOf("") }
            var effectiveRates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
            var wiseFees by remember { mutableStateOf<Map<String, WiseFeeInfo>>(emptyMap()) }
            var rateSource by remember { mutableStateOf(settings.fiatSource) }
            var updatedAt by remember { mutableStateOf("") }
            var ptax by remember {
                mutableStateOf(listOf("USD", "").associate { ptaxKey(it) to store.loadCachedRates(ptaxKey(it)) })
            }
            var updates by remember { mutableStateOf<List<Update>>(emptyList()) }
            var updateQuestion by remember { mutableStateOf<UpdateQuestion?>(null) }
            var cardsSeen by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
            var askWise by rememberSaveable { mutableStateOf(false) } // a query is waiting for that answer
            var opened by rememberSaveable { mutableStateOf(false) } // the screen can restart without closing the app
            var catalogVersion by remember { mutableStateOf(Catalog.version) }
            var wiseConsent by rememberSaveable { mutableStateOf<Boolean?>(null) } // not saved: valid until the app closes
            var isOffline by remember { mutableStateOf(false) }
            val loading = updates.any { it.rates }
            var history by remember { mutableStateOf<List<HistoryPoint>>(emptyList()) }
            var chartSourceOverride by remember { mutableStateOf<String?>(null) }
            var probingChart by remember { mutableStateOf(false) }
            var probeOptions by remember { mutableStateOf<List<Pair<String, List<HistoryPoint>>>>(emptyList()) }
            var showKeypad by remember { mutableStateOf(false) }
            var showHelpPopup by remember { mutableStateOf(false) }
            var showSettings by remember { mutableStateOf(false) }
            var showAbout by remember { mutableStateOf(false) }
            // A keyboard shortcut only arrives if something on the screen has focus.
            val keyboardFocus = remember { FocusRequester() }
            LaunchedEffect(showHelpPopup, showSettings) { if (!showHelpPopup && !showSettings) keyboardFocus.requestFocus() }
            var pickerColumnIdx by remember { mutableStateOf<Int?>(null) }
            // The last answer of rates, official or tariffs, if it failed.
            var failures by remember { mutableStateOf<Map<String, Throwable>>(emptyMap()) }
            var failedCards by remember { mutableStateOf<List<CardInUse>>(emptyList()) }
            var showFailures by remember { mutableStateOf(false) }
            // Chosen by the person, until the refresh button or the end of the app.
            var stayOffline by rememberSaveable { mutableStateOf(false) }
            // The label of the card and the incident. It is shown once, so it must survive a restart of the screen.
            var incident by rememberSaveable { mutableStateOf<Pair<String, String>?>(null) }
            var damagedCopies by remember { mutableStateOf<List<Catalog.Copy>?>(null) }
            var askCopies by rememberSaveable { mutableStateOf(true) } // until closed, also if the screen restarts
            var chartReport by remember { mutableStateOf<String?>(null) }
            var chartShown by remember { mutableStateOf("") }
            var errorCode by remember { mutableStateOf<String?>(null) }
            var errorMsg by remember { mutableStateOf<String?>(null) }
            var errorIsCrash by remember { mutableStateOf(false) }
            var errorExtraLogs by remember { mutableStateOf("") }
            var lastAddedFiat by remember { mutableStateOf<String?>(null) }
            var userSelectedChartPeriod by remember { mutableStateOf(false) }
            var pendingBottomChartSrc by remember { mutableStateOf<String?>(null) }
            var paying by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
            var purchaseDay by rememberSaveable { mutableStateOf("") } // empty for today, valid until the app closes
            var past by remember { mutableStateOf<PastQuotes?>(null) }
            val day = if (paying) purchaseDay else ""
            val sourceCategory = if (paying) "fiat" else settings.sourceView
            var showCompactSourcesDialog by remember { mutableStateOf(false) }
            val scrollState = rememberScrollState()
            var chartScroll by remember { mutableIntStateOf(0) }
            // The chart is measured after the tap and grows when its data arrives, so follow the end of the page until the user drags.
            LaunchedEffect(chartScroll) {
                if (chartScroll == 0) return@LaunchedEffect
                withTimeoutOrNull(15_000) {
                    val follow = launch {
                        snapshotFlow { scrollState.maxValue }.collectLatest { scrollState.animateScrollTo(it) }
                    }
                    scrollState.interactionSource.interactions.first { it is DragInteraction.Start }
                    follow.cancel()
                }
            }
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

            /** The first column is the purchase. A manual rate must work even without an online one. */
            fun quoteAt(curSettings: AndroidAppSettings, i: Int, rMap: Map<String, Double> = rates): CardQuote? {
                val base = curSettings.currencies.first()
                val code = curSettings.currencies[i]
                if (purchaseDay.isNotEmpty()) { // never the quotes of today
                    val quotes = past?.takeIf { it.day == purchaseDay && it.base == base }
                    val rate = quotes?.rates?.get(code)
                    return cardQuote(base, code, values.firstOrNull().orEmpty(),
                        getScaleFactor(base, curSettings.columnScales[0]), getScaleFactor(code, curSettings.columnScales[i]),
                        curSettings.decimals, rate?.rate, rate?.source.orEmpty(), rate?.date.orEmpty(), curSettings.cards[code].orEmpty(),
                        quotes?.ptax, curSettings.cardPrefs, curSettings.tariffToleranceDays, curSettings.quoteDays, purchaseDay)
                }
                return cardQuote(base, code, values.firstOrNull().orEmpty(),
                    getScaleFactor(base, curSettings.columnScales[0]), getScaleFactor(code, curSettings.columnScales[i]),
                    curSettings.decimals, getPairRate(base, code, rMap), rateSource, updatedAt, curSettings.cards[code].orEmpty(),
                    ptax[ptaxKey(base)], curSettings.cardPrefs, curSettings.tariffToleranceDays, curSettings.quoteDays)
            }

            fun recalculate(curSettings: AndroidAppSettings = settings, rMap: Map<String, Double> = rates) {
                if (values.size != curSettings.currencies.size) {
                    values.clear()
                    repeat(curSettings.currencies.size) { i ->
                        values.add(if (i == curSettings.activeColumn) curSettings.lastAmount else "")
                    }
                }
                val active = if (paying) 0 else curSettings.activeColumn.coerceIn(0, curSettings.currencies.lastIndex)
                val activeCode = curSettings.currencies[active]
                val activeScale = getScaleFactor(activeCode, curSettings.columnScales[active])
                val rawAmt = MathEvaluator.evaluate(values[active])
                val units = curSettings.columnScales.toMutableMap()
                val chosenUnits = curSettings.chosenUnits.toMutableMap()
                for (i in curSettings.currencies.indices) {
                    if (i == active) continue
                    if (rawAmt == null) {
                        values[i] = ""
                        continue
                    }
                    val r = getPairRate(activeCode, curSettings.currencies[i], rMap)
                    if (paying) {
                        val quote = quoteAt(curSettings, i, rMap)
                        if (quote != null) {
                            values[i] = quote.display ?: "—"
                            continue
                        }
                    }
                    if (r == null) {
                        values[i] = "—"
                        continue
                    }
                    val usedRate = if (curSettings.wiseTaxApplies(paying) && activeCode == quoteBase) {
                        effectiveRates[curSettings.currencies[i]] ?: r
                    } else r
                    // A small crypto amount is shown in the smallest unit, and in the chosen one when it fits.
                    val code = curSettings.currencies[i]
                    val chosen = chosenUnits[code] ?: units[i] ?: code
                    val unit = fittingUnit(code, chosen, rawAmt * activeScale * usedRate, curSettings.decimals, curSettings.cryptoUnit == "auto")
                    if (unit != null && unit != (units[i] ?: code)) {
                        if (unit == chosen) chosenUnits.remove(code) else chosenUnits[code] = chosen
                        units[i] = unit
                    }
                    values[i] = NativeCore.convert(values[active], usedRate, activeScale, getScaleFactor(code, units[i]), curSettings.decimals) ?: "—"
                }
                if (units != curSettings.columnScales) persist(curSettings.copy(columnScales = units, chosenUnits = chosenUnits))
            }

            fun refreshHistory(curSettings: AndroidAppSettings = settings) {
                if (curSettings.mode != "advanced" || curSettings.currencies.size > 2) return
                val base = curSettings.currencies[0]
                val target = curSettings.currencies[1]
                val shown = "$base $target ${curSettings.chartPeriod}"
                if (stayOffline) {
                    if (shown != chartShown) history = emptyList()
                    return
                }
                chartReport = null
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
                            chartShown = shown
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
                    if (cascade.points.size >= 2) {
                        history = cascade.points
                        chartShown = "$base $target ${cascade.resolvedPeriod}"
                        probingChart = false
                        probeOptions = emptyList()
                        if (cascade.usedSource != src) {
                            chartSourceOverride = cascade.usedSource
                        }
                        if (cascade.resolvedPeriod != curSettings.chartPeriod) {
                            persist(curSettings.copy(chartPeriod = cascade.resolvedPeriod))
                        }
                        return@launch
                    }
                    history = emptyList()
                    // The chart itself says that it has no data.
                    chartReport = "${tr(lang, "chart_error_summary")}\n${cascade.errorDetail ?: "No data for $base->$target"}"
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

            /** What a Wise quote with deductions depends on, or null when it does not apply. */
            fun wiseQuery(curSettings: AndroidAppSettings): String? {
                if (!curSettings.wiseTaxApplies(paying)) return null
                val active = curSettings.activeColumn.coerceIn(0, curSettings.currencies.lastIndex)
                val base = curSettings.currencies[active]
                if (!curSettings.sharesAmount(paying, wiseConsent) && !curSettings.asksToShare(paying, wiseConsent)) return base
                val amount = MathEvaluator.evaluate(values.getOrNull(active).orEmpty()) ?: return null
                return "$base ${amount * getScaleFactor(base, curSettings.columnScales[active])}"
            }

            var wiseQueried by remember { mutableStateOf<String?>(null) }
            fun applyRates(res: QuoteResult) {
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

                quoteBase = res.base
                rates = res.rates
                effectiveRates = res.effectiveRates
                wiseFees = res.wiseFees
                rateSource = updatedSettings.fiatSource
                updatedAt = res.updatedAt
                isOffline = false
                store.saveCachedRates(updatedSettings.fiatSource, res.base, res.rates, res.updatedAt)
                recalculate(updatedSettings, res.rates)
                if (missing.isNotEmpty()) {
                    errorCode = "CC-SRC-003"
                    errorMsg = "${tr(settings.language, "quote_missing")}: ${missing.joinToString()}"
                } else if (errorCode == "CC-SRC-003") {
                    errorCode = null
                    errorMsg = null
                }
            }

            fun startUpdate(update: Update, curSettings: AndroidAppSettings, withHistory: Boolean = true) {
                if (!update.rates && !update.official && !update.tariffs) return
                updates = updates.filterNot { update.replaces(it) } + update
                val jobs = mutableMapOf<String, suspend () -> Any>()
                val base = curSettings.currencies.first()
                val updateDay = if (paying) purchaseDay else ""
                if (update.official) jobs["official"] = { fetchOfficialPtax(base, updateDay) }
                if (update.rates && updateDay.isNotEmpty()) {
                    val ecb = needsOfficial(curSettings, "ecb")
                    jobs["rates"] = {
                        fetchDayRates(curSettings.fiatSource, base, curSettings.currencies.drop(1), updateDay, curSettings.autoFallbackSource, ecb)
                    }
                } else if (update.rates) {
                    wiseQueried = wiseQuery(curSettings)
                    SessionLogger.log("FETCH", "fiat=${curSettings.fiatSource} crypto=${curSettings.cryptoSource}")
                    val active = if (paying) 0 else curSettings.activeColumn.coerceIn(0, curSettings.currencies.lastIndex)
                    val code = curSettings.currencies[active]
                    val amount = (MathEvaluator.evaluate(values.getOrNull(active) ?: "1000") ?: 1000.0) *
                        getScaleFactor(code, curSettings.columnScales[active])
                    val share = curSettings.sharesAmount(paying, wiseConsent)
                    jobs["rates"] = {
                        fetchCombinedRates(curSettings.fiatSource, curSettings.cryptoSource, curSettings.currencies, code,
                            amount, share, curSettings.autoFallbackSource)
                    }
                }
                scope.launch {
                    val received = update.run(jobs) { checked, ready ->
                        Catalog.update(checked(::httpGet), curSettings.catalogBackups, ready,
                            curSettings.catalogMethod, curSettings.currencies.drop(1))
                    }
                    updates = updates - update
                    if (received == null) return@launch
                    // The date can change meanwhile.
                    val sameDay = updateDay == (if (paying) purchaseDay else "") && (updateDay.isEmpty() || base == settings.currencies.first())
                    val answers = if (sameDay) received else received.filterKeys { it == "tariffs" }
                    if (updateDay.isNotEmpty() && sameDay) {
                        val known = past?.takeIf { it.day == updateDay && it.base == base } ?: PastQuotes(updateDay, base)
                        @Suppress("UNCHECKED_CAST")
                        val dayRates = answers["rates"]?.getOrNull() as? Map<String, DayRate>
                        past = known.copy(ptax = answers["official"]?.getOrNull() as? CachedQuote ?: known.ptax,
                            rates = known.rates + dayRates.orEmpty())
                    }
                    answers["tariffs"]?.onSuccess { changed ->
                        authorizeCards(update.cards, settings.cards)
                        if (changed == true) {
                            catalogVersion = Catalog.version
                            cardsSeen = completeCards(settings.cards)
                        }
                    }?.onFailure {
                        SessionLogger.log("CATALOG_ERR", it.message ?: "")
                        failedCards = update.cards
                    }
                    answers["official"]?.onSuccess {
                        if (updateDay.isNotEmpty()) return@onSuccess
                        val quote = it as CachedQuote
                        val key = ptaxKey(base)
                        if (quote.updatedAt >= ptax[key]?.updatedAt.orEmpty()) {
                            store.saveCachedRates(key, quote.base, quote.rates, quote.updatedAt)
                            ptax = ptax + (key to quote)
                        }
                    }?.onFailure { SessionLogger.log("PTAX_ERR", it.message ?: "Network failure") }
                    // An answer for another selection is not used.
                    val current = settings.fiatSource == curSettings.fiatSource && settings.cryptoSource == curSettings.cryptoSource &&
                        curSettings.currencies.containsAll(settings.currencies)
                    if (current) answers["rates"]?.onSuccess { if (updateDay.isEmpty()) applyRates(it as QuoteResult) }?.onFailure {
                        SessionLogger.log("FETCH_ERR", it.message ?: "Network failure")
                        if (updateDay.isEmpty()) isOffline = true
                    }
                    val used = if (current) answers else answers - "rates"
                    val failed = used.mapNotNull { (key, answer) -> answer.exceptionOrNull()?.let { key to it } }.toMap()
                    failures = failures - used.keys + failed
                    // The start of the app and typing only change the status bar.
                    if (update.user && failed.isNotEmpty()) showFailures = true
                    recalculate(settings)
                    if (current && update.rates && withHistory) refreshHistory()
                }
            }

            /** Cancels what the user started. */
            fun cancelUpdates() {
                val cancelled = updates.filter { it.user && it.cancel() }
                updates = updates - cancelled.toSet()
                if (cancelled.any { it.rates }) refreshHistory() // the chart follows the pair on the screen
            }

            /** Updates what the preferences allow. [event] is open, refresh (the button), select (a currency, source or
             *  card), typing, or follow (the rest). [codes] are the currencies of the cards just selected.
             *  [quotes] is rates, official or empty. */
            fun refresh(
                curSettings: AndroidAppSettings = settings, event: String = "follow",
                codes: List<String> = emptyList(), quotes: String = "rates",
            ) {
                wiseQueried = wiseQuery(curSettings)
                if (event == "refresh") stayOffline = false
                if (stayOffline) return refreshHistory(curSettings)
                val official = paying && needsOfficial(curSettings)
                val asks = curSettings.asksToShare(paying, wiseConsent)
                if (event == "follow" || event == "typing") {
                    // Selecting Wise with tax already authorizes its quotes, which depend on the amount.
                    if (curSettings.rateUpdate != "ask" || curSettings.wiseTaxApplies(paying)) {
                        if (asks) askWise = true
                        startUpdate(Update(true, official, user = event == "follow"), curSettings, withHistory = event == "follow")
                    } else refreshHistory(curSettings)
                    return
                }
                val cards = when {
                    event == "open" -> curSettings.cards.keys.toList()
                    !paying -> emptyList()
                    event == "refresh" -> curSettings.currencies.drop(1)
                    else -> codes
                }.mapNotNull { cardInUse(it, curSettings.cards) }.associateBy { it.code }
                val modes = (if (quotes.isEmpty()) emptyMap() else mapOf(quotes to curSettings.rateUpdate)) +
                    cards.mapValues { it.value.mode(curSettings.cardPrefs) }
                val (now, ask) = planUpdate(event, modes)
                // Without a card, the button and the start of the app still look for another catalog.
                val otherCards = event != "select" &&
                    planUpdate(event, mapOf("" to preference(curSettings.cardPrefs, "update").first)).first.isNotEmpty()
                val askShare = quotes in now + ask && asks
                val start = { keys: List<String> ->
                    val chosen = cards.values.filter { it.code in keys }
                    val rates = "rates" in keys
                    val needsOfficial = rates && official || "official" in keys
                    val tariffs = chosen.isNotEmpty() || otherCards
                    if (event == "open") { // the quotes do not wait for the catalog
                        startUpdate(Update(tariffs = tariffs, cards = chosen, user = false), curSettings)
                        startUpdate(Update(rates, needsOfficial, user = false), curSettings)
                    } else startUpdate(Update(rates, needsOfficial, tariffs, chosen), curSettings)
                    // The chart follows the pair on the screen.
                    if (!rates && event == "select" && quotes == "rates") refreshHistory(curSettings)
                }
                if (event == "open") {
                    if (askShare) askWise = true
                    start(now)
                } else if (ask.isEmpty() && !askShare) start(now)
                else updateQuestion = UpdateQuestion(now, if (askShare) ask + "wise" else ask, cards.mapValues { it.value.label }, start) {
                    if (event == "select" && quotes == "rates") refreshHistory(curSettings)
                }
            }

            fun dateText(raw: String) = // a validity date has no time
                if (raw.isEmpty()) "" else parseIsoDateOnly(raw)?.let { formatAppDate(it, lang, settings.dateFormat) }
                    ?: formatAppDateTime(raw, lang, settings.dateFormat, settings.timeFormat)

            /** What failed and why, with the saved data that can still be used, if any. */
            fun failureText(key: String, error: Throwable): Pair<String, Boolean> {
                val quotes = if (paying) settings.currencies.indices.drop(1).mapNotNull { quoteAt(settings, it) } else emptyList()
                val (title, saved, alternative) = when (key) {
                    "rates" -> Triple(
                        "${tr(lang, "prefs_quotes")} · " + listOfNotNull(settings.fiatSource,
                            settings.cryptoSource.takeIf { settings.currencies.any(::isCrypto) }).joinToString(" / ") { getProviderInfo(it).name },
                        if (day.isEmpty() && rates.isNotEmpty() && rates.keys.containsAll(settings.currencies))
                            "${getProviderInfo(rateSource).name} · ${dateText(updatedAt)}" else "",
                        "")
                    // The core refuses a quote that is older than the limit.
                    "official" -> Triple(
                        "${tr(lang, "card_official")} · Banco Central do Brasil (PTAX)",
                        if (quotes.any { it.unofficial }) "" else dateText(quotes.firstOrNull { it.officialDate.isNotEmpty() }?.officialDate.orEmpty()),
                        tr(lang, "failure_official"))
                    else -> Triple(
                        "${tr(lang, "prefs_tariffs")} · CoinCalc-Data (GitHub)",
                        if (Catalog.date.isEmpty()) "" else "${Catalog.version} · ${dateText(Catalog.date)}",
                        tr(lang, "failure_tariffs"))
                }
                val state = if (saved.isEmpty()) "${tr(lang, "failure_none")} $alternative".trim() else "${tr(lang, "failure_saved")}: $saved"
                return listOf(title, tr(lang, "failure_${failureKind(error)}"), state).joinToString("\n") to saved.isNotEmpty()
            }

            fun setPurchaseDay(chosen: String) {
                if (chosen == purchaseDay) return
                purchaseDay = chosen
                recalculate(settings)
                // Choosing the date asks for its quotes.
                if (!stayOffline) startUpdate(Update(true, needsOfficial(settings)), settings, withHistory = false)
            }

            /** Opens the form. Nothing is sent before the person confirms it there. */
            fun openReport(code: String, message: String, details: String = "") {
                errorCode = code
                errorIsCrash = false
                errorExtraLogs = details
                errorMsg = message
            }

            fun catalogRestored() {
                catalogVersion = Catalog.version
                cardsSeen = completeCards(settings.cards)
                recalculate(settings)
            }

            val currentWiseQuery = wiseQuery(settings)
            LaunchedEffect(currentWiseQuery) {
                if (currentWiseQuery == null) return@LaunchedEffect
                delay(450) // wait for a pause in typing
                if (currentWiseQuery != wiseQueried) refresh(event = "typing")
            }

            fun selectMode(pay: Boolean) {
                if (pay && settings.currencies.any { isCrypto(it) }) {
                    android.widget.Toast.makeText(ctx, tr(lang, "crypto_exchange_only"), android.widget.Toast.LENGTH_LONG).show()
                    return
                }
                paying = pay
                if (pay) android.widget.Toast.makeText(ctx, tr(lang, "crypto_exchange_only"), android.widget.Toast.LENGTH_SHORT).show()
                val next = settings.copy(activeColumn = 0, lastAmount = values.firstOrNull().orEmpty())
                persist(next)
                recalculate(next)
                refresh(next)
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
                withContext(Dispatchers.IO) { Catalog.load(ctx) }
                catalogVersion = Catalog.version
                migrateCards(settings).let { if (it != settings) persist(it) }
                cardsSeen = completeCards(settings.cards)
                if (Catalog.damaged && askCopies) damagedCopies = withContext(Dispatchers.IO) { Catalog.backups() }
                store.loadCachedRates(settings.fiatSource)?.let { cached ->
                    quoteBase = cached.base
                    rates = cached.rates
                    updatedAt = cached.updatedAt
                    isOffline = true
                    recalculate(settings, cached.rates)
                }
                refresh(settings, "open")
                if (opened && settings.rateUpdate != "always") refreshHistory()
                opened = true
                if (settings.autoCheckUpdates) {
                    val upd = checkLatestGitHubRelease(ANDROID_APP_VERSION)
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
                val active = if (paying) 0 else settings.activeColumn.coerceIn(0, settings.currencies.lastIndex)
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
                val name = currencyName(cur, lang)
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
                        val role = if ((idx == 0) != paying) "currency_origin" else "currency_destination"
                        Text(tr(lang, role) + if (idx == 0) "" else " $idx")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(
                                selected = !isCrypto(code),
                                onClick = {
                                    if (isCrypto(code)) {
                                        val replacement = fiatAfterCrypto(settings.currencies.filterIndexed { i, _ -> i != idx }, rates.keys)
                                        // Replaced after the next quote if the source does not have it.
                                        lastAddedFiat = replacement
                                        val newList = settings.currencies.toMutableList().apply { set(idx, replacement) }
                                        val next = settings.copy(
                                            currencies = newList,
                                            columnScales = settings.columnScales - idx,
                                            sourceView = "fiat",
                                        )
                                        persist(next)
                                        recalculate(next)
                                        refresh(next, "select", if (idx > 0) listOf(next.currencies[idx]) else emptyList())
                                    }
                                },
                                label = { Text(tr(lang, "cat_fiat"), fontSize = 11.sp) },
                            )
                            Spacer(Modifier.width(4.dp))
                            FilterChip(
                                enabled = !paying, selected = isCrypto(code),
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
                                        refresh(next, "select", if (idx > 0) listOf(next.currencies[idx]) else emptyList())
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
                                        val nextColors = settings.chartLineColors
                                            .filterKeys { it != idx }
                                            .mapKeys { (k, _) -> if (k > idx) k - 1 else k }
                                        val next = settings.copy(
                                            currencies = newList,
                                            columnScales = settings.columnScales
                                                .filterKeys { it != idx }
                                                .mapKeys { (k, _) -> if (k > idx) k - 1 else k },
                                            activeColumn = newActive,
                                            chartLineColors = nextColors,
                                        )
                                        persist(next)
                                        recalculate(next)
                                        refresh(next)
                                    },
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = tr(lang, "remove_currency"), modifier = Modifier.size(18.dp))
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
                                            val next = settings.copy(
                                                columnScales = settings.columnScales + (idx to sc.name),
                                                chosenUnits = settings.chosenUnits - code,
                                            )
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
                                if (inter is PressInteraction.Release && (!paying || idx == 0)) {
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
                                    if (!useInternalCalc && (!paying || idx == 0)) {
                                        values[idx] = txt
                                        val next = settings.copy(activeColumn = idx, lastAmount = txt)
                                        persist(next)
                                        recalculate(next)
                                    }
                                },
                                readOnly = useInternalCalc || (paying && idx > 0),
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

                        if (paying && idx == 0) TextButton(onClick = {
                            val shown = Calendar.getInstance().apply { parseIsoDateOnly(purchaseDay)?.let { time = it } }
                            DatePickerDialog(ctx, { _, y, m, d ->
                                val chosen = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                                setPurchaseDay(if (chosen == dateToIso(Date())) "" else chosen)
                            }, shown.get(Calendar.YEAR), shown.get(Calendar.MONTH), shown.get(Calendar.DAY_OF_MONTH)).apply {
                                datePicker.maxDate = System.currentTimeMillis()
                                setButton(DatePickerDialog.BUTTON_NEUTRAL, tr(lang, "purchase_today")) { _, _ -> setPurchaseDay("") }
                            }.show()
                        }) {
                            Text("${tr(lang, "purchase_date")} · ${dateText(purchaseDay).ifEmpty { tr(lang, "purchase_today") }}")
                            Icon(Icons.Default.ArrowDropDown, null)
                        }
                        if (paying && idx > 0) {
                            val base = settings.currencies.first()
                            val card = settings.cards[code].orEmpty()
                            // Another catalog can change the costs of the card.
                            val quote = key(catalogVersion) { quoteAt(settings, idx) }
                            if (base in markets && code in markets) {
                                var expanded by remember(code) { mutableStateOf(false) }
                                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(8.dp)) {
                                        TextButton(onClick = { expanded = !expanded }) {
                                            Text((if (expanded) "▾ " else "▸ ") + selectedCard(code, card).getValue("brand"))
                                        }
                                        if (expanded) key(catalogVersion) { PaymentEditor(settings, code) { next ->
                                            persist(next)
                                            recalculate(next)
                                            val seen = cardsSeen
                                            cardsSeen = completeCards(next.cards)
                                            val selected = cardsSeen.filter { seen[it.key] != it.value }.keys.toList()
                                            if (selected.isNotEmpty()) refresh(next, "select", selected, if (needsOfficial(next)) "official" else "")
                                        } }
                                    }
                                }
                                val result = values.getOrNull(idx).orEmpty()
                                val summary = when {
                                    quote?.display != null && result.isNotBlank() && result != "—" ->
                                        tr(lang, if (quote.partial) "card_partial" else "card_total") + " · ${money(quote.display)} $code"
                                    result == "—" -> quote?.notice(lang, preference(settings.cardPrefs, "fallback", cardId(code, card), code).first == "wait", ::dateText)
                                        ?: tr(lang, "card_missing")
                                    else -> ""
                                }
                                if (summary.isNotEmpty()) {
                                    CostSummary(if (result == "—" || quote == null) summary else quote.legend(lang, summary), "${tr(lang, "card_costs")} · $code",
                                        quote?.breakdown(lang, ::dateText, summary).orEmpty())
                                }
                                if (quote?.unofficial == true) {
                                    PreferenceMenu(settings, "fallback", listOf(cardId(code, card), code)) { next ->
                                        persist(next)
                                        recalculate(next)
                                    }
                                }
                            } else Text(tr(lang, "card_unavailable"))
                        }
                        val wf = wiseFees[cur.code]
                        val activeCode = settings.currencies[settings.activeColumn]
                        // The fees are for one direction only.
                        if (settings.wiseTaxApplies(paying) && idx != settings.activeColumn && activeCode == quoteBase && wf != null && wf.feePct > 0) {
                            val activeAmt = (MathEvaluator.evaluate(values.getOrNull(settings.activeColumn) ?: "0") ?: 0.0) *
                                getScaleFactor(activeCode, settings.columnScales[settings.activeColumn])
                            val costs = getPairRate(activeCode, code)?.takeIf { activeAmt > 0 }
                                ?.let { wiseCosts(activeCode, code, activeAmt, it, wf, lang, dateText(updatedAt), ::dateText) }
                            costs?.let { (line, details) -> CostSummary(line, "${tr(lang, "wise_fees")} · $code", details) }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            val neighborIdx = if (idx == 0) 1 else 0
                            val neighborCode = settings.currencies.getOrNull(neighborIdx)
                            val unitRate = neighborCode?.takeIf { !paying }?.let { getPairRate(code, it) }
                            Text(
                                text = if (unitRate != null && neighborCode != null && code != neighborCode) {
                                    "1 $code = ${rateText(unitRate, neighborCode, settings.decimals, settings.cryptoUnit == "auto")}"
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
                                    val formulaTxt = MathEvaluator.copiedFormula(
                                        values.getOrNull(idx) ?: "", settings.copyStyle, code, settings.columnScales[idx], settings.decimals,
                                    )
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
                                    val activeCode = settings.currencies[settings.activeColumn]
                                    val srcVal = values.getOrNull(settings.activeColumn) ?: ""
                                    val tgtVal = values.getOrNull(idx) ?: ""
                                    val pName = if (day.isNotEmpty()) "${tr(lang, "purchase_date")} · ${dateText(day)}"
                                        else getProviderInfo(if (isCrypto(code)) settings.cryptoSource else rateSource).name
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
                // The first amount stays, so it keeps the unit the user chose.
                for (k in listOf(i, j)) settings.chosenUnits[settings.currencies[k]]?.let { newScales[k] = it }
                val sa = newScales[i]
                val sb = newScales[j]
                if (sb != null) newScales[i] = sb else newScales.remove(i)
                if (sa != null) newScales[j] = sa else newScales.remove(j)
                val keptAmount = values.getOrNull(i) ?: settings.lastAmount
                val next = settings.copy(
                    currencies = list,
                    columnScales = newScales,
                    chosenUnits = settings.chosenUnits - list[i] - list[j],
                    activeColumn = i,
                    lastAmount = keptAmount,
                )
                persist(next)
                recalculate(next)
                refresh(next)
                refreshHistory(next)
            }

            val cfg = LocalConfiguration.current
            val isCompactBar = cfg.screenWidthDp < 920 || cfg.screenHeightDp > cfg.screenWidthDp
            val isLandscapeTwoCol = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE && cfg.screenWidthDp >= 480

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgBase)
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyDown && ev.isCtrlPressed) {
                            when (ev.key) {
                                Key.R -> { refresh(event = "refresh"); true }
                                Key.G -> {
                                    val nextMode = if (settings.mode == "simple") "advanced" else "simple"
                                    val next = settings.copy(mode = nextMode)
                                    persist(next)
                                    refreshHistory(next)
                                    if (nextMode == "advanced") chartScroll++ else chartScroll = 0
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
                    .focusRequester(keyboardFocus)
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

                val wiseTaxOption: @Composable () -> Unit = {
                    if (settings.copy(wiseWithTax = true).wiseTaxApplies(paying)) {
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
                            Text(tr(lang, "with_tax"), fontSize = 14.sp)
                        }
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
                                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = tr(lang, "sources_popup_title"))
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
                                            CategorySelector(lang, sourceCategory, paying) {
                                                persist(settings.copy(sourceView = it))
                                                recalculate()
                                            }
                                            ModeSelector(lang, paying) { selectMode(it) }
                                            wiseTaxOption()
                                            var expanded by remember { mutableStateOf(false) }
                                            val list = if (sourceCategory == "fiat") kFiatProviders else kCryptoProviders
                                            val currentId = if (sourceCategory == "fiat") settings.fiatSource else settings.cryptoSource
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
                                                                val next = if (sourceCategory == "fiat") {
                                                                    settings.copy(fiatSource = p.id)
                                                                } else {
                                                                    settings.copy(cryptoSource = p.id)
                                                                }
                                                                expanded = false
                                                                chartSourceOverride = null
                                                                persist(next)
                                                                refresh(next, "select")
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
                                val cancellable = updates.any { it.user }
                                IconButton(onClick = { if (cancellable) cancelUpdates() else refresh(event = "refresh") }) {
                                    if (cancellable) Icon(Icons.Default.Close, tr(lang, "update_cancel"))
                                    else Icon(Icons.Default.Refresh, tr(lang, "update_ask_yes"))
                                }
                                IconButton(onClick = { showKeypad = !showKeypad }) {
                                    Icon(Icons.Default.Calculate, tr(lang, "keypad_toggle"))
                                }
                                IconButton(
                                    onClick = {
                                        val nextMode = if (settings.mode == "simple") "advanced" else "simple"
                                        val next = settings.copy(mode = nextMode)
                                        persist(next)
                                        refreshHistory(next)
                                        if (nextMode == "advanced") chartScroll++ else chartScroll = 0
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
                                                Icon(Icons.Default.SwapHoriz, contentDescription = tr(lang, "swap_tooltip"), tint = fgColor)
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
                                            Icon(Icons.Default.SwapVert, contentDescription = tr(lang, "swap_tooltip"), tint = fgColor)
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
                                    recalculate(next)
                                    refresh(next, "select", listOf(nextFiat))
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
                            if (failures.isNotEmpty()) {
                                TextButton(onClick = { showFailures = true }) { Text(tr(lang, "failure_details")) }
                            } else chartReport?.let { report ->
                                TextButton(onClick = { openReport("CC-HIST-002", report) }) { Text(tr(lang, "report_error")) }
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
                                        if (settings.chartSourceSync == "auto") refresh(next, "select") else refreshHistory(next)
                                    }
                                },
                            )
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
                                        val name = currencyName(opt, lang)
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
                                                        refresh(next, "select", if (colIdx > 0) listOf(opt.code) else emptyList())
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
                    val list = if (sourceCategory == "fiat") kFiatProviders else kCryptoProviders
                    val curId = if (sourceCategory == "fiat") settings.fiatSource else settings.cryptoSource
                    AlertDialog(
                        onDismissRequest = { showCompactSourcesDialog = false },
                        containerColor = opaqueSurface,
                        text = {
                            Column(
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(tr(lang, "financial_mode"), style = MaterialTheme.typography.titleMedium)
                                WalletSwitch(lang, "mode_exchange", "mode_pay", paying) { selectMode(it) }
                                if (paying) Text(tr(lang, "crypto_exchange_only"), style = MaterialTheme.typography.bodySmall)
                                Text(tr(lang, "quote_source_title"), style = MaterialTheme.typography.titleMedium)
                                WalletSwitch(lang, "cat_fiat", "cat_crypto", sourceCategory == "crypto", paying) {
                                    persist(settings.copy(sourceView = if (it) "crypto" else "fiat"))
                                    recalculate()
                                }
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
                                                    val next = if (sourceCategory == "fiat") {
                                                        settings.copy(fiatSource = p.id)
                                                    } else {
                                                        settings.copy(cryptoSource = p.id)
                                                    }
                                                    chartSourceOverride = null
                                                    persist(next)
                                                    refresh(next, "select")
                                                    if (paying || next.sourceView != "fiat" || next.fiatSource != "wise") {
                                                        showCompactSourcesDialog = false
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                                wiseTaxOption()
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
                                    refresh(next, "select")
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

                if (showHelpPopup) {
                    AlertDialog(
                        onDismissRequest = { showHelpPopup = false },
                        containerColor = opaqueSurface,
                        title = { Text(tr(lang, "help_tooltip")) },
                        text = {
                            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Card(colors = CardDefaults.cardColors(containerColor = cardBg), border = BorderStroke(1.dp, cardBorder)) {
                                    TutorialsItem(lang)
                                    HorizontalDivider()
                                    ShortcutsItem(lang)
                                    HorizontalDivider()
                                    ListItem(
                                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                        headlineContent = { Text(tr(lang, "about")) },
                                        modifier = Modifier.clickable { showAbout = true },
                                    )
                                }
                                Text(tr(lang, "shortcuts_mobile_note"), fontSize = 12.sp, color = fgColor.copy(alpha = 0.85f))
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showHelpPopup = false }) { Text("OK") }
                        },
                    )
                }
                if (showAbout) AboutDialog(settings) { showAbout = false }

                // Error & Crash Recovery Dialog (Formspree + External GitHub Issue + Nested Failure Prompt)
                errorMsg?.let { msg ->
                    val errCode = errorCode ?: "CC-ERR"
                    var replyEmail by remember { mutableStateOf("") }
                    var contextMsg by remember { mutableStateOf("") }
                    var showContextInput by remember { mutableStateOf(false) }
                    var sendingReport by remember { mutableStateOf(false) }
                    var showFailIssuePrompt by remember { mutableStateOf(false) }

                    fun buildCurrentReportBody(): String {
                        val activeSrc = if (sourceCategory == "crypto") settings.cryptoSource else settings.fiatSource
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
                        title = { Text(tr(lang, "update_popup_title")) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        startApkUpdateInstall(upd)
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

                // Until there is an answer, the amount is not sent.
                if (askWise && settings.asksToShare(paying, wiseConsent) && !showSettings) {
                    fun answer(yes: Boolean) {
                        askWise = false
                        wiseConsent = yes
                        if (!yes) wiseQueried = wiseQuery(settings)
                    }
                    AlertDialog(
                        onDismissRequest = { answer(false) },
                        title = { Text(tr(lang, "wise_ask_title")) },
                        text = { Text(tr(lang, "wise_ask_body")) },
                        confirmButton = { TextButton(onClick = { answer(true) }) { Text(tr(lang, "wise_ask_yes")) } },
                        dismissButton = { TextButton(onClick = { answer(false) }) { Text(tr(lang, "wise_ask_no")) } },
                    )
                }

                updateQuestion?.let { question ->
                    UpdateQuestionDialog(lang, question) { chosen ->
                        updateQuestion = null
                        if (chosen != null) {
                            if ("wise" in question.ask) wiseConsent = "wise" in chosen
                            question.start(question.now + chosen)
                        } else question.cancel()
                    }
                }

                if (showFailures && failures.isNotEmpty()) {
                    val texts = failures.map { (key, error) -> failureText(key, error) }
                    val body = texts.joinToString("\n\n") { it.first }
                    val offline = failures.values.any { failureKind(it) == "offline" }
                    val actions = mutableListOf(tr(lang, "update_cancel") to { showFailures = false })
                    if (texts.any { it.second }) actions += tr(lang, if (offline) "failure_stay_offline" else "failure_use_last") to {
                        showFailures = false
                        failures = emptyMap()
                        if (offline) {
                            stayOffline = true
                            showBottomToast(tr(lang, "failure_offline_on"))
                        }
                    }
                    actions += tr(lang, "failure_retry") to {
                        showFailures = false
                        val tariffs = "tariffs" in failures
                        startUpdate(Update("rates" in failures, "official" in failures, tariffs,
                            if (tariffs) failedCards else emptyList()), settings)
                    }
                    NoticeDialog(lang, tr(lang, "failure_title"), body, actions, onDismiss = { showFailures = false }) {
                        showFailures = false
                        openReport(if (offline) "CC-NET-001" else "CC-SRC-013", body,
                            failures.entries.joinToString("\n") { "${it.key}: ${it.value}" })
                    }
                }

                // An incident of the published data that affects a card on the screen, once.
                val free = paying && updates.isEmpty() && !showFailures && !showSettings && !showCompactSourcesDialog &&
                    updateQuestion == null && errorMsg == null && damagedCopies == null
                LaunchedEffect(free, settings.cards, settings.currencies, catalogVersion) {
                    if (free && incident == null) incident = settings.currencies.drop(1).firstNotNullOfOrNull { code ->
                        cardInUse(code, settings.cards)?.let { card -> Catalog.incident(card.rules)?.let { card.label to it.toString() } }
                    }
                }
                incident?.let { (label, saved) ->
                    val found = JSONObject(saved)
                    val code = found.getString("error_code")
                    val text = if (found.getString("failure_class") == "confirmed_revocation") {
                        "${tr(lang, "incident_revoked")} ${tr(lang, "card_enter_manual")}"
                    } else tr(lang, "incident_stalled")
                    val body = "$label\n$text\n${errorSubjectLine(code)}"
                    NoticeDialog(lang, tr(lang, "incident_title"), body, listOf("OK" to { incident = null }),
                        onDismiss = { incident = null }) {
                        incident = null
                        openReport(code, body, found.getString("incident_id"))
                    }
                }

                damagedCopies?.let { copies ->
                    RestoreDialog(settings, copies, onClose = { damagedCopies = null; askCopies = false }) { digest ->
                        damagedCopies = null
                        askCopies = false
                        scope.launch {
                            val restored = restoreCatalog(digest)
                            if (restored) catalogRestored()
                            showBottomToast(tr(lang, if (restored) "catalog_restored" else "catalog_restore_failed"))
                        }
                    }
                }

                // A tariff update by the user has a window. A fast answer does not flash it.
                val waiting = updates.filter { it.user }.flatMap { it.cards }.map { it.label }
                var showProgress by remember { mutableStateOf(false) }
                LaunchedEffect(waiting.isEmpty()) {
                    if (waiting.isNotEmpty()) delay(300)
                    showProgress = waiting.isNotEmpty()
                }
                if (showProgress && waiting.isNotEmpty()) UpdateProgressDialog(lang, waiting) { cancelUpdates() }

                // Full Settings dialog (Geral, Aparência, Ajuda)
                if (showSettings) {
                    SettingsScreenDialog(
                        settings = settings,
                        pendingUpdate = pendingUpdate,
                        autoUpdateError = autoUpdateErrorMsg,
                        catalogVersion = catalogVersion,
                        onCatalogRestored = { catalogRestored() },
                        onUpdateSettings = { next ->
                            val needRefresh = next.fiatSource != settings.fiatSource ||
                                next.cryptoSource != settings.cryptoSource ||
                                next.autoFallbackSource != settings.autoFallbackSource
                            val needHistory = next.mode != settings.mode ||
                                next.chartPeriod != settings.chartPeriod ||
                                next.chartFallbackMode != settings.chartFallbackMode
                            if (next.wiseShare != settings.wiseShare) wiseConsent = null
                            persist(next)
                            recalculate(next)
                            if (needRefresh) refresh(next, "select")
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

@Composable
private fun ModeSelector(lang: String, paying: Boolean, select: (Boolean) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (pay in listOf(false, true)) {
            FilterChip(selected = paying == pay, onClick = { if (paying != pay) select(pay) },
                label = { Text(tr(lang, if (pay) "mode_pay" else "mode_exchange"), fontSize = 11.sp) })
        }
    }
}

@Composable
private fun CategorySelector(lang: String, category: String, paying: Boolean, select: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (source in listOf("fiat", "crypto")) {
            FilterChip(enabled = !paying || source == "fiat", selected = category == source, onClick = { select(source) },
                label = { Text(tr(lang, "cat_$source"), fontSize = 11.sp) })
        }
    }
}

@Composable
private fun WalletSwitch(lang: String, left: String, right: String, second: Boolean, lockSecond: Boolean = false, select: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (choice in listOf(false, true)) {
            FilterChip(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                enabled = !choice || !lockSecond, selected = second == choice,
                onClick = { if (choice != second) select(choice) },
                label = {
                    Text(tr(lang, if (choice) right else left), modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontSize = 13.sp)
                },
            )
        }
    }
}
