import 'dart:convert';
import 'dart:io' show Platform;
import 'package:http/http.dart' as http;
import '../models/currency.dart';
import 'date_time_format.dart';

class ProviderInfo {
  final String id;
  final String name;
  final Set<String> supportedPeriods;
  final bool supportsTaxOption;

  const ProviderInfo({
    required this.id,
    required this.name,
    required this.supportedPeriods,
    this.supportsTaxOption = false,
  });
}

const List<ProviderInfo> kProviders = [
  ProviderInfo(id: 'wise', name: 'Wise', supportedPeriods: {}, supportsTaxOption: true),
  ProviderInfo(id: 'yahoo', name: 'Yahoo Finance', supportedPeriods: {'hour', 'day', 'week', '15d', 'month', '3m', '6m', 'year', 'decade', '15y', '20y', 'custom'}),
  ProviderInfo(id: 'awesome', name: 'AwesomeAPI', supportedPeriods: {'week', '15d', 'month', '3m', '6m', 'year'}),
  ProviderInfo(id: 'frankfurter', name: 'Frankfurter (BCE)', supportedPeriods: {'week', '15d', 'month', '3m', '6m', 'year', 'decade', '15y', '20y', 'custom'}),
  ProviderInfo(id: 'bcb', name: 'Banco Central do Brasil (PTAX)', supportedPeriods: {'week', '15d', 'month', '3m', '6m', 'year', 'decade', '15y', '20y', '30y', 'custom'}),
  ProviderInfo(id: 'boc', name: 'Bank of Canada', supportedPeriods: {'week', '15d', 'month', '3m', '6m', 'year', 'decade', 'custom'}),
  ProviderInfo(id: 'erapi', name: 'ExchangeRate-API', supportedPeriods: {}),
];

const List<ProviderInfo> kCryptoProviders = [
  ProviderInfo(id: 'coingecko', name: 'CoinGecko', supportedPeriods: {'hour', 'day', 'week', '15d', 'month', '3m', '6m', 'year'}),
  ProviderInfo(id: 'binance', name: 'Binance', supportedPeriods: {'hour', 'day', 'week', '15d', 'month', '3m', '6m', 'year', 'decade', 'custom'}),
  ProviderInfo(id: 'kraken', name: 'Kraken', supportedPeriods: {'hour', 'day', 'week', '15d', 'month', '3m', '6m', 'year'}),
  ProviderInfo(id: 'yahoo_crypto', name: 'Yahoo Finance (Crypto)', supportedPeriods: {'hour', 'day', 'week', '15d', 'month', '3m', '6m', 'year', 'decade', '15y', '20y', 'custom'}),
];

ProviderInfo getProvider(String id) =>
    [...kProviders, ...kCryptoProviders].firstWhere((p) => p.id == id, orElse: () => kProviders.first);

const List<(String, int)> kChartColorPresets = [
  ('color_blue', 0xFF3584E4),
  ('color_emerald', 0xFF2EC27E),
  ('color_purple', 0xFF9141AC),
  ('color_orange', 0xFFE66100),
  ('color_red', 0xFFE01B24),
  ('color_pink', 0xFFD14D72),
  ('color_teal', 0xFF2190A4),
  ('color_graphite', 0xFF1C1E24),
  ('color_light_gray', 0xFFCBD5E1),
  ('color_white', 0xFFFFFFFF),
];

const List<String> kOrderedPeriods = ['hour', 'day', 'week', '15d', 'month', '3m', '6m', 'year', 'decade', '15y', '20y', '30y', 'custom'];

Set<String> supportedPeriodsForCategory(bool hasCrypto) {
  final group = hasCrypto ? kCryptoProviders : kProviders;
  final out = <String>{};
  for (final p in group) {
    out.addAll(p.supportedPeriods);
  }
  return out;
}

List<String> _nearestPeriodsFrom(String period) {
  final seq = kOrderedPeriods.where((p) => p != 'custom').toList();
  final idx = seq.indexOf(period);
  if (idx < 0) return seq;
  final out = <String>[];
  for (var dist = 1; dist < seq.length; dist++) {
    if (idx + dist < seq.length) out.add(seq[idx + dist]);
    if (idx - dist >= 0) out.add(seq[idx - dist]);
  }
  return out;
}

String effectiveChartSource(String source, bool hasCrypto) {
  final info = getProvider(source);
  if (info.supportedPeriods.isEmpty) {
    return hasCrypto ? 'coingecko' : 'yahoo';
  }
  return source;
}

class WiseFeeInfo {
  final double fee;
  final double feePct;
  final double send;
  final double received;
  final double effectiveRate;
  const WiseFeeInfo({
    required this.fee,
    required this.feePct,
    required this.send,
    required this.received,
    required this.effectiveRate,
  });
}

class QuoteResult {
  final String base;
  final Map<String, double> rates;
  final String updatedAt;
  final Map<String, WiseFeeInfo> wiseFees;
  final String? usedFiatSource;
  final String? usedCryptoSource;

  const QuoteResult({
    required this.base,
    required this.rates,
    required this.updatedAt,
    this.wiseFees = const {},
    this.usedFiatSource,
    this.usedCryptoSource,
  });
}

class HistoryPoint {
  final int timestamp;
  final String label;
  final double value;
  const HistoryPoint({required this.timestamp, required this.label, required this.value});
}

const Map<String, int> _kPeriodDays = {
  'hour': 1,
  'day': 1,
  'week': 7,
  '15d': 15,
  'month': 30,
  '3m': 90,
  '6m': 180,
  'year': 365,
  'decade': 3650,
  '15y': 5475,
  '20y': 7300,
  '30y': 10950,
};

String _nowFormatted() => DateTime.now().toIso8601String();

dynamic _mapGet(dynamic obj, String key) => obj is Map ? obj[key] : null;
dynamic _listGet(dynamic obj, int idx) => (obj is List && idx >= 0 && idx < obj.length) ? obj[idx] : null;

const int _kMaxResponseBytes = 2 * 1024 * 1024;

