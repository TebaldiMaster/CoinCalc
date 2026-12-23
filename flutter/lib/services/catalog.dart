import 'dart:convert';
import 'package:flutter/services.dart' show rootBundle;
import 'package:shared_preferences/shared_preferences.dart';
import 'logger.dart';
import 'native_core.dart';

const _releases = 'https://github.com/TebaldiMaster/CoinCalc-Data/releases';

/// Previous downloads kept, besides the one in use and the copy inside the app.

/// Terms of the issuer: another version of them needs authorization for each card.
/// Everything else in a rule, like its taxes, follows the newest catalog.
const _commercial = ['revision', 'fx_model', 'benefit', 'valid_from', 'valid_until', 'scheduled_revisions', 'history'];

typedef _File = ({String sha, String bytes, String version});
typedef Rule = Map<String, dynamic>;
typedef TaxOrigin = (String sites, String since, String checked);

/// The card rule or tax with the terms of that [day]. `change_seen` is the date of a change near it, if the issuer gave none.
Rule onDay(Rule rule, String day) {
  final history = ((rule['history'] as List?) ?? const []).cast<Rule>();
  if (day.isEmpty || history.isEmpty) return rule;
  bool near(Rule change) {
    final days = DateTime.parse('${day}T00Z').difference(DateTime.parse('${change['replaced_on']}T00Z')).inDays;
    final lastSeen = change['last_seen'] as String?;
    return days <= 31 && (lastSeen == null ? days >= -31 : day.compareTo(lastSeen) > 0);
  }

  final entry = history.where((e) => day.compareTo(e['replaced_on'] as String) < 0).firstOrNull;
  return {
    ...rule,
    if (entry != null) ...{'confirmed_since': null, ...entry},
    'change_seen': history.where((e) => e['end_detected'] == true && near(e)).firstOrNull?['replaced_on'] ?? '',
  };
}

/// Another copy that can be used. [date] is the one of its publication.
typedef CatalogCopy = ({String digest, String version, String date, bool fromApp});

class _Package {
  final String version, digest;
  final Map<String, _File> files;
  final texts = <String, String>{};
  final Map<String, String> content; // the manifest and its signatures, as published
  final older = <String, Map<String, String>>{}; // key -> publication of a file that a selective download did not replace
  final _parsed = <String, Rule>{};
  _Package([this.version = '', this.digest = '', this.files = const {}, this.content = const {}]);

  /// The publication, and the earlier ones that signed the files it did not replace.
  Rule saved() {
    final groups = <String, List<String>>{};
    older.forEach((key, content) => (groups[jsonEncode(content)] ??= []).add(key));
    return {
      ...content,
      if (groups.isNotEmpty)
        'older': [
          for (final MapEntry(:key, :value) in groups.entries) {'content': jsonDecode(key), 'keys': value},
        ],
    };
  }

  Rule json(String key) => _parsed[key] ??= jsonDecode(texts[key] ?? '{}') as Rule;
  List<Rule> list(String key, String field) => ((json(key)[field] as List?) ?? const []).cast<Rule>();

  List<Rule> rules(Iterable<String> ruleIds) => [
        for (final key in files.keys)
          if (key.startsWith('currencies/')) ...list(key, 'rules').where((r) => ruleIds.contains(r['rule_id'])),
      ];

  /// These rules, as they are stored for the cards that use them.
  Map<String, Rule> terms(Iterable<String> ruleIds) => {
        for (final rule in rules(ruleIds))
          rule['rule_id'] as String: {
            'version': files['currencies/${rule['billing_currency']}']!.version,
            'rule': rule,
          },
      };
}

