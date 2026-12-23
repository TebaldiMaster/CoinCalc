import 'catalog.dart';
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
  'Diners Club',
  'Elo'
];
const fallbacks = ['ask', 'once', 'always', 'wait'];
const badges = ['●●', 'VISA', 'AMEX', 'UP', 'JCB', 'DISC', 'DC', 'ELO'];

/// What a currency or a card can change. The first value is the default.
const cardPreferences = {
  'update': ['always', 'click', 'ask'],
  'fallback': fallbacks,
};

/// Values typed for one card.
const _manual = ['tax', 'spread', 'rate', 'pair'];

/// Preferences and typed costs by scope: '' (every card), currency or card ID.
typedef CardPrefs = Map<String, Map<String, String>>;

/// Products saved before the catalog.
const _oldProducts = {'nu': 'br.nubank.gold', 'sapphire': 'us.chase.sapphire_preferred'};

/// Issuing country, or empty while the user has not chosen one of the countries of this currency.
String _countryFor(String code, Map<String, String> card) {
  final choices = markets[code]?.keys ?? const <String>[];
  if (choices.contains(card['country'])) return card['country']!;
  // The first country was the default when only the bank was saved.
  final legacy = !const ['', 'other'].contains(card['bank'] ?? '');
  return choices.isNotEmpty && (legacy || choices.length == 1) ? choices.first : '';
}

/// Networks with a known card. None in a country without data.
List<String> networksFor(String code, String iso) {
  final known = {for (final c in catalog.cards(code, iso)) c.network};
  return brands.where(known.contains).toList();
}

/// Issuers with a known tariff. The most used ones come first.
List<String> issuersFor(String code, String iso, String network) {
  if (iso.isEmpty) return const [];
  final order = markets[code]?[iso]?.last ?? const <String>[];
  int rank(String bank) => order.contains(bank) ? order.indexOf(bank) : order.length;
  return {
    for (final c in catalog.cards(code, iso))
      if (c.network == network) c.issuer
  }.toList()
    ..sort((a, b) => rank(a) != rank(b) ? rank(a) - rank(b) : a.compareTo(b));
}

/// The saved card, without the parts that are not available. The saved preference does not change,
/// so it is valid again if the catalog includes that card later.
Map<String, String> selectedCard(String code, Map<String, String> prefs) {
  final iso = _countryFor(code, prefs);
  final known = networksFor(code, iso);
  final available = known.isEmpty ? brands : known;
  final saved = prefs['brand'] ?? brands.first;
  final network = available.contains(saved)
      ? saved
      : available.contains(brands.first)
          ? brands.first
          : available.first;
  var bank = prefs['bank'] ?? '';
  if (!const ['', 'other'].contains(bank) &&
      (saved != network || !issuersFor(code, iso, network).contains(bank))) {
    bank = '';
  }
  final product = _oldProducts[prefs['product']] ?? prefs['product'] ?? '';
  return {
    ...prefs,
    'country': iso,
    'brand': network,
    'bank': bank,
    'product': catalog.products(code, iso, network, bank).containsKey(product) ? product : '',
  };
}

/// The preferences after this choice, with what is still compatible.
Map<String, String> chooseCard(String code, Map<String, String> prefs, String key, String value) {
  final card = selectedCard(code, prefs);
  card[key] = value;
  if (key == 'country' && card['bank'] != 'other') card.remove('bank'); // other issuers, even with the same name
  return selectedCard(code, card)..removeWhere((_, v) => v.isEmpty);
}

/// Stable key of the selected card, for what the user saved about it.
String cardId(String code, Map<String, String> prefs) {
  final card = selectedCard(code, prefs);
  final rule = catalog
      .cards(code, card['country']!)
      .where((c) => c.network == card['brand'] && c.issuer == card['bank'])
      .firstOrNull
      ?.rule;
  return [code, card['country'], card['brand'], rule?['issuer_id'] ?? card['bank'], card['product']].join('/');
}