Future<dynamic> _getJson(String url) async {
  final uri = Uri.parse(url);
  if (uri.scheme != 'https' || uri.host.isEmpty) {
    throw Exception('Only HTTPS URLs are allowed');
  }
  final res = await http
      .get(uri, headers: const {'User-Agent': 'CoinCalc/0.5.2.1', 'Accept': 'application/json'})
      .timeout(const Duration(seconds: 10));
  if (res.statusCode < 200 || res.statusCode >= 300) {
    throw Exception('HTTP ${res.statusCode}');
  }
  if (res.bodyBytes.length > _kMaxResponseBytes) {
    throw Exception('Response payload exceeds 2 MB limit');
  }
  return jsonDecode(res.body);
}

Future<QuoteResult> fetchRates({
  required String source,
  required String base,
  required List<String> targets,
  double sendAmount = 1000.0,
  bool withTax = false,
}) async {
  final amt = sendAmount > 0 ? sendAmount : 1000.0;
  final rates = <String, double>{base: 1.0};
  final wiseFees = <String, WiseFeeInfo>{};

  if (source == 'wise') {
    Future<Map<String, dynamic>?> queryWise(String tgt, double qAmt) async {
      try {
        final data = await _getJson(
          'https://api.wise.com/v4/comparisons/?sourceCurrency=$base&targetCurrency=$tgt&sendAmount=$qAmt',
        );
        final providers = (data['providers'] as List?) ?? [];
        final wise = providers.cast<Map<String, dynamic>>().where((p) => p['alias'] == 'wise').toList();
        if (wise.isEmpty || ((wise.first['quotes'] as List?) ?? []).isEmpty) return null;
        return (wise.first['quotes'] as List).first as Map<String, dynamic>;
      } catch (_) {
        return null;
      }
    }

    for (final tgt in targets) {
      if (tgt == base) continue;
      var usedAmt = amt;
      var q = await queryWise(tgt, amt);
      if (q == null && amt != 1000.0) {
        q = await queryWise(tgt, 1000.0);
        usedAmt = 1000.0;
      }
      if (q == null) continue;
      final rate = (q['rate'] as num).toDouble();
      final fee = ((q['fee'] as num?) ?? 0).toDouble();
      final received = ((q['receivedAmount'] as num?) ?? ((usedAmt - fee).clamp(0, double.infinity) * rate)).toDouble();
      final effRate = usedAmt > 0 ? (received / usedAmt) : rate;
      final feePct = rate > 0 ? (1.0 - (effRate / rate)).clamp(0.0, 1.0) * 100.0 : 0.0;
      final scaledFee = usedAmt == amt ? fee : (usedAmt > 0 ? fee * (amt / usedAmt) : 0.0);
      rates[tgt] = rate;
      wiseFees[tgt] = WiseFeeInfo(
        fee: scaledFee,
        feePct: feePct,
        send: usedAmt,
        received: received,
        effectiveRate: effRate,
      );
    }
    return QuoteResult(base: base, rates: rates, updatedAt: _nowFormatted(), wiseFees: wiseFees);
  }

  if (source == 'erapi') {
    final data = await _getJson('https://open.er-api.com/v6/latest/$base');
    final rawRates = (data['rates'] as Map<String, dynamic>?) ?? {};
    for (final e in rawRates.entries) {
      rates[e.key] = (e.value as num).toDouble();
    }
    rates[base] = 1.0;
    return QuoteResult(base: base, rates: rates, updatedAt: _nowFormatted());
  }

  if (source == 'frankfurter') {
    final data = await _getJson('https://api.frankfurter.app/latest?from=$base');
    final rawRates = (data['rates'] as Map<String, dynamic>?) ?? {};
    for (final e in rawRates.entries) {
      rates[e.key] = (e.value as num).toDouble();
    }
    rates[base] = 1.0;
    return QuoteResult(base: base, rates: rates, updatedAt: _nowFormatted());
  }

  if (source == 'yahoo') {
    for (final tgt in targets) {
      if (tgt == base) continue;
      final data = await _getJson(
        'https://query1.finance.yahoo.com/v8/finance/chart/$base$tgt=X?range=1d&interval=15m',
      );
      final results = (_mapGet(_mapGet(data, 'chart'), 'result') as List?) ?? [];
      if (results.isEmpty) continue;
      final price = _mapGet(_mapGet(results.first, 'meta'), 'regularMarketPrice');
      if (price != null) rates[tgt] = (price as num).toDouble();
    }
    return QuoteResult(base: base, rates: rates, updatedAt: _nowFormatted());
  }

  if (source == 'awesome') {
    final needed = targets.where((t) => t != base).toList();
    if (needed.isNotEmpty) {
      final pairs = needed.map((t) => '$base-$t').join(',');
      try {
        final data = await _getJson('https://economia.awesomeapi.com.br/json/last/$pairs') as Map<String, dynamic>;
        for (final t in needed) {
          final key = '$base$t';
          if (data.containsKey(key)) {
            rates[t] = double.parse(data[key]['bid'].toString());
          }
        }
      } catch (_) {}
    }
    return QuoteResult(base: base, rates: rates, updatedAt: _nowFormatted());
  }

  if (source == 'bcb') {
    final needed = {...targets, base};
    final brlPer = <String, double>{'BRL': 1.0};
    final end = DateTime.now();
    final start = end.subtract(const Duration(days: 10));
    String fmt(DateTime d) => '${d.month.toString().padLeft(2, '0')}-${d.day.toString().padLeft(2, '0')}-${d.year}';
    for (final code in needed) {
      if (code == 'BRL') continue;
      final url =
          "https://olinda.bcb.gov.br/olinda/servico/PTAX/versao/v1/odata/"
          "CotacaoMoedaPeriodo(moeda=@moeda,dataInicial=@dataInicial,dataFinalCotacao=@dataFinalCotacao)"
          "?@moeda='$code'&@dataInicial='${fmt(start)}'&@dataFinalCotacao='${fmt(end)}'&%24top=50&%24format=json";
      final data = await _getJson(url);
      final vals = (data['value'] as List?) ?? [];
      if (vals.isNotEmpty) {
        brlPer[code] = (vals.last['cotacaoVenda'] as num).toDouble();
      }
    }
    if (!brlPer.containsKey(base)) throw Exception('BCB PTAX unsupported base $base');
    for (final t in targets) {
      if (brlPer.containsKey(t) && brlPer[t]! > 0) {
        rates[t] = brlPer[base]! / brlPer[t]!;
      }
    }
    return QuoteResult(base: base, rates: rates, updatedAt: _nowFormatted());
  }

  if (source == 'boc') {
    final data = await _getJson('https://www.bankofcanada.ca/valet/observations/group/FX_RATES_DAILY/json?recent=1');
    final obs = (data['observations'] as List?) ?? [];
    final cadPer = <String, double>{'CAD': 1.0};
    for (final row in obs.cast<Map<String, dynamic>>()) {
      for (final e in row.entries) {
        if (e.key.startsWith('FX') && e.key.endsWith('CAD') && e.value is Map && e.value['v'] != null) {
          final code = e.key.substring(2, e.key.length - 3);
          cadPer[code] = double.parse(e.value['v'].toString());
        }
      }
    }
    if (!cadPer.containsKey(base)) throw Exception('Bank of Canada unsupported base $base');
    for (final t in targets) {
      if (cadPer.containsKey(t) && cadPer[t]! > 0) {
        rates[t] = cadPer[base]! / cadPer[t]!;
      }
    }
    return QuoteResult(base: base, rates: rates, updatedAt: _nowFormatted());
  }

  throw Exception('Unknown source $source');
}

