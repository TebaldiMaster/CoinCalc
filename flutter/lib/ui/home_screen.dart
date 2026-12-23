import 'dart:async';
import 'dart:io' show Platform;
import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:flutter/gestures.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:url_launcher/url_launcher.dart';
import '../models/currency.dart';
import '../services/native_core.dart';
import '../services/calculator.dart';
import '../services/catalog.dart';
import '../services/changelog_utils.dart';
import '../services/date_time_format.dart';
import '../services/desktop_shortcut.dart';
import '../services/i18n.dart';
import '../services/logger.dart';
import '../services/providers.dart';
import '../services/updates.dart';
import '../services/settings_service.dart';
import '../services/taxes.dart';
import 'currency_icon.dart';
import 'payment_editor.dart';
import 'update_dialogs.dart';
import '../services/payments.dart';
import '../services/markets.dart';
import 'custom_date_row.dart';
import 'end_follower.dart';
import 'help_tiles.dart';
import 'markdown_dialog.dart';
import 'settings_screen.dart';

class HomeScreen extends StatefulWidget {
  final AppSettings settings;
  final VoidCallback onThemeChanged;

  const HomeScreen({super.key, required this.settings, required this.onThemeChanged});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  final ScrollController _scrollCtrl = ScrollController();
  late final EndFollower _chartFollower = EndFollower(_scrollCtrl);
  final List<TextEditingController> _controllers = [];
  final List<FocusNode> _focusNodes = [];
  Map<String, double> _rates = {};
  Map<String, WiseFeeInfo> _wiseFees = {};
  String _baseCurrency = 'USD';
  String _updatedAt = '';
  String _rateSource = '';
  bool get _loading => _updates.any((u) => u.rates);
  List<Update> _updates = [];
  Timer? _progressTimer;
  VoidCallback? _closeProgress;
  late Map<String, String> _cardsSeen = completeCards(widget.settings.cards);
  bool _offline = false;
  ErrorReport? _lastError;
  final Map<String, Object> _failures = {}; // the last answer of rates, official or tariffs, if it failed
  List<CardInUse> _failedCards = [];
  bool _stayOffline = false; // chosen by the person, until the refresh button or the end of the app
  String _chartShown = '';
  List<HistoryPoint> _history = [];
  String? _chartSourceOverride;
  bool _userSelectedChartPeriod = false;
  bool _probingChart = false;
  List<(String, List<HistoryPoint>)> _probeOptions = [];
  String? _selectedProbeId;
  String? _lastAddedFiat;
  ReleaseUpdateInfo? _pendingUpdate;
  String _autoUpdateError = '';

  bool get _isMobilePlatform => !kIsWeb && (Platform.isAndroid || Platform.isIOS);
  bool get _isDesktopPlatform => !kIsWeb && (Platform.isLinux || Platform.isWindows || Platform.isMacOS);

  @override
  void dispose() {
    _wiseTimer?.cancel();
    _progressTimer?.cancel();
    _chartFollower.stop();
    _scrollCtrl.dispose();
    for (final fn in _focusNodes) {
      fn.dispose();
    }
    for (final c in _controllers) {
      c.dispose();
    }
    super.dispose();
  }

  @override
  void initState() {
    super.initState();
    final s = widget.settings;
    if (s.chartSourceSync == 'manual' && s.chartSource.isNotEmpty) {
      _chartSourceOverride = s.chartSource;
    }
    if (s.chartCustomStart.isEmpty || s.chartCustomEnd.isEmpty) {
      final (ds, de) = defaultCustomDatesIso();
      if (s.chartCustomStart.isEmpty) s.chartCustomStart = ds;
      if (s.chartCustomEnd.isEmpty) s.chartCustomEnd = de;
    }
    SessionLogger.setFormat(s.language, s.timeFormat);
    _syncControllers();
    _loadCacheAndRefresh('open');
    Future.microtask(_checkPendingCrash);
    if (catalog.damaged) WidgetsBinding.instance.addPostFrameCallback((_) => _offerCatalogCopies());
    if (_isDesktopPlatform) {
      Future.microtask(_promptDesktopShortcutIfNeeded);
    }
    if (widget.settings.autoCheckUpdates) {
      Future.microtask(_checkUpdatesStartup);
    }
  }

  int _getChartColorForCol(int idx) {
    final valid = kChartColorPresets.map((e) => e.$2).toList();
    final saved = widget.settings.chartLineColors['$idx'];
    if (saved != null && valid.contains(saved)) return saved;
    final used = widget.settings.chartLineColors.entries
        .where((e) => e.key != '$idx')
        .map((e) => e.value)
        .toSet();
    final chosen = valid.firstWhere((c) => !used.contains(c), orElse: () => valid[idx % valid.length]);
    widget.settings.chartLineColors['$idx'] = chosen;
    return chosen;
  }

  Future<void> _checkPendingCrash() async {
    final crash = await SessionLogger.consumePendingCrash();
    if (!mounted || crash == null) return;
    final lang = widget.settings.language;
    _lastError = ErrorReport(
      code: (crash['code'] ?? 'CC-CRASH-001').toString(),
      summary: '${tr(lang, 'crash_dialog_body')} (${crash['exception'] ?? 'Crash'})',
      details: (crash['traceback'] ?? '').toString(),
      source: 'crash-recovery (${crash['timestamp'] ?? ''})',
      currencies: widget.settings.currencies.join(','),
      extraLogs: (crash['logs'] ?? '').toString(),
    );
    _showErrorDialog(isCrash: true);
  }

  Future<void> _offerCatalogCopies() async {
    final restored = await askRestoreCatalog(context, widget.settings);
    if (restored == null || !mounted) return;
    if (restored) {
      _cardsSeen = completeCards(widget.settings.cards);
      _recalculateAll();
    }
    _snack(restored ? 'catalog_restored' : 'catalog_restore_failed');
  }

  void _snack(String key) => ScaffoldMessenger.of(context)
      .showSnackBar(SnackBar(content: Text(tr(widget.settings.language, key))));

  // A validity date has no time.
  String _dateText(String raw) {
    final s = widget.settings;
    if (raw.isEmpty) return '';
    return raw.length == 10
        ? formatAppDate(DateTime.parse(raw), s.language, s.dateFormat)
        : formatAppDateTime(raw, s.language, s.dateFormat, s.timeFormat);
  }

  /// What failed and why, with the saved data that can still be used, if any.
  (String, bool) _failureText(String key, Object error) {
    final s = widget.settings;
    String t(String name) => tr(s.language, name);
    final quotes = [
      if (_paying)
        for (var i = 1; i < s.currencies.length; i++)
          if (_cardQuote(i) case final quote?) quote,
    ];
    final (title, saved, alternative) = switch (key) {
      'rates' => (
          '${t('prefs_quotes')} · ${[s.source, if (s.currencies.any(isCrypto)) s.cryptoSource].map((id) => getProvider(id).name).join(' / ')}',
          _day.isEmpty && _rates.isNotEmpty && s.currencies.every(_rates.containsKey)
              ? '${getProvider(_rateSource.isEmpty ? s.source : _rateSource).name} · ${_dateText(_updatedAt)}'
              : '',
          '',
        ),
      // The core refuses a quote that is older than the limit.
      'official' => (
          '${t('card_official')} · Banco Central do Brasil (PTAX)',
          quotes.any((q) => q.unofficial)
              ? ''
              : _dateText(quotes.map((q) => q.officialDate).firstWhere((d) => d.isNotEmpty, orElse: () => '')),
          t('failure_official'),
        ),
      _ => (
          '${t('prefs_tariffs')} · CoinCalc-Data (GitHub)',
          catalog.date.isEmpty ? '' : '${catalog.version} · ${_dateText(catalog.date)}',
          t('failure_tariffs'),
        ),
    };
    final state = saved.isEmpty ? '${t('failure_none')} $alternative'.trim() : '${t('failure_saved')}: $saved';
    return ([title, t('failure_${failureKind(error)}'), state].join('\n'), saved.isNotEmpty);
  }

  Future<void> _showFailures() async {
    if (_failures.isEmpty) return;
    final lang = widget.settings.language;
    final texts = [for (final e in _failures.entries) _failureText(e.key, e.value)];
    final body = texts.map((t) => t.$1).join('\n\n');
    final offline = _failures.values.any((e) => failureKind(e) == 'offline');
    final answer = await showNotice(context, lang, tr(lang, 'failure_title'), body, {
      'cancel': tr(lang, 'update_cancel'),
      if (texts.any((t) => t.$2)) 'last': tr(lang, offline ? 'failure_stay_offline' : 'failure_use_last'),
      'retry': tr(lang, 'failure_retry'),
    });
    if (!mounted) return;
    switch (answer) {
      case 'retry':
        final tariffs = _failures.containsKey('tariffs');
        _startUpdate(Update(
          rates: _failures.containsKey('rates'),
          official: _failures.containsKey('official'),
          tariffs: tariffs,
          cards: tariffs ? _failedCards : const [],
        ));
      case 'last':
        setState(() {
          _failures.clear();
          _stayOffline = offline;
        });
        if (offline) _snack('failure_offline_on');
      case 'feedback':
        _report(offline ? 'CC-NET-001' : 'CC-SRC-013', body,
            [for (final e in _failures.entries) '${e.key}: ${e.value}'].join('\n'));
    }
  }

  /// Opens the form. Nothing is sent before the person confirms it there.
  void _report(String code, String summary, String details) {
    final s = widget.settings;
    _lastError = ErrorReport(
      code: code,
      summary: summary,
      details: details,
      source: '${s.source} / ${s.cryptoSource}',
      currencies: s.currencies.join(','),
    );
    _showErrorDialog();
  }

  /// An incident of the published data that affects a card on the screen, once.
  Future<void> _showIncident() async {
    final s = widget.settings;
    if (!mounted || !_paying || ModalRoute.of(context)?.isCurrent != true) return;
    for (final code in s.currencies.skip(1)) {
      final card = cardInUse(code, s.cards);
      final incident = card == null ? null : catalog.incident(card.rules);
      if (incident == null) continue;
      String t(String key) => tr(s.language, key);
      final error = incident['error_code'] as String;
      final text = incident['failure_class'] == 'confirmed_revocation'
          ? '${t('incident_revoked')} ${t('card_enter_manual')}'
          : t('incident_stalled');
      final body = '${card!.label}\n$text\n${errorSubjectLine(error)}';
      final answer = await showNotice(context, s.language, t('incident_title'), body, {'ok': 'OK'});
      if (mounted && answer == 'feedback') _report(error, body, incident['incident_id'] as String);
      return;
    }
  }