/// Card catalog: the copy inside the app, the newest verified download and the tariff applied to each card.
///
/// The Rust core decides what is valid. Stored files are named by their SHA-256, and replacing
/// `catalog.active` is what activates a download, so an interruption changes nothing.
/// That entry also lists the previous downloads, which can be restored.
// shortcut: files are kept in the preferences, 1.4 MB per copy but unchanged files are shared; use a folder if it grows.
class Catalog {
  _Package _current = _Package();
  _Package _bundled = _Package();
  List<_Package> _packages = []; // downloads, newest first
  _Package _highest = _Package(); // a download must be newer than this one, even while an older copy is in use
  String _choice = ''; // digest of the download in use; empty is the copy inside the app
  Map<String, Rule> applied = {}; // rule ID -> version and rule
  List<Rule> revocations = [];
  List<String> _notified = []; // incidents already shown
  bool _updating = false;

  /// The copy in use could not be read. The app uses its own one until the person chooses.
  bool damaged = false;

  String get version => _current.version;

  /// Date of publication. Empty if there is no usable copy.
  String get date =>
      _current.content.isEmpty ? '' : jsonDecode(_current.content['manifest']!)['generated_at'] as String;

  static String _fileKey(String sha) => 'catalog.file.$sha';

  Future<_Package?> _accept(String origin, _Package installed, Map<String, String> content,
      {bool download = false}) async {
    final result = NativeCore.run(13, [origin, installed.version, installed.digest, jsonEncode(content)]);
    final lines = [for (final line in (result ?? 'rejected\tinvalid').split('\n')) line.split('\t')];
    if (lines.first[0] != 'accepted') {
      await SessionLogger.log('CATALOG_REJECTED', '$origin: ${lines.first[1]}');
      // An index older than the local one is not a failure of the server.
      if (download && lines.first[1] != 'regressive') throw FormatException('Catalog rejected: ${lines.first[1]}');
      return null;
    }
    return _Package(lines.first[1], lines.first[2],
        {for (final f in lines.skip(1)) f[1]: (sha: f[2], bytes: f[3], version: f[4])}, content);
  }

  /// A saved download. Every file comes from a publication with a trusted signature, or from the app.
  Future<_Package?> _open(Rule saved) async {
    final package = await _accept('signed', _Package(), ({...saved}..remove('older')).cast<String, String>());
    if (package == null) return null;
    for (final group in ((saved['older'] as List?) ?? const []).cast<Rule>()) {
      final content = (group['content'] as Map).cast<String, String>();
      final source = content.containsKey('signatures') ? await _accept('signed', _Package(), content) : _bundled;
      for (final key in (group['keys'] as List).cast<String>()) {
        final file = source?.files[key];
        if (file == null || !key.startsWith('currencies/')) continue;
        package.files[key] = file;
        package.older[key] = content;
      }
    }
    return package;
  }

  /// Reads every file from a package in memory, the store or [fetch]. False if one is not valid.
  /// Without [reuse], everything comes from [fetch].
  Future<bool> _fill(_Package next, SharedPreferences prefs,
      [Future<String> Function(String key)? fetch, bool reuse = true]) async {
    for (final MapEntry(:key, value: file) in next.files.entries) {
      bool valid(String text) =>
          text.isNotEmpty && NativeCore.run(14, [file.sha, file.bytes, jsonEncode(text)]) == '1';
      var text = '';
      for (final known in reuse ? [_bundled, _current] : const <_Package>[]) {
        if (known.files[key]?.sha == file.sha) text = known.texts[key] ?? text;
      }
      if (text.isEmpty) {
        if (reuse) text = prefs.getString(_fileKey(file.sha)) ?? '';
        if (!valid(text) && fetch != null) text = await fetch(key);
        if (!valid(text)) {
          await SessionLogger.log('CATALOG_REJECTED', 'file $key');
          return false;
        }
      }
      next.texts[key] = text;
    }
    return true;
  }