Future<Map<String, double>> _fetchCryptoUsd(String cryptoSource, List<String> cryptoCodes) async {
  if (cryptoCodes.isEmpty) return {};
  final out = <String, double>{};
  if (cryptoSource == 'coingecko') {
    final ids = cryptoCodes.map((c) => getCurrency(c).coingeckoId).where((id) => id.isNotEmpty).join(',');
    if (ids.isNotEmpty) {
      final data = await _getJson('https://api.coingecko.com/api/v3/simple/price?ids=$ids&vs_currencies=usd')
          as Map<String, dynamic>;
      for (final c in cryptoCodes) {
        final cid = getCurrency(c).coingeckoId;
        if (data[cid] is Map && data[cid]['usd'] != null) {
          out[c] = (data[cid]['usd'] as num).toDouble();
        }
      }
    }
  } else if (cryptoSource == 'binance') {
    for (final c in cryptoCodes) {
      if (c == 'USDT' || c == 'USDC') {
        out[c] = 1.0;
        continue;
      }
      try {
        final data = await _getJson('https://api.binance.com/api/v3/ticker/price?symbol=${c}USDT');
        if (data['price'] != null) out[c] = double.parse(data['price'].toString());
      } catch (_) {}
    }
  } else if (cryptoSource == 'yahoo_crypto') {
    for (final c in cryptoCodes) {
      try {
        final data = await _getJson('https://query1.finance.yahoo.com/v8/finance/chart/$c-USD?range=1d&interval=15m');
        final res = (_mapGet(_mapGet(data, 'chart'), 'result') as List?) ?? [];
        final price = res.isNotEmpty ? _mapGet(_mapGet(res.first, 'meta'), 'regularMarketPrice') : null;
        if (price != null) out[c] = (price as num).toDouble();
      } catch (_) {}
    }
  }
  return out;
}

Future<QuoteResult> fetchCombinedRates({
  required String fiatSource,
  required String cryptoSource,
  required List<String> currencies,
  required String activeCode,
  double sendAmount = 1000.0,
  bool withTax = false,
  bool autoFallback = true,
}) async {
  final fiatCodes = currencies.where((c) => !isCrypto(c)).toList();
  final cryptoCodes = currencies.where((c) => isCrypto(c)).toList();

  var usedFiat = fiatSource;
  var usedCrypto = cryptoSource;

  if (cryptoCodes.isEmpty) {
    final fiatCandidates = [fiatSource, if (autoFallback) ...['erapi', 'yahoo', 'frankfurter'].where((s) => s != fiatSource)];
    Object? lastErr;
    for (final cand in fiatCandidates) {
      try {
        final res = await fetchRates(
          source: cand,
          base: activeCode,
          targets: fiatCodes.where((c) => c != activeCode).toList(),
          sendAmount: sendAmount,
          withTax: withTax,
        );
        if (currencies.every((c) => res.rates.containsKey(c)) || !autoFallback) {
          return QuoteResult(base: res.base, rates: res.rates, updatedAt: res.updatedAt, wiseFees: res.wiseFees, usedFiatSource: cand, usedCryptoSource: usedCrypto);
        }
      } catch (e) {
        lastErr = e;
      }
    }
    throw lastErr ?? Exception('Unable to fetch fiat rates');
  }

  final fiatBase = !isCrypto(activeCode) ? activeCode : 'USD';
  final fiatTargets = {...fiatCodes, 'USD'}.where((c) => c != fiatBase).toList();
  final fiatCandidates = [fiatSource, if (autoFallback) ...['erapi', 'yahoo', 'frankfurter'].where((s) => s != fiatSource)];
  QuoteResult? fiatRes;
  Object? lastFiatErr;
  for (final cand in fiatCandidates) {
    try {
      final r = await fetchRates(source: cand, base: fiatBase, targets: fiatTargets, sendAmount: sendAmount, withTax: withTax);
      if ((fiatCodes.every((c) => r.rates.containsKey(c)) && (fiatBase == 'USD' || r.rates.containsKey('USD'))) || !autoFallback) {
        fiatRes = r;
        usedFiat = cand;
        break;
      }
    } catch (e) {
      lastFiatErr = e;
    }
  }
  if (fiatRes == null) throw lastFiatErr ?? Exception('Unable to fetch fiat rates');

  final usdPerFiatBase = fiatBase == 'USD' ? 1.0 : (fiatRes.rates['USD'] ?? 1.0);
  final usdPer = <String, double>{'USD': 1.0};
  for (final fc in fiatCodes) {
    final r = fiatRes.rates[fc];
    if (r != null && r > 0) usdPer[fc] = usdPerFiatBase / r;
  }

  final cryptoCandidates = [cryptoSource, if (autoFallback) ...['coingecko', 'binance', 'yahoo_crypto'].where((s) => s != cryptoSource)];
  var cryptoUsd = <String, double>{};
  for (final cc in cryptoCandidates) {
    final prices = await _fetchCryptoUsd(cc, cryptoCodes);
    if (cryptoCodes.every((c) => prices.containsKey(c)) || !autoFallback) {
      cryptoUsd = prices;
      usedCrypto = cc;
      break;
    }
  }
  usdPer.addAll(cryptoUsd);

  final activeUsd = usdPer[activeCode];
  if (activeUsd == null || activeUsd <= 0) throw Exception('Missing rate for $activeCode');
  final combined = <String, double>{activeCode: 1.0};
  for (final c in currencies) {
    if (usdPer[c] != null && usdPer[c]! > 0) combined[c] = activeUsd / usdPer[c]!;
  }
  return QuoteResult(
    base: activeCode,
    rates: combined,
    updatedAt: fiatRes.updatedAt,
    wiseFees: fiatRes.wiseFees,
    usedFiatSource: usedFiat,
    usedCryptoSource: usedCrypto,
  );
}

