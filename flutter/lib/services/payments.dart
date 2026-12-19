import 'markets.dart';
import 'i18n.dart';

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

class CardQuote {
  final double rate;
  final double? spread, tax;
  final bool manual;
  final String provider;
  const CardQuote(this.rate, this.spread, this.tax, this.manual, this.provider);
  double get factor =>
      rate * (1 + (spread ?? 0) / 100) * (1 + (tax ?? 0) / 100);
  bool get partial => spread == null || tax == null;
  String explanation(String lang, String code, double amount, String source,
      String baseCode, String total, int decimals) {
    String t(String k) => tr(lang, k);
    final converted = amount * rate;
    String cost(double? p, double base) => p == null
        ? t('card_missing')
        : '$p% · ${(base * p / 100).toStringAsFixed(decimals)} $code';
    return [
      provider,
      if (!manual && baseCode != code) source,
      '${t(manual ? "card_manual" : "card_reference")} · 1 $baseCode = $rate $code',
      '${amount.toStringAsFixed(decimals)} $baseCode → ${converted.toStringAsFixed(decimals)} $code',
      '${t("card_spread")} · ${cost(spread, converted)}',
      '${t("card_tax")} · ${cost(tax, converted * (1 + (spread ?? 0) / 100))}',
      total,
      t('card_updated'),
      t('card_privacy'),
    ].join('\n\n');
  }
}

CardQuote? cardQuote(
    String base, String code, double? rate, Map<String, String> p) {
  if (!markets.containsKey(base) || !markets.containsKey(code)) return null;
  if (base == code) return CardQuote(1, 0, 0, false, code);
  final iso = countryFor(code, p);
  final brand = p['brand'] ?? brands.first;
  final nu = iso == 'BR' &&
      brand == 'Mastercard' &&
      p['bank'] == 'Nubank' &&
      p['product'] == 'nu';
  final custom = p['pair'] == base ? cardNumber(p['rate'], rate: true) : null;
  final actual = custom ?? rate;
  if (actual == null || actual <= 0 || !actual.isFinite) return null;
  var spread = cardNumber(p['spread']);
  if ((p['spread'] ?? '').isEmpty) {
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
  final tax = cardNumber(p['tax']) ??
      (iso == 'BR' && code == 'BRL' && (p['tax'] ?? '').isEmpty ? 3.5 : null);
  return CardQuote(
      actual,
      spread,
      tax,
      custom != null,
      [
        brand,
        iso,
        if ((p['bank'] ?? '').isNotEmpty && p['bank'] != 'other') p['bank']!,
        if (nu) 'PTAX · nubank.com.br/contratos'
      ].join(' · '));
}