  Future<void> load() async {
    final prefs = await SharedPreferences.getInstance();
    Rule? stored(String key) {
      try {
        return jsonDecode(prefs.getString(key) ?? 'null') as Rule?;
      } on FormatException {
        return null;
      }
    }

    final state = stored('catalog.state');
    applied = ((state?['applied'] as Map?) ?? const {}).cast<String, Rule>();
    revocations = ((state?['revocations'] as List?) ?? const []).cast<Rule>().toList();
    _notified = ((state?['notified'] as List?) ?? const []).cast<String>().toList();

    Future<String> asset(String name) async =>
        utf8.decode((await rootBundle.load('assets/catalog/$name')).buffer.asUint8List());
    _bundled = await _accept('bundled', _Package(), {'manifest': await asset('manifest.json')}) ?? _Package();
    if (await _fill(_bundled, prefs, (key) => asset('$key.json'))) {
      _current = _bundled;
    } else {
      _bundled.texts.clear();
    }
    final saved = stored('catalog.active');
    // A package without a trusted signature is dropped.
    _packages = [
      for (final content in (saved?['packages'] as List?) ?? const [])
        if (await _open(content as Rule) case final package?) package,
    ];
    Future<bool> afterApp(_Package package) async => await _accept('signed', _bundled, package.content) != null;
    _highest = _packages.isNotEmpty && await afterApp(_packages.first) ? _packages.first : _bundled;
    final chosen = _packages.where((p) => p.digest == saved?['use']).firstOrNull;
    damaged = _current.texts.isEmpty ||
        prefs.containsKey('catalog.active') && chosen == null && (saved == null || saved['use'] != saved['app']);
    // An updated app replaces a download that is older than its own copy.
    if (chosen != null && (saved?['app'] == _bundled.digest || await afterApp(chosen))) {
      _choice = chosen.digest;
      if (await _fill(chosen, prefs)) {
        _current = chosen;
      } else {
        damaged = true;
      }
    }
    await _keepRevocations();
  }

  static Future<void> _write(SharedPreferences prefs, String key, String text) async {
    if (prefs.getString(key) != text && !await prefs.setString(key, text)) throw StateError('Could not save $key');
  }

  Future<void> _writeState(Map<String, Rule> applied) async => _write(await SharedPreferences.getInstance(),
      'catalog.state', jsonEncode({'applied': applied, 'revocations': revocations, 'notified': _notified}));

  Future<void> _saveState() async {
    try {
      await _writeState(applied);
    } catch (e) {
      await SessionLogger.log('CATALOG_ERR', e.toString()); // still valid until the app closes
    }
  }

  Future<void> _activate(_Package next, List<_Package> downloads, SharedPreferences prefs) async {
    if (!identical(next, _bundled)) {
      for (final MapEntry(:key, value: file) in next.files.entries) {
        await _write(prefs, _fileKey(file.sha), next.texts[key]!);
      }
    }
    await _write(prefs, 'catalog.active', jsonEncode({
      'use': next.digest,
      'app': _bundled.digest,
      'packages': [for (final p in downloads) p.saved()],
    }));
    _packages = downloads;
    _choice = next.digest;
    _current = next;
    damaged = false;
  }

  /// A revocation is permanent, even if a later catalog does not have it.
  Future<void> _keepRevocations() async {
    String identity(Rule r) => '${r['target_type']} ${r['target_id']} ${r['revoked_from']}';
    final known = {for (final r in revocations) identity(r)};
    final added = _current.list('revocations', 'revocations').where((r) => !known.contains(identity(r))).toList();
    if (added.isEmpty) return;
    revocations = [...revocations, ...added];
    await _saveState();
  }

