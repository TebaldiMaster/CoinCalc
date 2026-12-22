import 'dart:convert';
import 'package:flutter/services.dart' show rootBundle;
import 'package:shared_preferences/shared_preferences.dart';
import 'logger.dart';
import 'native_core.dart';

const _releases = 'https://github.com/TebaldiMaster/CoinCalc-Data/releases';

/// Terms of the issuer: another version of them needs authorization for each card.
/// Everything else in a rule, like its taxes, follows the newest catalog.
const _commercial = ['revision', 'fx_model', 'benefit', 'valid_from', 'valid_until', 'scheduled_revisions'];

/// Products saved before the catalog.
const _oldProducts = {
  'nu': ['br.nubank.gold', 'br.nubank.platinum_comum'],
  'sapphire': ['us.chase.sapphire_preferred'],
};

typedef _File = ({String sha, String bytes, String version});
typedef Rule = Map<String, dynamic>;

class _Package {
  final String version, digest;
  final Map<String, _File> files;
  final texts = <String, String>{};
  final _parsed = <String, Rule>{};
  _Package([this.version = '', this.digest = '', this.files = const {}]);

  Rule json(String key) => _parsed[key] ??= jsonDecode(texts[key] ?? '{}') as Rule;
  List<Rule> list(String key, String field) => ((json(key)[field] as List?) ?? const []).cast<Rule>();
}

/// Card catalog: the copy inside the app, the newest verified download and the tariff applied to each card.
///
/// The Rust core decides what is valid. Stored files are named by their SHA-256, and replacing
/// `catalog.active` is what activates a download, so an interruption changes nothing.
// shortcut: files are kept in the preferences, about 1.4 MB at most; use a folder if the catalog grows.
class Catalog {
  _Package _current = _Package();
  Map<String, Rule> applied = {}; // rule ID -> version and rule
  List<Rule> revocations = [];
  bool _updating = false;

  String get version => _current.version;

  static String _fileKey(String sha) => 'catalog.file.$sha';

  Future<_Package?> _accept(String origin, Map<String, String> content) async {
    final result = NativeCore.run(13, [origin, _current.version, _current.digest, jsonEncode(content)]);
    final lines = [for (final line in (result ?? 'rejected\tinvalid').split('\n')) line.split('\t')];
    if (lines.first[0] != 'accepted') {
      await SessionLogger.log('CATALOG_REJECTED', '$origin: ${lines.first[1]}');
      return null;
    }
    return _Package(lines.first[1], lines.first[2],
        {for (final f in lines.skip(1)) f[1]: (sha: f[2], bytes: f[3], version: f[4])});
  }