(DateTime, DateTime, int) _resolveHistoryWindow(String period, String customStart, String customEnd) {
  if (period == 'custom') {
    final err = validateCustomDateRange(customStart, customEnd);
    if (err != null) throw Exception(err);
    final s = DateTime.parse(customStart.trim());
    final e = DateTime.parse(customEnd.trim());
    final startDt = DateTime(s.year, s.month, s.day, 0, 0, 0);
    final endDt = DateTime(e.year, e.month, e.day, 23, 59, 59);
    final span = endDt.difference(startDt).inDays.clamp(1, 36500);
    return (startDt, endDt, span);
  }
  final endDt = DateTime.now();
  final days = _kPeriodDays[period] ?? 7;
  return (endDt.subtract(Duration(days: days)), endDt, days);
}

String _yahooChartUrl(String sym, String period, DateTime startDt, DateTime endDt, int spanDays) {
  final fixed = {
    'hour': ['2d', '1m'],
    'day': ['2d', '15m'],
    'week': ['5d', '1h'],
    'month': ['1mo', '1d'],
    '3m': ['3mo', '1d'],
    '6m': ['6mo', '1d'],
    'year': ['1y', '1d'],
    'decade': ['10y', '1wk'],
  };
  if (fixed.containsKey(period)) {
    final m = fixed[period]!;
    return 'https://query1.finance.yahoo.com/v8/finance/chart/${Uri.encodeComponent(sym)}?range=${m[0]}&interval=${m[1]}';
  }
  final iv = spanDays <= 2
      ? '15m'
      : (spanDays <= 21 ? '1h' : (spanDays <= 365 ? '1d' : (spanDays <= 3650 ? '1wk' : '1mo')));
  final p1 = startDt.millisecondsSinceEpoch ~/ 1000;
  final p2 = endDt.millisecondsSinceEpoch ~/ 1000;
  return 'https://query1.finance.yahoo.com/v8/finance/chart/${Uri.encodeComponent(sym)}?period1=$p1&period2=$p2&interval=$iv';
}

