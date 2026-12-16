package com.tebaldi.coincalc.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tebaldi.coincalc.service.*
import java.util.Calendar
import java.util.Date
import kotlin.math.roundToInt

private val CHART_PERIODS = listOf("hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "30y", "custom")

@Composable
fun HistoryChartCard(
    baseCode: String,
    targetCode: String,
    currencyCount: Int,
    providerInfo: ProviderInfo,
    period: String,
    customStart: String,
    customEnd: String,
    dateFormat: String,
    timeFormat: String,
    history: List<HistoryPoint>,
    probingChart: Boolean,
    probeOptions: List<Pair<String, List<HistoryPoint>>>,
    chartFallbackMode: String,
    decimals: Int,
    lang: String,
    accentColor: Color,
    isGlass: Boolean,
    cardBg: Color,
    cardBorder: Color,
    onPeriodSelected: (String) -> Unit,
    onCustomDatesApplied: (String, String) -> Unit,
    onApplyProbedSource: (String, List<HistoryPoint>) -> Unit,
    hasCryptoPair: Boolean = false,
    onBottomSourceSelected: (String) -> Unit = {},
) {
    val ctx = LocalContext.current
    var selectedIdx by remember(history) { mutableStateOf<Int?>(null) }
    var startIso by remember(customStart) { mutableStateOf(customStart) }
    var endIso by remember(customEnd) { mutableStateOf(customEnd) }
    val dateErrKey = if (period == "custom") validateCustomDateRange(startIso, endIso) else null
    val autoMode = chartFallbackMode == "auto"
    val allowedPeriods = remember(autoMode, hasCryptoPair, providerInfo) {
        if (autoMode) supportedPeriodsForCategory(hasCryptoPair) else providerInfo.supportedPeriods
    }

    val bgLum = MaterialTheme.colorScheme.background.luminance()
    val isDarkBg = bgLum < 0.45f
    val opaqueMenuBg = if (isDarkBg) Color(0xFF1B1F27) else Color(0xFFFFFFFF)
    val errColor = if (isDarkBg) Color(0xFFF87171) else Color(0xFFDC2626)
    val errBorder = if (isDarkBg) Color(0xFFF87171).copy(alpha = 0.65f) else Color(0xFFDC2626).copy(alpha = 0.55f)
    val errBg = if (isDarkBg) Color(0xFFF87171).copy(alpha = 0.10f) else Color(0xFFDC2626).copy(alpha = 0.07f)

    fun openSystemDatePicker(isStart: Boolean) {
        val current = if (isStart) startIso else endIso
        val parsed = parseIsoDateOnly(current) ?: Date()
        val cal = Calendar.getInstance().apply { time = parsed }
        DatePickerDialog(
            ctx,
            { _, y, m, d ->
                val chosen = String.format("%04d-%02d-%02d", y, m + 1, d)
                if (isStart) startIso = chosen else endIso = chosen
                if (validateCustomDateRange(startIso, endIso) == null) {
                    onCustomDatesApplied(startIso, endIso)
                }
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).apply {
            datePicker.maxDate = System.currentTimeMillis()
        }.show()
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (currencyCount > 2) tr(lang, "advanced") else "$baseCode → $targetCode",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                var periodMenuOpen by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(
                        enabled = currencyCount <= 2,
                        onClick = { periodMenuOpen = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, cardBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(tr(lang, "period_$period"), fontSize = 12.sp)
                    }
                    DropdownMenu(
                        expanded = periodMenuOpen,
                        onDismissRequest = { periodMenuOpen = false },
                        containerColor = opaqueMenuBg,
                        tonalElevation = 0.dp,
                    ) {
                        CHART_PERIODS.forEach { p ->
                            val supported = allowedPeriods.contains(p)
                            DropdownMenuItem(
                                enabled = supported,
                                text = {
                                    Text(
                                        tr(lang, "period_$p"),
                                        color = if (supported) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                                    )
                                },
                                onClick = {
                                    periodMenuOpen = false
                                    onPeriodSelected(p)
                                },
                            )
                        }
                    }
                }
            }

            if (period == "custom" && currencyCount <= 2) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val sDisp = parseIsoDateOnly(startIso)?.let { formatAppDate(it, lang, dateFormat) } ?: "--/--/----"
                        val eDisp = parseIsoDateOnly(endIso)?.let { formatAppDate(it, lang, dateFormat) } ?: "--/--/----"
                        OutlinedButton(
                            onClick = { openSystemDatePicker(true) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (dateErrKey != null) errBorder else cardBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("${tr(lang, "custom_start_date")}: $sDisp", fontSize = 11.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { openSystemDatePicker(false) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (dateErrKey != null) errBorder else cardBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("${tr(lang, "custom_end_date")}: $eDisp", fontSize = 11.sp, maxLines = 1)
                        }
                    }
                    if (dateErrKey != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(errBg, RoundedCornerShape(8.dp))
                                .border(1.dp, errBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = tr(lang, dateErrKey),
                                color = errColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            when {
                currencyCount > 2 -> {
                    Text(
                        tr(lang, "chart_disabled_multi"),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    )
                }
                !allowedPeriods.contains(period) || history.size < 2 -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    ) {
                        Text(
                            tr(lang, if (!allowedPeriods.contains(period)) "chart_no_support" else "chart_unavailable"),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (probingChart) {
                            Text(
                                tr(lang, "chart_probing_sources"),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        } else if (probeOptions.isNotEmpty()) {
                            var selectedProbe by remember(probeOptions) { mutableStateOf(probeOptions.first().first) }
                            var probeMenuOpen by remember { mutableStateOf(false) }
                            Text(
                                tr(lang, "chart_prompt_switch"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box {
                                    OutlinedButton(
                                        onClick = { probeMenuOpen = true },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, cardBorder),
                                    ) {
                                        Text(getProviderInfo(selectedProbe).name, fontSize = 12.sp)
                                    }
                                    DropdownMenu(
                                        expanded = probeMenuOpen,
                                        onDismissRequest = { probeMenuOpen = false },
                                        containerColor = opaqueMenuBg,
                                        tonalElevation = 0.dp,
                                    ) {
                                        probeOptions.forEach { (cid, _) ->
                                            DropdownMenuItem(
                                                text = { Text(getProviderInfo(cid).name) },
                                                onClick = {
                                                    selectedProbe = cid
                                                    probeMenuOpen = false
                                                },
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        val chosen = probeOptions.firstOrNull { it.first == selectedProbe } ?: probeOptions.first()
                                        onApplyProbedSource(chosen.first, chosen.second)
                                    },
                                ) {
                                    Text(tr(lang, "chart_apply_source"), fontSize = 12.sp)
                                }
                            }
                        } else if (chartFallbackMode != "auto") {
                            Text(
                                tr(lang, "chart_no_other_sources"),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
                else -> {
                    val values = history.map { it.value }
                    val minV = values.min()
                    val maxV = values.max()
                    val firstV = values.first()
                    val pct = if (firstV > 0) ((values.last() - firstV) / firstV) * 100.0 else 0.0
                    val pos = pct >= 0.0
                    val spanDays = ((history.last().timestamp - history.first().timestamp) / 86400L).coerceAtLeast(1L)

                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${tr(lang, "min_label")}: ${MathEvaluator.formatAmount(minV, decimals)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${tr(lang, "max_label")}: ${MathEvaluator.formatAmount(maxV, decimals)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${tr(lang, "var_label")}: ${if (pos) "+" else ""}${MathEvaluator.formatAmount(pct, 2)}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (pos) Color(0xFF00E676) else Color(0xFFFF5252),
                        )
                    }

                    selectedIdx?.takeIf { it in history.indices }?.let { idx ->
                        val pt = history[idx]
                        val lbl = formatHistoryPointLabel(pt.timestamp, period, lang, dateFormat, timeFormat, spanDays)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isGlass) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                "$lbl  ·  ${MathEvaluator.formatAmount(pt.value, decimals)} $targetCode",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .pointerInput(history) {
                                detectTapGestures { offset ->
                                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    selectedIdx = (frac * (history.size - 1)).roundToInt().coerceIn(0, history.lastIndex)
                                }
                            }
                            .pointerInput(history) {
                                detectDragGestures(
                                    onDragEnd = {},
                                    onDrag = { change, _ ->
                                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        selectedIdx = (frac * (history.size - 1)).roundToInt().coerceIn(0, history.lastIndex)
                                    },
                                )
                            },
                    ) {
                        val range = (maxV - minV).let { if (it <= 1e-12) 1.0 else it }
                        val padY = 12f
                        val plotH = size.height - padY * 2
                        val stepX = size.width / (history.size - 1).coerceAtLeast(1)

                        val pts = history.mapIndexed { i, hp ->
                            val x = i * stepX
                            val norm = ((hp.value - minV) / range).toFloat()
                            val y = padY + plotH * (1f - norm)
                            Offset(x, y)
                        }

                        val linePath = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) {
                                lineTo(pts[i].x, pts[i].y)
                            }
                        }

                        val areaPath = Path().apply {
                            addPath(linePath)
                            lineTo(pts.last().x, size.height)
                            lineTo(pts.first().x, size.height)
                            close()
                        }

                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(accentColor.copy(alpha = 0.28f), accentColor.copy(alpha = 0.01f)),
                            ),
                        )
                        drawPath(
                            path = linePath,
                            color = accentColor,
                            style = Stroke(width = 5f, cap = StrokeCap.Round),
                        )

                        selectedIdx?.takeIf { it in pts.indices }?.let { idx ->
                            val sel = pts[idx]
                            drawLine(
                                color = accentColor.copy(alpha = 0.45f),
                                start = Offset(sel.x, 0f),
                                end = Offset(sel.x, size.height),
                                strokeWidth = 2f,
                            )
                            drawCircle(color = accentColor, radius = 9f, center = sel)
                            drawCircle(color = Color.White, radius = 4.5f, center = sel)
                        }
                    }
                }
            }

            if (currencyCount <= 2) {
                val chartProviders = remember(hasCryptoPair) {
                    (if (hasCryptoPair) kCryptoProviders else kFiatProviders).filter { it.supportedPeriods.isNotEmpty() }
                }
                var bottomSrcOpen by remember { mutableStateOf(false) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = tr(lang, "chart_source_label"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.weight(1f))
                    Box {
                        OutlinedButton(
                            onClick = { bottomSrcOpen = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, cardBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(providerInfo.name, fontSize = 12.sp)
                        }
                        DropdownMenu(
                            expanded = bottomSrcOpen,
                            onDismissRequest = { bottomSrcOpen = false },
                            containerColor = opaqueMenuBg,
                            tonalElevation = 0.dp,
                        ) {
                            chartProviders.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.name) },
                                    onClick = {
                                        bottomSrcOpen = false
                                        onBottomSourceSelected(p.id)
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
