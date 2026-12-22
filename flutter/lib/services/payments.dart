import 'markets.dart';
import 'i18n.dart';
import 'native_core.dart';
import 'providers.dart';

const brands = [
  'Mastercard',
  'Visa',
  'American Express',
  'UnionPay',
  'JCB',
  'Discover',
  'Diners Club'
];
const fallbacks = ['ask', 'once', 'always', 'wait'];
const badges = ['●●', 'VISA', 'AMEX', 'UP', 'JCB', 'DISC', 'DC'];
String countryFor(String code, Map<String, String> card) {
  final list = markets[code];
  return list?.containsKey(card['country']) == true
      ? card['country']!
      : (list?.keys.first ?? '');
}

List<String> issuersFor(String code, String iso, String brand) {
  final banks = markets[code]?[iso]?.last ?? const <String>[];
  return banks.where((bank) {
    if (code == 'JPY' && iso == 'JP' && ['American Express', 'JCB'].contains(brand)) {
      return bank == 'Rakuten Card';
    }
    if (brand == 'American Express')
      return [
        'American Express',
        'Bradesco',
        'Banco do Brasil',
        'Santander',
        'Swisscard',
        'ICBC'
      ].contains(bank);
    if (brand == 'Visa' || brand == 'Mastercard')
      return bank != 'American Express' &&
          (brand != 'Visa' || !['Nubank', 'Inter'].contains(bank));
    return bank.contains(brand);
  }).toList();
}

double? cardNumber(String? raw, {bool rate = false}) {
  final n = double.tryParse((raw ?? '').trim().replaceAll(',', '.'));
  if (n == null ||
      !n.isFinite ||
      n < 0 ||
      (rate ? n <= 0 || n > 1e12 : n > 1000)) return null;
  return n;
}

/// The itemized purchase returned by the Rust core.
class CardQuote {
  final String provider;
  final List<List<String>> _lines;
  final bool _hasContract;
  CardQuote(this.provider, String? result, [this._hasContract = false])
      : _lines = [
          for (final line in result?.split('\n') ?? const <String>[]) line.split('\t')
        ];

  Iterable<List<String>> _rows(String name) =>
      _lines.where((line) => line[0] == name).map((line) => line.sublist(1));

  String get status => _lines.isEmpty ? 'unavailable' : _lines.first[1];
  String? get display => status == 'unavailable' ? null : _rows('display').first[0];
  bool get partial => status != 'total';

  /// The contract requires an official rate and none is in use.
  bool get unofficial =>
      _hasContract && _lines.isNotEmpty && _rows('age').isEmpty && !_rows('rate').any((r) => r[0] == 'manual');

  /// Why there is no total.
  String notice(String lang, bool waiting, String Function(String) date) {
    final missing = _rows('missing').where((r) => r[0] == 'rate' && r.length > 1);
    if (missing.isEmpty) return tr(lang, 'card_missing');
    final expired =
        missing.first[1] == 'expired' ? ' · ${tr(lang, 'card_official')} · ${date(missing.first[2])}' : '';
    return tr(lang, waiting ? 'card_waiting' : 'card_no_official') + expired;
  }

  /// The card network converts to USD. The Central Bank table stands in for its rate.
  static bool _estimated(List<String> rate) => rate[0] == 'central_bank' && rate[3] == 'USD';

  /// Changes of the card tariff and taxes, and why a percentage is unknown.
  List<String> _validity(String lang, String Function(String) date) {
    String line(String target, String reason, String day, [String percent = '']) =>
        '${tr(lang, target == 'markup' ? 'card_spread' : 'card_tax')}${percent.isEmpty ? '' : ' · $percent%'}'
        ' · ${tr(lang, 'card_$reason')} ${date(day)}';
    return [
      for (final r in _rows('notice')) line(r[0], r[1], r[2], r[3]),
      for (final r in _rows('missing').where((r) => r[0] != 'rate').map((r) => r[0] == 'tax' ? r.sublist(1) : r))
        if (r.length > 1) '${line(r[0], r[1], r[2])}. ${tr(lang, 'card_enter_manual')}',
    ];
  }

  /// The quote in use, with its origin, date and age, and the notices about the costs.
  String rateText(String lang, String Function(String) date) {
    const labels = {'manual': 'card_manual', 'reference': 'card_reference'};
    return [
      for (final r in _rows('rate')) ...[
        '${tr(lang, _estimated(r) ? 'card_estimate' : labels[r[0]] ?? 'card_official')} · 1 ${r[2]} = ${r[4]} ${r[3]}',
        if (r[0] != 'manual') '${getProvider(r[1]).name} · ${r[5].isEmpty ? tr(lang, 'card_missing') : date(r[5])}',
      ],
      for (final r in _rows('age'))
        if (r[0] != '0') '${tr(lang, 'card_lag')} · ${r[0]}',
      ..._validity(lang, date),
    ].join('\n');
  }

  String explanation(String lang, String rateText, String total) {
    String t(String k) => tr(lang, k);
    final purchase = _rows('purchase').first;
    final code = _rows('total').first[1];
    String cost(String key, String percent, String amount) =>
        '${t(key)} · ${amount.isEmpty ? t('card_missing') : '$percent% · $amount $code'}';
    return [
      provider,
      if (rateText.isNotEmpty) rateText,
      '${purchase[0]} ${purchase[1]} → ${_rows('converted').first[0]} $code',
      for (final r in _rows('markup')) cost('card_spread', r[1], r[2]),
      for (final r in _rows('tax')) cost('card_tax', r[1], r[3]),
      total,
      if (_rows('rate').any(_estimated)) t('card_estimate_help'),
      t('card_updated'),
      t('card_privacy'),
    ].join('\n\n');
  }
}