Future<List<HistoryPoint>> fetchHistory({
  required String source,
  required String base,
  required String target,
  required String period,
  String customStart = '',
  String customEnd = '',
}) async {
  final info = getProvider(source);
  if (!info.supportedPeriods.contains(period) || base == target) return [];
  final (startDt, endDt, spanDays) = _resolveHistoryWindow(period, customStart, customEnd);

  if (source == 'yahoo') {
    final data = await _getJson(_yahooChartUrl('$base$target=X', period, startDt, endDt, spanDays));
    final res = (_mapGet(_mapGet(data, 'chart'), 'result') as List?) ?? [];
    if (res.isEmpty) return [];
    final ts = (_mapGet(res.first, 'timestamp') as List?) ?? [];
    final quote0 = _listGet(_mapGet(_mapGet(res.first, 'indicators'), 'quote'), 0);
    final closes = (_mapGet(quote0, 'close') as List?) ?? [];
    final valid = <HistoryPoint>[];
    for (var i = 0; i < ts.length && i < closes.length; i++) {
      final v = closes[i];
      if (v != null && (v as num).toDouble() > 0) {
        final t = (ts[i] as num).toInt();
        final dt = DateTime.fromMillisecondsSinceEpoch(t * 1000);
        final lbl = '${dt.day.toString().padLeft(2, '0')}/${dt.month.toString().padLeft(2, '0')}';
        valid.add(HistoryPoint(timestamp: t, label: lbl, value: v.toDouble()));
      }
    }
    if (valid.isEmpty) return [];
    final refTs = valid.last.timestamp;
    final cutoff = period == 'hour' ? (refTs - 3600) : (period == 'day' ? (refTs - 86400) : 0);
    var out = valid.where((p) => p.timestamp >= cutoff).toList();
    if (out.length < 2 && valid.length >= 2) {
      out = valid.sublist(valid.length > 12 ? valid.length - 12 : 0);
    }
    return out;
  }

  if (source == 'awesome') {
    final days = _kPeriodDays[period] ?? 7;
    final data = await _getJson('https://economia.awesomeapi.com.br/json/daily/$base-$target/$days');
    if (data is! List) return [];
    return data.reversed.map((item) {
      final t = int.parse(item['timestamp'].toString());
      final dt = DateTime.fromMillisecondsSinceEpoch(t * 1000);
      return HistoryPoint(
        timestamp: t,
        label: '${dt.day.toString().padLeft(2, '0')}/${dt.month.toString().padLeft(2, '0')}/${dt.year}',
        value: double.parse(item['bid'].toString()),
      );
    }).toList();
  }

  if (source == 'frankfurter') {
    String iso(DateTime d) => d.toIso8601String().substring(0, 10);
    final data = await _getJson('https://api.frankfurter.app/${iso(startDt)}..${iso(endDt)}?from=$base&to=$target');
    final ratesMap = (data['rates'] as Map<String, dynamic>?) ?? {};
    final keys = ratesMap.keys.toList()..sort();
    return keys.where((k) => ratesMap[k][target] != null).map((k) {
      final dt = DateTime.parse(k);
      return HistoryPoint(
        timestamp: dt.millisecondsSinceEpoch ~/ 1000,
        label: '${dt.day.toString().padLeft(2, '0')}/${dt.month.toString().padLeft(2, '0')}/${dt.year}',
        value: (ratesMap[k][target] as num).toDouble(),
      );
    }).toList();
  }

  if (source == 'bcb') {
    String fmt(DateTime d) => '${d.month.toString().padLeft(2, '0')}-${d.day.toString().padLeft(2, '0')}-${d.year}';
    String labelOf(String iso) {
      final dt = DateTime.tryParse(iso);
      return dt == null ? iso : '${dt.day.toString().padLeft(2, '0')}/${dt.month.toString().padLeft(2, '0')}/${dt.year}';
    }

    Future<Map<String, double>> bcbSeries(String code) async {
      if (code == 'BRL') return {};
      final byDay = <String, double>{};
      var chunkEnd = endDt;
      while (!chunkEnd.isBefore(startDt)) {
        final cand = chunkEnd.subtract(const Duration(days: 3650));
        final chunkStart = cand.isBefore(startDt) ? startDt : cand;
        final url =
            "https://olinda.bcb.gov.br/olinda/servico/PTAX/versao/v1/odata/"
            "CotacaoMoedaPeriodo(moeda=@moeda,dataInicial=@dataInicial,dataFinalCotacao=@dataFinalCotacao)"
            "?@moeda='$code'&@dataInicial='${fmt(chunkStart)}'&@dataFinalCotacao='${fmt(chunkEnd)}'&%24top=15000&%24select=cotacaoVenda,dataHoraCotacao&%24format=json";
        final data = await _getJson(url);
        final vals = (_mapGet(data, 'value') as List?) ?? [];
        for (final row in vals) {
          final rawDate = (row['dataHoraCotacao'] ?? '').toString();
          final v = double.tryParse((row['cotacaoVenda'] ?? '').toString());
          if (rawDate.length >= 10 && v != null && v > 0) {
            byDay[rawDate.substring(0, 10)] = v;
          }
        }
        if (!chunkStart.isAfter(startDt)) break;
        chunkEnd = chunkStart.subtract(const Duration(days: 1));
      }
      return byDay;
    }

    if (target == 'BRL') {
      final sBase = await bcbSeries(base);
      final days = sBase.keys.toList()..sort();
      return days.map((d) => HistoryPoint(timestamp: DateTime.parse(d).millisecondsSinceEpoch ~/ 1000, label: labelOf(d), value: sBase[d]!)).toList();
    }
    if (base == 'BRL') {
      final sTgt = await bcbSeries(target);
      final days = sTgt.keys.toList()..sort();
      return days.where((d) => sTgt[d]! > 0).map((d) => HistoryPoint(timestamp: DateTime.parse(d).millisecondsSinceEpoch ~/ 1000, label: labelOf(d), value: 1.0 / sTgt[d]!)).toList();
    }
    final sBase = await bcbSeries(base);
    final sTgt = await bcbSeries(target);
    final common = sBase.keys.where((d) => sTgt.containsKey(d) && sTgt[d]! > 0).toList()..sort();
    return common.map((d) => HistoryPoint(timestamp: DateTime.parse(d).millisecondsSinceEpoch ~/ 1000, label: labelOf(d), value: sBase[d]! / sTgt[d]!)).toList();
  }

  if (source == 'boc') {
    String iso(DateTime d) => d.toIso8601String().substring(0, 10);
    final param = (period == 'custom' || period == '15d' || period == '3m' || period == '6m')
        ? 'start_date=${iso(startDt)}&end_date=${iso(endDt)}'
        : {
            'week': 'recent_weeks=2',
            'month': 'recent_months=1',
            'year': 'recent_years=1',
            'decade': 'recent_years=10',
          }[period];
    if (param == null) return [];
    String labelOf(String iso) {
      final dt = DateTime.tryParse(iso);
      return dt == null ? iso : '${dt.day.toString().padLeft(2, '0')}/${dt.month.toString().padLeft(2, '0')}/${dt.year}';
    }

    Future<Map<String, double>> bocSeries(String code) async {
      if (code == 'CAD') return {};
      final sName = 'FX${Uri.encodeComponent(code)}CAD';
      final data = await _getJson('https://www.bankofcanada.ca/valet/observations/$sName/json?$param');
      final obs = (_mapGet(data, 'observations') as List?) ?? [];
      final out = <String, double>{};
      for (final row in obs) {
        final d = (row['d'] ?? '').toString();
        final val = double.tryParse((_mapGet(_mapGet(row, sName), 'v') ?? '').toString());
        if (d.isNotEmpty && val != null && val > 0) out[d] = val;
      }
      return out;
    }

    if (target == 'CAD') {
      final sBase = await bocSeries(base);
      final days = sBase.keys.toList()..sort();
      return days.map((d) => HistoryPoint(timestamp: DateTime.parse(d).millisecondsSinceEpoch ~/ 1000, label: labelOf(d), value: sBase[d]!)).toList();
    }
    if (base == 'CAD') {
      final sTgt = await bocSeries(target);
      final days = sTgt.keys.toList()..sort();
      return days.where((d) => sTgt[d]! > 0).map((d) => HistoryPoint(timestamp: DateTime.parse(d).millisecondsSinceEpoch ~/ 1000, label: labelOf(d), value: 1.0 / sTgt[d]!)).toList();
    }
    final sBase = await bocSeries(base);
    final sTgt = await bocSeries(target);
    final common = sBase.keys.where((d) => sTgt.containsKey(d) && sTgt[d]! > 0).toList()..sort();
    return common.map((d) => HistoryPoint(timestamp: DateTime.parse(d).millisecondsSinceEpoch ~/ 1000, label: labelOf(d), value: sBase[d]! / sTgt[d]!)).toList();
  }

  if (source == 'coingecko') {
    final days = {'hour': 1, 'day': 1, 'week': 7, '15d': 15, 'month': 30, '3m': 90, '6m': 180, 'year': 365}[period] ?? 7;
    final cgBase = getCurrency(base).coingeckoId;
    final cgTgt = getCurrency(target).coingeckoId;
    List<HistoryPoint> cgFilter(List<HistoryPoint> raw) {
      if (raw.isEmpty) return [];
      final refTs = raw.last.timestamp;
      final cutoff = period == 'hour' ? (refTs - 3600) : (period == 'day' ? (refTs - 86400) : 0);
      var out = raw.where((p) => p.timestamp >= cutoff).toList();
      if (out.length < 2 && raw.length >= 2) {
        out = raw.sublist(raw.length > 12 ? raw.length - 12 : 0);
      }
      return out;
    }

    if (cgBase.isNotEmpty && !isCrypto(target)) {
      final data = await _getJson('https://api.coingecko.com/api/v3/coins/$cgBase/market_chart?vs_currency=${target.toLowerCase()}&days=$days');
      final prices = (data['prices'] as List?) ?? [];
      final raw = prices.where((p) => p[1] != null).map((p) {
        final ts = ((p[0] as num).toInt() ~/ 1000);
        return HistoryPoint(timestamp: ts, label: '$ts', value: (p[1] as num).toDouble());
      }).toList();
      return cgFilter(raw);
    }
    if (!isCrypto(base) && cgTgt.isNotEmpty) {
      final data = await _getJson('https://api.coingecko.com/api/v3/coins/$cgTgt/market_chart?vs_currency=${base.toLowerCase()}&days=$days');
      final prices = (data['prices'] as List?) ?? [];
      final raw = prices.where((p) => p[1] != null && (p[1] as num) > 0).map((p) {
        final ts = ((p[0] as num).toInt() ~/ 1000);
        return HistoryPoint(timestamp: ts, label: '$ts', value: 1.0 / (p[1] as num).toDouble());
      }).toList();
      return cgFilter(raw);
    }
    return [];
  }

  if (source == 'binance') {
    final invert = !isCrypto(base) && isCrypto(target);
    final bSym = invert ? target : base;
    final tSym = (invert ? base : target);
    final quoteSym = (tSym == 'USD' || tSym == 'USDT') ? 'USDT' : tSym;
    late final String url;
    if (period == 'custom') {
      final iv = spanDays <= 2 ? '15m' : (spanDays <= 30 ? '1h' : (spanDays <= 900 ? '1d' : '1w'));
      url =
          'https://api.binance.com/api/v3/klines?symbol=$bSym$quoteSym&interval=$iv&startTime=${startDt.millisecondsSinceEpoch}&endTime=${endDt.millisecondsSinceEpoch}&limit=1000';
    } else {
      final map = {'hour': ['1m', '60'], 'day': ['15m', '96'], 'week': ['1h', '168'], '15d': ['4h', '90'], 'month': ['1d', '30'], '3m': ['1d', '90'], '6m': ['1d', '180'], 'year': ['1d', '365'], 'decade': ['1w', '520']}[period]!;
      url = 'https://api.binance.com/api/v3/klines?symbol=$bSym$quoteSym&interval=${map[0]}&limit=${map[1]}';
    }
    final rows = await _getJson(url) as List;
    return rows.map((r) {
      final ts = ((r[0] as num).toInt() ~/ 1000);
      final dt = DateTime.fromMillisecondsSinceEpoch(ts * 1000);
      final lbl = period == 'hour' || period == 'day'
          ? '${dt.hour.toString().padLeft(2, '0')}:${dt.minute.toString().padLeft(2, '0')}'
          : '${dt.day.toString().padLeft(2, '0')}/${dt.month.toString().padLeft(2, '0')}/${dt.year}';
      final v = double.parse(r[4].toString());
      return HistoryPoint(timestamp: ts, label: lbl, value: invert ? (1.0 / v) : v);
    }).toList();
  }

  if (source == 'kraken') {
    const pairMap = {
      'BTC': 'XBTUSD',
      'ETH': 'ETHUSD',
      'SOL': 'SOLUSD',
      'XRP': 'XRPUSD',
      'ADA': 'ADAUSD',
      'LTC': 'LTCUSD',
      'LINK': 'LINKUSD',
      'USDT': 'USDTZUSD',
      'USDC': 'USDCUSD',
      'DAI': 'DAIUSD',
    };
    final intervalMap = {'hour': 1, 'day': 15, 'week': 60, '15d': 60, 'month': 1440, '3m': 1440, '6m': 1440, 'year': 1440};
    final sinceSecs = {'hour': 3600, 'day': 86400, 'week': 7 * 86400, '15d': 15 * 86400, 'month': 30 * 86400, '3m': 90 * 86400, '6m': 180 * 86400, 'year': 365 * 86400}[period] ?? 604800;
    final interval = intervalMap[period];
    if (interval == null) return [];
    final sinceTs = (DateTime.now().millisecondsSinceEpoch ~/ 1000) - sinceSecs;
    final invert = !isCrypto(base) && isCrypto(target);
    final cCode = isCrypto(base) ? base : target;
    final fCode = isCrypto(base) ? target : base;
    if (pairMap.containsKey(cCode) && (fCode == 'USD' || fCode == 'USDT')) {
      final data = await _getJson('https://api.kraken.com/0/public/OHLC?pair=${pairMap[cCode]}&interval=$interval&since=$sinceTs');
      final res = (_mapGet(data, 'result') as Map?) ?? {};
      final key = res.keys.cast<String>().firstWhere((k) => k != 'last', orElse: () => '');
      if (key.isNotEmpty && res[key] is List) {
        final out = <HistoryPoint>[];
        for (final r in (res[key] as List)) {
          if (r is List && r.length > 4) {
            final ts = (r[0] as num).toInt();
            final v = double.tryParse(r[4].toString());
            if (v != null && v > 0) {
              final dt = DateTime.fromMillisecondsSinceEpoch(ts * 1000);
              final lbl = '${dt.day.toString().padLeft(2, '0')}/${dt.month.toString().padLeft(2, '0')}';
              out.add(HistoryPoint(timestamp: ts, label: lbl, value: invert ? (1.0 / v) : v));
            }
          }
        }
        return out;
      }
    }
    return [];
  }

  if (source == 'yahoo_crypto') {
    Future<List<HistoryPoint>> yfCrypto(String sym, bool invert) async {
      final data = await _getJson(_yahooChartUrl(sym, period, startDt, endDt, spanDays));
      final res = (_mapGet(_mapGet(data, 'chart'), 'result') as List?) ?? [];
      if (res.isEmpty) return [];
      final ts = (_mapGet(res.first, 'timestamp') as List?) ?? [];
      final quote0 = _listGet(_mapGet(_mapGet(res.first, 'indicators'), 'quote'), 0);
      final closes = (_mapGet(quote0, 'close') as List?) ?? [];
      final valid = <HistoryPoint>[];
      for (var i = 0; i < ts.length && i < closes.length; i++) {
        final v = closes[i];
        if (v != null && (v as num).toDouble() > 0) {
          final t = (ts[i] as num).toInt();
          final dt = DateTime.fromMillisecondsSinceEpoch(t * 1000);
          final lbl = '${dt.day.toString().padLeft(2, '0')}/${dt.month.toString().padLeft(2, '0')}';
          final val = v.toDouble();
          valid.add(HistoryPoint(timestamp: t, label: lbl, value: invert ? (1.0 / val) : val));
        }
      }
      if (valid.isEmpty) return [];
      final refTs = valid.last.timestamp;
      final cutoff = period == 'hour' ? (refTs - 3600) : (period == 'day' ? (refTs - 86400) : 0);
      var out = valid.where((p) => p.timestamp >= cutoff).toList();
      if (out.length < 2 && valid.length >= 2) {
        out = valid.sublist(valid.length > 12 ? valid.length - 12 : 0);
      }
      return out;
    }

    if (isCrypto(base) && (target == 'USD' || target == 'USDT')) {
      return yfCrypto('$base-USD', false);
    }
    if ((base == 'USD' || base == 'USDT') && isCrypto(target)) {
      return yfCrypto('$target-USD', true);
    }
    return [];
  }

  return [];
}

