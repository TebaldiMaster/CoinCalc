package com.tebaldi.coincalc.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.tebaldi.coincalc.model.isCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.util.Date

const val ANDROID_APP_VERSION = "0.5.3"
const val FORMSPREE_ENDPOINT = "https://formspree.io/f/xbgykaap"
const val GITHUB_ISSUES_NEW_URL = "https://github.com/TebaldiMaster/CoinCalc/issues/new"
private val EMAIL_RE = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")

data class ErrorCatalogEntry(
    val code: String,
    val shortName: String,
    val description: String,
)

val kErrorCatalog = mapOf(
    "CC-NET-001" to ErrorCatalogEntry("CC-NET-001", "QUOTE_TIMEOUT", "Falha de rede ou timeout ao buscar cotações online na fonte selecionada."),
    "CC-HIST-002" to ErrorCatalogEntry("CC-HIST-002", "CHART_HISTORY_FAILED", "Falha ao carregar série histórica do gráfico para o par e período selecionados."),
    "CC-SRC-003" to ErrorCatalogEntry("CC-SRC-003", "UNSUPPORTED_PAIR", "Uma ou mais moedas selecionadas não possuem cotação disponível nesta fonte."),
    "CC-UI-004" to ErrorCatalogEntry("CC-UI-004", "UNEXPECTED_UI_ERROR", "Erro inesperado de execução ou interface no aplicativo."),
    "CC-VAL-005" to ErrorCatalogEntry("CC-VAL-005", "INVALID_DATE_RANGE", "Intervalo de datas inválido ou invertido (data inicial deve ser anterior à final)."),
    "CC-UPD-006" to ErrorCatalogEntry("CC-UPD-006", "UPDATE_CHECK_FAILED", "Não foi possível consultar ou aplicar a atualização automática na plataforma."),
    "CC-IO-007" to ErrorCatalogEntry("CC-IO-007", "STORAGE_IO_ERROR", "Erro ao ler ou gravar configurações ou arquivos locais."),
    "CC-CLIP-008" to ErrorCatalogEntry("CC-CLIP-008", "CLIPBOARD_UNAVAILABLE", "Não foi possível gravar na área de transferência do sistema."),
    "CC-DATA-009" to ErrorCatalogEntry("CC-DATA-009", "SOURCE_READ_STALLED", "A fonte oficial de um cartão não pôde ser lida há mais de 48 horas."),
    "CC-DATA-010" to ErrorCatalogEntry("CC-DATA-010", "SOURCE_RULE_REVOKED", "Tarifa ou imposto de um cartão revogado pela fonte oficial."),
    "CC-SRC-013" to ErrorCatalogEntry("CC-SRC-013", "INVALID_RESPONSE", "A fonte respondeu com erro ou com dados inválidos."),
    "CC-CRASH-001" to ErrorCatalogEntry("CC-CRASH-001", "UNHANDLED_EXCEPTION", "Exceção não tratada capturada no encerramento inesperado da sessão anterior."),
)

fun errorSubjectLine(code: String): String {
    val short = kErrorCatalog[code]?.shortName ?: "APP_ERROR"
    return "$code $short".replace(Regex("[\r\n]"), " ").trim()
}

fun sanitizeLogText(text: String): String =
    text.replace(Regex("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F]"), "")
        .replace(Regex("/data/user/[0-9]+/[^\\s/]+"), "/data/app/[redacted]")
        .replace(Regex("(?<=sendAmount=)[^&\\s]+"), "[redacted]")

