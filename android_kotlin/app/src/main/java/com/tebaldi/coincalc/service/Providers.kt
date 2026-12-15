package com.tebaldi.coincalc.service

import com.tebaldi.coincalc.model.getCurrency
import com.tebaldi.coincalc.model.isCrypto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ProviderInfo(val id: String, val name: String, val supportsTax: Boolean = false)

val kFiatProviders = listOf(
    ProviderInfo("wise", "Wise", supportsTax = true),
    ProviderInfo("yahoo", "Yahoo Finance"),
    ProviderInfo("awesome", "AwesomeAPI"),
    ProviderInfo("frankfurter", "Frankfurter (BCE)"),
    ProviderInfo("bcb", "Banco Central do Brasil (PTAX)"),
    ProviderInfo("boc", "Bank of Canada"),
    ProviderInfo("erapi", "ExchangeRate-API"),
)

val kCryptoProviders = listOf(
    ProviderInfo("coingecko", "CoinGecko"),
    ProviderInfo("binance", "Binance"),
    ProviderInfo("yahoo_crypto", "Yahoo Finance (Crypto)"),
)

data class WiseFeeInfo(
    val fee: Double,
    val feePct: Double,
    val send: Double,
    val effectiveRate: Double,
)

data class QuoteResult(
    val base: String,
    val rates: Map<String, Double>,
    val effectiveRates: Map<String, Double> = emptyMap(),
    val wiseFees: Map<String, WiseFeeInfo> = emptyMap(),
    val usedFiatSource: String? = null,
    val usedCryptoSource: String? = null,
)

private fun httpGet(urlStr: String): String {
    val conn = URL(urlStr).openConnection() as HttpURLConnection
    conn.connectTimeout = 10_000
    conn.readTimeout = 10_000
    conn.setRequestProperty("User-Agent", "CoinCalc/0.4.2 (Android)")
    conn.setRequestProperty("Accept", "application/json")
    return conn.inputStream.bufferedReader().use { it.readText() }
}

