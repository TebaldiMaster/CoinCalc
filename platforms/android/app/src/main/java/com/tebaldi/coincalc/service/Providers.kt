package com.tebaldi.coincalc.service

import com.tebaldi.coincalc.model.getCurrency
import com.tebaldi.coincalc.model.isCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class ProviderInfo(
    val id: String,
    val name: String,
    val supportedPeriods: Set<String> = emptySet(),
    val supportsTax: Boolean = false,
)

val kFiatProviders = listOf(
    ProviderInfo("wise", "Wise", emptySet(), supportsTax = true),
    ProviderInfo("yahoo", "Yahoo Finance", setOf("hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "custom")),
    ProviderInfo("awesome", "AwesomeAPI", setOf("week", "15d", "month", "3m", "6m", "year")),
    ProviderInfo("frankfurter", "Frankfurter (BCE)", setOf("week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "custom")),
    ProviderInfo("bcb", "Banco Central do Brasil (PTAX)", setOf("week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "30y", "custom")),
    ProviderInfo("boc", "Bank of Canada", setOf("week", "15d", "month", "3m", "6m", "year", "decade", "custom")),
    ProviderInfo("erapi", "ExchangeRate-API", emptySet()),
)

val kCryptoProviders = listOf(
    ProviderInfo("coingecko", "CoinGecko", setOf("hour", "day", "week", "15d", "month", "3m", "6m", "year")),
    ProviderInfo("binance", "Binance", setOf("hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "custom")),
    ProviderInfo("kraken", "Kraken", setOf("hour", "day", "week", "15d", "month", "3m", "6m", "year")),
    ProviderInfo("yahoo_crypto", "Yahoo Finance (Crypto)", setOf("hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "custom")),
)

val kChartColorPresets: List<Pair<String, Long>> = listOf(
    "color_blue" to 0xFF3584E4L,
    "color_emerald" to 0xFF2EC27EL,
    "color_purple" to 0xFF9141ACL,
    "color_orange" to 0xFFE66100L,
    "color_red" to 0xFFE01B24L,
    "color_pink" to 0xFFD14D72L,
    "color_teal" to 0xFF2190A4L,
    "color_graphite" to 0xFF1C1E24L,
    "color_light_gray" to 0xFFCBD5E1L,
    "color_white" to 0xFFFFFFFFL,
)

val kOrderedChartPeriods: List<String> = listOf(
    "hour", "day", "week", "15d", "month", "3m", "6m", "year", "decade", "15y", "20y", "30y", "custom",
)

fun supportedPeriodsForCategory(hasCrypto: Boolean): Set<String> =
    (if (hasCrypto) kCryptoProviders else kFiatProviders).flatMapTo(mutableSetOf()) { it.supportedPeriods }


data class ChartCascadeResult(
    val points: List<HistoryPoint>,
    val usedSource: String,
    val resolvedPeriod: String,
    val errorDetail: String?,
)

suspend fun resolveChartCascade(
    preferredSource: String,
    requestedPeriod: String,
    hasCrypto: Boolean,
    base: String,
    target: String,
    customStart: String = "",
    customEnd: String = "",
    userSelectedPeriod: Boolean = false,
): ChartCascadeResult {
    var lastErr: String? = null
    val attempts = NativeCore.run(7, preferredSource, requestedPeriod,
        if (hasCrypto) 1 else 0, if (userSelectedPeriod) 1 else 0).orEmpty()
    for (attempt in attempts.lineSequence().filter(String::isNotEmpty)) {
        val (source, period) = attempt.split('\t', limit = 2)
        val points = try {
            fetchHistory(source, base, target, period, customStart, customEnd)
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            lastErr = error.message
            emptyList()
        }
        if (points.size >= 2) return ChartCascadeResult(points, source, period, null)
    }
    return ChartCascadeResult(emptyList(), preferredSource, requestedPeriod, lastErr ?: "No data for $base->$target")
}

fun getProviderInfo(id: String): ProviderInfo =
    (kFiatProviders + kCryptoProviders).firstOrNull { it.id == id } ?: kFiatProviders.first()

fun effectiveChartSource(source: String, hasCrypto: Boolean): String {
    val info = getProviderInfo(source)
    return if (info.supportedPeriods.isEmpty()) {
        if (hasCrypto) "coingecko" else "yahoo"
    } else source
}

data class WiseFeeInfo(
    val fee: Double,
    val feePct: Double,
    val send: Double,
    val effectiveRate: Double,
)

data class QuoteResult(
    val base: String,
    val rates: Map<String, Double>,
    val updatedAt: String,
    val effectiveRates: Map<String, Double> = emptyMap(),
    val wiseFees: Map<String, WiseFeeInfo> = emptyMap(),
    val usedFiatSource: String? = null,
    val usedCryptoSource: String? = null,
)

data class HistoryPoint(
    val timestamp: Long,
    val label: String,
    val value: Double,
)

data class ReleaseUpdateInfo(
    val status: String, // up_to_date | update_available | error
    val latestVersion: String = "",
    val releaseUrl: String = "",
    val apkDownloadUrl: String = "",
    val summary: String = "",
    val changelogBody: String = "",
    val errorDetail: String = "",
    val channel: String = "",
)

private const val MAX_JSON_BYTES = 2 * 1024 * 1024
private const val MAX_APK_BYTES = 80 * 1024 * 1024

/**
 * Latest closing PTAX, with the time published by the Central Bank.
 * The rates are BRL per USD. For another [base], they include the currencies per USD from the table of the
 * same day. The table can come out later than the closing, so a previous day may be used.
 */
suspend fun fetchOfficialPtax(base: String, day: String = ""): CachedQuote = withContext(Dispatchers.IO) {
    val now = parseIsoDateOnly(day) ?: Date()
    val fmt = SimpleDateFormat("MM-dd-yyyy", Locale.US)
    val value = JSONObject(httpGet(
        "https://olinda.bcb.gov.br/olinda/servico/PTAX/versao/v1/odata/CotacaoMoedaPeriodo(moeda=@moeda,dataInicial=@dataInicial,dataFinalCotacao=@dataFinalCotacao)" +
            "?@moeda='USD'&@dataInicial='${fmt.format(Date(now.time - 10L * 86400_000L))}'&@dataFinalCotacao='${fmt.format(now)}'" +
            "&%24filter=tipoBoletim%20eq%20'Fechamento'&%24format=json",
    )).getJSONArray("value")
    val rows = (0 until value.length()).map { value.getJSONObject(it) }.sortedByDescending { it.getString("dataHoraCotacao") }
    for (row in rows.take(3)) {
        val date = row.getString("dataHoraCotacao").take(19)
        val usd = "BRL" to row.getDouble("cotacaoVenda")
        if (base == "USD") return@withContext CachedQuote("USD", mapOf(usd), date)
        try {
            // The server rejects requests for JSON here.
            val table = httpGet("https://www4.bcb.gov.br/Download/fechamento/${date.take(10).replace("-", "")}.csv", "text/csv, */*")
            val rates = table.lines().filter { it.isNotBlank() }.associate { line ->
                // Type A is quoted per USD, type B is USD per unit. Both sides match the selling rate in BRL.
                val cells = line.replace(',', '.').split(";")
                cells[3] to if (cells[2] == "A") cells[6].toDouble() else 1 / cells[7].toDouble()
            }.filterValues { it.isFinite() && it > 0 }
            return@withContext CachedQuote("USD", rates + usd, date)
        } catch (e: Exception) {
            SessionLogger.log("PTAX_TABLE_ERR", "${date.take(10)} ${e.message}")
        }
    }
    error("No closing PTAX available")
}

data class DayRate(val rate: Double, val date: String, val source: String)

/** The quotes for a purchase in [base] on an earlier [day]. */
data class PastQuotes(val day: String, val base: String, val ptax: CachedQuote? = null, val rates: Map<String, DayRate> = emptyMap())

/** The rate for each target on [day], or on the last day with a quote before it. Targets without a quote are left out.
 *  [ecb] starts with the table of the European Central Bank. */
suspend fun fetchDayRates(
    source: String, base: String, targets: List<String>, day: String, autoFallback: Boolean, ecb: Boolean = false,
): Map<String, DayRate> {
    fun before(days: Int) = dateToIso(Calendar.getInstance().apply {
        time = parseIsoDateOnly(day)!!
        add(Calendar.DATE, -days)
    }.time)
    val london = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
    val sources = listOfNotNull("frankfurter".takeIf { ecb }, source) +
        if (autoFallback) listOf("frankfurter", "yahoo") else emptyList()
    val found = mutableMapOf<String, DayRate>()
    var failure: Exception? = null
    for (name in sources.distinct().filter { "custom" in getProviderInfo(it).supportedPeriods }) {
        for (target in targets.filter { it != base && it !in found }) {
            try {
                // More than 21 days, for Yahoo to answer with one quote per day, also for old dates.
                fetchHistory(name, base, target, "custom", before(25), day).map {
                    // Yahoo dates a day by its start in London. The others use the local date.
                    val date = if (name == "yahoo") london.format(Date((it.timestamp + 7200) * 1000)) else dateToIso(Date(it.timestamp * 1000))
                    DayRate(it.value, date, name)
                }.lastOrNull { it.date <= day }?.takeIf { it.date >= before(10) }?.let { found[target] = it }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                SessionLogger.log("DAY_RATE_ERR", "$name $base->$target $day ${e.message}")
                failure = e
            }
        }
    }
    failure?.let { if (found.isEmpty()) throw it }
    return found
}

internal fun httpGet(urlStr: String, accept: String = "application/json"): String {
    val parsed = URI(urlStr)
    if (parsed.scheme != "https" || parsed.host.isNullOrBlank()) {
        throw SecurityException("Only HTTPS URLs are allowed")
    }
    val conn = parsed.toURL().openConnection() as HttpURLConnection
    conn.instanceFollowRedirects = true
    conn.connectTimeout = 10_000
    conn.readTimeout = 10_000
    conn.setRequestProperty("User-Agent", "CoinCalc/0.5.3 (Android)")
    conn.setRequestProperty("Accept", accept)
    try {
        val code = conn.responseCode
        if (conn.url.protocol != "https") throw SecurityException("Unsafe non-HTTPS redirect")
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        conn.inputStream.use { input ->
            var total = 0
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                total += n
                if (total > MAX_JSON_BYTES) throw SecurityException("Response exceeds 2 MB limit")
                baos.write(buf, 0, n)
            }
        }
        return baos.toString(Charsets.UTF_8.name())
    } finally {
        conn.disconnect()
    }
}

private fun nowTimestamp(): String =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())

private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

suspend fun fetchCombinedRates(
    fiatSource: String,
    cryptoSource: String,
    currencies: List<String>,
    activeCode: String,
    sendAmount: Double,
    shareAmount: Boolean,
    autoFallback: Boolean = true,
): QuoteResult = withContext(Dispatchers.IO) {
    val fiatCodes = currencies.filter { !isCrypto(it) }
    val cryptoCodes = currencies.filter { isCrypto(it) }
    val fiatBase = if (!isCrypto(activeCode)) activeCode else "USD"
    val fiatTargets = (fiatCodes + "USD").distinct().filter { it != fiatBase }

    var failure: Throwable? = null
    fun <T> tracked(block: () -> T) = runCatching(block).onFailure { failure = it }

    var usedFiat = fiatSource
    var usedCrypto = cryptoSource
    val fiatRates = mutableMapOf(fiatBase to 1.0)
    val effective = mutableMapOf<String, Double>()
    var wiseFeesOut = emptyMap<String, WiseFeeInfo>()

    if (fiatTargets.isNotEmpty()) {
        val pool = listOf("yahoo", "erapi", "frankfurter", "awesome", "bcb", "boc")
        val fiatCandidates = if (autoFallback) (listOf(fiatSource) + pool.filter { it != fiatSource }) else listOf(fiatSource)
        for (cand in fiatCandidates) {
            val attempt = mutableMapOf(fiatBase to 1.0)
            val attEff = mutableMapOf<String, Double>()
            val attFees = mutableMapOf<String, WiseFeeInfo>()
            val ok = tracked {
                when (cand) {
                    "wise" -> {
                        // The typed amount leaves the device only when the caller allows it.
                        val amt = if (shareAmount && sendAmount > 0) sendAmount else 1000.0
                        fun queryWise(tgt: String, qAmt: Double): JSONObject? = runCatching {
                            val json = JSONObject(httpGet("https://api.wise.com/v4/comparisons/?sourceCurrency=${enc(fiatBase)}&targetCurrency=${enc(tgt)}&sendAmount=$qAmt"))
                            val providers = json.optJSONArray("providers") ?: return null
                            for (i in 0 until providers.length()) {
                                val p = providers.getJSONObject(i)
                                if (p.optString("alias") == "wise") {
                                    val quotes = p.optJSONArray("quotes") ?: return null
                                    if (quotes.length() > 0) return quotes.getJSONObject(0)
                                }
                            }
                            null
                        }.onFailure { failure = it }.getOrNull()

                        for (tgt in fiatTargets) {
                            var usedAmt = amt
                            var q = queryWise(tgt, amt)
                            if (q == null && amt != 1000.0) {
                                q = queryWise(tgt, 1000.0)
                                usedAmt = 1000.0
                            }
                            if (q == null) continue
                            val rate = q.getDouble("rate")
                            val quotedFee = q.optDouble("fee", 0.0).takeIf { !it.isNaN() } ?: 0.0
                            val quotedReceived = q.optDouble("receivedAmount", (usedAmt - quotedFee).coerceAtLeast(0.0) * rate)
                            val (fee, received) = addFeeTax(fiatBase, quotedFee, quotedReceived, rate)
                            val effRate = if (usedAmt > 0) received / usedAmt else rate
                            val feePct = if (rate > 0) ((1.0 - (effRate / rate)).coerceIn(0.0, 1.0)) * 100.0 else 0.0
                            val scaledFee = if (usedAmt == amt) fee else (if (usedAmt > 0) fee * (amt / usedAmt) else 0.0)
                            attempt[tgt] = rate
                            attEff[tgt] = effRate
                            attFees[tgt] = WiseFeeInfo(fee = scaledFee, feePct = feePct, send = usedAmt, effectiveRate = effRate)
                        }
                    }
                    "yahoo" -> {
                        for (tgt in fiatTargets) {
                            tracked {
                                val obj = JSONObject(httpGet("https://query1.finance.yahoo.com/v8/finance/chart/${enc(fiatBase)}${enc(tgt)}=X?range=1d&interval=15m"))
                                val p = obj.getJSONObject("chart").getJSONArray("result").getJSONObject(0)
                                    .getJSONObject("meta").getDouble("regularMarketPrice")
                                if (p > 0) attempt[tgt] = p
                            }
                        }
                    }
                    "awesome" -> {
                        val pairs = fiatTargets.joinToString(",") { "$fiatBase-$it" }
                        val obj = JSONObject(httpGet("https://economia.awesomeapi.com.br/json/last/${enc(pairs)}"))
                        for (tgt in fiatTargets) {
                            val item = obj.optJSONObject("$fiatBase$tgt")
                            val bid = item?.optString("bid")?.toDoubleOrNull()
                            if (bid != null && bid > 0) attempt[tgt] = bid
                        }
                    }
                    "frankfurter" -> {
                        val json = JSONObject(httpGet("https://api.frankfurter.app/latest?from=${enc(fiatBase)}")).getJSONObject("rates")
                        json.keys().forEach { k -> attempt[k] = json.getDouble(k) }
                    }
                    "bcb" -> {
                        val now = Date()
                        val start = Date(now.time - 10L * 86400_000L)
                        val fmt = SimpleDateFormat("MM-dd-yyyy", Locale.US)
                        val needed = (listOf(fiatBase) + fiatTargets).distinct().filter { it != "BRL" }
                        val brlPer = mutableMapOf("BRL" to 1.0)
                        for (code in needed) {
                            tracked {
                                val u = "https://olinda.bcb.gov.br/olinda/servico/PTAX/versao/v1/odata/CotacaoMoedaPeriodo(moeda=@moeda,dataInicial=@dataInicial,dataFinalCotacao=@dataFinalCotacao)?@moeda='${enc(code)}'&@dataInicial='${fmt.format(start)}'&@dataFinalCotacao='${fmt.format(now)}'&%24top=20&%24format=json"
                                val arr = JSONObject(httpGet(u)).optJSONArray("value")
                                if (arr != null && arr.length() > 0) {
                                    brlPer[code] = arr.getJSONObject(arr.length() - 1).getDouble("cotacaoVenda")
                                }
                            }
                        }
                        val bVal = brlPer[fiatBase] ?: error("Unsupported $fiatBase")
                        fiatTargets.forEach { t -> brlPer[t]?.takeIf { it > 0 }?.let { attempt[t] = bVal / it } }
                    }
                    "boc" -> {
                        val obs = JSONObject(httpGet("https://www.bankofcanada.ca/valet/observations/group/FX_RATES_DAILY/json?recent=1")).getJSONArray("observations")
                        val cadPer = mutableMapOf("CAD" to 1.0)
                        for (i in 0 until obs.length()) {
                            val row = obs.getJSONObject(i)
                            row.keys().forEach { k ->
                                if (k.startsWith("FX") && k.endsWith("CAD")) {
                                    val v = row.optJSONObject(k)?.optString("v")?.toDoubleOrNull()
                                    if (v != null && v > 0) cadPer[k.substring(2, k.length - 3)] = v
                                }
                            }
                        }
                        val baseCad = cadPer[fiatBase] ?: error("Unsupported $fiatBase")
                        fiatTargets.forEach { t -> cadPer[t]?.let { attempt[t] = baseCad / it } }
                    }
                    else -> {
                        val json = JSONObject(httpGet("https://open.er-api.com/v6/latest/${enc(fiatBase)}")).getJSONObject("rates")
                        json.keys().forEach { k -> attempt[k] = json.getDouble(k) }
                    }
                }
                fiatCodes.all { attempt.containsKey(it) } && (fiatBase == "USD" || attempt.containsKey("USD"))
            }.getOrDefault(false)
            if (ok || !autoFallback) {
                fiatRates.putAll(attempt)
                effective.putAll(attEff)
                wiseFeesOut = attFees
                usedFiat = cand
                break
            }
        }
        if (fiatRates.size == 1) throw failure ?: IllegalStateException("No fiat rates")
    }

    val usdPerFiatBase = if (fiatBase == "USD") 1.0 else (fiatRates["USD"] ?: 1.0)
    val usdPer = mutableMapOf("USD" to 1.0)
    fiatCodes.forEach { fc -> fiatRates[fc]?.takeIf { it > 0 }?.let { usdPer[fc] = usdPerFiatBase / it } }

    if (cryptoCodes.isNotEmpty()) {
        val cryptoCandidates = if (autoFallback) {
            listOf(cryptoSource) + listOf("coingecko", "binance", "kraken", "yahoo_crypto").filter { it != cryptoSource }
        } else listOf(cryptoSource)

        var best = emptyMap<String, Double>()
        for (cc in cryptoCandidates) {
            val cPrices = mutableMapOf<String, Double>()
            when (cc) {
                "coingecko" -> tracked {
                    val ids = cryptoCodes.mapNotNull { getCurrency(it).coingeckoId.takeIf(String::isNotEmpty) }.joinToString(",")
                    if (ids.isNotEmpty()) {
                        val json = JSONObject(httpGet("https://api.coingecko.com/api/v3/simple/price?ids=${enc(ids)}&vs_currencies=usd"))
                        cryptoCodes.forEach { c ->
                            val cid = getCurrency(c).coingeckoId
                            json.optJSONObject(cid)?.optDouble("usd")?.takeIf { !it.isNaN() }?.let { cPrices[c] = it }
                        }
                    }
                }
                "binance" -> cryptoCodes.forEach { c ->
                    if (c == "USDT" || c == "USDC") cPrices[c] = 1.0
                    else tracked {
                        val json = JSONObject(httpGet("https://api.binance.com/api/v3/ticker/price?symbol=${c}USDT"))
                        cPrices[c] = json.getString("price").toDouble()
                    }
                }
                "kraken" -> {
                    val kMap = mapOf(
                        "BTC" to "XBTUSD", "ETH" to "ETHUSD", "SOL" to "SOLUSD", "XRP" to "XRPUSD",
                        "ADA" to "ADAUSD", "LTC" to "LTCUSD", "LINK" to "LINKUSD", "USDT" to "USDTZUSD",
                        "USDC" to "USDCUSD", "DAI" to "DAIUSD",
                    )
                    cryptoCodes.forEach { c ->
                        kMap[c]?.let { pair ->
                            tracked {
                                val res = JSONObject(httpGet("https://api.kraken.com/0/public/Ticker?pair=$pair")).optJSONObject("result")
                                val key = res?.keys()?.asSequence()?.firstOrNull()
                                val last = key?.let { res.optJSONObject(it)?.optJSONArray("c")?.optString(0)?.toDoubleOrNull() }
                                if (last != null && last > 0) cPrices[c] = last
                            }
                        }
                    }
                }
                else -> cryptoCodes.forEach { c ->
                    tracked {
                        val json = JSONObject(httpGet("https://query1.finance.yahoo.com/v8/finance/chart/${enc(c)}-USD?range=1d&interval=15m"))
                        val price = json.getJSONObject("chart").getJSONArray("result").getJSONObject(0)
                            .getJSONObject("meta").getDouble("regularMarketPrice")
                        cPrices[c] = price
                    }
                }
            }
            if (cPrices.size > best.size) {
                best = cPrices
                usedCrypto = cc
            }
            if (best.keys.containsAll(cryptoCodes)) break
        }
        if (best.isEmpty()) throw failure ?: IllegalStateException("No crypto prices")
        usdPer.putAll(best)
    }

    val activeUsd = usdPer[activeCode] ?: error("Missing rate for $activeCode")
    val combined = mutableMapOf(activeCode to 1.0)
    currencies.forEach { c -> usdPer[c]?.takeIf { it > 0 }?.let { combined[c] = activeUsd / it } }
    QuoteResult(
        base = activeCode,
        rates = combined,
        updatedAt = nowTimestamp(),
        effectiveRates = effective,
        wiseFees = wiseFeesOut,
        usedFiatSource = usedFiat,
        usedCryptoSource = usedCrypto,
    )
}

suspend fun fetchHistory(
    source: String,
    base: String,
    target: String,
    period: String,
    customStart: String = "",
    customEnd: String = "",
): List<HistoryPoint> = withContext(Dispatchers.IO) {
    val info = getProviderInfo(source)
    if (!info.supportedPeriods.contains(period) || base == target) return@withContext emptyList()
    val periodDays = mapOf(
        "hour" to 1, "day" to 1, "week" to 7, "15d" to 15, "month" to 30,
        "3m" to 90, "6m" to 180, "year" to 365, "decade" to 3650, "15y" to 5475, "20y" to 7300, "30y" to 10950,
    )
    val (startDt, endDt, spanDays) = if (period == "custom") {
        val err = validateCustomDateRange(customStart, customEnd)
        if (err != null) throw IllegalArgumentException(err)
        val s = parseIsoDateOnly(customStart)!!
        val eBase = parseIsoDateOnly(customEnd)!!
        val e = Date(eBase.time + 86399_000L)
        val span = ((e.time - s.time) / 86400_000L).coerceAtLeast(1L).toInt()
        Triple(s, e, span)
    } else {
        val e = Date()
        val days = periodDays[period] ?: 7
        val s = Date(e.time - days.toLong() * 86400_000L)
        Triple(s, e, days)
    }
    val sdfShort = SimpleDateFormat(if (period == "hour") "HH:mm" else "dd/MM HH:mm", Locale.US)
    val sdfDay = SimpleDateFormat("dd/MM/yyyy", Locale.US)

    fun yahooUrl(symbol: String): String {
        val fixed = mapOf(
            "hour" to ("2d" to "1m"),
            "day" to ("2d" to "15m"),
            "week" to ("5d" to "1h"),
            "month" to ("1mo" to "1d"),
            "3m" to ("3mo" to "1d"),
            "6m" to ("6mo" to "1d"),
            "year" to ("1y" to "1d"),
            "decade" to ("10y" to "1wk"),
        )[period]
        if (fixed != null) {
            return "https://query1.finance.yahoo.com/v8/finance/chart/${enc(symbol)}?range=${fixed.first}&interval=${fixed.second}"
        }
        val iv = when {
            spanDays <= 2 -> "15m"
            spanDays <= 21 -> "1h"
            spanDays <= 365 -> "1d"
            spanDays <= 3650 -> "1wk"
            else -> "1mo"
        }
        val p1 = startDt.time / 1000
        val p2 = endDt.time / 1000
        return "https://query1.finance.yahoo.com/v8/finance/chart/${enc(symbol)}?period1=$p1&period2=$p2&interval=$iv"
    }

    fun parseYahoo(symbol: String, invert: Boolean): List<HistoryPoint> {
        val data = JSONObject(httpGet(yahooUrl(symbol)))
        val res = data.optJSONObject("chart")?.optJSONArray("result") ?: return emptyList()
        if (res.length() == 0) return emptyList()
        val obj = res.getJSONObject(0)
        val ts = obj.optJSONArray("timestamp") ?: return emptyList()
        val cl = obj.optJSONObject("indicators")?.optJSONArray("quote")?.optJSONObject(0)?.optJSONArray("close") ?: return emptyList()
        val valid = mutableListOf<HistoryPoint>()
        for (i in 0 until minOf(ts.length(), cl.length())) {
            val v = if (!cl.isNull(i)) cl.optDouble(i) else Double.NaN
            if (!v.isNaN() && v > 0) {
                val t = ts.getLong(i)
                val valOut = if (invert) 1.0 / v else v
                val lbl = (if (period in setOf("hour", "day", "week")) sdfShort else sdfDay).format(Date(t * 1000))
                valid.add(HistoryPoint(t, lbl, valOut))
            }
        }
        if (valid.isEmpty()) return emptyList()
        val refTs = valid.last().timestamp
        val cutoff = when (period) {
            "hour" -> refTs - 3600L
            "day" -> refTs - 86400L
            else -> 0L
        }
        val filtered = valid.filter { it.timestamp >= cutoff }
        return if (filtered.size >= 2) filtered else valid.takeLast(minOf(valid.size, 12))
    }

    when (source) {
        "yahoo" -> {
            return@withContext parseYahoo("$base$target=X", false)
        }
        "awesome" -> {
            val days = periodDays[period] ?: 7
            val arr = JSONArray(httpGet("https://economia.awesomeapi.com.br/json/daily/${enc(base)}-${enc(target)}/$days"))
            val out = mutableListOf<HistoryPoint>()
            for (i in arr.length() - 1 downTo 0) {
                val item = arr.getJSONObject(i)
                val ts = item.getString("timestamp").toLong()
                val bid = item.getString("bid").toDouble()
                out.add(HistoryPoint(ts, sdfDay.format(Date(ts * 1000)), bid))
            }
            return@withContext out
        }
        "frankfurter" -> {
            val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val rates = JSONObject(httpGet("https://api.frankfurter.app/${iso.format(startDt)}..${iso.format(endDt)}?from=${enc(base)}&to=${enc(target)}"))
                .optJSONObject("rates") ?: return@withContext emptyList()
            val keys = buildList { rates.keys().forEach { add(it) } }.sorted()
            return@withContext keys.mapNotNull { d ->
                val v = rates.optJSONObject(d)?.optDouble(target)
                val dt = iso.parse(d)
                if (v != null && !v.isNaN() && dt != null) HistoryPoint(dt.time / 1000, sdfDay.format(dt), v) else null
            }
        }
        "bcb" -> {
            val fmt = SimpleDateFormat("MM-dd-yyyy", Locale.US)
            val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            fun series(code: String): Map<String, Double> {
                if (code == "BRL") return emptyMap()
                val byDay = sortedMapOf<String, Double>()
                var chunkEndMs = endDt.time
                val startMs = startDt.time
                val tenYearsMs = 3650L * 86400_000L
                while (chunkEndMs >= startMs) {
                    val chunkStartMs = maxOf(startMs, chunkEndMs - tenYearsMs)
                    val u = "https://olinda.bcb.gov.br/olinda/servico/PTAX/versao/v1/odata/CotacaoMoedaPeriodo(moeda=@moeda,dataInicial=@dataInicial,dataFinalCotacao=@dataFinalCotacao)?@moeda='${enc(code)}'&@dataInicial='${fmt.format(Date(chunkStartMs))}'&@dataFinalCotacao='${fmt.format(Date(chunkEndMs))}'&%24top=15000&%24select=cotacaoVenda,dataHoraCotacao&%24format=json"
                    val arr = JSONObject(httpGet(u)).optJSONArray("value") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val row = arr.getJSONObject(i)
                        val d = row.optString("dataHoraCotacao").take(10)
                        val v = row.optDouble("cotacaoVenda")
                        if (d.length == 10 && !v.isNaN() && v > 0) byDay[d] = v
                    }
                    if (chunkStartMs <= startMs) break
                    chunkEndMs = chunkStartMs - 86400_000L
                }
                return byDay
            }
            if (target == "BRL") {
                return@withContext series(base).mapNotNull { (d, v) ->
                    iso.parse(d)?.let { HistoryPoint(it.time / 1000, sdfDay.format(it), v) }
                }
            }
            if (base == "BRL") {
                return@withContext series(target).mapNotNull { (d, v) ->
                    iso.parse(d)?.takeIf { v > 0 }?.let { HistoryPoint(it.time / 1000, sdfDay.format(it), 1.0 / v) }
                }
            }
            val sb = series(base)
            val st = series(target)
            return@withContext sb.keys.intersect(st.keys).sorted().mapNotNull { d ->
                val vb = sb[d] ?: return@mapNotNull null
                val vt = st[d] ?: return@mapNotNull null
                val dt = iso.parse(d) ?: return@mapNotNull null
                if (vt > 0) HistoryPoint(dt.time / 1000, sdfDay.format(dt), vb / vt) else null
            }
        }
        "boc" -> {
            val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val param = if (period in setOf("custom", "15d", "3m", "6m")) {
                "start_date=${iso.format(startDt)}&end_date=${iso.format(endDt)}"
            } else {
                when (period) {
                    "week" -> "recent_weeks=2"
                    "month" -> "recent_months=1"
                    "year" -> "recent_years=1"
                    else -> "recent_years=10"
                }
            }
            fun series(code: String): Map<String, Double> {
                if (code == "CAD") return emptyMap()
                val sName = "FX${enc(code)}CAD"
                val obs = JSONObject(httpGet("https://www.bankofcanada.ca/valet/observations/$sName/json?$param")).optJSONArray("observations")
                    ?: return emptyMap()
                val out = sortedMapOf<String, Double>()
                for (i in 0 until obs.length()) {
                    val row = obs.getJSONObject(i)
                    val d = row.optString("d")
                    val v = row.optJSONObject(sName)?.optString("v")?.toDoubleOrNull()
                    if (d.isNotEmpty() && v != null && v > 0) out[d] = v
                }
                return out
            }
            if (target == "CAD") {
                return@withContext series(base).mapNotNull { (d, v) ->
                    iso.parse(d)?.let { HistoryPoint(it.time / 1000, sdfDay.format(it), v) }
                }
            }
            if (base == "CAD") {
                return@withContext series(target).mapNotNull { (d, v) ->
                    iso.parse(d)?.takeIf { v > 0 }?.let { HistoryPoint(it.time / 1000, sdfDay.format(it), 1.0 / v) }
                }
            }
            val sb = series(base)
            val st = series(target)
            return@withContext sb.keys.intersect(st.keys).sorted().mapNotNull { d ->
                val vb = sb[d] ?: return@mapNotNull null
                val vt = st[d] ?: return@mapNotNull null
                val dt = iso.parse(d) ?: return@mapNotNull null
                if (vt > 0) HistoryPoint(dt.time / 1000, sdfDay.format(dt), vb / vt) else null
            }
        }
        "coingecko" -> {
            val days = periodDays[period] ?: 7
            val cgBase = getCurrency(base).coingeckoId
            val cgTgt = getCurrency(target).coingeckoId
            fun filterCg(raw: List<HistoryPoint>): List<HistoryPoint> {
                if (raw.isEmpty()) return emptyList()
                val refTs = raw.last().timestamp
                val cutoff = when (period) {
                    "hour" -> refTs - 3600L
                    "day" -> refTs - 86400L
                    else -> 0L
                }
                val f = raw.filter { it.timestamp >= cutoff }
                return if (f.size >= 2) f else raw.takeLast(minOf(raw.size, 12))
            }
            if (cgBase.isNotEmpty() && !isCrypto(target)) {
                val arr = JSONObject(httpGet("https://api.coingecko.com/api/v3/coins/$cgBase/market_chart?vs_currency=${target.lowercase()}&days=$days"))
                    .optJSONArray("prices") ?: return@withContext emptyList()
                val raw = (0 until arr.length()).mapNotNull { i ->
                    val row = arr.optJSONArray(i) ?: return@mapNotNull null
                    val ts = row.getLong(0) / 1000
                    val v = row.optDouble(1)
                    if (!v.isNaN() && v > 0) {
                        val lbl = (if (period in setOf("hour", "day", "week")) sdfShort else sdfDay).format(Date(ts * 1000))
                        HistoryPoint(ts, lbl, v)
                    } else null
                }
                return@withContext filterCg(raw)
            }
            if (!isCrypto(base) && cgTgt.isNotEmpty()) {
                val arr = JSONObject(httpGet("https://api.coingecko.com/api/v3/coins/$cgTgt/market_chart?vs_currency=${base.lowercase()}&days=$days"))
                    .optJSONArray("prices") ?: return@withContext emptyList()
                val raw = (0 until arr.length()).mapNotNull { i ->
                    val row = arr.optJSONArray(i) ?: return@mapNotNull null
                    val ts = row.getLong(0) / 1000
                    val v = row.optDouble(1)
                    if (!v.isNaN() && v > 0) {
                        val lbl = (if (period in setOf("hour", "day", "week")) sdfShort else sdfDay).format(Date(ts * 1000))
                        HistoryPoint(ts, lbl, 1.0 / v)
                    } else null
                }
                return@withContext filterCg(raw)
            }
            return@withContext emptyList()
        }
        "binance" -> {
            val invert = !isCrypto(base) && isCrypto(target)
            val bSym = if (invert) target else base
            val rawTgt = if (invert) base else target
            val tSym = if (rawTgt == "USD" || rawTgt == "USDT") "USDT" else rawTgt
            val reqUrl = if (period == "custom") {
                val iv = when {
                    spanDays <= 2 -> "15m"
                    spanDays <= 30 -> "1h"
                    spanDays <= 900 -> "1d"
                    else -> "1w"
                }
                "https://api.binance.com/api/v3/klines?symbol=$bSym$tSym&interval=$iv&startTime=${startDt.time}&endTime=${endDt.time}&limit=1000"
            } else {
                val (iv, limit) = when (period) {
                    "hour" -> "1m" to 60
                    "day" -> "15m" to 96
                    "week" -> "1h" to 168
                    "15d" -> "4h" to 90
                    "month" -> "1d" to 30
                    "3m" -> "1d" to 90
                    "6m" -> "1d" to 180
                    "year" -> "1d" to 365
                    else -> "1w" to 520
                }
                "https://api.binance.com/api/v3/klines?symbol=$bSym$tSym&interval=$iv&limit=$limit"
            }
            val arr = JSONArray(httpGet(reqUrl))
            return@withContext (0 until arr.length()).mapNotNull { i ->
                val r = arr.getJSONArray(i)
                val ts = r.getLong(0) / 1000
                val v = r.getString(4).toDoubleOrNull() ?: return@mapNotNull null
                if (v <= 0) return@mapNotNull null
                val lbl = (if (period in setOf("hour", "day", "week")) sdfShort else sdfDay).format(Date(ts * 1000))
                HistoryPoint(ts, lbl, if (invert) 1.0 / v else v)
            }
        }
        "kraken" -> {
            val pairMap = mapOf(
                "BTC" to "XBTUSD", "ETH" to "ETHUSD", "SOL" to "SOLUSD", "XRP" to "XRPUSD",
                "ADA" to "ADAUSD", "LTC" to "LTCUSD", "LINK" to "LINKUSD", "USDT" to "USDTZUSD",
                "USDC" to "USDCUSD", "DAI" to "DAIUSD",
            )
            val iv = mapOf("hour" to 1, "day" to 15, "week" to 60, "15d" to 60, "month" to 1440, "3m" to 1440, "6m" to 1440, "year" to 1440)[period]
                ?: return@withContext emptyList()
            val since = (System.currentTimeMillis() / 1000) - ((periodDays[period] ?: 7) * 86400L)
            val invert = !isCrypto(base) && isCrypto(target)
            val cCode = if (isCrypto(base)) base else target
            val fCode = if (isCrypto(base)) target else base
            val pair = pairMap[cCode] ?: return@withContext emptyList()
            if (fCode != "USD" && fCode != "USDT") return@withContext emptyList()
            val res = JSONObject(httpGet("https://api.kraken.com/0/public/OHLC?pair=$pair&interval=$iv&since=$since")).optJSONObject("result")
                ?: return@withContext emptyList()
            val key = res.keys().asSequence().firstOrNull { it != "last" } ?: return@withContext emptyList()
            val arr = res.optJSONArray(key) ?: return@withContext emptyList()
            return@withContext (0 until arr.length()).mapNotNull { i ->
                val r = arr.getJSONArray(i)
                val ts = r.getLong(0)
                val v = r.getString(4).toDoubleOrNull() ?: return@mapNotNull null
                if (v <= 0) return@mapNotNull null
                val lbl = (if (period in setOf("hour", "day", "week")) sdfShort else sdfDay).format(Date(ts * 1000))
                HistoryPoint(ts, lbl, if (invert) 1.0 / v else v)
            }
        }
        "yahoo_crypto" -> {
            if (isCrypto(base) && (target == "USD" || target == "USDT")) return@withContext parseYahoo("$base-USD", false)
            if ((base == "USD" || base == "USDT") && isCrypto(target)) return@withContext parseYahoo("$target-USD", true)
            return@withContext emptyList()
        }
        else -> return@withContext emptyList()
    }
}

suspend fun probeAvailableChartSources(
    base: String,
    target: String,
    period: String,
    customStart: String = "",
    customEnd: String = "",
    excludeSource: String = "",
): List<Pair<String, List<HistoryPoint>>> = coroutineScope {
    if (base == target) return@coroutineScope emptyList()
    val hasCrypto = isCrypto(base) || isCrypto(target)
    val pool = if (hasCrypto) {
        listOf("coingecko", "yahoo_crypto", "binance", "kraken")
    } else {
        listOf("yahoo", "frankfurter", "awesome", "bcb", "boc")
    }
    val candidates = pool.filter { cid ->
        cid != excludeSource && getProviderInfo(cid).supportedPeriods.contains(period)
    }
    if (candidates.isEmpty()) return@coroutineScope emptyList()
    candidates.map { cid ->
        async(Dispatchers.IO) {
            val pts = runCatching { fetchHistory(cid, base, target, period, customStart, customEnd) }.getOrNull().orEmpty()
            cid to pts
        }
    }.awaitAll().filter { it.second.size >= 2 }
}

private fun extractOneSentenceSummary(body: String): String {
    for (rawLine in body.lines()) {
        val raw = rawLine.trim()
        if (raw.isEmpty() || raw.startsWith("#")) continue
        val trimmed = raw.replace(Regex("^(?:[*\\-•>]\\s+)+"), "").trim()
        if (trimmed.isEmpty() || trimmed.lowercase().startsWith("full changelog")) continue
        val clean = trimmed.replace("**", "").replace("`", "")
        var first = clean.split(". ").first().trim()
        if (first.isNotEmpty()) {
            if (!first.endsWith(".")) first = "$first."
            return if (first.length > 120) first.take(117) + "..." else first
        }
    }
    return ""
}

private const val RELEASE_ROOT = "https://github.com/TebaldiMaster/CoinCalc/releases"
private val androidTag = Regex("""(android-)?v([0-9]+\.[0-9]+(?:\.[0-9]+){0,2})(?:-r([1-9][0-9]*))?""")
private val androidApk = Regex("""CoinCalc-android-(?:kotlin|[0-9]+(?:\.[0-9]+){1,3})\.apk""")

private fun compareSemVer(a: String, b: String): Int {
    val pa = a.removePrefix("v").split(".")
    val pb = b.removePrefix("v").split(".")
    for (i in 0..3) {
        val order = (pa.getOrNull(i)?.toLongOrNull() ?: 0L)
            .compareTo(pb.getOrNull(i)?.toLongOrNull() ?: 0L)
        if (order != 0) return order
    }
    return 0
}

fun selectAndroidUpdate(
    releases: JSONArray,
    currentVersion: String,
    includeExperimental: Boolean = false,
): ReleaseUpdateInfo {
    var best = ReleaseUpdateInfo("up_to_date", currentVersion)
    var bestVersion = ""
    var bestRevision = 0L
    var bestScoped = false
    for (i in 0 until releases.length()) {
        val item = releases.optJSONObject(i) ?: continue
        if (item.opt("draft") != false) continue
        val experimental = item.opt("prerelease") as? Boolean ?: continue
        if (experimental && !includeExperimental) continue
        val tag = item.optString("tag_name")
        val match = androidTag.matchEntire(tag) ?: continue
        val (prefix, version, revisionText) = match.destructured
        val revision = revisionText.toLongOrNull() ?: 0L
        val scoped = prefix.isNotEmpty()
        val channel = if (experimental) "experimental" else "stable"
        val assets = item.optJSONArray("assets") ?: continue
        val apk = (0 until assets.length()).asSequence().mapNotNull(assets::optJSONObject)
            .mapNotNull { asset ->
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                url.takeIf { androidApk.matches(name) && it == "$RELEASE_ROOT/download/$tag/$name" }
            }.firstOrNull() ?: continue
        val order = compareSemVer(version, bestVersion)
        if (bestVersion.isNotEmpty()) {
            if (order < 0) continue
            if (order == 0) {
                if (channel != best.channel) {
                    if (experimental) continue
                } else if (revision < bestRevision || (revision == bestRevision && (!scoped || bestScoped))) continue
            }
        }
        bestVersion = version
        bestRevision = revision
        bestScoped = scoped
        val body = item.optString("body", "")
        best = ReleaseUpdateInfo(
            if (compareSemVer(version, currentVersion) > 0) "update_available" else "up_to_date",
            tag, "$RELEASE_ROOT/tag/$tag", apk, extractOneSentenceSummary(body), body,
            channel = channel,
        )
    }
    return best
}

suspend fun checkLatestGitHubRelease(
    currentVersion: String = "0.5.3",
    includeExperimental: Boolean = false,
): ReleaseUpdateInfo = withContext(Dispatchers.IO) {
    runCatching {
        val releases = JSONArray(httpGet("https://api.github.com/repos/TebaldiMaster/CoinCalc/releases?per_page=30"))
        selectAndroidUpdate(releases, currentVersion, includeExperimental)
    }.getOrElse { exc ->
        ReleaseUpdateInfo("error", errorDetail = exc.message ?: "Unknown update error")
    }
}

suspend fun downloadApkToCache(apkUrl: String, cacheDir: File): File = withContext(Dispatchers.IO) {
    val uri = URI(apkUrl)
    if (!apkUrl.startsWith("$RELEASE_ROOT/download/") || uri.host != "github.com") {
        throw SecurityException("Only CoinCalc GitHub release APKs are allowed")
    }
    val dir = File(cacheDir, "updates").apply { mkdirs() }
    val outFile = File(dir, "CoinCalc-update.apk")
    val conn = uri.toURL().openConnection() as HttpURLConnection
    conn.instanceFollowRedirects = true
    conn.connectTimeout = 15_000
    conn.readTimeout = 30_000
    conn.setRequestProperty("User-Agent", "CoinCalc/0.5.3 (Android)")
    try {
        val code = conn.responseCode
        if (conn.url.protocol != "https") throw SecurityException("Unsafe non-HTTPS redirect")
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        conn.inputStream.use { input ->
            outFile.outputStream().use { output ->
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > MAX_APK_BYTES) throw SecurityException("APK exceeds size limit")
                    output.write(buf, 0, n)
                }
            }
        }
        outFile
    } finally {
        conn.disconnect()
    }
}