/** Off until the app is in the official stores. A preference saved before that has no effect. */
const val AUTO_UPDATE_AVAILABLE = false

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
    val copyStyle: String = "sides", // pure | sides | terms
    val cryptoUnit: String = "auto", // auto | manual
    val decimals: Int = 2,
    val mode: String = "simple", // simple | advanced
    val fiatSource: String = "wise",
    val cryptoSource: String = "coingecko",
    val sourceView: String = "fiat",
    val cards: Map<String, Map<String, String>> = emptyMap(),
    val wiseWithTax: Boolean = false,
    val cardPrefs: Map<String, Map<String, String>> = emptyMap(), // "" (every card), currency or card ID
    val wiseShare: String = "tax", // tax | ask | never: send the typed amount, only while its tax option applies
    val rateUpdate: String = "always", // always | click | ask
    val quoteDays: Int = 3, // business days that a stored official quote is valid
    val catalogMethod: String = "incremental", // incremental, selective or full
    val catalogBackups: Int = 3, // previous catalogs, besides the one in use and the copy inside the app
    val chartPeriod: String = "year",
    val chartCustomStart: String = "",
    val chartCustomEnd: String = "",
    val currencies: List<String> = listOf("USD", "BRL"),
    val columnScales: Map<Int, String> = emptyMap(),
    val chosenUnits: Map<String, String> = emptyMap(), // by currency, while a smaller unit is shown
    val lastAmount: String = "100",
    val activeColumn: Int = 0,
    val autoCheckUpdates: Boolean = true,
    val autoUpdate: Boolean = false,
    val dismissedUpdateVersion: String = "",
    val persistLogs: Boolean = false,
    val deleteLogsAfter7Days: Boolean = true,
    val autoFallbackSource: Boolean = true,
    val tariffToleranceDays: Int = 3, // business days without reconfirmation of a card tariff
    val chartFallbackMode: String = "manual", // manual | auto
    val chartSourceSync: String = "auto", // auto | manual
    val chartSource: String = "",
    val chartSyncPrompted: Boolean = false,
    val chartLineColors: Map<Int, Long> = emptyMap(),
    val dateFormat: String = "auto", // auto | eu | us
    val timeFormat: String = "auto", // auto | 24h | 12h
    val zoomPercent: Int = 100,
) {
    /** Wise deductions exist only for a fiat exchange with Wise selected. */
    fun wiseTaxApplies(paying: Boolean) = wiseWithTax && !paying && fiatSource == "wise" && sourceView != "crypto" &&
        currencies.none { isCrypto(it) }

    /** [consent] is the answer to "ask" in this session, or null before it. */
    fun sharesAmount(paying: Boolean, consent: Boolean?) =
        wiseTaxApplies(paying) && (wiseShare == "tax" || wiseShare == "ask" && consent == true)
    fun asksToShare(paying: Boolean, consent: Boolean?) = wiseTaxApplies(paying) && wiseShare == "ask" && consent == null
}

data class CachedQuote(
    val base: String,
    val rates: Map<String, Double>,
    val updatedAt: String,
)

object SessionLogger {
    private val buffer = ArrayDeque<Pair<Long, String>>(85)
    private var persist = false
    private var deleteAfter7Days = true
    private var logFile: File? = null
    private var logLang = "pt_BR"
    private var logTimeFormat = "auto"

    fun setFormat(lang: String, timeFormat: String) {
        logLang = lang
        logTimeFormat = timeFormat
    }

    @Synchronized
    fun pruneOldEntries() {
        if (!deleteAfter7Days) return
        val cutoff = System.currentTimeMillis() - (7L * 24L * 3600L * 1000L)
        while (buffer.isNotEmpty() && buffer.first().first < cutoff) {
            buffer.removeFirst()
        }
        if (persist) {
            runCatching {
                val f = logFile ?: return@runCatching
                if (f.exists()) {
                    val kept = f.readLines().filter { line ->
                        val sep = line.indexOf('|')
                        val ts = if (sep > 0) line.substring(0, sep).toLongOrNull() else null
                        ts == null || ts >= cutoff
                    }
                    f.writeText(kept.joinToString("\n") + if (kept.isNotEmpty()) "\n" else "")
                }
            }
        }
    }

    fun init(context: Context, persistLogs: Boolean, deleteAfter7d: Boolean = true) {
        persist = persistLogs
        deleteAfter7Days = deleteAfter7d
        logFile = File(context.filesDir, "coincalc.log")
        buffer.clear()
        val cutoff = System.currentTimeMillis() - (7L * 24L * 3600L * 1000L)
        if (persist) {
            runCatching {
                val f = logFile ?: return@runCatching
                if (f.exists()) {
                    val lines = f.readLines()
                    val kept = mutableListOf<String>()
                    lines.takeLast(80).forEach { raw ->
                        val sep = raw.indexOf('|')
                        val ts = if (sep > 0) raw.substring(0, sep).toLongOrNull() else null
                        if (ts != null) {
                            if (!deleteAfter7d || ts >= cutoff) {
                                kept.add(raw)
                                buffer.addLast(ts to raw.substring(sep + 1))
                            }
                        } else if (!deleteAfter7d) {
                            kept.add(raw)
                            buffer.addLast(System.currentTimeMillis() to raw)
                        }
                    }
                    if (deleteAfter7d && kept.size < lines.size) {
                        f.writeText(kept.joinToString("\n") + if (kept.isNotEmpty()) "\n" else "")
                    }
                }
            }
        }
        log("APP", "Session started (Android ${Build.VERSION.RELEASE})")
    }

