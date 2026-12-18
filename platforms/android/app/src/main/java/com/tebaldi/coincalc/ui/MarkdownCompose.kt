package com.tebaldi.coincalc.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Suppress("DEPRECATION")
@Composable
fun MarkdownBlockView(markdown: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val baseColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val linkColor = MaterialTheme.colorScheme.primary
    val baseStyle = MaterialTheme.typography.bodyMedium.copy(color = baseColor)

    val rawLines = markdown.lines().toMutableList()
    while (rawLines.isNotEmpty() && (rawLines.first().isBlank() || rawLines.first().trimStart().startsWith("🌐"))) {
        rawLines.removeAt(0)
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rawLines.forEach { raw ->
            val s = raw.trim()
            if (s.isEmpty()) {
                Spacer(Modifier.height(4.dp))
                return@forEach
            }
            if (s == "---") {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                return@forEach
            }
            val indent = raw.length - raw.trimStart().length
            when {
                s.startsWith("# ") -> {
                    MdInlineText(
                        line = s.drop(2).trim(),
                        style = baseStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        linkColor = linkColor,
                        ctx = ctx,
                    )
                }
                s.startsWith("## ") -> {
                    Spacer(Modifier.height(4.dp))
                    MdInlineText(
                        line = s.drop(3).trim(),
                        style = baseStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        linkColor = linkColor,
                        ctx = ctx,
                    )
                }
                s.startsWith("### ") -> {
                    MdInlineText(
                        line = s.drop(4).trim(),
                        style = baseStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                        linkColor = linkColor,
                        ctx = ctx,
                    )
                }
                s.startsWith("- ") || s.startsWith("* ") || s.startsWith("• ") -> {
                    Row(modifier = Modifier.padding(start = if (indent >= 2) 16.dp else 6.dp)) {
                        Text("•  ", style = baseStyle)
                        MdInlineText(
                            line = s.drop(2).trim(),
                            style = baseStyle,
                            linkColor = linkColor,
                            ctx = ctx,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                s.startsWith("> ") -> {
                    MdInlineText(
                        line = s.drop(2).trim(),
                        style = baseStyle.copy(fontStyle = FontStyle.Italic, color = mutedColor),
                        linkColor = linkColor,
                        ctx = ctx,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                else -> {
                    MdInlineText(line = s, style = baseStyle, linkColor = linkColor, ctx = ctx)
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun MdInlineText(
    line: String,
    style: TextStyle,
    linkColor: Color,
    ctx: Context,
    modifier: Modifier = Modifier,
) {
    val annotated = buildMdAnnotatedString(line, linkColor)
    ClickableText(
        text = annotated,
        style = style,
        modifier = modifier,
        onClick = { offset ->
            annotated.getStringAnnotations(tag = "URL", start = offset, end = offset)
                .firstOrNull()?.let { ann ->
                    runCatching {
                        ctx.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(ann.item))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
        },
    )
}

private fun buildMdAnnotatedString(line: String, linkColor: Color): AnnotatedString {
    val pattern = Regex("(\\[[^\\]]+\\]\\([^)\\s]+\\)|`[^`]+`|\\*\\*[^*]+\\*\\*|\\*[^*]+\\*)")
    return buildAnnotatedString {
        var pos = 0
        for (m in pattern.findAll(line)) {
            if (m.range.first > pos) {
                append(line.substring(pos, m.range.first))
            }
            val tok = m.value
            when {
                tok.startsWith("[") -> {
                    val sep = tok.indexOf("](")
                    val label = tok.substring(1, sep)
                    var url = tok.substring(sep + 2, tok.length - 1)
                    if (!url.startsWith("http://") && !url.startsWith("https://")) {
                        url = "https://github.com/TebaldiMaster/CoinCalc/blob/main/" + url.removePrefix("./")
                    }
                    pushStringAnnotation(tag = "URL", annotation = url)
                    pushStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
                    append(label)
                    pop()
                    pop()
                }
                tok.startsWith("`") -> {
                    pushStyle(SpanStyle(fontFamily = FontFamily.Monospace))
                    append(tok.substring(1, tok.length - 1))
                    pop()
                }
                tok.startsWith("**") -> {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(tok.substring(2, tok.length - 2))
                    pop()
                }
                else -> {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(tok.substring(1, tok.length - 1))
                    pop()
                }
            }
            pos = m.range.last + 1
        }
        if (pos < line.length) {
            append(line.substring(pos))
        }
    }
}
