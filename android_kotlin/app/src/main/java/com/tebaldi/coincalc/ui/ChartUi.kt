package com.tebaldi.coincalc.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tebaldi.coincalc.service.HistoryPoint
import com.tebaldi.coincalc.service.MathEvaluator
import com.tebaldi.coincalc.service.ProviderInfo
import com.tebaldi.coincalc.service.tr
import kotlin.math.roundToInt

private val CHART_PERIODS = listOf("hour", "day", "week", "month", "year", "decade")

@Composable
fun HistoryChartCard(
    baseCode: String,
    targetCode: String,
    currencyCount: Int,
    providerInfo: ProviderInfo,
    period: String,
    history: List<HistoryPoint>,
    decimals: Int,
    lang: String,
    accentColor: Color,
    isGlass: Boolean,
    cardBg: Color,
    cardBorder: Color,
    onPeriodSelected: (String) -> Unit,
) {
    var selectedIdx by remember(history) { mutableStateOf<Int?>(null) }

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
                    val opaqueMenuBg = if (MaterialTheme.colorScheme.background.luminance() < 0.45f) {
                        Color(0xFF1B1F27)
                    } else {
                        Color(0xFFFFFFFF)
                    }
                    DropdownMenu(
                        expanded = periodMenuOpen,
                        onDismissRequest = { periodMenuOpen = false },
                        containerColor = opaqueMenuBg,
                        tonalElevation = 0.dp,
                    ) {
                        CHART_PERIODS.forEach { p ->
                            val supported = providerInfo.supportedPeriods.contains(p)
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

            when {
                currencyCount > 2 -> {
                    Text(
                        tr(lang, "chart_disabled_multi"),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    )
                }
                !providerInfo.supportedPeriods.contains(period) -> {
                    Text(
                        tr(lang, "chart_no_support"),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    )
                }
                history.size < 2 -> {
                    Text(
                        tr(lang, "chart_unavailable"),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    )
                }
                else -> {
                    val values = history.map { it.value }
                    val minV = values.min()
                    val maxV = values.max()
                    val firstV = values.first()
                    val pct = if (firstV > 0) ((values.last() - firstV) / firstV) * 100.0 else 0.0
                    val pos = pct >= 0.0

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
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isGlass) Color.White.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                        ) {
                            Text(
                                "${pt.label}  ·  ${MathEvaluator.formatAmount(pt.value, decimals)} $targetCode",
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
                                strokeWidth = 2.5f,
                            )
                            drawCircle(color = Color.White, radius = 9f, center = sel)
                            drawCircle(color = accentColor, radius = 6f, center = sel)
                        }
                    }
                }
            }
        }
    }
}