    fun setPersist(enabled: Boolean, deleteAfter7d: Boolean = deleteAfter7Days) {
        persist = enabled
        deleteAfter7Days = deleteAfter7d
        if (persist && deleteAfter7Days) {
            pruneOldEntries()
        }
    }

    @Synchronized
    fun log(category: String, message: String) {
        val nowMs = System.currentTimeMillis()
        val ts = formatAppTime(Date(nowMs), logLang, logTimeFormat, withSeconds = true)
        val line = "[$ts] [$category] ${sanitizeLogText(message)}"
        if (buffer.size >= 80) buffer.removeFirst()
        buffer.addLast(nowMs to line)
        if (persist) {
            runCatching {
                logFile?.appendText("$nowMs|$line\n")
            }
        }
    }

    @Synchronized
    fun recent(maxLines: Int = 35): String = buffer.takeLast(maxLines).joinToString("\n") { it.second }

    fun recordCrashReport(context: Context, excType: String, stackTrace: String) {
        runCatching {
            val file = File(context.filesDir, "last_crash.json")
            val obj = JSONObject()
                .put("code", "CC-CRASH-001")
                .put("exception", sanitizeLogText(excType).take(120))
                .put("traceback", sanitizeLogText(stackTrace).take(2000))
                .put("logs", sanitizeLogText(recent()))
                .put("timestamp", Date().toString())
            file.writeText(obj.toString())
        }
    }

    fun consumePendingCrash(context: Context): JSONObject? = runCatching {
        val file = File(context.filesDir, "last_crash.json")
        if (!file.exists()) return null
        val txt = file.readText()
        file.delete()
        JSONObject(txt)
    }.getOrNull()
}

fun buildErrorReportBody(
    code: String,
    summary: String,
    details: String,
    source: String = "",
    currencies: String = "",
    replyEmail: String = "",
    userContext: String = "",
    extraLogs: String = "",
): String {
    val subjToken = errorSubjectLine(code)
    val desc = kErrorCatalog[code]?.description ?: summary
    val cleanReply = replyEmail.replace(Regex("[\r\n]"), "").trim().take(120)
    val contact = cleanReply.ifEmpty { "Anônimo" }
    val safeCtx = sanitizeLogText(userContext).trim()
    val logs = sanitizeLogText(extraLogs.ifEmpty { SessionLogger.recent() }).ifEmpty { "(sem logs recentes)" }
    val plat = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) • CoinCalc v$ANDROID_APP_VERSION"

    return buildString {
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("▎ ERRO DETECTADO")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("Código: $subjToken")
        appendLine("Descrição: $desc")
        appendLine()
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("▎ CONTATO")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("E-mail para resposta: $contact")
        appendLine()
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("▎ RESUMO & PLATAFORMA")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("Resumo: ${sanitizeLogText(summary)}")
        appendLine("Fonte: ${source.ifEmpty { "-" }}")
        appendLine("Moedas: ${currencies.ifEmpty { "-" }}")
        appendLine("Plataforma: $plat")
        appendLine()
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("▎ CONTEXTO DO USUÁRIO")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine(safeCtx.ifEmpty { "(não informado)" })
        appendLine()
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("▎ LOGS RECENTES")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine(logs)
        val det = sanitizeLogText(details).trim()
        if (det.isNotEmpty()) {
            appendLine()
            appendLine("Detalhes técnicos:")
            appendLine(det)
        }
    }
}

fun buildFeedbackReportBody(message: String, replyEmail: String = ""): String {
    val cleanReply = replyEmail.replace(Regex("[\r\n]"), "").trim().take(120)
    val contact = cleanReply.ifEmpty { "Anônimo" }
    val plat = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) • CoinCalc v$ANDROID_APP_VERSION"
    return listOf(
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        "▎ FEEDBACK DO USUÁRIO",
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        sanitizeLogText(message).trim(),
        "",
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        "▎ CONTATO & PLATAFORMA",
        "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━",
        "E-mail para resposta: $contact",
        "Plataforma: $plat",
    ).joinToString("\n")
}

