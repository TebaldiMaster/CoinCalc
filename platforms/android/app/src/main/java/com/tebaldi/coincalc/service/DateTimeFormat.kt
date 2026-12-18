package com.tebaldi.coincalc.service

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun resolveDateStyle(lang: String, dateFormat: String): String {
    if (dateFormat == "eu" || dateFormat == "us") return dateFormat
    return when (lang) {
        "en" -> "us"
        "ja" -> "ymd"
        else -> "eu"
    }
}

fun resolveTimeStyle(lang: String, timeFormat: String): String {
    if (timeFormat == "24h" || timeFormat == "12h") return timeFormat
    return if (lang == "en") "12h" else "24h"
}

fun parseAnyDateTime(raw: String?): Date? {
    val s = raw?.trim().orEmpty()
    if (s.isEmpty()) return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss",
        "dd/MM/yyyy HH:mm:ss",
        "MM/dd/yyyy HH:mm:ss",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd",
    )
    for (p in patterns) {
        runCatching {
            val sdf = SimpleDateFormat(p, Locale.US).apply { isLenient = false }
            return sdf.parse(s)
        }
    }
    return null
}

fun formatAppDate(date: Date, lang: String, dateFormat: String): String {
    val pat = when (resolveDateStyle(lang, dateFormat)) {
        "us" -> "MM/dd/yyyy"
        "ymd" -> "yyyy/MM/dd"
        else -> "dd/MM/yyyy"
    }
    return SimpleDateFormat(pat, Locale.US).format(date)
}

fun formatShortDate(date: Date, lang: String, dateFormat: String): String {
    val style = resolveDateStyle(lang, dateFormat)
    val pat = if (style == "us" || style == "ymd") "MM/dd" else "dd/MM"
    return SimpleDateFormat(pat, Locale.US).format(date)
}

fun formatAppTime(date: Date, lang: String, timeFormat: String, withSeconds: Boolean = true): String {
    val style = resolveTimeStyle(lang, timeFormat)
    val pat = if (style == "12h") {
        if (withSeconds) "hh:mm:ss a" else "hh:mm a"
    } else {
        if (withSeconds) "HH:mm:ss" else "HH:mm"
    }
    return SimpleDateFormat(pat, Locale.US).format(date)
}

fun formatAppDateTime(raw: String, lang: String, dateFormat: String, timeFormat: String): String {
    val d = parseAnyDateTime(raw) ?: return raw
    return "${formatAppDate(d, lang, dateFormat)} ${formatAppTime(d, lang, timeFormat, withSeconds = true)}"
}

fun formatHistoryPointLabel(
    tsSeconds: Long,
    period: String,
    lang: String,
    dateFormat: String,
    timeFormat: String,
    spanDays: Long? = null,
): String {
    val d = Date(tsSeconds * 1000L)
    if (period == "hour" || (period == "custom" && spanDays != null && spanDays <= 2L)) {
        return formatAppTime(d, lang, timeFormat, withSeconds = false)
    }
    if (period == "day" || period == "week" || (period == "custom" && spanDays != null && spanDays <= 14L)) {
        return "${formatShortDate(d, lang, dateFormat)} ${formatAppTime(d, lang, timeFormat, withSeconds = false)}"
    }
    return formatAppDate(d, lang, dateFormat)
}

fun parseIsoDateOnly(iso: String): Date? {
    val t = iso.trim()
    if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(t)) return null
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(t)
    }.getOrNull()
}

fun dateToIso(date: Date): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

fun defaultCustomDatesIso(): Pair<String, String> {
    val cal = Calendar.getInstance()
    val endIso = dateToIso(cal.time)
    cal.add(Calendar.DAY_OF_YEAR, -90)
    val startIso = dateToIso(cal.time)
    return startIso to endIso
}

fun validateCustomDateRange(startIso: String, endIso: String): String? {
    val s = parseIsoDateOnly(startIso) ?: return "custom_date_invalid"
    val e = parseIsoDateOnly(endIso) ?: return "custom_date_invalid"
    if (!s.before(e)) return "custom_date_inverted"
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    if (e.after(cal.time)) return "custom_date_future"
    return null
}