Future<List<(String, List<HistoryPoint>)>> probeAvailableChartSources({
  required String base,
  required String target,
  required String period,
  String customStart = '',
  String customEnd = '',
  String excludeSource = '',
}) async {
  if (base == target) return [];
  final hasCrypto = isCrypto(base) || isCrypto(target);
  final pool = hasCrypto
      ? const ['coingecko', 'yahoo_crypto', 'binance', 'kraken']
      : const ['yahoo', 'frankfurter', 'awesome', 'bcb', 'boc'];
  final candidates = pool
      .where((cid) => cid != excludeSource && getProvider(cid).supportedPeriods.contains(period))
      .toList();
  if (candidates.isEmpty) return [];

  final attempts = await Future.wait(
    candidates.map((cid) async {
      try {
        final pts = await fetchHistory(
          source: cid,
          base: base,
          target: target,
          period: period,
          customStart: customStart,
          customEnd: customEnd,
        );
        return (cid, pts);
      } catch (_) {
        return (cid, const <HistoryPoint>[]);
      }
    }),
  );
  return attempts.where((e) => e.$2.length >= 2).toList();
}

class ReleaseUpdateInfo {
  final bool experimental;
  final String status; // up_to_date | update_available | error
  final String latestVersion;
  final String releaseUrl;
  final String summary;
  final String changelogBody;
  final String errorDetail;

