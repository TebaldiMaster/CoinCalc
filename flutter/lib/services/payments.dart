import 'markets.dart';
import 'i18n.dart';
import 'native_core.dart';

const brands = [
  'Mastercard',
  'Visa',
  'American Express',
  'UnionPay',
  'JCB',
  'Discover',
  'Diners Club'
];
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
  CardQuote(this.provider, String? result)
      : _lines = [
          for (final line in result?.split('\n') ?? const <String>[]) line.split('\t')
        ];

  Iterable<List<String>> _rows(String name) =>
      _lines.where((line) => line[0] == name).map((line) => line.sublist(1));

  String get status => _lines.isEmpty ? 'unavailable' : _lines.first[1];
  String? get display => status == 'unavailable' ? null : _rows('display').first[0];
  bool get partial => status != 'total';

  String explanation(String lang, String source, String total) {
    String t(String k) => tr(lang, k);
    final purchase = _rows('purchase').first;
    final code = _rows('total').first[1];
    final rates = _rows('rate');
    String cost(String key, String percent, String amount) =>
        '${t(key)} · ${amount.isEmpty ? t('card_missing') : '$percent% · $amount $code'}';
    return [
      provider,
      if (rates.any((r) => r[0] != 'manual')) source,
      for (final r in rates)
        '${t(r[0] == 'manual' ? 'card_manual' : 'card_reference')} · 1 ${r[2]} = ${r[4]} ${r[3]}',
      '${purchase[0]} ${purchase[1]} → ${_rows('converted').first[0]} $code',
      for (final r in _rows('markup')) cost('card_spread', r[1], r[2]),
      for (final r in _rows('tax')) cost('card_tax', r[1], r[3]),
      total,
      t('card_updated'),
      t('card_privacy'),
    ].join('\n\n');
  }
}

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
    Map<String, String> p) {
  if (!markets.containsKey(base) || !markets.containsKey(code)) return null;
  final records = <List<Object>>[
    [baseScale, codeScale, decimals, base, code]
  ];
  var provider = code;
  if (base != code) {
    final iso = countryFor(code, p);
    final brand = p['brand'] ?? brands.first;
    final nu = iso == 'BR' &&
        brand == 'Mastercard' &&
        p['bank'] == 'Nubank' &&
        p['product'] == 'nu';
    final custom = p['pair'] == base ? cardNumber(p['rate'], rate: true) : null;
    if (custom != null) records.add(['rate', 'manual', '', base, code, custom, '']);
    if (rate != null && rate > 0 && rate.isFinite) {
      records.add(['rate', 'reference', source, base, code, rate, date]);
    }
    final manualSpread = (p['spread'] ?? '').isNotEmpty;
    var spread = cardNumber(p['spread']);
    if (!manualSpread) {
      if (nu) {
        spread = 4.0;
      } else if (code == 'BRL' && iso == 'BR' && brand == 'Mastercard' && p['bank'] == 'Inter') {
        spread = 4.99;
      } else if (code == 'JPY' && iso == 'JP' && p['bank'] == 'Rakuten Card' &&
          ['Mastercard', 'Visa', 'American Express', 'JCB'].contains(brand)) {
        spread = 3.63;
      } else if (code == 'USD' && iso == 'US' && p['bank'] == 'Capital One' && ['Visa', 'Mastercard'].contains(brand)) {
        spread = 0.0;
      } else if (code == 'USD' && iso == 'US' && p['bank'] == 'Chase' && brand == 'Visa' && p['product'] == 'sapphire') {
        spread = 0.0;
      }
    }
    records.add(['markup', 'added', spread ?? '', manualSpread ? 'manual' : 'profile', '']);
    final iof = iso == 'BR' && code == 'BRL';
    final profileTax = iof && (p['tax'] ?? '').isEmpty;
    records.add([
      'tax',
      iof ? 'br.iof.credit_intl' : 'local',
      (profileTax ? 3.5 : cardNumber(p['tax'])) ?? '',
      'converted_plus_markup',
      profileTax ? 'profile' : 'manual',
      ''
    ]);
    provider = [
      brand,
      iso,
      if ((p['bank'] ?? '').isNotEmpty && p['bank'] != 'other') p['bank']!,
      if (nu) 'PTAX · nubank.com.br/contratos'
    ].join(' · ');
  }
  return CardQuote(provider,
      NativeCore.run(12, [expression, for (final r in records) r.join('\t')]));
}