/// Known markup of the selected card, or null.
double? _profile(String code, Map<String, String> p) {
  final iso = countryFor(code, p);
  final brand = p['brand'] ?? brands.first;
  final bank = p['bank'];
  if (code == 'BRL' && iso == 'BR' && brand == 'Mastercard') {
    if (bank == 'Nubank' && p['product'] == 'nu') return 4.0;
    if (bank == 'Inter') return 4.99;
  }
  if (code == 'JPY' && iso == 'JP' && bank == 'Rakuten Card' &&
      ['Mastercard', 'Visa', 'American Express', 'JCB'].contains(brand)) {
    return 3.63;
  }
  if (code == 'USD' && iso == 'US') {
    if (bank == 'Capital One' && ['Visa', 'Mastercard'].contains(brand)) return 0.0;
    if (bank == 'Chase' && brand == 'Visa' && p['product'] == 'sapphire') return 0.0;
  }
  return null;
}

/// Quotes that the card contract requires, in conversion order. Empty without a known contract.
List<List<String>> _officialSteps(String base, String code, Map<String, String> p) {
  if (base == code || !markets.containsKey(base) || !markets.containsKey(code) || _profile(code, p) == null) {
    return const [];
  }
  final network = (p['brand'] ?? brands.first).toLowerCase().replaceAll(' ', '_');
  const ptax = ['central_bank', 'bcb', 'USD', 'BRL'];
  if (p['bank'] == 'Inter') return [['issuer', 'inter', base, code]];
  if (p['bank'] != 'Nubank') return [['network', network, base, code]];
  return [
    if (base != 'USD') ['central_bank', 'bcb', base, 'USD'],
    ptax,
  ];
}

/// Rate cache entry with the official quote for purchases in this currency.
String ptaxKey(String base) => base == 'USD' ? 'official_bcb' : 'official_bcb_table';

bool needsPtax(List<String> currencies, Map<String, Map<String, String>> cards) =>
    currencies.skip(1).any((code) =>
        _officialSteps(currencies.first, code, cards[code] ?? const {}).any((step) => step[1] == 'bcb'));

/// [ptax] is the stored official quote, as saved in the rate cache.
/// [tolerance] is in business days, for a card tariff that could not be confirmed again.
CardQuote? cardQuote(
    String base,
    String code,
    String expression,
    double baseScale,
    double codeScale,
    int decimals,
    double? rate,
    String source,
    String date,
    Map<String, String> p,
    Map<String, dynamic>? ptax,
    [int tolerance = 3]) {
  if (!markets.containsKey(base) || !markets.containsKey(code)) return null;
  final records = <List<Object>>[
    [baseScale, codeScale, decimals, base, code]
  ];
  var provider = code;
  final steps = _officialSteps(base, code, p);
  if (base != code) {
    final iso = countryFor(code, p);
    final now = DateTime.now().toUtc().toIso8601String().substring(0, 16);
    final custom = p['pair'] == base ? cardNumber(p['rate'], rate: true) : null;
    if (custom != null) records.add(['rate', 'manual', '', base, code, custom, '']);
    if (rate != null && rate > 0 && rate.isFinite) {
      records.add(['rate', 'reference', source, base, code, rate, date]);
    }
    if (steps.isNotEmpty) {
      if (ptax != null) {
        records.add(['rate', 'central_bank', 'bcb', 'USD', 'BRL', ptax['rates']['BRL'], ptax['updatedAt']]);
        final perUsd = ptax['rates'][base] as num?;
        if (base != 'USD' && perUsd != null) {
          records.add(['rate', 'central_bank', 'bcb', base, 'USD', (1 / perUsd).toStringAsPrecision(8), ptax['updatedAt']]);
        }
      }
      for (final step in steps) {
        records.add(['official', ...step]);
      }
      records.add(['validity', iso, now, 3, ['once', 'always'].contains(p['fallback']) ? 1 : 0]);
    }
    final manualSpread = (p['spread'] ?? '').isNotEmpty;
    records.add(['markup', 'added', cardNumber(p['spread']) ?? '', manualSpread ? 'manual' : 'profile', '']);
    final iof = iso == 'BR' && code == 'BRL';
    final profileTax = iof && (p['tax'] ?? '').isEmpty;
    records.add([
      'tax',
      iof ? 'br.iof.credit_intl' : 'local',
      cardNumber(p['tax']) ?? '',
      'converted_plus_markup',
      (p['tax'] ?? '').isEmpty ? 'profile' : 'manual',
      ''
    ]);
    final profile = manualSpread ? null : _profile(code, p);
    if (profile != null || profileTax) {
      records.add(['terms', iso, now, tolerance]);
      if (profile != null) records.add(['term', 'markup', profile, '', '', '']);
      if (profileTax) records.add(['term', 'br.iof.credit_intl', 3.5, '2025-05-23', '', '']);
    }
    provider = [
      p['brand'] ?? brands.first,
      iso,
      if ((p['bank'] ?? '').isNotEmpty && p['bank'] != 'other') p['bank']!,
      if (steps.isNotEmpty && p['bank'] == 'Nubank') 'PTAX · nubank.com.br/contratos'
    ].join(' · ');
  }
  return CardQuote(
      provider, NativeCore.run(12, [expression, for (final r in records) r.join('\t')]), steps.isNotEmpty);
}