/// The value of the most specific scope that has one, and that scope. '' is the global one.
(String, String) preference(CardPrefs saved, String key, [List<String> scopes = const []]) {
  final choices = cardPreferences[key]!;
  for (final scope in [...scopes, '']) {
    final value = saved[scope]?[key];
    if (choices.contains(value)) return (value!, scope);
  }
  return (choices.first, '');
}

/// An empty value inherits again.
void setPreference(CardPrefs saved, String scope, String key, String value) {
  final own = saved.putIfAbsent(scope, () => {});
  value.isEmpty ? own.remove(key) : own[key] = value;
}

/// What was typed for a card was saved with the selection. Moves it to the key of that card.
void migrateCards(Map<String, Map<String, String>> cards, CardPrefs saved) {
  cards.forEach((code, card) {
    final old = {for (final key in [..._manual, 'fallback']) key: card.remove(key) ?? ''}
      ..removeWhere((_, value) => value.isEmpty);
    if (old['fallback'] == 'ask') old.remove('fallback'); // it was the default, not a choice
    if (old.isEmpty) return;
    final typed = ['tax', 'spread', 'rate'].any(old.containsKey);
    if (typed && (card['bank'] ?? '').isNotEmpty && selectedCard(code, card)['bank'] == '') {
      card['bank'] = 'other'; // typed costs still apply to a card that is not in the list
    }
    saved[cardId(code, card)] = old;
  });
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
String groupThousands(String amount) =>
    amount.replaceFirstMapped(RegExp(r'^-?\d+'), (m) => m[0]!.replaceAll(RegExp(r'(?<=\d)(?=(\d{3})+$)'), ','));

/// At most 8 significant digits. The calculation uses all of them.
String shortRate(String rate) {
  final n = double.parse(rate);
  if (n == 0) return '0';
  final exponent = int.parse(n.toStringAsExponential(7).split('e').last);
  final text = n.toStringAsFixed((7 - exponent).clamp(0, 20));
  return text.contains('.') ? text.replaceFirst(RegExp(r'\.?0+$'), '') : text;
}

/// Where the percentage of a tax comes from, since when it applies and when it was checked.
String taxSource(String lang, String code, TaxOrigin origin, String Function(String) date) {
  final (sites, since, checked) = origin;
  return [
    tr(lang, 'cost_tax_source'),
    code,
    sites.isEmpty ? tr(lang, 'card_missing') : sites,
    if (since.isNotEmpty) '${tr(lang, 'cost_since')} ${date(since)}',
    if (checked.isNotEmpty) '${tr(lang, 'cost_checked')} ${date(checked)}',
  ].join(' · ');
}

class CardQuote {
  final String provider;
  final List<List<String>> _lines;
  final bool _hasContract;
  final String _issuer;
  final Map<String, (String, String, TaxOrigin)> _taxes; // name, code and origin
  final String _source, _checked; // sites with the terms of the card, and when they were checked
  final String _day; // date of the purchase, empty for today
  final bool _settlement; // the contract uses the rate of a later day
  final bool _noDay; // no quote was found for that date
  final String _since; // first date on which the source showed this tariff
  final String _changeSeen; // the tariff changed near that date, on a day that the issuer did not state
  CardQuote(this.provider, String? result,
      [this._hasContract = false, this._issuer = '', this._taxes = const {}, this._source = '', this._checked = '',
      this._day = '', this._settlement = false, this._noDay = false, this._since = '', this._changeSeen = ''])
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

  /// Date of the official quote in use. Empty without one.
  String get officialDate =>
      _rows('rate').where((r) => r[0] != 'manual' && r[0] != 'reference').firstOrNull?[5] ?? '';

  /// Why there is no total.
  String notice(String lang, bool waiting, String Function(String) date) {
    if (_noDay) return tr(lang, 'card_no_day');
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
        ' · ${tr(lang, 'card_$reason')}${day.isEmpty ? '' : ' ${date(day)}'}';
    final stored = [..._rows('markup'), ..._rows('tax')].any((r) => r[1].isNotEmpty && r.contains('catalog'));
    return [
      for (final r in _rows('notice')) line(r[0], r[1], r[2], r[3]),
      for (final r in _rows('missing').where((r) => r[0] != 'rate').map((r) => r[0] == 'tax' ? r.sublist(1) : r))
        '${r.length > 1 ? line(r[0], r[1], r[2]) : line(r[0], 'missing', '')}. ${tr(lang, 'card_enter_manual')}',
      if (_day.isNotEmpty && stored && (_since.isEmpty || _day.compareTo(_since) < 0)) tr(lang, 'card_day_costs'),
      if (_changeSeen.isNotEmpty) tr(lang, 'card_day_change').replaceFirst('{d}', date(_changeSeen)),
      if (_day.isNotEmpty && _settlement) tr(lang, 'card_day_settlement'),
    ];
  }

  /// The quote in use, with its origin, date and age.
  List<String> _rates(String lang, String Function(String) date) {
    const labels = {'manual': 'card_manual', 'reference': 'card_reference'};
    return [
      for (final r in _rows('rate')) ...[
        '${tr(lang, _estimated(r) ? 'card_estimate' : labels[r[0]] ?? 'card_official')} · 1 ${r[2]} = ${shortRate(r[4])} ${r[3]}',
        if (r[0] != 'manual') '${r[0] == 'issuer' ? _issuer : r[1] == 'ecb' ? 'ECB' : getProvider(r[1]).name} · ${r[5].isEmpty ? tr(lang, 'card_missing') : date(r[5])}',
      ],
      for (final r in _rows('age'))
        if (r[0] != '0') '${tr(lang, 'card_lag')} · ${r[0]}',
    ];
  }

  /// IOF or VAT, for example. A general one when the catalog does not have the tax.
  String _abbreviation(String lang, String tax) => _taxes[tax]?.$2 ?? tr(lang, 'cost_abbr_tax');

  /// The known parts, each with its abbreviation. Empty when there is only one.
  List<(String, String)> _sum(String lang) {
    final parts = [
      (tr(lang, 'cost_abbr_rate'), _rows('converted').first[0]),
      for (final r in _rows('markup')) (tr(lang, 'cost_abbr_markup'), r[2]),
      for (final r in _rows('tax')) (_abbreviation(lang, r[0]), r[3]),
    ].where((p) => p.$2.isNotEmpty).toList();
    final sameCurrency = _rows('markup').first[0] == 'none';
    return _rows('total').first[0].isEmpty || parts.length < 2 || sameCurrency ? const [] : parts;
  }

  static String _join(List<(String, String)> parts) => parts.map((p) => '${p.$1} ${groupThousands(p.$2)}').join(' + ');

  /// The line below the amount: the parts, or [total] when there is only one or a part is unknown.
  String legend(String lang, String total) {
    final parts = partial ? const <(String, String)>[] : _sum(lang);
    return parts.isEmpty ? total : _join(parts);
  }

  /// Each known cost and benefit, and how they add up. The unknown ones are in the notices.
  List<String> _costs(String lang) {
    String t(String k) => tr(lang, k);
    final code = _rows('total').first[1];
    final unknownMarkup = _rows('missing').any((r) => r[0] == 'markup');
    final converted = _rows('converted').first[0], total = _rows('total').first[0];
    final parts = _sum(lang);
    final places = total.split('.').elementAtOrNull(1)?.length ?? 0;
    // Each part is rounded on its own, so the sum can differ from the total in the last place.
    final exact = parts.fold(0.0, (sum, p) => sum + double.parse(p.$2)).toStringAsFixed(places) == total;
    String taxName(String tax) {
      final name = _taxes[tax]?.$1 ?? t('cost_tax_local'), short = _abbreviation(lang, tax);
      return name.startsWith(short) ? name : '$short · $name';
    }

    String line(String label, String percent, String amount, String origin, String base, String baseAmount, [bool exempt = false]) {
      return [
        label,
        '$percent% ${t('cost_on_$base')}${baseAmount.isEmpty ? '' : ' (${groupThousands(baseAmount)} $code)'}${exempt ? ' (${t('cost_exempt')})' : ''}',
        if (amount.isNotEmpty) '${groupThousands(amount)} $code',
        t('cost_$origin'),
      ].join(' · ');
    }

    return [
      for (final r in _rows('markup'))
        if (r[0] == 'none')
          t('cost_same_currency')
        else if (r[0] == 'embedded' && !unknownMarkup)
          '${t('cost_markup')} · ${t('cost_embedded')}'
        else if (r[1].isNotEmpty)
          line('${t('cost_abbr_markup')} · ${t('cost_markup')}', r[1], r[2], r[3], 'principal_only', converted),
      for (final r in _rows('tax'))
        if (r[1].isNotEmpty)
          line(taxName(r[0]), r[1], r[3], r[4], r[2], r[6], r[4] == 'catalog' && double.parse(r[1]) == 0),
      if (parts.isNotEmpty) '${t('cost_calculation')} · ${_join(parts)} ${exact ? '=' : '≈'} ${groupThousands(total)} $code',
      for (final r in _rows('benefit'))
        if (r[2].isNotEmpty) '${t('cost_${r[0]}')} · ${groupThousands(r[2])} $code',
      for (final r in _rows('net'))
        if (r[0].isNotEmpty) '${t('cost_net')} · ${groupThousands(r[0])} $code',
    ];
  }

  /// [total] is the line with the result, or why there is none.
  String explanation(String lang, String Function(String) date, String total) {
    String t(String k) => tr(lang, k);
    final purchase = _rows('purchase').firstOrNull;
    if (purchase == null) return '';
    final code = _rows('total').first[1];
    final converted = _rows('converted').first[0];
    return [
      provider,
      '${t('cost_price')} · ${groupThousands(purchase[0])} ${purchase[1]}',
      ..._rates(lang, date),
      if (converted.isNotEmpty && purchase[1] != code) '${t('cost_abbr_rate')} · ${t('cost_converted')} · ${groupThousands(converted)} $code',
      ..._costs(lang),
      ..._validity(lang, date),
      total,
      if (status == 'subtotal') t('cost_partial_help'),
      if (_rows('rate').any(_estimated)) t('card_estimate_help'),
      if (_source.isNotEmpty) '${t('cost_source')} · $_source · ${t('cost_checked')} ${date(_checked)}',
      for (final r in _rows('tax'))
        if (r[1].isNotEmpty && r[4] == 'catalog')
          if (_taxes[r[0]] case (_, final code, final origin)) taxSource(lang, code, origin, date),
      t('card_updated'),
      t('card_privacy'),
    ].join('\n\n');
  }
}

/// The selected card in the catalog: its rules, and the lines that describe its costs to the core.
(List<Rule>, List<String>) _cardRecords(String base, String code, Map<String, String> prefs,
    [CardPrefs saved = const {}, int tolerance = 3, int quoteDays = 3, String day = '']) {
  final p = selectedCard(code, prefs);
  final iso = p['country']!;
  final rules = [for (final r in catalog.rules(code, iso, p['brand']!, p['bank']!, p['product']!)) onDay(r, day)];
  // At 10:59 UTC every market is on the same date, so the core uses what was in force on the day of the purchase.
  final now = day.isNotEmpty ? '${day}T10:59' : DateTime.now().toUtc().toIso8601String().substring(0, 16);
  final id = cardId(code, p);
  final typed = saved[id] ?? const {};
  final allowed = ['once', 'always'].contains(preference(saved, 'fallback', [id, code]).$1) ? 1 : 0;
  final header = [
    base, code, iso, now, tolerance, quoteDays, //
    cardNumber(typed['spread']) ?? '', cardNumber(typed['tax']) ?? '', allowed,
  ];
  final result = NativeCore.run(15, [header.join('\t'), catalog.purchaseData(rules.firstOrNull, iso, day)]);
  return (rules, result?.split('\n') ?? const []);
}

bool _uses(List<String> records, String bank) =>
    records.any((r) => r.startsWith('official\tcentral_bank\t$bank\t'));

/// Rate cache entry with the official quote for purchases in this currency.
String ptaxKey(String base) => base == 'USD' ? 'official_bcb' : 'official_bcb_table';

bool needsOfficial(List<String> currencies, Map<String, Map<String, String>> cards, [String bank = 'bcb']) {
  final base = currencies.first;
  return markets.containsKey(base) &&
      currencies.skip(1).any((code) =>
          code != base && markets.containsKey(code) && _uses(_cardRecords(base, code, cards[code] ?? const {}).$2, bank));
}

/// [ptax] is the stored official quote, as saved in the rate cache, and is valid for [quoteDays].
/// [tolerance] is for a card tariff that could not be confirmed again. Both are in business days.
/// With [day], the date of an earlier purchase, [rate] and [ptax] are the ones of that date.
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
    Map<String, String> prefs,
    Map<String, dynamic>? ptax,
    [CardPrefs saved = const {},
    int tolerance = 3,
    int quoteDays = 3,
    String day = '']) {
  if (!markets.containsKey(base) || !markets.containsKey(code)) return null;
  final records = [[baseScale, codeScale, decimals, base, code].join('\t')];
  void add(List<Object> fields) => records.add(fields.join('\t'));
  var provider = code;
  Rule? rule;
  final p = selectedCard(code, prefs);
  final bank = p['bank']!;
  if (base != code) {
    final (rules, costs) = _cardRecords(base, code, p, saved, tolerance, quoteDays, day);
    records.addAll(costs);
    rule = rules.firstOrNull;
    final typed = saved[cardId(code, p)] ?? const {};
    final custom = typed['pair'] == base ? cardNumber(typed['rate'], rate: true) : null;
    if (custom != null) add(['rate', 'manual', '', base, code, custom, '']);
    if (ptax != null && _uses(costs, 'bcb')) {
      add(['rate', 'central_bank', 'bcb', 'USD', 'BRL', ptax['rates']['BRL'], ptax['updatedAt']]);
      final perUsd = ptax['rates'][base] as num?;
      if (base != 'USD' && perUsd != null) {
        add(['rate', 'central_bank', 'bcb', base, 'USD', (1 / perUsd).toStringAsPrecision(8), ptax['updatedAt']]);
      }
    }
    if (day.isNotEmpty && source == 'frankfurter' && rate != null && _uses(costs, 'ecb')) {
      add(['rate', 'central_bank', 'ecb', base, code, rate, date]); // Frankfurter publishes the ECB table
    }
    if (rate != null && rate > 0 && rate.isFinite) add(['rate', 'reference', source, base, code, rate, date]);
    provider = [
      p['brand'],
      if (p['country']!.isNotEmpty) p['country'],
      if (bank.isNotEmpty && bank != 'other') bank,
      if (rules.length == 1) rules.first['product_name'],
    ].join(' · ');
  }
  return CardQuote(provider, NativeCore.run(12, [expression, ...records]),
      records.any((r) => r.startsWith('official\t')), bank, catalog.taxes(day),
      rule == null ? '' : catalog.source(rule), rule?['verified_at'] ?? '',
      day, rule?['fx_model']['quote_timing'] == 'settlement_date', day.isNotEmpty && rate == null && base != code,
      rule?['confirmed_since'] ?? rule?['verified_at'] ?? '', rule?['change_seen'] ?? '');
}
