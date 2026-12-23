import 'dart:math';

class CurrencyScale {
  final String name;
  final double factor;
  const CurrencyScale(this.name, this.factor);
}

class CurrencyInfo {
  final String code;
  final String flag;
  final String symbol;
  final String namePt;
  final String nameEn;
  final String keywords;
  final String category; // 'fiat' | 'crypto'
  final String coingeckoId;
  final List<CurrencyScale> scales;

  const CurrencyInfo(
    this.code,
    this.flag,
    this.symbol,
    this.namePt,
    this.nameEn, [
    this.keywords = '',
    this.category = 'fiat',
    this.coingeckoId = '',
    this.scales = const [],
  ]);
}

const List<CurrencyInfo> kCurrencies = [
  // Fiat
  CurrencyInfo('BRL', '🇧🇷', 'R\$', 'Real Brasileiro', 'Brazilian Real', 'brasil brazil'),
  CurrencyInfo('USD', '🇺🇸', '\$', 'Dólar Americano', 'US Dollar', 'eua usa united states dolar'),
  CurrencyInfo('EUR', '🇪🇺', '€', 'Euro', 'Euro', 'europa europe'),
  CurrencyInfo('GBP', '🇬🇧', '£', 'Libra Esterlina', 'British Pound', 'uk reino unido england'),
  CurrencyInfo('JPY', '🇯🇵', '¥', 'Iene Japonês', 'Japanese Yen', 'japao japan'),
  CurrencyInfo('CHF', '🇨🇭', 'CHF', 'Franco Suíço', 'Swiss Franc', 'suica switzerland'),
  CurrencyInfo('CAD', '🇨🇦', 'C\$', 'Dólar Canadense', 'Canadian Dollar', 'canada'),
  CurrencyInfo('AUD', '🇦🇺', 'A\$', 'Dólar Australiano', 'Australian Dollar', 'australia'),
  CurrencyInfo('CNY', '🇨🇳', '¥', 'Yuan Chinês', 'Chinese Yuan', 'china renminbi rmb'),
  CurrencyInfo('ARS', '🇦🇷', '\$', 'Peso Argentino', 'Argentine Peso', 'argentina'),
  CurrencyInfo('CLP', '🇨🇱', '\$', 'Peso Chileno', 'Chilean Peso', 'chile'),
  CurrencyInfo('UYU', '🇺🇾', '\$U', 'Peso Uruguaio', 'Uruguayan Peso', 'uruguai uruguay'),
  CurrencyInfo('PYG', '🇵🇾', '₲', 'Guarani Paraguaio', 'Paraguayan Guarani', 'paraguai paraguay'),
  CurrencyInfo('COP', '🇨🇴', '\$', 'Peso Colombiano', 'Colombian Peso', 'colombia'),
  CurrencyInfo('MXN', '🇲🇽', '\$', 'Peso Mexicano', 'Mexican Peso', 'mexico'),
  CurrencyInfo('PEN', '🇵🇪', 'S/', 'Sol Peruano', 'Peruvian Sol', 'peru'),
  CurrencyInfo('KRW', '🇰🇷', '₩', 'Won Sul-Coreano', 'South Korean Won', 'coreia korea'),
  CurrencyInfo('INR', '🇮🇳', '₹', 'Rúpia Indiana', 'Indian Rupee', 'india'),
  CurrencyInfo('RUB', '🇷🇺', '₽', 'Rublo Russo', 'Russian Ruble', 'russia'),
  CurrencyInfo('TRY', '🇹🇷', '₺', 'Lira Turca', 'Turkish Lira', 'turquia turkey'),
  CurrencyInfo('ZAR', '🇿🇦', 'R', 'Rand Sul-Africano', 'South African Rand', 'south africa'),
  CurrencyInfo('NZD', '🇳🇿', 'NZ\$', 'Dólar Neozelandês', 'New Zealand Dollar', 'new zealand'),
  CurrencyInfo('SEK', '🇸🇪', 'kr', 'Coroa Sueca', 'Swedish Krona', 'suecia sweden'),
  CurrencyInfo('NOK', '🇳🇴', 'kr', 'Coroa Norueguesa', 'Norwegian Krone', 'noruega norway'),
  CurrencyInfo('DKK', '🇩🇰', 'kr', 'Coroa Dinamarquesa', 'Danish Krone', 'dinamarca denmark'),
  CurrencyInfo('PLN', '🇵🇱', 'zł', 'Złoty Polonês', 'Polish Zloty', 'polonia poland'),
  CurrencyInfo('SGD', '🇸🇬', 'S\$', 'Dólar de Singapura', 'Singapore Dollar', 'singapura singapore'),
  CurrencyInfo('HKD', '🇭🇰', 'HK\$', 'Dólar de Hong Kong', 'Hong Kong Dollar', 'hong kong'),
  // Crypto (12 established + Pearl)
  CurrencyInfo('BTC', '₿', '₿', 'Bitcoin', 'Bitcoin', 'btc satoshi', 'crypto', 'bitcoin',
      [CurrencyScale('BTC', 1.0), CurrencyScale('mBTC', 1e-3), CurrencyScale('sat', 1e-8)]),
  CurrencyInfo('ETH', 'Ξ', 'Ξ', 'Ethereum', 'Ethereum', 'eth gwei', 'crypto', 'ethereum',
      [CurrencyScale('ETH', 1.0), CurrencyScale('mETH', 1e-3), CurrencyScale('Gwei', 1e-9)]),
  CurrencyInfo('SOL', '◎', 'SOL', 'Solana', 'Solana', 'sol lamport', 'crypto', 'solana',
      [CurrencyScale('SOL', 1.0), CurrencyScale('mSOL', 1e-3), CurrencyScale('lamport', 1e-9)]),
  CurrencyInfo('BNB', '🟡', 'BNB', 'BNB', 'BNB', 'binance bnb', 'crypto', 'binancecoin'),
  CurrencyInfo('XRP', '✕', 'XRP', 'XRP (Ripple)', 'XRP (Ripple)', 'ripple xrp', 'crypto', 'ripple'),
  CurrencyInfo('ADA', '🔵', 'ADA', 'Cardano', 'Cardano', 'cardano ada', 'crypto', 'cardano'),
  CurrencyInfo('LTC', 'Ł', 'Ł', 'Litecoin', 'Litecoin', 'ltc litoshi', 'crypto', 'litecoin',
      [CurrencyScale('LTC', 1.0), CurrencyScale('mLTC', 1e-3), CurrencyScale('litoshi', 1e-8)]),
  CurrencyInfo('LINK', '⬡', 'LINK', 'Chainlink', 'Chainlink', 'chainlink link', 'crypto', 'chainlink'),
  CurrencyInfo('USDT', '💵', 'USDT', 'Tether (USDT)', 'Tether (USDT)', 'tether stablecoin', 'crypto', 'tether'),
  CurrencyInfo('USDC', '💲', 'USDC', 'USD Coin (USDC)', 'USD Coin (USDC)', 'usdc stablecoin', 'crypto', 'usd-coin'),
  CurrencyInfo('DAI', '◈', 'DAI', 'DAI', 'DAI', 'maker dai stablecoin', 'crypto', 'dai'),
  CurrencyInfo('EURC', '💶', 'EURC', 'Euro Coin (EURC)', 'Euro Coin (EURC)', 'eurc stablecoin', 'crypto', 'euro-coin'),
  CurrencyInfo('PEARL', '🦪', 'PEARL', 'Pearl (AI PoUW)', 'Pearl (AI PoUW)', 'pearl prl ai', 'crypto', 'pearl-2'),
];