  Future<void> _promptDesktopShortcutIfNeeded() async {
    final s = widget.settings;
    if (s.desktopShortcutPrompted || desktopShortcutExists()) return;
    s.desktopShortcutPrompted = true;
    await s.save();
    if (!mounted) return;
    final lang = s.language;
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text(tr(lang, 'desktop_shortcut_prompt_title')),
        content: Text(tr(lang, 'desktop_shortcut_prompt_body')),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: Text(tr(lang, 'update_cancel'))),
          FilledButton(
            onPressed: () async {
              Navigator.pop(ctx);
              await _handleCreateDesktopShortcut();
            },
            child: Text(tr(lang, 'yes_btn')),
          ),
        ],
      ),
    );
  }

  Future<void> _handleCreateDesktopShortcut() async {
    final lang = widget.settings.language;
    final (ok, info) = await createDesktopShortcut();
    if (!mounted) return;
    setState(() {});
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(ok ? tr(lang, 'desktop_shortcut_created') : '${tr(lang, 'desktop_shortcut_failed')} ($info)')),
    );
  }

  void _followChart() {
    if (!_isMobilePlatform) return;
    widget.settings.mode == 'advanced' ? _chartFollower.start() : _chartFollower.stop();
  }

  void _syncControllers() {
    while (_controllers.length < widget.settings.currencies.length) {
      _controllers.add(TextEditingController());
    }
    while (_controllers.length > widget.settings.currencies.length) {
      _controllers.removeLast().dispose();
    }
    while (_focusNodes.length < widget.settings.currencies.length) {
      final idx = _focusNodes.length;
      final fn = FocusNode();
      fn.addListener(() {
        if (!mounted) return;
        if (fn.hasFocus) {
          if (_paying && idx > 0) return;
          widget.settings.activeColumn = idx;
          if (_isDesktopPlatform && widget.settings.desktopCalcBehavior == 'auto') {
            widget.settings.keypadVisible = true;
            widget.settings.save();
          }
        }
        setState(() {});
      });
      _focusNodes.add(fn);
    }
    while (_focusNodes.length > widget.settings.currencies.length) {
      _focusNodes.removeLast().dispose();
    }
    final active = widget.settings.activeColumn;
    if (active < _controllers.length) {
      _controllers[active].text = widget.settings.lastAmount;
    }
  }

  Future<void> _loadCacheAndRefresh([String event = 'select']) async {
    final source = widget.settings.source;
    for (final key in {ptaxKey('USD'), ptaxKey('')}) {
      _ptax[key] ??= await widget.settings.loadCachedRates(key);
    }
    final cached = await widget.settings.loadCachedRates(source);
    if (!mounted || source != widget.settings.source) return;
    if (cached != null) {
      _baseCurrency = (cached['base'] as String?) ?? 'USD';
      final raw = (cached['rates'] as Map<String, dynamic>?) ?? {};
      _rates = raw.map((k, v) => MapEntry(k, (v as num).toDouble()));
      _rateSource = source;
      _updatedAt = (cached['updatedAt'] as String?) ?? '';
      _offline = true;
      _recalculateAll();
    }
    _refreshRates(event);
  }

  double? _getPairRate(String src, String tgt) {
    if (src == tgt) return 1.0;
    if (_rates.isEmpty) return null;
    if (src == _baseCurrency && _rates.containsKey(tgt)) return _rates[tgt];
    if (_rates.containsKey(src) && _rates.containsKey(tgt) && _rates[src]! > 0) {
      return _rates[tgt]! / _rates[src]!;
    }
    return null;
  }

  void _recalculateAll() {
    final s = widget.settings;
    final active = _paying ? 0 : s.activeColumn;
    final activeCode = s.currencies[active];
    final activeScale = getScaleFactor(activeCode, s.columnScales['$active']);
    final rawAmount = MathEvaluator.evaluate(_controllers[active].text);

    for (var i = 0; i < s.currencies.length; i++) {
      if (i == active) continue;
      if (rawAmount == null) {
        _controllers[i].text = '';
        continue;
      }
      final rate = _getPairRate(activeCode, s.currencies[i]);
      // A manual rate must work even without an online one.
      final quote = _paying ? _cardQuote(i) : null;
      if (quote != null) {
        _controllers[i].text = quote.display ?? '—';
        continue;
      }
      if (rate == null) {
        _controllers[i].text = '—';
        continue;
      }
      var effectiveRate = rate;
      if (s.wiseTaxApplies(_paying) && _wiseFees.containsKey(s.currencies[i]) && activeCode == _baseCurrency) {
        effectiveRate = _wiseFees[s.currencies[i]]!.effectiveRate;
      }
      _fitUnit(i, rawAmount * activeScale * effectiveRate);
      final colScale = getScaleFactor(s.currencies[i], s.columnScales['$i']);
      _controllers[i].text = NativeCore.convert(
          _controllers[active].text, effectiveRate, activeScale, colScale, s.decimals) ?? '—';
    }
    if (mounted) setState(() {});
    _queueWiseQuery();
  }

  /// Shows a small crypto amount in the smallest unit, and goes back to the chosen one when it fits.
  void _fitUnit(int i, double value) {
    final s = widget.settings, code = s.currencies[i];
    final chosen = s.chosenUnits[code] ?? s.columnScales['$i'] ?? code;
    final unit = fittingUnit(code, chosen, value, s.decimals, auto: s.cryptoUnit == 'auto');
    if (unit == null || unit == (s.columnScales['$i'] ?? code)) return;
    if (unit == chosen) {
      s.chosenUnits.remove(code);
    } else {
      s.chosenUnits[code] = chosen;
    }
    s.columnScales['$i'] = unit;
    s.save();
  }

  Timer? _wiseTimer;
  String? _wiseQueried;

  /// What a Wise quote with deductions depends on, or null when it does not apply.
  String? _wiseQuery() {
    final s = widget.settings;
    if (!s.wiseTaxApplies(_paying)) return null;
    final base = s.currencies[s.activeColumn];
    if (!s.sharesAmount(_paying) && !s.asksToShare(_paying)) return base;
    final amount = MathEvaluator.evaluate(_controllers[s.activeColumn].text);
    return amount == null ? null : '$base ${amount * getScaleFactor(base, s.columnScales['${s.activeColumn}'])}';
  }

  /// Quotes the new amount after a pause in typing.
  void _queueWiseQuery() {
    _wiseTimer?.cancel();
    final query = _wiseQuery();
    if (query == null || query == _wiseQueried) return;
    _wiseTimer = Timer(const Duration(milliseconds: 450), () {
      if (mounted && _wiseQuery() != _wiseQueried) _refreshRates('typing');
    });
  }

  bool _askingWise = false;

  /// Until there is an answer, the amount is not sent.
  Future<void> _askWiseShare() async {
    if (_askingWise) return;
    _askingWise = true;
    await WidgetsBinding.instance.endOfFrame;
    if (!mounted) return;
    final s = widget.settings;
    final answer = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text(tr(s.language, 'wise_ask_title')),
        content: Text(tr(s.language, 'wise_ask_body')),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx, false), child: Text(tr(s.language, 'wise_ask_no'))),
          TextButton(onPressed: () => Navigator.pop(ctx, true), child: Text(tr(s.language, 'wise_ask_yes'))),
        ],
      ),
    );
    _askingWise = false;
    s.wiseConsent = answer ?? false;
    if (!mounted) return;
    if (s.wiseConsent!) {
      _refreshRates();
    } else {
      _wiseQueried = _wiseQuery();
    }
  }

  final Map<String, Map<String, dynamic>?> _ptax = {};
  String _purchaseDay = ''; // empty for today, not saved
  ({String day, String base, Map<String, dynamic>? ptax, Map<String, DayRate> rates})? _past;

  /// Date of the purchase when it is not today.
  String get _day => _paying ? _purchaseDay : '';

  void _setPurchaseDay(String day) {
    if (day == _purchaseDay) return;
    _purchaseDay = day;
    _recalculateAll();
    // Choosing the date asks for its quotes.
    if (!_stayOffline) _startUpdate(Update(rates: true, official: _needsOfficial), withHistory: false);
    setState(() {});
  }

  Future<void> _pickPurchaseDay() async {
    final today = DateTime.now();
    final picked = await showDatePicker(
      context: context,
      helpText: tr(widget.settings.language, 'purchase_date'),
      initialDate: DateTime.tryParse(_purchaseDay) ?? today,
      firstDate: DateTime(1990),
      lastDate: today,
    );
    if (picked == null || !mounted) return;
    final day = picked.toIso8601String().substring(0, 10);
    _setPurchaseDay(day == today.toIso8601String().substring(0, 10) ? '' : day);
  }

  void _onCardChanged() {
    _recalculateAll();
    final seen = _cardsSeen;
    final s = widget.settings;
    _cardsSeen = completeCards(s.cards);
    final selected = [
      for (final e in _cardsSeen.entries)
        if (seen[e.key] != e.value) e.key,
    ];
    if (selected.isNotEmpty) _refreshRates('select', selected, _needsOfficial ? 'official' : '');
    _showIncident();
  }

  /// The official rate is only for a selected card that requires it.
  bool get _needsOfficial => _paying && needsOfficial(widget.settings.currencies, widget.settings.cards);

  /// Updates what the preferences allow. [event] is open, refresh (the button), select (a currency, source or card),
  /// typing, or follow (the rest). [codes] are the currencies of the cards just selected.
  /// [quotes] is rates, official or empty.
  Future<void> _refreshRates([String event = 'follow', List<String> codes = const [], String quotes = 'rates']) async {
    final s = widget.settings;
    _wiseTimer?.cancel();
    _wiseQueried = _wiseQuery();
    if (event == 'refresh') _stayOffline = false;
    if (_stayOffline) return _refreshHistory();
    final asks = s.asksToShare(_paying);
    if (event == 'follow' || event == 'typing') {
      // Selecting Wise with tax already authorizes its quotes, which depend on the amount.
      if (s.rateUpdate != 'ask' || s.wiseTaxApplies(_paying)) {
        if (asks) _askWiseShare();
        _startUpdate(Update(rates: true, official: _needsOfficial, user: event == 'follow'),
            withHistory: event == 'follow');
      } else {
        _refreshHistory();
      }
      return;
    }
    final candidates = switch (event) {
      'open' => s.cards.keys.toList(),
      _ when !_paying => const <String>[],
      'refresh' => s.currencies.sublist(1),
      _ => codes,
    };
    final cards = {
      for (final code in candidates)
        if (cardInUse(code, s.cards) case final card?) code: card,
    };
    final (now, needsAnswer) = planUpdate(event, {
      if (quotes.isNotEmpty) quotes: s.rateUpdate,
      for (final card in cards.values) card.code: card.mode(s.cardPrefs),
    });
    // Without a card, the button and the start of the app still look for another catalog.
    final otherCards =
        event != 'select' && planUpdate(event, {'': preference(s.cardPrefs, 'update').$1}).$1.isNotEmpty;
    final askShare = asks && (now.contains(quotes) || needsAnswer.contains(quotes));
    var keys = now;
    final ask = [...needsAnswer, if (askShare && event != 'open') 'wise'];
    if (ask.isNotEmpty) {
      final chosen =
          await askUpdate(context, s.language, now, ask, {for (final card in cards.values) card.code: card.label});
      if (!mounted) return;
      if (chosen == null) {
        // The chart follows the pair on the screen.
        if (event == 'select' && quotes == 'rates') _refreshHistory();
        return;
      }
      if (askShare) s.wiseConsent = chosen.contains('wise');
      keys = [...now, ...chosen];
    }
    final chosenCards = [
      for (final card in cards.values)
        if (keys.contains(card.code)) card,
    ];
    final rates = keys.contains('rates');
    final official = rates && _needsOfficial || keys.contains('official');
    final tariffs = chosenCards.isNotEmpty || otherCards;
    if (event == 'open') {
      if (askShare) _askWiseShare();
      // The quotes do not wait for the catalog.
      _startUpdate(Update(tariffs: tariffs, cards: chosenCards, user: false));
      _startUpdate(Update(rates: rates, official: official, user: false));
    } else {
      _startUpdate(Update(rates: rates, official: official, tariffs: tariffs, cards: chosenCards));
    }
    if (!rates && event == 'select' && quotes == 'rates') _refreshHistory();
  }

  Future<void> _startUpdate(Update update, {bool withHistory = true}) async {
    if (!update.rates && !update.official && !update.tariffs) return;
    _updates = [..._updates.where((old) => !update.replaces(old)), update];
    _syncProgress();
    final s = widget.settings;
    final source = s.source, cryptoSource = s.cryptoSource;
    final currencies = [...s.currencies];
    final day = _day;
    final jobs = <String, Future<Object?> Function()>{};
    if (update.official) jobs['official'] = () => fetchOfficialPtax(currencies.first, day);
    if (update.rates && day.isNotEmpty) {
      final ecb = needsOfficial(currencies, s.cards, 'ecb');
      final fallback = s.autoFallbackSource;
      jobs['rates'] = () => fetchDayRates(source, currencies.first, currencies.sublist(1), day, fallback, ecb);
    } else if (update.rates) {
      _wiseQueried = _wiseQuery();
      final base = currencies[s.activeColumn];
      final amount = (MathEvaluator.evaluate(_controllers[s.activeColumn].text) ?? 1000.0) *
          getScaleFactor(base, s.columnScales['${s.activeColumn}']);
      final share = s.sharesAmount(_paying);
      final fallback = s.autoFallbackSource;
      SessionLogger.log('FETCH', 'fiat=$source crypto=$cryptoSource base=$base');
      jobs['rates'] = () => fetchCombinedRates(
            fiatSource: source,
            cryptoSource: cryptoSource,
            currencies: currencies,
            activeCode: base,
            sendAmount: amount,
            shareAmount: share,
            autoFallback: fallback,
          );
    }
    final answers = await update.run(jobs, getText, s.catalogBackups, s.catalogMethod, currencies.sublist(1));
    if (!mounted) return;
    _updates = [..._updates.where((other) => other != update)];
    _syncProgress();
    if (answers == null) return;
    if (answers['tariffs'] case (final changed, final error)?) {
      if (error != null) {
        SessionLogger.log('CATALOG_ERR', error.toString());
        _failedCards = update.cards;
      } else {
        await authorizeCards(update.cards, s.cards);
        if (changed == true) _cardsSeen = completeCards(s.cards);
      }
    }
    if (day != _day || day.isNotEmpty && currencies.first != s.currencies.first) {
      answers.removeWhere((key, _) => key != 'tariffs'); // the date changed meanwhile
    } else if (day.isNotEmpty) {
      final known = _past?.day == day && _past?.base == currencies.first ? _past : null;
      final official = answers['official']?.$1, rates = answers['rates']?.$1;
      _past = (
        day: day,
        base: currencies.first,
        ptax: official is QuoteResult ? {'rates': official.rates, 'updatedAt': official.updatedAt} : known?.ptax,
        rates: {...?known?.rates, if (rates is Map<String, DayRate>) ...rates},
      );
    }
    if (answers['official'] case (final value, final error)?) {
      if (day.isNotEmpty && error == null) {
        // Already in _past.
      } else if (value is QuoteResult) {
        final key = ptaxKey(currencies.first);
        if (value.updatedAt.compareTo((_ptax[key]?['updatedAt'] as String?) ?? '') >= 0) {
          _ptax[key] = {'base': value.base, 'rates': value.rates, 'updatedAt': value.updatedAt};
          await s.saveCachedRates(key, value.base, value.rates, value.updatedAt);
        }
      } else {
        SessionLogger.log('PTAX_ERR', error.toString());
      }
    }
    if (!mounted) return;
    // An answer for another selection is not used.
    final current =
        source == s.source && cryptoSource == s.cryptoSource && s.currencies.every(currencies.contains);
    if (answers['rates'] case (final value, final error)? when current) {
      if (value is QuoteResult) {
        await _applyRates(value);
      } else if (error != null) {
        await SessionLogger.log('FETCH_ERR', error.toString());
        if (day.isEmpty) _offline = true;
      }
    }
    if (!mounted) return;
    if (!current) answers.remove('rates');
    for (final MapEntry(:key, value: (_, error)) in answers.entries) {
      _failures.remove(key);
      if (error != null) _failures[key] = error;
    }
    _recalculateAll();
    if (current && update.rates && withHistory) _refreshHistory();
    // The start of the app and typing only change the status bar.
    if (update.user && answers.values.any((answer) => answer.$2 != null)) await _showFailures();
    _showIncident();
  }

  /// Cancels what the user started.
  void _cancelUpdates() {
    final cancelled = _updates.where((u) => u.user && u.cancel()).toList();
    _updates = [..._updates.where((u) => !cancelled.contains(u))];
    _syncProgress();
    if (cancelled.any((u) => u.rates)) _refreshHistory(); // the chart follows the pair on the screen
  }

  /// A tariff update by the user has a window. A fast answer does not flash it.
  void _syncProgress() {
    if (_updates.any((u) => u.user && u.cards.isNotEmpty)) {
      _progressTimer ??= Timer(const Duration(milliseconds: 300), _showProgress);
    } else {
      _progressTimer?.cancel();
      _progressTimer = null;
      _closeProgress?.call();
    }
    setState(() {});
  }

  Future<void> _showProgress() async {
    final navigator = Navigator.of(context, rootNavigator: true);
    final route = DialogRoute<void>(
      context: context,
      builder: (ctx) => UpdateProgressDialog(
        lang: widget.settings.language,
        labels: [for (final u in _updates) if (u.user) for (final card in u.cards) card.label],
        onCancel: () => Navigator.pop(ctx),
      ),
    );
    var finished = false;
    _closeProgress = () {
      finished = true;
      _closeProgress = null;
      if (route.isActive) navigator.removeRoute(route);
    };
    await navigator.push(route);
    if (finished || !mounted) return;
    _closeProgress = null;
    _cancelUpdates();
  }

  Future<void> _applyRates(QuoteResult res) async {
    final s = widget.settings;
    if (res.usedFiatSource != null && res.usedFiatSource != s.source) {
      s.source = res.usedFiatSource!;
      await s.save();
    }
    if (res.usedCryptoSource != null && res.usedCryptoSource != s.cryptoSource) {
      s.cryptoSource = res.usedCryptoSource!;
      await s.save();
    }
    if (!mounted) return;
    _baseCurrency = res.base;
    _rates = res.rates;
    _wiseFees = res.wiseFees;
    _rateSource = s.source;
    _updatedAt = res.updatedAt;
    _offline = false;
    var missing = s.currencies.where((c) => !res.rates.containsKey(c)).toList();
    if (_lastAddedFiat != null && missing.contains(_lastAddedFiat) && !isCrypto(_lastAddedFiat!)) {
      final replacement = _pickCalculableFiat(s.currencies.toSet(), availableRates: res.rates);
      if (res.rates.containsKey(replacement)) {
        for (var i = 0; i < s.currencies.length; i++) {
          if (s.currencies[i] == _lastAddedFiat) {
            s.currencies[i] = replacement;
          }
        }
        await s.save();
        missing = s.currencies.where((c) => !res.rates.containsKey(c)).toList();
      }
    }
    _lastAddedFiat = null;
    if (missing.isNotEmpty) {
      _lastError = ErrorReport(
        code: 'CC-SRC-003',
        summary: tr(s.language, 'quote_missing'),
        details: missing.join(', '),
        source: '${s.source} / ${s.cryptoSource}',
        currencies: s.currencies.join(','),
      );
      if (mounted) WidgetsBinding.instance.addPostFrameCallback((_) => _showErrorDialog());
    } else {
      _lastError = null;
    }
    await s.saveCachedRates(s.source, res.base, res.rates, res.updatedAt);
  }

  Future<void> _refreshHistory() async {
    final s = widget.settings;
    if (s.mode != 'advanced' || s.currencies.length > 2) return;
    final base = s.currencies[0];
    final target = s.currencies[1];
    if (_stayOffline) {
      if (mounted && _chartShown != '$base $target ${s.chartPeriod}') setState(() => _history = []);
      return;
    }
    if (base == target) {
      s.mode = 'simple';
      await s.save();
      if (mounted) setState(() => _history = []);
      return;
    }
    if (s.chartPeriod == 'custom' && validateCustomDateRange(s.chartCustomStart, s.chartCustomEnd) != null) {
      if (mounted) setState(() => _history = []);
      return;
    }
    final hasCrypto = isCrypto(base) || isCrypto(target);
    final rawSrc = hasCrypto ? s.cryptoSource : s.source;
    final src = (s.chartSourceSync == 'manual' && _chartSourceOverride != null)
        ? _chartSourceOverride!
        : effectiveChartSource(_chartSourceOverride ?? rawSrc, hasCrypto);
    final manualMode = s.chartFallbackMode != 'auto';
    final userClickedPeriod = _userSelectedChartPeriod;
    _userSelectedChartPeriod = false;
    final info = getProvider(src);

    if (manualMode) {
      if (!info.supportedPeriods.contains(s.chartPeriod)) {
        if (mounted) {
          setState(() {
            _history = [];
            _probingChart = true;
            _probeOptions = [];
            _selectedProbeId = null;
          });
        }
        final opts = await probeAvailableChartSources(
          base: base,
          target: target,
          period: s.chartPeriod,
          customStart: s.chartCustomStart,
          customEnd: s.chartCustomEnd,
          excludeSource: src,
        );
        if (mounted) {
          setState(() {
            _probingChart = false;
            _probeOptions = opts;
            _selectedProbeId = opts.isNotEmpty ? opts.first.$1 : null;
          });
        }
        return;
      }

      String? lastErr;
      try {
        final pts = await fetchHistory(
          source: src,
          base: base,
          target: target,
          period: s.chartPeriod,
          customStart: s.chartCustomStart,
          customEnd: s.chartCustomEnd,
        );
        if (pts.length >= 2) {
          if (mounted) {
            setState(() {
              _history = pts;
              _chartShown = '$base $target ${s.chartPeriod}';
              _probingChart = false;
              _probeOptions = [];
            });
          }
          return;
        }
      } catch (e) {
        lastErr = e.toString();
      }

      if (mounted) {
        setState(() {
          _history = [];
          _probingChart = true;
          _probeOptions = [];
          _selectedProbeId = null;
        });
      }
      final opts = await probeAvailableChartSources(
        base: base,
        target: target,
        period: s.chartPeriod,
        customStart: s.chartCustomStart,
        customEnd: s.chartCustomEnd,
        excludeSource: src,
      );
      if (mounted) {
        setState(() {
          _probingChart = false;
          _probeOptions = opts;
          _selectedProbeId = opts.isNotEmpty ? opts.first.$1 : null;
        });
      }
      if (opts.isEmpty && lastErr != null) {
        await SessionLogger.log('HIST_ERR', '$src $base->$target: $lastErr');
      }
      return;
    }

    // Automatic fallback cascade: Year on selected source -> nearest neighbor -> other sources starting at Year
    final (pts, usedSrc, resolvedPer, histErr) = await resolveChartCascade(
      preferredSource: src,
      requestedPeriod: s.chartPeriod,
      hasCrypto: hasCrypto,
      base: base,
      target: target,
      customStart: s.chartCustomStart,
      customEnd: s.chartCustomEnd,
      userSelectedPeriod: userClickedPeriod,
    );
    if (pts.length >= 2) {
      if (resolvedPer != s.chartPeriod) {
        s.chartPeriod = resolvedPer;
        await s.save();
      }
      if (mounted) {
        setState(() {
          _history = pts;
          _chartShown = '$base $target ${s.chartPeriod}';
          _probingChart = false;
          _probeOptions = [];
        });
      }
      return;
    }
    if (mounted) {
      // The chart itself says that it has no data.
      setState(() {
        _history = [];
        _lastError = ErrorReport(
          code: 'CC-HIST-002',
          summary: tr(s.language, 'chart_error_summary'),
          details: histErr ?? 'No chart history available for $base->$target',
          source: usedSrc,
          currencies: '$base->$target',
        );
      });
    }
  }

  Future<void> _pickCurrency(int index) async {
    final lang = widget.settings.language;
    final cat = isCrypto(widget.settings.currencies[index]) ? 'crypto' : 'fiat';
    final currentCode = widget.settings.currencies[index];
    final takenByOthers = widget.settings.currencies.toSet()..remove(currentCode);
    var query = '';
    final chosen = await showModalBottomSheet<String>(
      context: context,
      isScrollControlled: true,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setModalState) {
          final items = searchCurrencies(query, category: cat);
          return DraggableScrollableSheet(
            expand: false,
            initialChildSize: 0.65,
            builder: (_, scrollCtrl) => Column(
              children: [
                Padding(
                  padding: const EdgeInsets.all(12),
                  child: TextField(
                    autofocus: true,
                    decoration: InputDecoration(
                      prefixIcon: const Icon(Icons.search),
                      hintText: tr(lang, 'search_currency'),
                      border: const OutlineInputBorder(),
                    ),
                    onChanged: (v) => setModalState(() => query = v),
                  ),
                ),
                Expanded(
                  child: ListView.builder(
                    controller: scrollCtrl,
                    itemCount: items.length,
                    itemBuilder: (_, i) {
                      final cur = items[i];
                      final isTaken = takenByOthers.contains(cur.code);
                      return Opacity(
                        opacity: isTaken ? 0.40 : 1.0,
                        child: ListTile(
                          enabled: !isTaken,
                          leading: CurrencyIcon(cur, size: 26),
                          title: Text('${cur.code} — ${currencyName(cur, lang)}'),
                          onTap: isTaken ? null : () => Navigator.pop(ctx, cur.code),
                        ),
                      );
                    },
                  ),
                ),
              ],
            ),
          );
        },
      ),
    );
    if (chosen != null) {
      widget.settings.currencies[index] = chosen;
      widget.settings.columnScales.remove('$index');
      if (!_paying) widget.settings.sourceView = isCrypto(chosen) ? 'crypto' : 'fiat';
      await widget.settings.save();
      _recalculateAll();
      _refreshRates('select', index > 0 ? [chosen] : const []);
    }
  }

  void _showErrorDialog({bool isCrash = false}) {
    final err = _lastError;
    if (err == null) return;
    final lang = widget.settings.language;
    final replyCtrl = TextEditingController();
    final ctxCtrl = TextEditingController();
    var showContextField = false;
    var sending = false;
    final subjToken = errorSubjectLine(err.code);

    showDialog(
      context: context,
      builder: (parentCtx) => StatefulBuilder(
        builder: (ctx, setDlg) => AlertDialog(
          title: Text(tr(lang, isCrash ? 'crash_dialog_title' : 'error_title')),
          content: SizedBox(
            width: 460,
            child: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(subjToken, style: const TextStyle(fontWeight: FontWeight.bold)),
                  const SizedBox(height: 6),
                  Text('${err.summary}\n${err.details}'),
                  const SizedBox(height: 12),
                  TextField(
                    controller: replyCtrl,
                    keyboardType: TextInputType.emailAddress,
                    decoration: InputDecoration(
                      border: const OutlineInputBorder(),
                      hintText: tr(lang, 'reply_email_hint'),
                    ),
                  ),
                  const SizedBox(height: 8),
                  TextButton.icon(
                    onPressed: () => setDlg(() => showContextField = !showContextField),
                    icon: Icon(showContextField ? Icons.expand_less : Icons.expand_more, size: 18),
                    label: Text(tr(lang, 'error_write_context')),
                  ),
                  if (showContextField)
                    Padding(
                      padding: const EdgeInsets.only(top: 6),
                      child: TextField(
                        controller: ctxCtrl,
                        maxLines: 3,
                        decoration: InputDecoration(
                          border: const OutlineInputBorder(),
                          hintText: tr(lang, 'error_context_placeholder'),
                        ),
                      ),
                    ),
                ],
              ),
            ),
          ),
          actions: [
            Wrap(
              spacing: 8,
              runSpacing: 8,
              alignment: WrapAlignment.end,
              children: [
                TextButton(onPressed: () => Navigator.pop(parentCtx), child: const Text('OK')),
                OutlinedButton(
                  onPressed: () {
                    openExternalGithubIssue(
                      title: subjToken,
                      body: buildErrorReportBody(err, userContext: ctxCtrl.text),
                      labels: 'report bug',
                    );
                  },
                  child: Text(tr(lang, 'error_open_github_issue')),
                ),
                FilledButton(
                  onPressed: sending
                      ? null
                      : () async {
                          final replyEmail = replyCtrl.text.trim();
                          final userCtx = ctxCtrl.text.trim();
                          setDlg(() => sending = true);
                          final (ok, _fail) = await sendFormspreeReport(
                            reportType: isCrash ? 'Crash Report' : 'Error Report',
                            subject: subjToken,
                            messageBody: buildErrorReportBody(err, replyEmail: replyEmail, userContext: userCtx),
                            replyEmail: replyEmail,
                          );
                          if (!parentCtx.mounted) return;
                          if (ok) {
                            Navigator.pop(parentCtx);
                            ScaffoldMessenger.of(context).showSnackBar(
                              SnackBar(content: Text(tr(lang, 'feedback_sent'))),
                            );
                          } else {
                            setDlg(() => sending = false);
                            showDialog(
                              context: parentCtx,
                              builder: (failCtx) => AlertDialog(
                                title: Text(tr(lang, 'error_title')),
                                content: Text(tr(lang, 'feedback_send_failed_body')),
                                actions: [
                                  TextButton(
                                    onPressed: () {
                                      Navigator.pop(failCtx);
                                      Navigator.pop(parentCtx);
                                    },
                                    child: Text(tr(lang, 'update_cancel')),
                                  ),
                                  FilledButton(
                                    onPressed: () {
                                      Navigator.pop(failCtx);
                                      Navigator.pop(parentCtx);
                                      openExternalGithubIssue(
                                        title: subjToken,
                                        body: buildErrorReportBody(err, userContext: userCtx),
                                        labels: 'report bug',
                                      );
                                    },
                                    child: Text(tr(lang, 'yes_btn')),
                                  ),
                                ],
                              ),
                            );
                          }
                        },
                  child: Text(sending ? tr(lang, 'feedback_sending') : tr(lang, 'send_report')),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }

  Future<void> _checkUpdatesStartup() async {
    final res = await checkLatestGitHubRelease(kAppVersion);
    if (!mounted || res.status != 'update_available') return;
    setState(() => _pendingUpdate = res);
    if (widget.settings.autoUpdate) {
      final errDetail =
          'Automatic silent install is unavailable on ${Platform.operatingSystem}. Open Release to update.';
      setState(() => _autoUpdateError = errDetail);
      WidgetsBinding.instance.addPostFrameCallback((_) => _showAutoUpdateFailedPopup(res, errDetail));
      return;
    }
    if (res.latestVersion != widget.settings.dismissedUpdateVersion) {
      WidgetsBinding.instance.addPostFrameCallback((_) => _showUpdateAvailablePopup(res));
    }
  }

  Future<void> _showUpdateAvailablePopup(ReleaseUpdateInfo res) async {
    final lang = widget.settings.language;
    final fileMap = {
      'pt_BR': 'assets/CHANGELOG.pt-BR.md',
      'es': 'assets/CHANGELOG.es.md',
      'de': 'assets/CHANGELOG.de.md',
      'fr': 'assets/CHANGELOG.fr.md',
      'ja': 'assets/CHANGELOG.ja.md',
      'en': 'assets/CHANGELOG.md',
    };
    var localCh = '';
    try {
      localCh = await rootBundle.loadString(fileMap[lang] ?? 'assets/CHANGELOG.md');
    } catch (_) {}
    if (!mounted) return;
    var diffMd = extractVersionDiffMarkdown(
      changelogContent: localCh,
      installedVersion: kAppVersion,
      latestVersion: res.latestVersion,
      remoteBody: res.changelogBody,
    );
    if (diffMd.isEmpty) {
      diffMd = res.summary.isNotEmpty ? res.summary : tr(lang, 'update_summary_fallback');
    }
    final (previewMd, fullMd) = splitUpdatePreviewAndFull(diffMd, previewLines: 7);
    final hasMore = fullMd.length > previewMd.length;
    var seeAll = false;

    showDialog(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDlg) => AlertDialog(
          title: Text(tr(lang, 'update_popup_title')),
          content: SizedBox(
            width: 500,
            child: Column(
              mainAxisSize: MainAxisSize.min,
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text(
                  '${tr(lang, 'update_popup_body')} v$kAppVersion → ${res.latestVersion}',
                  style: const TextStyle(fontWeight: FontWeight.bold),
                ),
                const SizedBox(height: 8),
                Flexible(
                  child: SingleChildScrollView(
                    child: MarkdownBlockView(markdown: seeAll ? fullMd : previewMd),
                  ),
                ),
                if (hasMore)
                  Align(
                    alignment: Alignment.centerLeft,
                    child: TextButton(
                      onPressed: () => setDlg(() => seeAll = !seeAll),
                      child: Text(tr(lang, seeAll ? 'update_see_less' : 'update_see_all')),
                    ),
                  ),
              ],
            ),
          ),
          actions: [
            Wrap(
              spacing: 8,
              runSpacing: 8,
              alignment: WrapAlignment.end,
              children: [
                TextButton(
                  onPressed: () {
                    widget.settings.dismissedUpdateVersion = res.latestVersion;
                    widget.settings.save();
                    Navigator.pop(ctx);
                  },
                  child: Text(tr(lang, 'update_cancel')),
                ),
                TextButton(
                  onPressed: () {
                    widget.settings.dismissedUpdateVersion = '';
                    widget.settings.save();
                    Navigator.pop(ctx);
                  },
                  child: Text(tr(lang, 'update_remind_later')),
                ),
                FilledButton(
                  onPressed: () {
                    Navigator.pop(ctx);
                    _triggerUpdateFlow(res);
                  },
                  child: Text(tr(lang, 'update_now')),
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }

  void _showAutoUpdateFailedPopup(ReleaseUpdateInfo res, String errDetail) {
    final lang = widget.settings.language;
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text('${tr(lang, 'update_auto_failed_title')} (${res.latestVersion})'),
        content: Text('${tr(lang, 'update_auto_failed_body')}\n\n$errDetail'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('OK')),
          TextButton(
            onPressed: () {
              Navigator.pop(ctx);
              _lastError = ErrorReport(
                code: 'CC-NET-001',
                summary: tr(lang, 'update_auto_failed_title'),
                details: errDetail,
                source: 'updater (${Platform.operatingSystem})',
                currencies: widget.settings.currencies.join(','),
              );
              _showErrorDialog();
            },
            child: Text(tr(lang, 'report_error')),
          ),
          FilledButton(
            onPressed: () {
              Navigator.pop(ctx);
              _triggerUpdateFlow(res);
            },
            child: Text(tr(lang, 'update_retry')),
          ),
        ],
      ),
    );
  }

  void _triggerUpdateFlow(ReleaseUpdateInfo res) {
    final lang = widget.settings.language;
    final url = res.releaseUrl.isNotEmpty
        ? res.releaseUrl
        : 'https://github.com/TebaldiMaster/CoinCalc/releases/latest';
    if (!kIsWeb && Platform.isIOS) {
      showDialog(
        context: context,
        builder: (ctx) => AlertDialog(
          title: Text(tr(lang, 'update_ios_tutorial_title')),
          content: Text(tr(lang, 'update_ios_tutorial_body')),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx), child: Text(tr(lang, 'update_cancel'))),
            FilledButton(
              onPressed: () {
                Navigator.pop(ctx);
                launchUrl(Uri.parse(url), mode: LaunchMode.externalApplication);
              },
              child: Text(tr(lang, 'update_open_release')),
            ),
          ],
        ),
      );
      return;
    }
    launchUrl(Uri.parse(url), mode: LaunchMode.externalApplication);
  }

  void _applyKeypad(String token) {
    final idx = _paying ? 0 : widget.settings.activeColumn;
    final ctrl = _controllers[idx];
    if (token == 'C') {
      ctrl.clear();
    } else if (token == '⌫') {
      if (ctrl.text.isNotEmpty) ctrl.text = ctrl.text.substring(0, ctrl.text.length - 1);
    } else if (token == '=') {
      final val = MathEvaluator.evaluate(ctrl.text);
      if (val != null) ctrl.text = MathEvaluator.formatAmount(val, widget.settings.decimals);
    } else {
      ctrl.text += token;
    }
    widget.settings.lastAmount = ctrl.text;
    _recalculateAll();
  }

  Future<void> _openSettings() async {
    final s = widget.settings;
    await Navigator.push(
      context,
      MaterialPageRoute(
        builder: (_) => SettingsScreen(
          settings: s,
          pendingUpdate: _pendingUpdate,
          autoUpdateError: _autoUpdateError,
          onTriggerUpdate: _triggerUpdateFlow,
          onChanged: () {
            widget.onThemeChanged();
            _recalculateAll();
            setState(() {});
          },
        ),
      ),
    );
  }

  void _showHelpPopup() {
    final s = widget.settings;
    final lang = s.language;
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text(tr(lang, 'help_tooltip')),
        content: SizedBox(
          width: 420,
          child: SingleChildScrollView(
            child: Column(children: [TutorialsTile(lang), ShortcutsTile(lang), AboutTile(lang)]),
          ),
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('OK')),
        ],
      ),
    );
  }

  bool _paying = false;

  CardQuote? _cardQuote(int idx) {
    final s = widget.settings;
    final base = s.currencies.first;
    final code = s.currencies[idx];
    final past = _past?.day == _day && _past?.base == base ? _past : null;
    final dayRate = past?.rates[code];
    final today = _day.isEmpty; // an earlier purchase never uses the quotes of today
    return cardQuote(
        base,
        code,
        _controllers.first.text,
        getScaleFactor(base, s.columnScales['0']),
        getScaleFactor(code, s.columnScales['$idx']),
        s.decimals,
        today ? _getPairRate(base, code) : dayRate?.rate,
        today ? (_rateSource.isEmpty ? s.source : _rateSource) : dayRate?.source ?? '',
        today ? _updatedAt : dayRate?.date ?? '',
        s.cards[code] ?? {},
        today ? _ptax[ptaxKey(base)] : past?.ptax,
        s.cardPrefs,
        s.tariffToleranceDays,
        s.quoteDays,
        _day);
  }

  Widget _paymentSummary(int idx) {
    final s = widget.settings;
    final code = s.currencies[idx];
    final result = _controllers[idx].text;
    final quote = _cardQuote(idx);
    if (result.isEmpty || quote == null) return const SizedBox.shrink();
    final scopes = [cardId(code, s.cards[code] ?? const {}), code];
    final menu = Padding(
      padding: const EdgeInsets.only(top: 8),
      child: PreferenceMenu(s, 'fallback', scopes, _recalculateAll),
    );
    final lang = s.language;
    final known = quote.display != null;
    final total = known
        ? '${tr(lang, quote.partial ? 'card_partial' : 'card_total')} · ${groupThousands(quote.display!)} $code'
        : quote.notice(lang, preference(s.cardPrefs, 'fallback', scopes).$1 == 'wait', _dateText);
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      _costSummary(known ? quote.legend(lang, total) : total, '${tr(lang, 'card_costs')} · $code',
          quote.explanation(lang, _dateText, total)),
      if (quote.unofficial) menu,
    ]);
  }

  /// What was charged, and a button with the explanation, which is Markdown.
  Widget _costSummary(String text, String title, String details) => Row(children: [
        Expanded(child: Text(text)),
        if (details.isNotEmpty)
          IconButton(
            tooltip: title,
            icon: const Icon(Icons.help_outline),
            onPressed: () => showFormattedMarkdownModal(context, title: title, markdown: details),
          ),
      ]);

  Widget _modeSelector(String lang, [StateSetter? dialogState]) => SegmentedButton<bool>(
    expandedInsets: dialogState == null ? null : EdgeInsets.zero,
    showSelectedIcon: false,
    segments: [
      ButtonSegment(value: false, label: Text(tr(lang, 'mode_exchange'))),
      ButtonSegment(value: true, label: Text(tr(lang, 'mode_pay'))),
    ],
    selected: {_paying},
    onSelectionChanged: (selection) {
      final settings = widget.settings;
      if (selection.first && settings.currencies.any(isCrypto)) {
        showDialog<void>(context: context, builder: (ctx) => AlertDialog(
          content: Text(tr(lang, 'crypto_exchange_only')),
          actions: [TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('OK'))],
        ));
        return;
      }
      if (selection.first && dialogState == null) {
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(tr(lang, 'crypto_exchange_only'))));
      }
      FocusScope.of(context).unfocus();
      settings.activeColumn = 0;
      settings.lastAmount = _controllers.first.text;
      settings.save();
      setState(() => _paying = selection.first);
      _recalculateAll();
      dialogState?.call(() {});
      _refreshRates();
      _showIncident();
    },
  );

  /// The source in use, only as wide as its name.
  Widget _sourceMenu() {
    final s = widget.settings;
    final crypto = !_paying && s.sourceView == 'crypto';
    final sources = crypto ? kCryptoProviders : kProviders;
    final current = crypto ? s.cryptoSource : s.source;
    return PopupMenuButton<String>(
      tooltip: tr(s.language, 'quote_source_title'),
      initialValue: current,
      position: PopupMenuPosition.under,
      borderRadius: BorderRadius.circular(8),
      onSelected: (id) {
        if (id == current) return;
        if (s.chartSourceSync == 'auto') {
          _chartSourceOverride = null;
          s.chartSource = '';
        }
        if (crypto) {
          s.cryptoSource = id;
        } else {
          s.source = id;
        }
        s.save();
        crypto ? _refreshRates('select') : _loadCacheAndRefresh();
      },
      itemBuilder: (_) => [for (final p in sources) PopupMenuItem(value: p.id, child: Text(p.name))],
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 8),
        child: Row(mainAxisSize: MainAxisSize.min, children: [
          Text(sources.firstWhere((p) => p.id == current, orElse: () => sources.first).name,
              style: Theme.of(context).textTheme.labelLarge?.copyWith(color: Theme.of(context).colorScheme.primary)),
          const Icon(Icons.arrow_drop_down, size: 20),
        ]),
      ),
    );
  }

  Widget _wiseTax([StateSetter? dialogState]) {
    final s = widget.settings;
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Checkbox(
          value: s.wiseWithTax,
          onChanged: (v) {
            s.wiseWithTax = v ?? false;
            s.activeColumn = 0;
            if (_controllers.isNotEmpty) {
              s.lastAmount = _controllers[0].text;
            }
            s.save();
            dialogState?.call(() {});
            setState(() {});
            _recalculateAll();
            _refreshRates();
          },
        ),
        Flexible(child: Text(tr(s.language, 'with_tax'), style: Theme.of(context).textTheme.bodySmall)),
      ],
    );
  }

  void _showCompactSourcesDialog() {
    final s = widget.settings;
    final lang = s.language;
    showDialog(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDlg) => AlertDialog(
          scrollable: true,
          content: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Text(tr(lang, 'financial_mode'), textAlign: TextAlign.center, style: Theme.of(ctx).textTheme.titleMedium),
              _modeSelector(lang, setDlg),
              if (_paying) Text(tr(lang, 'crypto_exchange_only')),
              const SizedBox(height: 12),
              Text(tr(lang, 'quote_source_title'), textAlign: TextAlign.center, style: Theme.of(ctx).textTheme.titleMedium),
              SegmentedButton<String>(
                expandedInsets: EdgeInsets.zero,
                showSelectedIcon: false,
                segments: [
                  ButtonSegment(value: 'fiat', label: Text(tr(lang, 'cat_fiat'))),
                  ButtonSegment(value: 'crypto', enabled: !_paying, label: Text(tr(lang, 'cat_crypto'))),
                ],
                selected: {_paying ? 'fiat' : s.sourceView},
                onSelectionChanged: (sel) {
                  s.sourceView = sel.first;
                  s.save();
                  setDlg(() {});
                  _recalculateAll();
                },
              ),
              const SizedBox(height: 8),
              DropdownButtonFormField<String>(
                key: ValueKey(_paying ? 'fiat' : s.sourceView),
                isExpanded: true,
                initialValue: !_paying && s.sourceView == 'crypto' ? s.cryptoSource : s.source,
                decoration: const InputDecoration(border: OutlineInputBorder(), isDense: true),
                items: (!_paying && s.sourceView == 'crypto' ? kCryptoProviders : kProviders)
                    .map((p) => DropdownMenuItem(value: p.id, child: Text(p.name)))
                    .toList(),
                onChanged: (v) {
                  if (v == null) return;
                  if (s.chartSourceSync == 'auto') {
                    _chartSourceOverride = null;
                    s.chartSource = '';
                  }
                  if (!_paying && s.sourceView == 'crypto') {
                    s.cryptoSource = v;
                    s.save();
                    Navigator.pop(ctx);
                    _refreshRates('select');
                  } else {
                    s.source = v;
                    s.save();
                    if (v == 'wise' && !_paying) {
                      setDlg(() {});
                    } else {
                      Navigator.pop(ctx);
                    }
                    _loadCacheAndRefresh();
                  }
                },
              ),
              if (s.wiseTaxAvailable(_paying)) Center(child: _wiseTax(setDlg)),
            ],
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('OK')),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final s = widget.settings;
    final lang = s.language;
    final screenW = MediaQuery.sizeOf(context).width;
    final isNarrowHeader = screenW < 1100 || screenW < MediaQuery.sizeOf(context).height;

    return CallbackShortcuts(
      bindings: {
        const SingleActivator(LogicalKeyboardKey.keyR, control: true): () => _refreshRates('refresh'),
        const SingleActivator(LogicalKeyboardKey.keyG, control: true): () {
          s.mode = s.mode == 'simple' ? 'advanced' : 'simple';
          s.save();
          setState(() {});
          _refreshHistory();
          _followChart();
        },
        const SingleActivator(LogicalKeyboardKey.keyH, control: true): _showHelpPopup,
        const SingleActivator(LogicalKeyboardKey.comma, control: true): _openSettings,
        const SingleActivator(LogicalKeyboardKey.keyS, control: true): _openSettings,
        const SingleActivator(LogicalKeyboardKey.keyT, control: true): () {
          s.keypadVisible = !s.keypadVisible;
          s.save();
          setState(() {});
        },
        const SingleActivator(LogicalKeyboardKey.digit0, control: true): () {
          s.zoomPercent = 100;
          s.save();
          widget.onThemeChanged();
        },
      },
      child: Listener(
        onPointerSignal: (signal) {
          if (signal is PointerScrollEvent && HardwareKeyboard.instance.isControlPressed) {
            const steps = [75, 90, 100, 115, 130, 150];
            final cur = s.zoomPercent;
            final nxt = signal.scrollDelta.dy < 0
                ? steps.firstWhere((z) => z > cur, orElse: () => steps.last)
                : steps.lastWhere((z) => z < cur, orElse: () => steps.first);
            if (nxt != cur) {
              s.zoomPercent = nxt;
              s.save();
              widget.onThemeChanged();
            }
          }
        },
        child: Focus(
        autofocus: true,
        child: Scaffold(
          appBar: AppBar(
            title: isNarrowHeader
                ? Tooltip(
                    message: tr(lang, 'sources_popup_title'),
                    child: OutlinedButton(
                      onPressed: _showCompactSourcesDialog,
                      style: OutlinedButton.styleFrom(
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                        padding: const EdgeInsets.symmetric(horizontal: 12),
                      ),
                      child: const Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [Icon(Icons.account_balance_wallet_outlined, size: 20), Icon(Icons.arrow_drop_down, size: 20)],
                      ),
                    ),
                  )
                : Container(
                    height: 44,
                    padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
                    decoration: BoxDecoration(
                      color: Theme.of(context).colorScheme.surfaceContainerLow,
                      borderRadius: BorderRadius.circular(10),
                      border: Border.all(color: Theme.of(context).colorScheme.outlineVariant),
                    ),
                    child: Row(
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        SegmentedButton<String>(
                          showSelectedIcon: false,
                          segments: [
                            ButtonSegment(value: 'fiat', label: Text(tr(lang, 'cat_fiat'))),
                            ButtonSegment(value: 'crypto', enabled: !_paying, label: Text(tr(lang, 'cat_crypto'))),
                          ],
                          selected: {_paying ? 'fiat' : s.sourceView},
                          onSelectionChanged: (sel) {
                            s.sourceView = sel.first;
                            s.save();
                            _recalculateAll();
                          },
                        ),
                        const SizedBox(width: 8),
                        _modeSelector(lang),
                        const SizedBox(width: 8),
                        _sourceMenu(),
                        if (s.wiseTaxAvailable(_paying)) _wiseTax(),
                      ],
                    ),
                  ),
            actions: [
              if (_updates.any((u) => u.user))
                IconButton(icon: const Icon(Icons.close), tooltip: tr(lang, 'update_cancel'), onPressed: _cancelUpdates)
              else
                IconButton(
                  icon: const Icon(Icons.refresh),
                  tooltip: _isDesktopPlatform ? '${tr(lang, 'refresh')} (Ctrl+R)' : tr(lang, 'refresh'),
                  onPressed: () => _refreshRates('refresh'),
                ),
              if (_isDesktopPlatform && s.showDesktopShortcutBtn && !desktopShortcutExists())
                IconButton(
                  icon: const Icon(Icons.add_to_home_screen),
                  tooltip: tr(lang, 'desktop_shortcut_btn_tooltip'),
                  onPressed: _handleCreateDesktopShortcut,
                ),
              if (!_isDesktopPlatform)
                IconButton(
                  icon: Icon(s.keypadVisible ? Icons.calculate : Icons.calculate_outlined),
                  tooltip: tr(lang, 'keypad'),
                  onPressed: () {
                    s.keypadVisible = !s.keypadVisible;
                    s.save();
                    setState(() {});
                  },
                ),
              IconButton(
                icon: Icon(s.mode == 'advanced' ? Icons.show_chart : Icons.ssid_chart),
                tooltip: _isDesktopPlatform ? '${tr(lang, 'show_charts')} (Ctrl+G)' : tr(lang, 'show_charts'),
                onPressed: () {
                  s.mode = s.mode == 'simple' ? 'advanced' : 'simple';
                  s.save();
                  setState(() {});
                  _refreshHistory();
                  _followChart();
                },
              ),
              IconButton(
                icon: const Icon(Icons.help_outline),
                tooltip: _isDesktopPlatform ? '${tr(lang, 'help_tooltip')} (Ctrl+H)' : tr(lang, 'help_tooltip'),
                onPressed: _showHelpPopup,
              ),
              IconButton(
                icon: const Icon(Icons.settings),
                tooltip: _isDesktopPlatform ? '${tr(lang, 'settings')} (Ctrl+, / Ctrl+S)' : tr(lang, 'settings'),
                onPressed: _openSettings,
              ),
            ],
          ),
          body: GestureDetector(
            behavior: HitTestBehavior.translucent,
            onTap: () {
              FocusManager.instance.primaryFocus?.unfocus();
              if (s.keypadVisible) {
                setState(() => s.keypadVisible = false);
                s.save();
              }
            },
            child: LayoutBuilder(
              builder: (ctx, constraints) {
                // Four columns need 225 pixels each for the buttons of a column.
                final isWide = constraints.maxWidth >= (s.currencies.length > 3 ? 900 : 720);
                final isLandscapePairs = !isWide &&
                    MediaQuery.orientationOf(ctx) == Orientation.landscape &&
                    constraints.maxWidth >= 460;
                return NotificationListener<Notification>(
                  onNotification: _chartFollower.onNotification,
                  child: SingleChildScrollView(
                    controller: _scrollCtrl,
                    padding: const EdgeInsets.all(14),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.stretch,
                      children: [
                        isWide
                            ? _buildWideColumns()
                            : (isLandscapePairs
                                ? _buildMobilePairedColumns(inlineKeypad: _isMobilePlatform && s.mobileInputMode == 'calculator')
                                : _buildMobileColumns(inlineKeypad: _isMobilePlatform && s.mobileInputMode == 'calculator')),
                        if (s.keypadVisible && !(!isWide && _isMobilePlatform && s.mobileInputMode == 'calculator'))
                          GestureDetector(onTap: () {}, child: _buildKeypad()),
                        const SizedBox(height: 8),
                        Row(
                          children: [
                            if (_loading)
                              const Padding(
                                padding: EdgeInsets.only(right: 8),
                                child: SizedBox(width: 14, height: 14, child: CircularProgressIndicator(strokeWidth: 2)),
                              ),
                            Expanded(
                              child: Text(
                                _loading
                                    ? tr(lang, 'updating')
                                    : (_updatedAt.isNotEmpty
                                        ? '${tr(lang, 'last_update')} ${formatAppDateTime(_updatedAt, lang, s.dateFormat, s.timeFormat)}'
                                        : ''),
                                style: Theme.of(context).textTheme.bodySmall,
                              ),
                            ),
                            if (_offline)
                              Chip(
                                label: Text(tr(lang, 'offline_cache')),
                                visualDensity: VisualDensity.compact,
                              ),
                            if (_failures.isNotEmpty)
                              TextButton(onPressed: _showFailures, child: Text(tr(lang, 'failure_details')))
                            else if (_lastError != null)
                              TextButton(
                                onPressed: _showErrorDialog,
                                child: Text('${tr(lang, 'report_error')} (${_lastError!.code})'),
                              ),
                          ],
                        ),
                        if (s.mode == 'advanced')
                          _buildChartCard(
                            getProvider(
                              _chartSourceOverride ??
                                  effectiveChartSource(
                                    (s.currencies.length >= 2 && (isCrypto(s.currencies[0]) || isCrypto(s.currencies[1])))
                                        ? s.cryptoSource
                                        : s.source,
                                    s.currencies.length >= 2 && (isCrypto(s.currencies[0]) || isCrypto(s.currencies[1])),
                                  ),
                            ),
                          ),
                      ],
                    ),
                  ),
                );
              },
            ),
          ),
        ),
      ),
      ),
    );
  }

  Widget _buildWideColumns() {
    final s = widget.settings;
    final children = <Widget>[];
    for (var i = 0; i < s.currencies.length; i++) {
      children.add(_buildCurrencyCard(i));
      if (i < s.currencies.length - 1) {
        children.add(
          TableCell(
            verticalAlignment: TableCellVerticalAlignment.middle,
            child: IconButton(
              tooltip: tr(s.language, 'swap_tooltip'),
              icon: const Icon(Icons.swap_horiz),
              onPressed: () => _swapAdjacent(i),
            ),
          ),
        );
      }
    }
    if (s.currencies.length < 4) {
      children.add(
        TableCell(
          verticalAlignment: TableCellVerticalAlignment.fill,
          child: Padding(
            padding: const EdgeInsets.fromLTRB(4, 4, 0, 4),
            child: Tooltip(
              message: tr(s.language, 'add_currency'),
              child: FilledButton(
                onPressed: _addColumn,
                style: FilledButton.styleFrom(
                  fixedSize: const Size.fromWidth(44),
                  minimumSize: Size.zero,
                  padding: EdgeInsets.zero,
                  shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
                ),
                child: const Icon(Icons.add),
              ),
            ),
          ),
        ),
      );
    }
    // A table, so that the add button is as tall as the tallest card.
    return Table(
      defaultVerticalAlignment: TableCellVerticalAlignment.top,
      columnWidths: {for (var i = 1; i < children.length; i += 2) i: const FixedColumnWidth(48)},
      children: [TableRow(children: children)],
    );
  }

  Widget _buildMobilePairedColumns({bool inlineKeypad = false}) {
    final s = widget.settings;
    final rows = <Widget>[];
    for (var p = 0; p < s.currencies.length; p += 2) {
      final hasRight = p + 1 < s.currencies.length;
      rows.add(
        Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Expanded(child: _buildCurrencyCard(p)),
            if (hasRight) ...[
              IconButton(tooltip: tr(s.language, 'swap_tooltip'),icon: const Icon(Icons.swap_horiz), onPressed: () => _swapAdjacent(p)),
              Expanded(child: _buildCurrencyCard(p + 1)),
            ],
          ],
        ),
      );
      if (inlineKeypad && s.keypadVisible && (s.activeColumn == p || (hasRight && s.activeColumn == p + 1))) {
        rows.add(_buildKeypad());
      }
      if (p + 2 < s.currencies.length) {
        rows.add(
          Center(
            child: IconButton(tooltip: tr(s.language, 'swap_tooltip'),icon: const Icon(Icons.swap_vert), onPressed: () => _swapAdjacent(p + 1)),
          ),
        );
      }
    }
    if (s.currencies.length < 4) {
      rows.add(
        Padding(
          padding: const EdgeInsets.only(top: 6),
          child: OutlinedButton.icon(
            icon: const Icon(Icons.add),
            style: OutlinedButton.styleFrom(shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12))),
            label: Text(tr(s.language, 'add_currency')),
            onPressed: _addColumn,
          ),
        ),
      );
    }
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: rows);
  }

  Widget _buildMobileColumns({bool inlineKeypad = false}) {
    final s = widget.settings;
    final children = <Widget>[];
    for (var i = 0; i < s.currencies.length; i++) {
      children.add(_buildCurrencyCard(i));
      if (inlineKeypad && s.keypadVisible && s.activeColumn == i) {
        children.add(_buildKeypad());
      }
      if (i < s.currencies.length - 1) {
        children.add(
          Center(
            child: IconButton(
              tooltip: tr(s.language, 'swap_tooltip'),
              icon: const Icon(Icons.swap_vert),
              onPressed: () => _swapAdjacent(i),
            ),
          ),
        );
      }
    }
    if (s.currencies.length < 4) {
      children.add(
        Padding(
          padding: const EdgeInsets.only(top: 6),
          child: OutlinedButton.icon(
            icon: const Icon(Icons.add),
            style: OutlinedButton.styleFrom(shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12))),
            label: Text(tr(s.language, 'add_currency')),
            onPressed: _addColumn,
          ),
        ),
      );
    }
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: children);
  }

  String _pickCalculableFiat(Set<String> used, {Map<String, double>? availableRates}) {
    const preferred = ['EUR', 'GBP', 'JPY', 'CHF', 'CAD', 'AUD', 'USD', 'BRL'];
    final allFiat = [...preferred, ...kCurrencies.where((c) => c.category == 'fiat').map((c) => c.code)];
    final ratesMap = availableRates ?? _rates;
    if (ratesMap.isNotEmpty) {
      for (final c in allFiat) {
        if (!used.contains(c) && ratesMap.containsKey(c)) return c;
      }
    }
    return allFiat.firstWhere((c) => !used.contains(c), orElse: () => 'EUR');
  }

  void _addColumn() {
    final s = widget.settings;
    if (s.currencies.length >= 4) return;
    final next = _pickCalculableFiat(s.currencies.toSet());
    _lastAddedFiat = next;
    final newIdx = s.currencies.length;
    s.currencies.add(next);
    _getChartColorForCol(newIdx);
    _syncControllers();
    s.save();
    _refreshRates('select', [next]);
  }

  String _formatCurrencyButtonText(CurrencyInfo cur, String lang, String mode) {
    final name = currencyName(cur, lang);
    if (mode == 'code') return cur.code;
    if (mode == 'name') return name;
    return '${cur.code} — $name';
  }

  void _swapAdjacent(int left) {
    final s = widget.settings;
    if (left + 1 >= s.currencies.length) return;
    final tmp = s.currencies[left];
    s.currencies[left] = s.currencies[left + 1];
    s.currencies[left + 1] = tmp;

    // The amount on the left stays, so it keeps the unit the user chose.
    for (final i in [left, left + 1]) {
      final chosen = s.chosenUnits.remove(s.currencies[2 * left + 1 - i]);
      if (chosen != null) s.columnScales['$i'] = chosen;
    }
    final scaleA = s.columnScales['$left'];
    final scaleB = s.columnScales['${left + 1}'];
    if (scaleB != null) {
      s.columnScales['$left'] = scaleB;
    } else {
      s.columnScales.remove('$left');
    }
    if (scaleA != null) {
      s.columnScales['${left + 1}'] = scaleA;
    } else {
      s.columnScales.remove('${left + 1}');
    }
    if (left >= 1) {
      final colA = _getChartColorForCol(left);
      final colB = _getChartColorForCol(left + 1);
      s.chartLineColors['$left'] = colB;
      s.chartLineColors['${left + 1}'] = colA;
    }

    s.activeColumn = _paying ? 0 : left;
    if (left < _controllers.length) {
      s.lastAmount = _controllers[left].text;
    }
    s.save();
    _recalculateAll();
    _refreshHistory();
    _refreshRates();
  }

  Widget _buildCurrencyCard(int idx) {
    final s = widget.settings;
    final cur = getCurrency(s.currencies[idx]);
    final isActive = s.activeColumn == idx;

    return Card(
      elevation: isActive ? 3 : 1,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(14),
        side: isActive
            ? BorderSide(color: Theme.of(context).colorScheme.primary, width: 1.5)
            : BorderSide(color: Theme.of(context).colorScheme.outlineVariant),
      ),
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Text(tr(s.language, (idx == 0) != _paying ? 'currency_origin' : 'currency_destination') +
                (idx == 0 ? '' : ' $idx')),
            const SizedBox(height: 6),
            Row(
              children: [
                Expanded(
                  child: Align(
                    alignment: Alignment.centerLeft,
                    // Three or four columns can be narrower than the two buttons.
                    child: FittedBox(
                      fit: BoxFit.scaleDown,
                      child: SegmentedButton<String>(
                        showSelectedIcon: false,
                        segments: [
                          ButtonSegment(value: 'fiat', label: Text(tr(s.language, 'cat_fiat'))),
                          ButtonSegment(value: 'crypto', enabled: !_paying, label: Text(tr(s.language, 'cat_crypto'))),
                        ],
                        selected: {isCrypto(s.currencies[idx]) ? 'crypto' : 'fiat'},
                        onSelectionChanged: (sel) {
                          final cat = sel.first;
                          final curIsCrypto = isCrypto(s.currencies[idx]);
                          if ((cat == 'crypto') != curIsCrypto) {
                            final others = [...s.currencies]..removeAt(idx);
                            if (cat == 'crypto') {
                              s.currencies[idx] = firstFreeCrypto(others);
                            } else {
                              // Replaced after the next quote if the source does not have it.
                              s.currencies[idx] = _lastAddedFiat = fiatAfterCrypto(others, _rates.keys);
                            }
                            s.columnScales.remove('$idx');
                            s.sourceView = cat;
                            s.save();
                            _recalculateAll();
                            _refreshRates('select', idx > 0 ? [s.currencies[idx]] : const []);
                          }
                        },
                      ),
                    ),
                  ),
                ),
                if (s.currencies.length > 2)
                  IconButton(
                    tooltip: tr(s.language, 'remove_currency'),
                    icon: const Icon(Icons.close, size: 18),
                    onPressed: () {
                      s.currencies.removeAt(idx);
                      s.columnScales = {
                        for (final MapEntry(:key, :value) in s.columnScales.entries)
                          if (key != '$idx') '${int.parse(key) > idx ? int.parse(key) - 1 : key}': value,
                      };
                      if (s.activeColumn >= s.currencies.length) s.activeColumn = 0;
                      _syncControllers();
                      s.save();
                      _recalculateAll();
                    },
                  ),
              ],
            ),
            const SizedBox(height: 6),
            OutlinedButton(
              onPressed: () => _pickCurrency(idx),
              style: OutlinedButton.styleFrom(
                side: BorderSide(
                  color: Theme.of(context).colorScheme.outline.withValues(alpha: 0.78),
                  width: 1.3,
                ),
                shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 12),
              ),
              child: Row(children: [
                CurrencyIcon(cur),
                const SizedBox(width: 8),
                Expanded(
                  child: Text(
                    _formatCurrencyButtonText(cur, s.language, s.currencyDisplayMode),
                    overflow: TextOverflow.ellipsis,
                    maxLines: 1,
                    style: const TextStyle(fontWeight: FontWeight.bold),
                  ),
                ),
                const Icon(Icons.arrow_drop_down, size: 20),
              ]),
            ),
            const SizedBox(height: 8),
            if (cur.scales.isNotEmpty)
              Padding(
                padding: const EdgeInsets.only(bottom: 6),
                child: SegmentedButton<String>(
                  showSelectedIcon: false,
                  segments: cur.scales
                      .map((sc) => ButtonSegment(value: sc.name, label: Text(sc.name)))
                      .toList(),
                  selected: {s.columnScales['$idx'] ?? cur.scales.first.name},
                  onSelectionChanged: (sel) {
                    s.columnScales['$idx'] = sel.first;
                    s.chosenUnits.remove(cur.code);
                    s.save();
                    _recalculateAll();
                  },
                ),
              ),
            TextField(
              controller: _controllers[idx],
              focusNode: idx < _focusNodes.length ? _focusNodes[idx] : null,
              readOnly: (_paying && idx > 0) || (_isMobilePlatform && s.mobileInputMode == 'calculator'),
              showCursor: true,
              keyboardType: (_isMobilePlatform && s.mobileInputMode == 'keyboard')
                  ? TextInputType.visiblePassword
                  : const TextInputType.numberWithOptions(decimal: true),
              style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold),
              decoration: InputDecoration(
                border: const OutlineInputBorder(borderRadius: BorderRadius.all(Radius.circular(12))),
                isDense: true,
                suffixIcon: (_isDesktopPlatform && idx < _focusNodes.length && _focusNodes[idx].hasFocus)
                    ? IconButton(
                        icon: Icon(s.keypadVisible ? Icons.calculate : Icons.calculate_outlined),
                        tooltip: tr(s.language, 'calculator_icon_tooltip'),
                        onPressed: () {
                          s.keypadVisible = !s.keypadVisible;
                          s.save();
                          setState(() {});
                        },
                      )
                    : null,
              ),
              onTap: () {
                if (_paying && idx > 0) return;
                s.activeColumn = idx;
                if (_isMobilePlatform && s.mobileInputMode == 'calculator') {
                  s.keypadVisible = true;
                  s.save();
                } else if (_isDesktopPlatform && s.desktopCalcBehavior == 'auto') {
                  s.keypadVisible = true;
                  s.save();
                }
                setState(() {});
              },
              onChanged: (val) {
                if (_paying && idx > 0) return;
                s.activeColumn = idx;
                s.lastAmount = val;
                s.save();
                _recalculateAll();
              },
            ),
            if (_paying && idx == 0)
              Wrap(crossAxisAlignment: WrapCrossAlignment.center, children: [
                TextButton.icon(
                  icon: const Icon(Icons.arrow_drop_down, size: 20),
                  iconAlignment: IconAlignment.end,
                  label: Text('${tr(s.language, 'purchase_date')} · '
                      '${_purchaseDay.isEmpty ? tr(s.language, 'purchase_today') : _dateText(_purchaseDay)}'),
                  onPressed: _pickPurchaseDay,
                ),
                if (_purchaseDay.isNotEmpty)
                  TextButton(onPressed: () => _setPurchaseDay(''), child: Text(tr(s.language, 'purchase_today'))),
              ]),
            if (_paying && idx > 0)
              if (markets.containsKey(cur.code) && markets.containsKey(s.currencies.first))
                Column(children: [
                  const SizedBox(height: 8),
                  Card.outlined(margin: EdgeInsets.zero, clipBehavior: Clip.antiAlias, child: ExpansionTile(
                    key: ValueKey(cur.code),
                    dense: true,
                    controlAffinity: ListTileControlAffinity.leading,
                    shape: const Border(),
                    title: Text(selectedCard(cur.code, s.cards[cur.code] ?? const {})['brand']!),
                    childrenPadding: const EdgeInsets.all(8),
                    children: [PaymentEditor(s, cur.code, _onCardChanged)],
                  )),
                  _paymentSummary(idx),
                ])
              else Text(tr(s.language, 'card_unavailable')),
            if (_isMobilePlatform && s.mobileInputMode == 'keyboard' && isActive)
              Padding(
                padding: const EdgeInsets.only(top: 6),
                child: SingleChildScrollView(
                  scrollDirection: Axis.horizontal,
                  child: Row(
                    children: ['+', '-', '×', '÷', '(', ')', '.', '%', '=']
                        .map(
                          (op) => Padding(
                            padding: const EdgeInsets.only(right: 4),
                            child: OutlinedButton(
                              style: OutlinedButton.styleFrom(
                                minimumSize: const Size(38, 32),
                                padding: const EdgeInsets.symmetric(horizontal: 10),
                              ),
                              onPressed: () => _applyKeypad(op),
                              child: Text(op, style: const TextStyle(fontWeight: FontWeight.bold)),
                            ),
                          ),
                        )
                        .toList(),
                  ),
                ),
              ),
            const SizedBox(height: 6),
            // The fees are for one direction only.
            if (s.wiseTaxApplies(_paying) && idx != s.activeColumn && s.currencies[s.activeColumn] == _baseCurrency)
              Builder(builder: (_) {
                final wf = _wiseFees[cur.code];
                final rate = _getPairRate(_baseCurrency, cur.code);
                final amount = (MathEvaluator.evaluate(_controllers[s.activeColumn].text) ?? 0.0) *
                    getScaleFactor(_baseCurrency, s.columnScales['${s.activeColumn}']);
                if (wf == null || wf.feePct <= 0 || rate == null || amount <= 0) return const SizedBox.shrink();
                final costs = wiseCosts(_baseCurrency, cur.code, amount, rate, wf, s.language, _dateText(_updatedAt), _dateText);
                return costs == null
                    ? const SizedBox.shrink()
                    : _costSummary(costs.$1, '${tr(s.language, 'wise_fees')} · ${cur.code}', costs.$2);
              }),
            Row(
              children: [
                Expanded(
                  child: Builder(builder: (_) {
                    final neighborIdx = idx == 0 ? 1 : 0;
                    if (neighborIdx >= s.currencies.length || s.currencies[neighborIdx] == cur.code) {
                      return const SizedBox.shrink();
                    }
                    final otherCode = s.currencies[neighborIdx];
                    final unitRate = _getPairRate(cur.code, otherCode);
                    if (unitRate == null || _paying) return const SizedBox.shrink();
                    return Text(
                      '1 ${cur.code} = ${rateText(unitRate, otherCode, s.decimals, auto: s.cryptoUnit == 'auto')}',
                      overflow: TextOverflow.ellipsis,
                      style: Theme.of(context).textTheme.bodySmall,
                    );
                  }),
                ),
                IconButton(
                  icon: const Icon(Icons.copy, size: 18),
                  tooltip: tr(s.language, 'copy_value'),
                  onPressed: () {
                    final raw = _controllers[idx].text.trim();
                    final evalVal = MathEvaluator.evaluate(raw);
                    final copyTxt = evalVal != null ? MathEvaluator.formatAmount(evalVal, s.decimals) : raw;
                    Clipboard.setData(ClipboardData(text: copyTxt));
                    ScaffoldMessenger.of(context).showSnackBar(
                      SnackBar(content: Text(tr(s.language, 'copied_result_toast')), duration: const Duration(seconds: 1)),
                    );
                  },
                ),
                IconButton(
                  icon: const Text(
                    'fx',
                    style: TextStyle(fontStyle: FontStyle.italic, fontWeight: FontWeight.w700, fontFamily: 'Georgia', fontFamilyFallback: ['Times New Roman', 'serif'], fontSize: 16),
                  ),
                  tooltip: tr(s.language, 'copy_formula'),
                  onPressed: () {
                    final raw = _controllers[idx].text.trim();
                    final txt = MathEvaluator.copiedFormula(raw, s.copyStyle, cur.code, s.columnScales['$idx'], s.decimals);
                    Clipboard.setData(ClipboardData(text: txt));
                    ScaffoldMessenger.of(context).showSnackBar(
                      SnackBar(content: Text(tr(s.language, 'copied_formula_toast')), duration: const Duration(seconds: 1)),
                    );
                  },
                ),
                IconButton(
                  icon: const Icon(Icons.copy_all, size: 18),
                  tooltip: tr(s.language, 'copy_formatted'),
                  onPressed: () {
                    final activeCode = s.currencies[s.activeColumn];
                    final srcVal = _controllers[s.activeColumn].text;
                    final tgtVal = _controllers[idx].text;
                    final summary = '$srcVal $activeCode = $tgtVal ${cur.code} (${_day.isEmpty ? getProvider(isCrypto(cur.code) ? s.cryptoSource : _rateSource.isEmpty ? s.source : _rateSource).name : '${tr(s.language, 'purchase_date')} · ${_dateText(_day)}'})';
                    Clipboard.setData(ClipboardData(text: summary));
                    ScaffoldMessenger.of(context).showSnackBar(
                      SnackBar(content: Text(tr(s.language, 'copied_summary_toast')), duration: const Duration(seconds: 1)),
                    );
                  },
                ),
              ],
            ),
            if (s.mode == 'advanced' && idx >= 1)
              Padding(
                padding: const EdgeInsets.only(top: 6),
                child: Row(
                  children: [
                    Expanded(
                      child: Text(tr(s.language, 'chart_custom_color'),
                          overflow: TextOverflow.ellipsis, style: Theme.of(context).textTheme.bodySmall),
                    ),
                    Builder(builder: (_) {
                      final curColor = _getChartColorForCol(idx);
                      final usedOthers = s.chartLineColors.entries
                          .where((e) => e.key != '$idx')
                          .map((e) => e.value)
                          .toSet();
                      return DropdownButton<int>(
                        value: curColor,
                        isDense: true,
                        underline: const SizedBox.shrink(),
                        items: kChartColorPresets.map((entry) {
                          final taken = usedOthers.contains(entry.$2) && entry.$2 != curColor;
                          return DropdownMenuItem<int>(
                            value: entry.$2,
                            enabled: !taken,
                            child: Opacity(
                              opacity: taken ? 0.35 : 1.0,
                              child: Row(
                                mainAxisSize: MainAxisSize.min,
                                children: [
                                  Container(
                                    width: 12,
                                    height: 12,
                                    decoration: BoxDecoration(
                                      color: Color(entry.$2),
                                      shape: BoxShape.circle,
                                      border: Border.all(color: Colors.grey.shade500),
                                    ),
                                  ),
                                  const SizedBox(width: 6),
                                  Text(tr(s.language, entry.$1), style: const TextStyle(fontSize: 12)),
                                ],
                              ),
                            ),
                          );
                        }).toList(),
                        onChanged: (v) {
                          if (v != null && !usedOthers.contains(v)) {
                            s.chartLineColors['$idx'] = v;
                            s.save();
                            setState(() {});
                          }
                        },
                      );
                    }),
                  ],
                ),
              ),
          ],
        ),
      ),
    );
  }

  Widget _buildKeypad() {
    final s = widget.settings;
    final keys = ['C', '(', ')', '⌫', '7', '8', '9', '÷', '4', '5', '6', '×', '1', '2', '3', '−', '0', '.', '=', '+'];
    return Card(
      margin: const EdgeInsets.only(top: 10),
      child: Padding(
        padding: const EdgeInsets.all(8),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            GridView(
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              // A fixed height: with a proportion, the keys grow with the window and leave the screen.
              gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
                crossAxisCount: 4,
                mainAxisExtent: 44,
                mainAxisSpacing: 6,
                crossAxisSpacing: 6,
              ),
              children: keys
                  .map(
                    (k) => FilledButton.tonal(
                      onPressed: () => _applyKeypad(k),
                      child: Text(k, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                    ),
                  )
                  .toList(),
            ),
            const SizedBox(height: 6),
            OutlinedButton.icon(
              icon: const Icon(Icons.keyboard_arrow_up),
              label: Text(tr(s.language, 'collapse_keypad')),
              onPressed: () {
                setState(() => s.keypadVisible = false);
                s.save();
              },
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildChartCard(ProviderInfo info) {
    final s = widget.settings;
    final lang = s.language;
    final hasCrypto = s.currencies.length >= 2 && (isCrypto(s.currencies[0]) || isCrypto(s.currencies[1]));
    final autoMode = s.chartFallbackMode == 'auto';
    final allowedPeriods = autoMode ? supportedPeriodsForCategory(hasCrypto) : info.supportedPeriods;
    final chartColor = Color(_getChartColorForCol(1));
    final chartProvs = (hasCrypto ? kCryptoProviders : kProviders).where((p) => p.supportedPeriods.isNotEmpty).toList();

    return Card(
      margin: const EdgeInsets.only(top: 10),
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Row(
              children: [
                Text('${s.currencies[0]} → ${s.currencies[1]}', style: Theme.of(context).textTheme.titleMedium),
                const Spacer(),
                DropdownButton<String>(
                  value: s.chartPeriod,
                  items: kOrderedPeriods.map((p) {
                    final ok = allowedPeriods.contains(p);
                    return DropdownMenuItem(
                      value: p,
                      enabled: ok,
                      child: Text(
                        tr(lang, 'period_$p'),
                        style: TextStyle(color: ok ? null : Theme.of(context).disabledColor),
                      ),
                    );
                  }).toList(),
                  onChanged: s.currencies.length > 2
                      ? null
                      : (v) {
                          if (v != null && allowedPeriods.contains(v)) {
                            _userSelectedChartPeriod = true;
                            s.chartPeriod = v;
                            s.save();
                            setState(() {});
                            _refreshHistory();
                          }
                        },
                ),
              ],
            ),
            if (s.chartPeriod == 'custom' && s.currencies.length <= 2)
              CustomDateRangeControls(
                lang: lang,
                dateFormat: s.dateFormat,
                startIso: s.chartCustomStart,
                endIso: s.chartCustomEnd,
                onApply: (sIso, eIso) {
                  s.chartCustomStart = sIso;
                  s.chartCustomEnd = eIso;
                  s.save();
                  _refreshHistory();
                },
              ),
            const SizedBox(height: 12),
            if (s.currencies.length > 2)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 28),
                child: Text(tr(lang, 'chart_disabled_multi'), textAlign: TextAlign.center),
              )
            else if (!allowedPeriods.contains(s.chartPeriod) || _history.length < 2)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 20),
                child: Column(
                  children: [
                    Text(
                      tr(lang, !info.supportedPeriods.contains(s.chartPeriod) ? 'chart_no_support' : 'chart_unavailable'),
                      textAlign: TextAlign.center,
                    ),
                    if (_probingChart) ...[
                      const SizedBox(height: 12),
                      Text(tr(lang, 'chart_probing_sources'), style: Theme.of(context).textTheme.bodySmall, textAlign: TextAlign.center),
                    ] else if (_probeOptions.isNotEmpty) ...[
                      const SizedBox(height: 12),
                      Text(tr(lang, 'chart_prompt_switch'), textAlign: TextAlign.center),
                      const SizedBox(height: 8),
                      Wrap(
                        spacing: 10,
                        runSpacing: 8,
                        crossAxisAlignment: WrapCrossAlignment.center,
                        alignment: WrapAlignment.center,
                        children: [
                          DropdownButton<String>(
                            value: _selectedProbeId ?? _probeOptions.first.$1,
                            items: _probeOptions
                                .map((opt) => DropdownMenuItem(value: opt.$1, child: Text(getProvider(opt.$1).name)))
                                .toList(),
                            onChanged: (v) => setState(() => _selectedProbeId = v),
                          ),
                          FilledButton(
                            onPressed: () {
                              final chosenId = _selectedProbeId ?? _probeOptions.first.$1;
                              final match = _probeOptions.firstWhere((e) => e.$1 == chosenId, orElse: () => _probeOptions.first);
                              setState(() {
                                _chartSourceOverride = match.$1;
                                _history = match.$2;
                                _probeOptions = [];
                              });
                            },
                            child: Text(tr(lang, 'chart_apply_source')),
                          ),
                        ],
                      ),
                    ] else if (s.chartFallbackMode != 'auto') ...[
                      const SizedBox(height: 10),
                      Text(tr(lang, 'chart_no_other_sources'), style: Theme.of(context).textTheme.bodySmall, textAlign: TextAlign.center),
                    ],
                  ],
                ),
              )
            else
              Column(
                crossAxisAlignment: CrossAxisAlignment.stretch,
                children: [
                  Builder(builder: (_) {
                    final vals = _history.map((e) => e.value).toList();
                    final minV = vals.reduce((a, b) => a < b ? a : b);
                    final maxV = vals.reduce((a, b) => a > b ? a : b);
                    final firstV = vals.first;
                    final pct = firstV > 0 ? ((vals.last - firstV) / firstV) * 100.0 : 0.0;
                    final pos = pct >= 0;
                    return Padding(
                      padding: const EdgeInsets.only(bottom: 8),
                      child: Wrap(
                        spacing: 14,
                        children: [
                          Text('${tr(lang, 'min_label')}: ${minV.toStringAsFixed(s.decimals)}', style: Theme.of(context).textTheme.bodySmall),
                          Text('${tr(lang, 'max_label')}: ${maxV.toStringAsFixed(s.decimals)}', style: Theme.of(context).textTheme.bodySmall),
                          Text(
                            '${tr(lang, 'var_label')}: ${pos ? '+' : ''}${pct.toStringAsFixed(2)}%',
                            style: TextStyle(
                              fontSize: 12,
                              fontWeight: FontWeight.bold,
                              color: pos ? Colors.green : Colors.red,
                            ),
                          ),
                        ],
                      ),
                    );
                  }),
                  SizedBox(
                    height: 200,
                    child: LineChart(
                      LineChartData(
                        titlesData: const FlTitlesData(show: false),
                        borderData: FlBorderData(show: false),
                        lineTouchData: LineTouchData(
                          touchTooltipData: LineTouchTooltipData(
                            getTooltipItems: (spots) => spots.map((sp) {
                              final idx = sp.x.toInt().clamp(0, _history.length - 1);
                              final pt = _history[idx];
                              final spanDays = _history.length >= 2
                                  ? ((_history.last.timestamp - _history.first.timestamp) ~/ 86400).clamp(1, 36500)
                                  : null;
                              final lbl = formatHistoryPointLabel(
                                pt.timestamp,
                                s.chartPeriod,
                                lang,
                                s.dateFormat,
                                s.timeFormat,
                                spanDays: spanDays,
                              );
                              return LineTooltipItem(
                                '$lbl\n${pt.value.toStringAsFixed(s.decimals)}',
                                const TextStyle(color: Colors.white, fontWeight: FontWeight.w600),
                              );
                            }).toList(),
                          ),
                        ),
                        lineBarsData: [
                          LineChartBarData(
                            isCurved: true,
                            dotData: const FlDotData(show: false),
                            color: chartColor,
                            barWidth: 2.5,
                            belowBarData: BarAreaData(
                              show: true,
                              color: chartColor.withValues(alpha: 0.18),
                            ),
                            spots: [
                              for (var i = 0; i < _history.length; i++) FlSpot(i.toDouble(), _history[i].value),
                            ],
                          ),
                        ],
                      ),
                    ),
                  ),
                ],
              ),
            const SizedBox(height: 10),
            Wrap(
              crossAxisAlignment: WrapCrossAlignment.center,
              children: [
                Text(tr(lang, 'chart_source_label'), style: Theme.of(context).textTheme.bodySmall),
                const SizedBox(width: 10),
                DropdownButton<String>(
                  value: chartProvs.any((p) => p.id == info.id) ? info.id : chartProvs.first.id,
                  isDense: true,
                  items: chartProvs.map((p) => DropdownMenuItem(value: p.id, child: Text(p.name))).toList(),
                  onChanged: (v) {
                    if (v == null) return;
                    void apply(bool syncYes) {
                      if (syncYes) {
                        _chartSourceOverride = null;
                        s.chartSource = '';
                        if (hasCrypto) {
                          s.cryptoSource = v;
                        } else {
                          s.source = v;
                        }
                        s.save();
                        _refreshRates('select');
                      } else {
                        _chartSourceOverride = v;
                        s.chartSource = v;
                        s.save();
                      }
                      _refreshHistory();
                    }

                    if (!s.chartSyncPrompted) {
                      showDialog(
                        context: context,
                        builder: (dlgCtx) => AlertDialog(
                          title: Text(tr(lang, 'chart_sync_prompt_title')),
                          content: Text(tr(lang, 'chart_sync_prompt_body')),
                          actions: [
                            TextButton(
                              onPressed: () {
                                Navigator.pop(dlgCtx);
                                s.chartSyncPrompted = true;
                                s.chartSourceSync = 'manual';
                                s.save();
                                apply(false);
                              },
                              child: Text(tr(lang, 'chart_sync_no')),
                            ),
                            FilledButton(
                              onPressed: () {
                                Navigator.pop(dlgCtx);
                                s.chartSyncPrompted = true;
                                s.chartSourceSync = 'auto';
                                s.save();
                                apply(true);
                              },
                              child: Text(tr(lang, 'chart_sync_yes')),
                            ),
                          ],
                        ),
                      );
                    } else {
                      apply(s.chartSourceSync == 'auto');
                    }
                  },
                ),
              ],
            ),
          ],
        ),
      ),
    );
  }
}