suspend fun fetchCombinedRates(
    fiatSource: String,
    cryptoSource: String,
    currencies: List<String>,
    activeCode: String,
    sendAmount: Double,
    withTax: Boolean,
    autoFallback: Boolean = true,
): QuoteResult = withContext(Dispatchers.IO) {
    val fiatCodes = currencies.filter { !isCrypto(it) }
    val cryptoCodes = currencies.filter { isCrypto(it) }
    val fiatBase = if (!isCrypto(activeCode)) activeCode else "USD"
    val fiatTargets = (fiatCodes + "USD").distinct().filter { it != fiatBase }

    var usedFiat = fiatSource
    var usedCrypto = cryptoSource
    val fiatRates = mutableMapOf(fiatBase to 1.0)
    val effective = mutableMapOf<String, Double>()

    if (fiatTargets.isNotEmpty()) {
        val fiatCandidates = if (autoFallback) (listOf(fiatSource) + listOf("erapi", "frankfurter").filter { it != fiatSource }) else listOf(fiatSource)
        var wiseFeesOut = emptyMap<String, WiseFeeInfo>()
        for (cand in fiatCandidates) {
            val attempt = mutableMapOf(fiatBase to 1.0)
            val attEff = mutableMapOf<String, Double>()
            val attFees = mutableMapOf<String, WiseFeeInfo>()
            val ok = runCatching {
                when (cand) {
                    "wise" -> {
                        val amt = if (sendAmount > 0) sendAmount else 1000.0
                        fun queryWise(tgt: String, qAmt: Double): JSONObject? = runCatching {
                            val json = JSONObject(httpGet("https://api.wise.com/v4/comparisons/?sourceCurrency=$fiatBase&targetCurrency=$tgt&sendAmount=$qAmt"))
                            val providers = json.optJSONArray("providers") ?: return null
                            for (i in 0 until providers.length()) {
                                val p = providers.getJSONObject(i)
                                if (p.optString("alias") == "wise") {
                                    val quotes = p.optJSONArray("quotes") ?: return null
                                    if (quotes.length() > 0) return quotes.getJSONObject(0)
                                }
                            }
                            null
                        }.getOrNull()

                        for (tgt in fiatTargets) {
                            var usedAmt = amt
                            var q = queryWise(tgt, amt)
                            if (q == null && amt != 1000.0) {
                                q = queryWise(tgt, 1000.0)
                                usedAmt = 1000.0
                            }
                            if (q == null) continue
                            val rate = q.getDouble("rate")
                            val fee = q.optDouble("fee", 0.0).takeIf { !it.isNaN() } ?: 0.0
                            val received = q.optDouble("receivedAmount", (usedAmt - fee).coerceAtLeast(0.0) * rate)
                            val effRate = if (usedAmt > 0) received / usedAmt else rate
                            val feePct = if (rate > 0) ((1.0 - (effRate / rate)).coerceIn(0.0, 1.0)) * 100.0 else 0.0
                            val scaledFee = if (usedAmt == amt) fee else (if (usedAmt > 0) fee * (amt / usedAmt) else 0.0)
                            attempt[tgt] = rate
                            attEff[tgt] = effRate
                            attFees[tgt] = WiseFeeInfo(fee = scaledFee, feePct = feePct, send = usedAmt, effectiveRate = effRate)
                        }
                    }
                    "frankfurter" -> {
                        val json = JSONObject(httpGet("https://api.frankfurter.app/latest?from=$fiatBase")).getJSONObject("rates")
                        json.keys().forEach { k -> attempt[k] = json.getDouble(k) }
                    }
                    "boc" -> {
                        val obs = JSONObject(httpGet("https://www.bankofcanada.ca/valet/observations/group/FX_RATES_DAILY/json?recent=1")).getJSONArray("observations")
                        val cadPer = mutableMapOf("CAD" to 1.0)
                        for (i in 0 until obs.length()) {
                            val row = obs.getJSONObject(i)
                            row.keys().forEach { k ->
                                if (k.startsWith("FX") && k.endsWith("CAD")) {
                                    val v = row.optJSONObject(k)?.optString("v")?.toDoubleOrNull()
                                    if (v != null) cadPer[k.substring(2, k.length - 3)] = v
                                }
                            }
                        }
                        val baseCad = cadPer[fiatBase] ?: error("Unsupported $fiatBase")
                        fiatTargets.forEach { t -> cadPer[t]?.let { attempt[t] = baseCad / it } }
                    }
                    else -> {
                        val json = JSONObject(httpGet("https://open.er-api.com/v6/latest/$fiatBase")).getJSONObject("rates")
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
    }

    val usdPerFiatBase = if (fiatBase == "USD") 1.0 else (fiatRates["USD"] ?: 1.0)
    val usdPer = mutableMapOf("USD" to 1.0)
    fiatCodes.forEach { fc -> fiatRates[fc]?.takeIf { it > 0 }?.let { usdPer[fc] = usdPerFiatBase / it } }

    if (cryptoCodes.isNotEmpty()) {
        val cryptoCandidates = if (autoFallback) (listOf(cryptoSource) + listOf("coingecko", "binance", "yahoo_crypto").filter { it != cryptoSource }) else listOf(cryptoSource)
        for (cc in cryptoCandidates) {
            val cPrices = mutableMapOf<String, Double>()
            when (cc) {
                "coingecko" -> runCatching {
                    val ids = cryptoCodes.mapNotNull { getCurrency(it).coingeckoId.takeIf(String::isNotEmpty) }.joinToString(",")
                    if (ids.isNotEmpty()) {
                        val json = JSONObject(httpGet("https://api.coingecko.com/api/v3/simple/price?ids=$ids&vs_currencies=usd"))
                        cryptoCodes.forEach { c ->
                            val cid = getCurrency(c).coingeckoId
                            json.optJSONObject(cid)?.optDouble("usd")?.takeIf { !it.isNaN() }?.let { cPrices[c] = it }
                        }
                    }
                }
                "binance" -> cryptoCodes.forEach { c ->
                    if (c == "USDT" || c == "USDC") cPrices[c] = 1.0
                    else runCatching {
                        val json = JSONObject(httpGet("https://api.binance.com/api/v3/ticker/price?symbol=${c}USDT"))
                        cPrices[c] = json.getString("price").toDouble()
                    }
                }
                else -> cryptoCodes.forEach { c ->
                    runCatching {
                        val json = JSONObject(httpGet("https://query1.finance.yahoo.com/v8/finance/chart/$c-USD?range=1d&interval=15m"))
                        val price = json.getJSONObject("chart").getJSONArray("result").getJSONObject(0)
                            .getJSONObject("meta").getDouble("regularMarketPrice")
                        cPrices[c] = price
                    }
                }
            }
            if (cryptoCodes.all { cPrices.containsKey(it) } || !autoFallback) {
                usdPer.putAll(cPrices)
                usedCrypto = cc
                break
            }
        }
    }

    val activeUsd = usdPer[activeCode] ?: error("Missing rate for $activeCode")
    val combined = mutableMapOf(activeCode to 1.0)
    currencies.forEach { c -> usdPer[c]?.takeIf { it > 0 }?.let { combined[c] = activeUsd / it } }
    QuoteResult(base = activeCode, rates = combined, effectiveRates = effective, wiseFees = wiseFeesOut, usedFiatSource = usedFiat, usedCryptoSource = usedCrypto)
}