  const ReleaseUpdateInfo({
    this.experimental=false,
    required this.status,
    this.latestVersion = '',
    this.releaseUrl = '',
    this.summary = '',
    this.changelogBody = '',
    this.errorDetail = '',
  });
}

String extractOneSentenceSummary(String body) {
  for (final rawLine in body.split('\n')) {
    final raw = rawLine.trim();
    if (raw.isEmpty || raw.startsWith('#')) continue;
    final trimmed = raw.replaceFirst(RegExp(r'^(?:[*\-•>]\s+)+'), '').trim();
    if (trimmed.isEmpty || trimmed.toLowerCase().startsWith('full changelog')) continue;
    final clean = trimmed.replaceAll('**', '').replaceAll('`', '');
    var first = clean.split('. ').first.trim();
    if (first.isNotEmpty) {
      if (!first.endsWith('.')) first = '$first.';
      return first.length > 120 ? '${first.substring(0, 117)}...' : first;
    }
  }
  return '';
}

int compareSemVer(String a, String b) {
  List<int> parse(String s) => s
      .replaceAll(RegExp(r'^[vV]'), '')
      .replaceFirst('-r', '.')
      .split('.')
      .map((p) => int.tryParse(p.replaceAll(RegExp(r'[^0-9]'), '')) ?? 0)
      .toList();
  final pa = parse(a);
  final pb = parse(b);
  final len = pa.length > pb.length ? pa.length : pb.length;
  for (var i = 0; i < len; i++) {
    final va = i < pa.length ? pa[i] : 0;
    final vb = i < pb.length ? pb[i] : 0;
    if (va != vb) return va.compareTo(vb);
  }
  return 0;
}