  /// Compares the published index and downloads what changed. True if the catalog changed.
  /// [method]: incremental gets the changed files, selective skips the currencies that are not in [codes]
  /// nor billed by a card already used, and full gets every file again.
  /// The requests have no data about the purchase or the cards.
  /// [backups] is how many previous downloads stay, besides the one in use and the copy inside the app.
  /// [ready] is called before the first change. If it returns false, nothing changes.
  /// Throws if the answer cannot be used.
  Future<bool> update(Future<String> Function(String url) get,
      [int backups = 3, Future<bool> Function()? ready, String method = 'incremental', Iterable<String> codes = const []]) async {
    while (_updating) {
      await Future<void>.delayed(const Duration(milliseconds: 100));
    }
    _updating = true;
    try {
      const latest = '$_releases/latest/download';
      final content = {
        'manifest': await get('$latest/manifest.json'),
        'signatures': await get('$latest/manifest.sig.json'),
      };
      final next = await _accept('signed', _highest, content, download: true);
      if (next == null) return false;
      // The newest one stays unused after a restore, but is downloaded again if it was in use and got damaged.
      final repair = next.digest == _choice && next.digest != _current.digest;
      final used = {...codes, for (final e in applied.values) (e['rule'] as Rule)['billing_currency'] as String};
      final old = {
        for (final MapEntry(:key, value: file) in next.files.entries)
          if (_current.files[key] case final now? when now.sha != file.sha) key,
      };
      final skipped = {
        for (final key in old)
          if (method == 'selective' && key.startsWith('currencies/') && !used.contains(key.split('/').last)) key,
      };
      // The version in use can still have files that an earlier selective download skipped.
      final incomplete = next.digest == _current.digest && old.length > skipped.length;
      if (next.digest == _highest.digest && !repair && !incomplete) return false;
      for (final key in skipped) {
        next.files[key] = _current.files[key]!;
        next.older[key] = _current.older[key] ?? _current.content;
      }
      final prefs = await SharedPreferences.getInstance();
      final folder = '$_releases/download/data-v${next.version}';
      if (!await _fill(next, prefs, (key) => get('$folder/${key.replaceAll('/', '-')}.json'), method != 'full')) {
        throw const FormatException('Catalog rejected: file');
      }
      final previous = [
        for (final p in _packages)
          if (p.digest != next.digest && await _fill(p, prefs)) p,
      ];
      if (ready != null && !await ready()) return false;
      await _activate(next, [next, ...previous.take(backups)], prefs);
      _highest = next;
      await _keepRevocations();
      final kept = {for (final p in _packages) for (final file in p.files.values) _fileKey(file.sha)};
      for (final key in prefs.getKeys().toList()) {
        if (key.startsWith(_fileKey('')) && !kept.contains(key)) await prefs.remove(key);
      }
      await SessionLogger.log('CATALOG_OK', next.version);
      return true;
    } finally {
      _updating = false;
    }
  }

  Future<List<_Package>> _usable() async {
    final prefs = await SharedPreferences.getInstance();
    return [
      for (final p in _packages)
        if (p.digest != _bundled.digest && (damaged || p.digest != _current.digest) && await _fill(p, prefs)) p,
      // Verified when the app started.
      if (_bundled.texts.isNotEmpty && (damaged || _bundled.digest != _current.digest)) _bundled,
    ];
  }

  /// The other copies that can be used, newest download first and then the copy inside the app.
  Future<List<CatalogCopy>> backups() async => [
        for (final p in await _usable())
          (
            digest: p.digest,
            version: p.version,
            date: jsonDecode(p.content['manifest']!)['generated_at'] as String,
            fromApp: identical(p, _bundled),
          ),
      ];

  /// Uses another copy until a newer catalog is published. False if that copy is not usable.
  Future<bool> restore(String digest) async {
    while (_updating) {
      await Future<void>.delayed(const Duration(milliseconds: 100));
    }
    _updating = true;
    try {
      final next = (await _usable()).where((p) => p.digest == digest).firstOrNull;
      if (next == null) return false;
      // No card stays with terms newer than this copy. Older ones still need authorization to change.
      final newer = {
        for (final MapEntry(:key, :value) in applied.entries)
          if (_isNewer(value['version'] as String, next.version)) key,
      };
      final reverted = {
        for (final MapEntry(:key, :value) in applied.entries)
          if (!newer.contains(key)) key: value,
        ...next.terms(newer),
      };
      await _writeState(reverted);
      await _activate(next, _packages, await SharedPreferences.getInstance());
      applied = reverted;
      await SessionLogger.log('CATALOG_RESTORED', next.version);
      return true;
    } finally {
      _updating = false;
    }
  }