suspend fun sendFormspreeReport(
    reportType: String,
    subject: String,
    messageBody: String,
    replyEmail: String = "",
): Pair<Boolean, String> = withContext(Dispatchers.IO) {
    runCatching {
        val cleanSubj = subject.replace(Regex("[\r\n]"), " ").trim().take(140)
        val cleanEmail = replyEmail.replace(Regex("[\r\n]"), "").trim().take(120)
        val json = JSONObject()
            .put("type", reportType)
            .put("subject", cleanSubj)
            .put("_subject", cleanSubj)
            .put("message", messageBody)
        if (cleanEmail.isNotEmpty() && EMAIL_RE.matches(cleanEmail)) {
            json.put("email", cleanEmail)
        }
        val conn = URI(FORMSPREE_ENDPOINT).toURL().openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        conn.setRequestProperty("Accept", "application/json")
        conn.setRequestProperty("User-Agent", "CoinCalc/$ANDROID_APP_VERSION (Android)")
        try {
            conn.outputStream.use { it.write(json.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code in 200..299) {
                true to ""
            } else {
                false to "HTTP $code"
            }
        } finally {
            conn.disconnect()
        }
    }.getOrElse { false to (it.message ?: "Network error") }
}

fun openExternalGithubIssue(
    context: Context,
    title: String,
    body: String,
    labels: String = "report bug",
) {
    val safeTitle = sanitizeLogText(title).replace(EMAIL_RE, "[redacted-email]")
        .replace(Regex("[\r\n]"), " ").trim().take(120)
    val safeBody = sanitizeLogText(body).replace(EMAIL_RE, "[redacted-email]").take(2200)
    val uri = Uri.parse(GITHUB_ISSUES_NEW_URL).buildUpon()
        .appendQueryParameter("title", safeTitle)
        .appendQueryParameter("body", safeBody)
        .appendQueryParameter("labels", labels)
        .build()
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

class SettingsStore(context: Context) {
    private companion object { var onceCleared = false }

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

        val lineColors = runCatching {
            val obj = JSONObject(prefs.getString("chartLineColors", "{}") ?: "{}")
            buildMap {
                obj.keys().forEach { k ->
                    k.toIntOrNull()?.let { put(it, obj.getLong(k)) }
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
            cryptoUnit = if (prefs.getString("cryptoUnit", null) == "manual") "manual" else "auto",
            copyStyle = prefs.getString("copyStyle", null)?.takeIf { it in copyStyles } ?: "sides",
            decimals = prefs.getInt("decimals", 2).coerceIn(2, 10),
            mode = prefs.getString("mode", "simple") ?: "simple",
            fiatSource = prefs.getString("fiatSource", "wise") ?: "wise",
            cryptoSource = prefs.getString("cryptoSource", "coingecko") ?: "coingecko",
            sourceView = prefs.getString("sourceView", "fiat") ?: "fiat",
            cards = maps("cards"),
            cardPrefs = maps("cardPrefs").also { onceCleared = true },
            wiseWithTax = prefs.getBoolean("wiseWithTax", false),
            wiseShare = (prefs.getString("wiseShare", "tax") ?: "tax").let { if (it in listOf("tax", "ask", "never")) it else "ask" },
            rateUpdate = (prefs.getString("rateUpdate", "always") ?: "always").let { if (it in listOf("always", "click", "ask")) it else "always" },
            quoteDays = prefs.getInt("quoteDays", 3).coerceIn(0, 30),
            catalogMethod = prefs.getString("catalogMethod", null)?.takeIf { it in listOf("incremental", "selective", "full") } ?: "incremental",
            catalogBackups = prefs.getInt("catalogBackups", 3).coerceIn(0, 10),
            chartPeriod = prefs.getString("chartPeriod", "year") ?: "year",
            chartCustomStart = prefs.getString("chartCustomStart", "") ?: "",
            chartCustomEnd = prefs.getString("chartCustomEnd", "") ?: "",
            currencies = curs,
            columnScales = scales,
            chosenUnits = runCatching {
                val obj = JSONObject(prefs.getString("chosenUnits", "{}") ?: "{}")
                obj.keys().asSequence().associateWith { obj.getString(it) }
            }.getOrDefault(emptyMap()),
            lastAmount = prefs.getString("lastAmount", "100") ?: "100",
            activeColumn = active,
            autoCheckUpdates = prefs.getBoolean("autoCheckUpdates", true),
            autoUpdate = AUTO_UPDATE_AVAILABLE && prefs.getBoolean("autoUpdate", false),
            dismissedUpdateVersion = prefs.getString("dismissedUpdateVersion", "") ?: "",
            persistLogs = prefs.getBoolean("persistLogs", false),
            deleteLogsAfter7Days = prefs.getBoolean("deleteLogsAfter7Days", true),
            autoFallbackSource = prefs.getBoolean("autoFallbackSource", true),
            tariffToleranceDays = prefs.getInt("tariffToleranceDays", 3).coerceIn(0, 30),
            chartFallbackMode = (prefs.getString("chartFallbackMode", "manual") ?: "manual").let { if (it in listOf("manual", "auto")) it else "manual" },
            chartSourceSync = (prefs.getString("chartSourceSync", "auto") ?: "auto").let { if (it in listOf("auto", "manual")) it else "auto" },
            chartSource = prefs.getString("chartSource", "") ?: "",
            chartSyncPrompted = prefs.getBoolean("chartSyncPrompted", false),
            chartLineColors = lineColors,
            dateFormat = (prefs.getString("dateFormat", "auto") ?: "auto").let { if (it in listOf("auto", "eu", "us")) it else "auto" },
            timeFormat = (prefs.getString("timeFormat", "auto") ?: "auto").let { if (it in listOf("auto", "24h", "12h")) it else "auto" },
            zoomPercent = prefs.getInt("zoomPercent", 100).coerceIn(75, 150),
        )
    }

    private fun maps(name: String): Map<String, Map<String, String>> = runCatching {
        val obj = JSONObject(prefs.getString(name, "{}") ?: "{}")
        obj.keys().asSequence().associateWith { key ->
            val fields = obj.getJSONObject(key)
            fields.keys().asSequence().associateWith { fields.getString(it) }
                // "once" is valid until the app closes, not until the screen rotates.
                .filterNot { !onceCleared && it.key == "fallback" && it.value == "once" }
        }
    }.getOrDefault(emptyMap())

    fun save(s: AndroidAppSettings) {
        val cursJson = JSONArray(s.currencies).toString()
        val scalesObj = JSONObject()
        s.columnScales.forEach { (k, v) -> scalesObj.put(k.toString(), v) }
        val colorsObj = JSONObject()
        s.chartLineColors.forEach { (k, v) -> colorsObj.put(k.toString(), v) }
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
            .putString("copyStyle", s.copyStyle)
            .putString("cryptoUnit", s.cryptoUnit)
            .putInt("decimals", s.decimals)
            .putString("mode", s.mode)
            .putString("fiatSource", s.fiatSource)
            .putString("cryptoSource", s.cryptoSource)
            .putString("sourceView", s.sourceView)
            .putString("cards", JSONObject(s.cards).toString())
            .putBoolean("wiseWithTax", s.wiseWithTax)
            .putString("cardPrefs", JSONObject(s.cardPrefs).toString())
            .putString("wiseShare", s.wiseShare)
            .putString("rateUpdate", s.rateUpdate)
            .putInt("quoteDays", s.quoteDays)
            .putString("catalogMethod", s.catalogMethod)
            .putInt("catalogBackups", s.catalogBackups)
            .putString("chartPeriod", s.chartPeriod)
            .putString("chartCustomStart", s.chartCustomStart)
            .putString("chartCustomEnd", s.chartCustomEnd)
            .putString("currencies", cursJson)
            .putString("columnScales", scalesObj.toString())
            .putString("chosenUnits", JSONObject(s.chosenUnits).toString())
            .putString("lastAmount", s.lastAmount)
            .putInt("activeColumn", s.activeColumn)
            .putBoolean("autoCheckUpdates", s.autoCheckUpdates)
            .putBoolean("autoUpdate", s.autoUpdate)
            .putString("dismissedUpdateVersion", s.dismissedUpdateVersion)
            .putBoolean("persistLogs", s.persistLogs)
            .putBoolean("deleteLogsAfter7Days", s.deleteLogsAfter7Days)
            .putBoolean("autoFallbackSource", s.autoFallbackSource)
            .putInt("tariffToleranceDays", s.tariffToleranceDays)
            .putString("chartFallbackMode", s.chartFallbackMode)
            .putString("chartSourceSync", s.chartSourceSync)
            .putString("chartSource", s.chartSource)
            .putBoolean("chartSyncPrompted", s.chartSyncPrompted)
            .putString("chartLineColors", colorsObj.toString())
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
