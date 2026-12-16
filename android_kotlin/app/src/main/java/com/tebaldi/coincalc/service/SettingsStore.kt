package com.tebaldi.coincalc.service

import android.content.Context
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AndroidAppSettings(
    val language: String = "pt_BR",
    val theme: String = "glass", // glass | system | light | dark
    val accentColor: Long = 0xFF3584E4L,
    val fontColorMode: String = "auto",
    val fontColor: Long = 0xFFF5F5F7L,
    val bgColorMode: String = "auto",
    val bgColor: Long = 0xFF060508L,
    val autoContrast: Boolean = true,
    val currencyDisplayMode: String = "code_name", // code | code_name | name
    val mobileInputMode: String = "calculator", // calculator | keyboard
    val decimals: Int = 2,
    val mode: String = "simple", // simple | advanced
    val fiatSource: String = "wise",
    val cryptoSource: String = "coingecko",
    val sourceView: String = "fiat",
    val wiseWithTax: Boolean = false,
    val chartPeriod: String = "year",
    val chartCustomStart: String = "",
    val chartCustomEnd: String = "",
    val currencies: List<String> = listOf("USD", "BRL"),
    val columnScales: Map<Int, String> = emptyMap(),
    val lastAmount: String = "100",
    val activeColumn: Int = 0,
    val autoCheckUpdates: Boolean = true,
    val autoUpdate: Boolean = false,
    val dismissedUpdateVersion: String = "",
    val persistLogs: Boolean = false,
    val autoFallbackSource: Boolean = true,
    val chartFallbackMode: String = "manual", // manual | auto
    val dateFormat: String = "auto", // auto | eu | us
    val timeFormat: String = "auto", // auto | 24h | 12h
    val zoomPercent: Int = 100,
)

data class CachedQuote(
    val base: String,
    val rates: Map<String, Double>,
    val updatedAt: String,
)

object SessionLogger {
    private val buffer = ArrayDeque<String>(85)
    private var persist = false
    private var logFile: File? = null
    private var logLang = "pt_BR"
    private var logTimeFormat = "auto"

    fun setFormat(lang: String, timeFormat: String) {
        logLang = lang
        logTimeFormat = timeFormat
    }

    fun init(context: Context, persistLogs: Boolean) {
        persist = persistLogs
        logFile = File(context.filesDir, "coincalc.log")
        if (persist) {
            runCatching {
                logFile?.takeIf { it.exists() }?.readLines()?.takeLast(30)?.forEach {
                    if (buffer.size >= 80) buffer.removeFirst()
                    buffer.addLast(it)
                }
            }
        }
        log("APP", "Session started (Android ${Build.VERSION.RELEASE})")
    }

    fun setPersist(enabled: Boolean) {
        persist = enabled
    }

    @Synchronized
    fun log(category: String, message: String) {
        val ts = formatAppTime(Date(), logLang, logTimeFormat, withSeconds = true)
        val line = "[$ts] [$category] $message"
        if (buffer.size >= 80) buffer.removeFirst()
        buffer.addLast(line)
        if (persist) {
            runCatching {
                logFile?.appendText(line + "\n")
            }
        }
    }

    @Synchronized
    fun recent(maxLines: Int = 35): String = buffer.takeLast(maxLines).joinToString("\n")
}

class SettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("coincalc_prefs", Context.MODE_PRIVATE)

    fun load(): AndroidAppSettings {
        val curs = runCatching {
            val arr = JSONArray(prefs.getString("currencies", "[\"USD\",\"BRL\"]") ?: "[\"USD\",\"BRL\"]")
            List(arr.length()) { arr.getString(it) }.take(4).ifEmpty { listOf("USD", "BRL") }
        }.getOrDefault(listOf("USD", "BRL")).let { if (it.size < 2) listOf("USD", "BRL") else it }

        val scales = runCatching {
            val obj = JSONObject(prefs.getString("columnScales", "{}") ?: "{}")
            buildMap {
                obj.keys().forEach { k ->
                    k.toIntOrNull()?.let { put(it, obj.getString(k)) }
                }
            }
        }.getOrDefault(emptyMap())

        val active = (prefs.getInt("activeColumn", 0)).coerceIn(0, curs.size - 1)
        val disp = prefs.getString("currencyDisplayMode", "code_name") ?: "code_name"
        val inp = prefs.getString("mobileInputMode", "calculator") ?: "calculator"

        return AndroidAppSettings(
            language = prefs.getString("language", "pt_BR") ?: "pt_BR",
            theme = prefs.getString("theme", "glass") ?: "glass",
            accentColor = prefs.getLong("accentColor", 0xFF3584E4L),
            fontColorMode = prefs.getString("fontColorMode", "auto") ?: "auto",
            fontColor = prefs.getLong("fontColor", 0xFFF5F5F7L),
            bgColorMode = prefs.getString("bgColorMode", "auto") ?: "auto",
            bgColor = prefs.getLong("bgColor", 0xFF060508L),
            autoContrast = prefs.getBoolean("autoContrast", true),
            currencyDisplayMode = if (disp in listOf("code", "code_name", "name")) disp else "code_name",
            mobileInputMode = if (inp in listOf("calculator", "keyboard")) inp else "calculator",
            decimals = prefs.getInt("decimals", 2).coerceIn(2, 10),
            mode = prefs.getString("mode", "simple") ?: "simple",
            fiatSource = prefs.getString("fiatSource", "wise") ?: "wise",
            cryptoSource = prefs.getString("cryptoSource", "coingecko") ?: "coingecko",
            sourceView = prefs.getString("sourceView", "fiat") ?: "fiat",
            wiseWithTax = prefs.getBoolean("wiseWithTax", false),
            chartPeriod = prefs.getString("chartPeriod", "year") ?: "year",
            chartCustomStart = prefs.getString("chartCustomStart", "") ?: "",
            chartCustomEnd = prefs.getString("chartCustomEnd", "") ?: "",
            currencies = curs,
            columnScales = scales,
            lastAmount = prefs.getString("lastAmount", "100") ?: "100",
            activeColumn = active,
            autoCheckUpdates = prefs.getBoolean("autoCheckUpdates", true),
            autoUpdate = prefs.getBoolean("autoUpdate", false),
            dismissedUpdateVersion = prefs.getString("dismissedUpdateVersion", "") ?: "",
            persistLogs = prefs.getBoolean("persistLogs", false),
            autoFallbackSource = prefs.getBoolean("autoFallbackSource", true),
            chartFallbackMode = (prefs.getString("chartFallbackMode", "manual") ?: "manual").let { if (it in listOf("manual", "auto")) it else "manual" },
            dateFormat = (prefs.getString("dateFormat", "auto") ?: "auto").let { if (it in listOf("auto", "eu", "us")) it else "auto" },
            timeFormat = (prefs.getString("timeFormat", "auto") ?: "auto").let { if (it in listOf("auto", "24h", "12h")) it else "auto" },
            zoomPercent = prefs.getInt("zoomPercent", 100).coerceIn(75, 150),
        )
    }

    fun save(s: AndroidAppSettings) {
        val cursJson = JSONArray(s.currencies).toString()
        val scalesObj = JSONObject()
        s.columnScales.forEach { (k, v) -> scalesObj.put(k.toString(), v) }
        prefs.edit()
            .putString("language", s.language)
            .putString("theme", s.theme)
            .putLong("accentColor", s.accentColor)
            .putString("fontColorMode", s.fontColorMode)
            .putLong("fontColor", s.fontColor)
            .putString("bgColorMode", s.bgColorMode)
            .putLong("bgColor", s.bgColor)
            .putBoolean("autoContrast", s.autoContrast)
            .putString("currencyDisplayMode", s.currencyDisplayMode)
            .putString("mobileInputMode", s.mobileInputMode)
            .putInt("decimals", s.decimals)
            .putString("mode", s.mode)
            .putString("fiatSource", s.fiatSource)
            .putString("cryptoSource", s.cryptoSource)
            .putString("sourceView", s.sourceView)
            .putBoolean("wiseWithTax", s.wiseWithTax)
            .putString("chartPeriod", s.chartPeriod)
            .putString("chartCustomStart", s.chartCustomStart)
            .putString("chartCustomEnd", s.chartCustomEnd)
            .putString("currencies", cursJson)
            .putString("columnScales", scalesObj.toString())
            .putString("lastAmount", s.lastAmount)
            .putInt("activeColumn", s.activeColumn)
            .putBoolean("autoCheckUpdates", s.autoCheckUpdates)
            .putBoolean("autoUpdate", s.autoUpdate)
            .putString("dismissedUpdateVersion", s.dismissedUpdateVersion)
            .putBoolean("persistLogs", s.persistLogs)
            .putBoolean("autoFallbackSource", s.autoFallbackSource)
            .putString("chartFallbackMode", s.chartFallbackMode)
            .putString("dateFormat", s.dateFormat)
            .putString("timeFormat", s.timeFormat)
            .putInt("zoomPercent", s.zoomPercent)
            .apply()
    }

    fun saveCachedRates(source: String, base: String, rates: Map<String, Double>, updatedAt: String) {
        val ratesObj = JSONObject()
        rates.forEach { (k, v) -> ratesObj.put(k, v) }
        val wrap = JSONObject()
            .put("base", base)
            .put("updatedAt", updatedAt)
            .put("rates", ratesObj)
        prefs.edit().putString("cache_$source", wrap.toString()).apply()
    }

    fun loadCachedRates(source: String): CachedQuote? = runCatching {
        val raw = prefs.getString("cache_$source", null) ?: return null
        val obj = JSONObject(raw)
        val ratesObj = obj.getJSONObject("rates")
        val map = mutableMapOf<String, Double>()
        ratesObj.keys().forEach { k -> map[k] = ratesObj.getDouble(k) }
        CachedQuote(
            base = obj.optString("base", "USD"),
            rates = map,
            updatedAt = obj.optString("updatedAt", ""),
        )
    }.getOrNull()
}