  static bool _isNewer(String version, String other) {
    List<int> numbers(String text) => [for (final m in RegExp(r'\d+').allMatches(text)) int.parse(m[0]!)];
    final (a, b) = (numbers(version), numbers(other));
    for (var i = 0; i < a.length && i < b.length; i++) {
      if (a[i] != b[i]) return a[i] > b[i];
    }
    return false;
  }

  static String _terms(Rule rule, Iterable<String> keys) => jsonEncode([for (final k in keys) rule[k]]);

  /// Cards billed in this currency, with the terms applied to each one. An empty [iso] means every issuing country.
  List<({String network, String issuer, Rule rule})> cards(String code, String iso) {
    Map<dynamic, String> names(String list, String id, String name) =>
        {for (final e in _current.list('metadata', list)) e[id]: e[name] as String};
    final issuers = names('issuers', 'issuer_id', 'brand_name');
    final networks = names('networks', 'network_id', 'display_name');
    final rules = {for (final r in _current.list('currencies/$code', 'rules')) r['rule_id'] as String: r};
    // A rule that left the catalog keeps the terms already applied.
    applied.forEach((id, entry) {
      final old = entry['rule'] as Rule;
      rules[id] = {...(rules[id] ?? old), for (final k in _commercial) k: old[k]};
    });
    return [
      for (final r in rules.values)
        if (r['billing_currency'] == code && (iso.isEmpty || r['market_iso'] == iso))
          (network: networks[r['network_id']] ?? '', issuer: issuers[r['issuer_id']] ?? '', rule: r),
    ];
  }

  List<Rule> _cardsOf(String code, String iso, String network, String bank) => [
        for (final c in cards(code, iso))
          if (c.network == network && c.issuer == bank) c.rule,
      ];

  static bool _differ(List<Rule> rules) =>
      {for (final r in rules) _terms(r, [..._commercial.skip(1), 'tax_rule_ids'])}.length > 1;

  /// Product ID to name, only if the terms change between the cards of this issuer.
  Map<String, String> products(String code, String iso, String network, String bank) {
    final found = _cardsOf(code, iso, network, bank);
    return {
      if (_differ(found))
        for (final r in found) r['product_id'] as String: r['product_name'] as String,
    };
  }

  /// Rules of the selected card with the terms applied to it. Empty if unknown or if its products differ.
  List<Rule> rules(String code, String iso, String network, String bank, String product) {
    final found = [
      for (final r in _cardsOf(code, iso, network, bank))
        if (product.isEmpty || r['product_id'] == product) r,
    ];
    if (_differ(found)) return const [];
    final firstUse = [for (final r in found) r['rule_id'] as String].where((id) => !applied.containsKey(id)).toList();
    if (firstUse.isNotEmpty) authorize(firstUse);
    return found;
  }

  /// Rules whose newest terms are not the ones applied.
  List<String> pending(Iterable<String> ruleIds) => [
        for (final rule in _current.rules(ruleIds))
          if (applied[rule['rule_id']] case final entry?)
            if (_terms(entry['rule'] as Rule, _commercial) != _terms(rule, _commercial)) rule['rule_id'] as String,
      ];

  /// Applies the newest downloaded terms to these cards only.
  Future<void> authorize(Iterable<String> ruleIds) {
    applied = {...applied, ..._current.terms(ruleIds)};
    return _saveState();
  }