Future<ReleaseUpdateInfo> checkLatestGitHubRelease(String currentVersion, {String channel="stable"}) async {
  final osTagPrefix = Platform.isIOS
      ? 'ios-v'
      : (Platform.isMacOS ? 'macos-v' : (Platform.isWindows ? 'windows-v' : 'android-v'));
  try {
    final raw = await _getJson('https://api.github.com/repos/TebaldiMaster/CoinCalc/releases?per_page=30');
    if (raw is List) {
      Map<String, dynamic>? best;
      String bestTag = '';
      for (final entry in raw) {
        if (entry is! Map<String, dynamic>) continue;
        if (entry['draft'] == true) continue;
        final t = (entry['tag_name'] ?? '').toString().trim();
        final isMain = RegExp(r'^v[0-9]+\.[0-9]+').hasMatch(t);
        if ((entry['prerelease'] == true) != (channel == 'exp')) continue;
        final isPlat = t.toLowerCase().startsWith(osTagPrefix);
        if (!isMain && !isPlat) continue;
        final clean = isPlat ? t.substring(osTagPrefix.length - 1) : t;
        if (best == null || compareSemVer(clean, bestTag) > 0) {
          best = entry;
          bestTag = clean;
        }
      }
      if (best != null) {
        final rawTag = (best['tag_name'] ?? '').toString();
        final url = (best['html_url'] ?? 'https://github.com/TebaldiMaster/CoinCalc/releases/latest').toString();
        final body = (best['body'] ?? '').toString();
        final summary = extractOneSentenceSummary(body);
        final installed = currentVersion == '0.5.2.1' && (Platform.isMacOS || Platform.isWindows)
            ? '0.5.2.1-r2' : currentVersion;
        if (compareSemVer(bestTag, installed) > 0) {
          return ReleaseUpdateInfo(
            status: 'update_available',
            latestVersion: rawTag,
            experimental: best["prerelease"]==true,
            releaseUrl: url,
            summary: summary,
            changelogBody: body,
          );
        }
        return ReleaseUpdateInfo(
          status: 'up_to_date',
          latestVersion: rawTag.isNotEmpty ? rawTag : currentVersion,
          releaseUrl: url,
          summary: summary,
          changelogBody: body,
        );
      }
    }
    return const ReleaseUpdateInfo(status:'up_to_date');
  } catch (e) {
    if (channel=='exp') return ReleaseUpdateInfo(status:'error',errorDetail:e.toString());
    // Web redirect fallback avoids GitHub API rate-limit false errors
    try {
      final client = http.Client();
      try {
        final req = http.Request('GET', Uri.parse('https://github.com/TebaldiMaster/CoinCalc/releases/latest'))
          ..followRedirects = false
          ..headers['User-Agent'] = 'CoinCalc/0.5.2.1';
        final streamed = await client.send(req).timeout(const Duration(seconds: 10));
        final loc = streamed.headers['location'] ?? '';
        final locUri = Uri.tryParse(loc);
        if (locUri != null && locUri.scheme == 'https' && locUri.host.endsWith('github.com')) {
          final tag = locUri.pathSegments.isNotEmpty ? locUri.pathSegments.last : '';
          if (RegExp(r'^v?[0-9]+\.[0-9]+').hasMatch(tag)) {
            if (compareSemVer(tag, currentVersion) > 0) {
              return ReleaseUpdateInfo(status: 'update_available', latestVersion: tag, releaseUrl: loc);
            }
            return ReleaseUpdateInfo(status: 'up_to_date', latestVersion: tag, releaseUrl: loc);
          }
        }
      } finally {
        client.close();
      }
  } catch (_) {}
    return ReleaseUpdateInfo(status: 'error', errorDetail: e.toString());
  }
}

Future<(List<HistoryPoint>, String, String, String?)> resolveChartCascade({
  required String preferredSource,
  required String requestedPeriod,
  required bool hasCrypto,
  required String base,
  required String target,
  String customStart = '',
  String customEnd = '',
  bool userSelectedPeriod = false,
}) async {
  final pool = hasCrypto
      ? const ['coingecko', 'yahoo_crypto', 'binance', 'kraken']
      : const ['yahoo', 'frankfurter', 'awesome', 'bcb', 'boc'];
  String? lastErr;

  Future<List<HistoryPoint>> attempt(String src, String per) async {
    if (!getProvider(src).supportedPeriods.contains(per)) return const [];
    try {
      final pts = await fetchHistory(
        source: src,
        base: base,
        target: target,
        period: per,
        customStart: customStart,
        customEnd: customEnd,
      );
      return pts.length >= 2 ? pts : const [];
    } catch (e) {
      lastErr = e.toString();
      return const [];
    }
  }

  final direct = await attempt(preferredSource, requestedPeriod);
  if (direct.isNotEmpty) return (direct, preferredSource, requestedPeriod, null);

  if (userSelectedPeriod) {
    for (final cand in pool) {
      if (cand == preferredSource) continue;
      final pts = await attempt(cand, requestedPeriod);
      if (pts.isNotEmpty) return (pts, cand, requestedPeriod, null);
    }
  }

  final prefPeriods = <String>[];
  if (requestedPeriod != 'year') prefPeriods.add('year');
  for (final p in [..._nearestPeriodsFrom(requestedPeriod), ..._nearestPeriodsFrom('year')]) {
    if (p != requestedPeriod && !prefPeriods.contains(p)) prefPeriods.add(p);
  }
  for (final per in prefPeriods) {
    final pts = await attempt(preferredSource, per);
    if (pts.isNotEmpty) return (pts, preferredSource, per, null);
  }

  final altPeriods = <String>['year'];
  if (requestedPeriod != 'year') altPeriods.add(requestedPeriod);
  for (final p in _nearestPeriodsFrom('year')) {
    if (!altPeriods.contains(p)) altPeriods.add(p);
  }
  for (final cand in pool) {
    if (cand == preferredSource) continue;
    for (final per in altPeriods) {
      final pts = await attempt(cand, per);
      if (pts.isNotEmpty) return (pts, cand, per, null);
    }
  }
  return (const <HistoryPoint>[], preferredSource, requestedPeriod, lastErr ?? 'No chart history available');
}