CurrencyInfo getCurrency(String code) {
  for (final c in kCurrencies) {
    if (c.code == code) return c;
  }
  return CurrencyInfo(code, '🏳️', code, code, code);
}

bool isCrypto(String code) => getCurrency(code).category == 'crypto';

/// The window has at most four columns, so one of the four is always free.
String firstFreeCrypto(Iterable<String> others) =>
    const ['BTC', 'ETH', 'SOL', 'ADA'].firstWhere((c) => !others.contains(c));

/// USD when no other column uses it, otherwise a random free currency, among the quoted ones when possible.
String fiatAfterCrypto(Iterable<String> others, Iterable<String> rates) {
  if (!others.contains('USD')) return 'USD';
  final free = [for (final c in kCurrencies) if (c.category == 'fiat' && !others.contains(c.code)) c.code];
  final quoted = free.where(rates.contains).toList();
  return ((quoted.isEmpty ? free : quoted)..shuffle()).first;
}

double getScaleFactor(String code, String? scaleName) {
  final cur = getCurrency(code);
  if (cur.scales.isEmpty || scaleName == null) return 1.0;
  for (final s in cur.scales) {
    if (s.name == scaleName) return s.factor;
  }
  return 1.0;
}

/// The chosen unit, or with [auto] the smallest one when the amount is below its last decimal place.
String? fittingUnit(String code, String? unit, double amount, int decimals, {bool auto = true}) {
  final scales = getCurrency(code).scales;
  if (scales.isEmpty) return null;
  final chosen = scales.any((s) => s.name == unit) ? unit! : scales.first.name;
  final shown = amount.abs() / getScaleFactor(code, chosen);
  return auto && shown > 0 && shown < pow(10, -decimals) ? scales.last.name : chosen;
}

String rateText(double rate, String code, int decimals, {bool auto = true}) {
  final unit = fittingUnit(code, code, rate, decimals, auto: auto) ?? code;
  return '${(rate / getScaleFactor(code, unit)).toStringAsFixed(decimals)} $unit';
}

List<CurrencyInfo> searchCurrencies(String query, {String? category}) {
  final q = query.trim().toLowerCase();
  final pool = category == null ? kCurrencies : kCurrencies.where((c) => c.category == category).toList();
  if (q.isEmpty) return pool;
  return pool.where((c) {
    final hay = '${c.code} ${c.namePt} ${c.nameEn} ${c.keywords}'.toLowerCase();
    return hay.contains(q);
  }).toList();
}