  /// Reads every file from the current package, the store or [fetch]. False if one is not valid.
  Future<bool> _fill(_Package next, SharedPreferences prefs, Future<String> Function(String key) fetch) async {
    for (final MapEntry(:key, value: file) in next.files.entries) {
      bool valid(String text) =>
          text.isNotEmpty && NativeCore.run(14, [file.sha, file.bytes, jsonEncode(text)]) == '1';
      var text = _current.files[key]?.sha == file.sha ? _current.texts[key]! : '';
      if (text.isEmpty) {
        text = prefs.getString(_fileKey(file.sha)) ?? '';
        if (!valid(text)) text = await fetch(key);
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

    Future<String> asset(String name) async =>
        utf8.decode((await rootBundle.load('assets/catalog/$name')).buffer.asUint8List());
    final bundled = await _accept('bundled', {'manifest': await asset('manifest.json')});
    if (bundled != null && await _fill(bundled, prefs, (key) => asset('$key.json'))) _current = bundled;
    final active = stored('catalog.active');
    if (active != null) {
      // Older than the copy of an updated app: rejected.
      final package = await _accept('signed', active.cast<String, String>());
      if (package != null && await _fill(package, prefs, (_) async => '')) _current = package;
    }
    await _keepRevocations();
  }

  Future<void> _saveState() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString('catalog.state', jsonEncode({'applied': applied, 'revocations': revocations}));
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

  /// Compares the published index and downloads only the changed files. True if the catalog changed.
  /// The requests have no data about the purchase or the cards.
  Future<bool> update(Future<String> Function(String url) get) async {
    if (_updating) return false;
    _updating = true;
    try {
      const latest = '$_releases/latest/download';
      final content = {
        'manifest': await get('$latest/manifest.json'),
        'signatures': await get('$latest/manifest.sig.json'),
      };
      final next = await _accept('signed', content);
      if (next == null || next.digest == _current.digest) return false;
      final prefs = await SharedPreferences.getInstance();
      final folder = '$_releases/download/data-v${next.version}';
      if (!await _fill(next, prefs, (key) => get('$folder/${key.replaceAll('/', '-')}.json'))) return false;
      Future<void> write(String key, String text) async {
        if (prefs.getString(key) != text && !await prefs.setString(key, text)) throw StateError('Could not save $key');
      }

      for (final MapEntry(:key, value: file) in next.files.entries) {
        await write(_fileKey(file.sha), next.texts[key]!);
      }
      await write('catalog.active', jsonEncode(content));
      _current = next;
      await _keepRevocations();
      final used = {for (final file in next.files.values) _fileKey(file.sha)};
      for (final key in prefs.getKeys().toList()) {
        if (key.startsWith(_fileKey('')) && !used.contains(key)) await prefs.remove(key);
      }
      await SessionLogger.log('CATALOG_OK', next.version);
      return true;
    } finally {
      _updating = false;
    }
  }

  static String _terms(Rule rule, Iterable<String> keys) => jsonEncode([for (final k in keys) rule[k]]);

  /// Rules of the selected card with the terms applied to it. Empty if unknown or if its products differ.
  List<Rule> rules(String code, String iso, String network, String bank, String product) {
    final issuerId = _current
        .list('metadata', 'issuers')
        .where((i) => i['market_iso'] == iso && i['brand_name'] == bank)
        .firstOrNull?['issuer_id'];
    final networkId =
        _current.list('metadata', 'networks').where((n) => n['display_name'] == network).firstOrNull?['network_id'];
    final rules = {for (final r in _current.list('currencies/$code', 'rules')) r['rule_id'] as String: r};
    // A rule that left the catalog keeps the terms already applied.
    applied.forEach((id, entry) {
      final old = entry['rule'] as Rule;
      rules[id] = {...(rules[id] ?? old), for (final k in _commercial) k: old[k]};
    });
    final products = _oldProducts[product] ?? [product];
    final found = rules.values
        .where((r) =>
            issuerId != null &&
            r['issuer_id'] == issuerId &&
            r['network_id'] == networkId &&
            r['market_iso'] == iso &&
            r['billing_currency'] == code &&
            (product.isEmpty || products.contains(r['product_id'])))
        .toList();
    if ({for (final r in found) _terms(r, [..._commercial.skip(1), 'tax_rule_ids'])}.length != 1) return const [];
    final firstUse = [for (final r in found) r['rule_id'] as String].where((id) => !applied.containsKey(id)).toList();
    if (firstUse.isNotEmpty) authorize(firstUse);
    return found;
  }

  /// Rules whose newest terms are not the ones applied.
  List<String> pending(Iterable<String> ruleIds) => [
        for (final rule in _newest(ruleIds))
          if (applied[rule['rule_id']] case final entry?)
            if (_terms(entry['rule'] as Rule, _commercial) != _terms(rule, _commercial)) rule['rule_id'] as String,
      ];

  /// Applies the newest downloaded terms to these cards only.
  Future<void> authorize(Iterable<String> ruleIds) {
    applied = {
      ...applied,
      for (final rule in _newest(ruleIds))
        rule['rule_id'] as String: {
          'version': _current.files['currencies/${rule['billing_currency']}']!.version,
          'rule': rule,
        },
    };
    return _saveState();
  }

  List<Rule> _newest(Iterable<String> ruleIds) => [
        for (final key in _current.files.keys)
          if (key.startsWith('currencies/')) ..._current.list(key, 'rules').where((r) => ruleIds.contains(r['rule_id'])),
      ];

  /// What the core needs from the catalog to calculate a purchase.
  String purchaseData(Rule? rule, String iso) => jsonEncode({
        'rule': rule,
        'tax_rule_ids': _current
                .list('metadata', 'markets')
                .where((m) => m['market_iso'] == iso)
                .firstOrNull?['default_tax_rule_ids'] ??
            const [],
        'taxes': _current.list('taxes', 'rules'),
        'revocations': revocations,
        'feeds': _current.json('rates/latest')['feeds'] ?? const {},
      });
}

final catalog = Catalog();