  /// An incident of these rules that was not shown yet and needs a window, or null.
  Rule? incident(List<String> ruleIds) {
    final listed = {
      for (final i in _current.list('incidents', 'incidents'))
        if (i['prompt_error_dialog'] == true) '${i['incident_id']} ${i['error_code']}': i,
    };
    final found = listed.entries
        .where((e) => !_notified.contains(e.key) && (e.value['affected_rule_ids'] as List).any(ruleIds.contains))
        .firstOrNull;
    // One that ended and comes back is shown again.
    final next = [..._notified.where(listed.containsKey), if (found != null) found.key];
    if (next.join('\n') != _notified.join('\n')) {
      _notified = next;
      _saveState();
    }
    return found?.value;
  }

  /// The tax with what is in force today or on an earlier [day], or {} with nothing in force.
  Rule taxTerms(Rule rule, [String day = '']) {
    // shortcut: the day of the device, use the day of the country if a change matters by hours
    if (day.isEmpty) day = DateTime.now().toIso8601String().substring(0, 10);
    final tax = onDay(rule, day);
    final valid = [tax, ...((tax['scheduled_revisions'] as List?) ?? const []).cast<Rule>()]
        .where((t) => day.compareTo(t['valid_from'] ?? '') >= 0 && day.compareTo(t['valid_until'] ?? '9999') <= 0)
        .toList()
      ..sort((a, b) => (a['valid_from'] as String? ?? '').compareTo(b['valid_from'] as String? ?? ''));
    return valid.isEmpty ? const {} : {...tax, ...valid.last};
  }

  /// Sites that publish this tax, its first day in force and when the sites were checked.
  TaxOrigin taxOrigin(Rule terms) {
    final checked = [
      for (final s in _current.list('metadata', 'sources'))
        if ((terms['source_ids'] as List).contains(s['source_id'])) s['last_verified_at'] as String,
    ]..sort();
    return (source(terms), terms['valid_from'] ?? '', checked.firstOrNull ?? '');
  }

  /// Name of each tax, in the language of its country, its code and its origin on that [day].
  Map<String, (String, String, TaxOrigin)> taxes([String day = '']) => {
        for (final r in _current.list('taxes', 'rules'))
          r['tax_rule_id'] as String: (
            '${r['tax_code']} (${r['name']})',
            r['tax_code'] as String,
            taxOrigin(switch (taxTerms(r, day)) { final t when t.isNotEmpty => t, _ => r }),
          ),
      };

  /// The tax that Wise adds to its fee when this currency is sent, or {} without one in force.
  Rule wiseTax(String currency) {
    final today = DateTime.now().toIso8601String().substring(0, 10);
    for (final tax in _current.list('taxes', 'rules')) {
      final id = tax['tax_rule_id'] as String;
      // A currency code starts with the code of its country.
      if (!id.endsWith('.wise_fee') || !currency.toUpperCase().startsWith(tax['market_iso'] as String)) continue;
      if (tax['status'] != 'active' ||
          revocations.any((r) => r['target_id'] == id && today.compareTo(r['revoked_from'] as String) >= 0)) continue;
      return taxTerms(tax);
    }
    return const {};
  }

  /// Percent of that tax, or ''.
  String wiseFeeTax(String currency) => wiseTax(currency)['rate_pct'] ?? '';

  /// Sites where the terms of this card are published.
  String source(Rule rule) => {
        for (final s in _current.list('metadata', 'sources'))
          if ((rule['source_ids'] as List).contains(s['source_id'])) (s['domain'] as String).replaceFirst(RegExp(r'^www\.'), ''),
      }.join(', ');

  /// What the core needs from the catalog to calculate a purchase.
  String purchaseData(Rule? rule, String iso, [String day = '']) => jsonEncode({
        'rule': rule,
        'tax_rule_ids': _current
                .list('metadata', 'markets')
                .where((m) => m['market_iso'] == iso)
                .firstOrNull?['default_tax_rule_ids'] ??
            const [],
        'taxes': [for (final t in _current.list('taxes', 'rules')) onDay(t, day)],
        'revocations': revocations,
        'feeds': _current.json('rates/latest')['feeds'] ?? const {},
      });
}

final catalog = Catalog();
