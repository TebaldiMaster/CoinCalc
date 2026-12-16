import 'dart:io' show Platform;
import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:flutter/gestures.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:url_launcher/url_launcher.dart';
import '../models/currency.dart';
import '../services/calculator.dart';
import '../services/date_time_format.dart';
import '../services/i18n.dart';
import '../services/logger.dart';
import '../services/providers.dart';
import '../services/settings_service.dart';
import 'custom_date_row.dart';
import 'settings_screen.dart';

class HomeScreen extends StatefulWidget {
  final AppSettings settings;
  final VoidCallback onThemeChanged;

  const HomeScreen({super.key, required this.settings, required this.onThemeChanged});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  final List<TextEditingController> _controllers = [];
  final List<FocusNode> _focusNodes = [];
  bool _showHelpDrawer = false;
  Map<String, double> _rates = {};
  Map<String, WiseFeeInfo> _wiseFees = {};
  String _baseCurrency = 'USD';
  String _updatedAt = '';
  bool _loading = false;
  bool _offline = false;
  ErrorReport? _lastError;
  List<HistoryPoint> _history = [];
  String? _chartSourceOverride;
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
    if (s.chartCustomStart.isEmpty || s.chartCustomEnd.isEmpty) {
      final (ds, de) = defaultCustomDatesIso();
      if (s.chartCustomStart.isEmpty) s.chartCustomStart = ds;
      if (s.chartCustomEnd.isEmpty) s.chartCustomEnd = de;
    }
    SessionLogger.setFormat(s.language, s.timeFormat);
    _syncControllers();
    _loadCacheAndRefresh();
    if (widget.settings.autoCheckUpdates) {
      Future.microtask(_checkUpdatesStartup);
    }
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

  Future<void> _loadCacheAndRefresh() async {
    final cached = await widget.settings.loadCachedRates(widget.settings.source);
    if (cached != null) {
      _baseCurrency = (cached['base'] as String?) ?? 'USD';
      final raw = (cached['rates'] as Map<String, dynamic>?) ?? {};
      _rates = raw.map((k, v) => MapEntry(k, (v as num).toDouble()));
      _updatedAt = (cached['updatedAt'] as String?) ?? '';
      _offline = true;
      _recalculateAll();
    }
    await _refreshRates();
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
    final active = s.activeColumn;
    final activeCode = s.currencies[active];
    final activeScale = getScaleFactor(activeCode, s.columnScales['$active']);
    final rawAmount = MathEvaluator.evaluate(_controllers[active].text);
    final amount = rawAmount != null ? rawAmount * activeScale : null;

    for (var i = 0; i < s.currencies.length; i++) {
      if (i == active) continue;
      if (amount == null) {
        _controllers[i].text = '';
        continue;
      }
      final rate = _getPairRate(activeCode, s.currencies[i]);
      if (rate == null) {
        _controllers[i].text = '—';
        continue;
      }
      final colScale = getScaleFactor(s.currencies[i], s.columnScales['$i']);
      var converted = (amount * rate) / colScale;
      if (s.source == 'wise' && s.wiseWithTax && _wiseFees.containsKey(s.currencies[i]) && activeCode == _baseCurrency) {
        converted = (amount * _wiseFees[s.currencies[i]]!.effectiveRate) / colScale;
      }
      _controllers[i].text = MathEvaluator.formatAmount(converted, s.decimals);
    }
    if (mounted) setState(() {});
  }

  Future<void> _refreshRates() async {
    final s = widget.settings;
    final base = s.currencies[s.activeColumn];
    final rawAmt = MathEvaluator.evaluate(_controllers[s.activeColumn].text) ?? 1000.0;
    final amt = rawAmt * getScaleFactor(base, s.columnScales['${s.activeColumn}']);

    setState(() => _loading = true);
    await SessionLogger.log('FETCH', 'fiat=${s.source} crypto=${s.cryptoSource} base=$base');
    try {
      final res = await fetchCombinedRates(
        fiatSource: s.source,
        cryptoSource: s.cryptoSource,
        currencies: s.currencies,
        activeCode: base,
        sendAmount: amt,
        withTax: s.wiseWithTax,
        autoFallback: s.autoFallbackSource,
      );
      if (res.usedFiatSource != null && res.usedFiatSource != s.source) {
        s.source = res.usedFiatSource!;
        await s.save();
      }
      if (res.usedCryptoSource != null && res.usedCryptoSource != s.cryptoSource) {
        s.cryptoSource = res.usedCryptoSource!;
        await s.save();
      }
      _baseCurrency = res.base;
      _rates = res.rates;
      _wiseFees = res.wiseFees;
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
          summary: 'Unsupported currency on selected source',
          details: 'Missing rates for: ${missing.join(', ')}',
          source: '${s.source} / ${s.cryptoSource}',
          currencies: s.currencies.join(','),
        );
        if (mounted) WidgetsBinding.instance.addPostFrameCallback((_) => _showErrorDialog());
      } else {
        _lastError = null;
      }
      await s.saveCachedRates(s.source, res.base, res.rates, res.updatedAt);
      _recalculateAll();
    } catch (e) {
      await SessionLogger.log('FETCH_ERR', e.toString());
      _offline = true;
      _lastError = ErrorReport(
        code: 'CC-NET-001',
        summary: 'Failed to fetch exchange rates',
        details: e.toString(),
        source: '${s.source} / ${s.cryptoSource}',
        currencies: s.currencies.join(','),
      );
      if (mounted) WidgetsBinding.instance.addPostFrameCallback((_) => _showErrorDialog());
    } finally {
      if (mounted) setState(() => _loading = false);
      _refreshHistory();
    }
  }

  Future<void> _refreshHistory() async {
    final s = widget.settings;
    if (s.mode != 'advanced' || s.currencies.length > 2) return;
    final base = s.currencies[0];
    final target = s.currencies[1];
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
    final src = _chartSourceOverride ?? effectiveChartSource(rawSrc, hasCrypto);
    final manualMode = s.chartFallbackMode != 'auto';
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

    // Automatic fallback mode
    final pool = hasCrypto ? ['coingecko', 'binance', 'kraken', 'yahoo_crypto'] : ['yahoo', 'frankfurter', 'awesome', 'bcb', 'boc'];
    final candidates = [src, ...pool.where((x) => x != src)];
    String? lastErr;
    for (final cand in candidates) {
      if (!getProvider(cand).supportedPeriods.contains(s.chartPeriod)) continue;
      try {
        final pts = await fetchHistory(
          source: cand,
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
              _probingChart = false;
              _probeOptions = [];
            });
          }
          return;
        }
      } catch (e) {
        lastErr = e.toString();
      }
    }
    if (mounted) {
      setState(() => _history = []);
      _lastError = ErrorReport(
        code: 'CC-HIST-002',
        summary: tr(s.language, 'chart_error_summary'),
        details: lastErr ?? 'No chart history available for $base->$target',
        source: src,
        currencies: '$base->$target',
      );
      WidgetsBinding.instance.addPostFrameCallback((_) => _showErrorDialog());
    }
  }

  Future<void> _pickCurrency(int index) async {
    final lang = widget.settings.language;
    final cat = isCrypto(widget.settings.currencies[index]) ? 'crypto' : 'fiat';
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
                      return ListTile(
                        leading: Text(cur.flag, style: const TextStyle(fontSize: 22)),
                        title: Text('${cur.code} — ${lang == 'pt_BR' ? cur.namePt : cur.nameEn}'),
                        onTap: () => Navigator.pop(ctx, cur.code),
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
      widget.settings.sourceView = isCrypto(chosen) ? 'crypto' : 'fiat';
      await widget.settings.save();
      _recalculateAll();
      _refreshRates();
    }
  }

  void _showErrorDialog() {
    final err = _lastError;
    if (err == null) return;
    final lang = widget.settings.language;
    final replyCtrl = TextEditingController();
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text('${tr(lang, 'error_title')} (${err.code})'),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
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
          ],
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('OK')),
          FilledButton(
            onPressed: () {
              openMailto(
                subject: '[CoinCalc v0.5.1] ${err.code}: ${err.summary}',
                body: buildErrorEmailBody(err, replyEmail: replyCtrl.text),
              );
              Navigator.pop(ctx);
            },
            child: Text(tr(lang, 'send_report')),
          ),
        ],
      ),
    );
  }

  Future<void> _checkUpdatesStartup() async {
    final res = await checkLatestGitHubRelease('0.5.1');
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

  void _showUpdateAvailablePopup(ReleaseUpdateInfo res) {
    final lang = widget.settings.language;
    final summary = res.summary.isNotEmpty ? res.summary : tr(lang, 'update_summary_fallback');
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text(tr(lang, 'update_popup_title')),
        content: Text('${tr(lang, 'update_popup_body')} v0.5.1 → ${res.latestVersion}\n\n$summary'),
        actions: [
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
    final idx = widget.settings.activeColumn;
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

  @override
  Widget build(BuildContext context) {
    final s = widget.settings;
    final lang = s.language;
    final providerInfo = getProvider(s.source);

    return CallbackShortcuts(
      bindings: {
        const SingleActivator(LogicalKeyboardKey.keyR, control: true): _refreshRates,
        const SingleActivator(LogicalKeyboardKey.keyG, control: true): () {
          s.mode = s.mode == 'simple' ? 'advanced' : 'simple';
          s.save();
          setState(() {});
          _refreshHistory();
        },
        const SingleActivator(LogicalKeyboardKey.keyH, control: true): () {
          setState(() => _showHelpDrawer = !_showHelpDrawer);
        },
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
            title: Container(
              padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
              decoration: BoxDecoration(
                color: Theme.of(context).colorScheme.surfaceContainerHighest,
                borderRadius: BorderRadius.circular(12),
                border: Border.all(color: Theme.of(context).dividerColor),
              ),
              child: Row(
                mainAxisSize: MainAxisSize.min,
                children: [
                  SegmentedButton<String>(
                  showSelectedIcon: false,
                  segments: [
                    ButtonSegment(value: 'fiat', label: Text(tr(lang, 'cat_fiat'))),
                    ButtonSegment(value: 'crypto', label: Text(tr(lang, 'cat_crypto'))),
                  ],
                  selected: {s.sourceView},
                  onSelectionChanged: (sel) {
                    s.sourceView = sel.first;
                    s.save();
                    setState(() {});
                  },
                ),
                const SizedBox(width: 8),
                DropdownButtonHideUnderline(
                  child: s.sourceView == 'crypto'
                      ? DropdownButton<String>(
                          value: s.cryptoSource,
                          items: kCryptoProviders
                              .map((p) => DropdownMenuItem(value: p.id, child: Text(p.name)))
                              .toList(),
                          onChanged: (v) {
                            if (v != null) {
                              _chartSourceOverride = null;
                              s.cryptoSource = v;
                              s.save();
                              _refreshRates();
                            }
                          },
                        )
                      : DropdownButton<String>(
                          value: s.source,
                          items: kProviders
                              .map((p) => DropdownMenuItem(value: p.id, child: Text(p.name)))
                              .toList(),
                          onChanged: (v) {
                            if (v != null) {
                              _chartSourceOverride = null;
                              s.source = v;
                              s.save();
                              _loadCacheAndRefresh();
                            }
                          },
                        ),
                ),
              ],
            ),
            ),
            actions: [
              if (providerInfo.supportsTaxOption)
                Row(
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
                        _recalculateAll();
                        _refreshRates();
                      },
                    ),
                    Text(tr(lang, 'with_tax'), style: Theme.of(context).textTheme.bodySmall),
                  ],
                ),
              IconButton(icon: const Icon(Icons.refresh), tooltip: _isDesktopPlatform ? '${tr(lang, 'refresh')} (Ctrl+R)' : tr(lang, 'refresh'), onPressed: _refreshRates),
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
                },
              ),
              IconButton(
                icon: Icon(_showHelpDrawer ? Icons.help : Icons.help_outline),
                tooltip: _isDesktopPlatform ? '${tr(lang, 'help_tooltip')} (Ctrl+H)' : tr(lang, 'help_tooltip'),
                onPressed: () => setState(() => _showHelpDrawer = !_showHelpDrawer),
              ),
              IconButton(
                icon: const Icon(Icons.settings),
                tooltip: _isDesktopPlatform ? '${tr(lang, 'settings')} (Ctrl+, / Ctrl+S)' : tr(lang, 'settings'),
                onPressed: () async {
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
                },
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
                final isWide = constraints.maxWidth >= 720;
                return SingleChildScrollView(
                  padding: const EdgeInsets.all(14),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      if (_showHelpDrawer)
                        Card(
                          margin: const EdgeInsets.only(bottom: 12),
                          child: Padding(
                            padding: const EdgeInsets.all(14),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.stretch,
                              children: [
                                Text(tr(lang, 'shortcuts'), style: Theme.of(context).textTheme.titleMedium),
                                const SizedBox(height: 8),
                                for (final row in [
                                  (tr(lang, 'shortcut_refresh'), 'Ctrl+R'),
                                  (tr(lang, 'shortcut_mode'), 'Ctrl+G'),
                                  (tr(lang, 'shortcut_help'), 'Ctrl+H'),
                                  (tr(lang, 'shortcut_keypad'), 'Ctrl+T'),
                                  (tr(lang, 'shortcut_zoom'), 'Ctrl + Scroll / Ctrl+0'),
                                  (tr(lang, 'shortcut_settings'), 'Ctrl+, / Ctrl+S'),
                                ])
                                  Padding(
                                    padding: const EdgeInsets.symmetric(vertical: 3),
                                    child: Row(
                                      children: [
                                        Expanded(child: Text(row.$1)),
                                        Text(
                                          row.$2,
                                          style: TextStyle(
                                            fontFamily: 'monospace',
                                            color: Theme.of(context).colorScheme.onSurfaceVariant,
                                          ),
                                        ),
                                      ],
                                    ),
                                  ),
                              ],
                            ),
                          ),
                        ),
                      isWide ? _buildWideColumns() : _buildMobileColumns(inlineKeypad: _isMobilePlatform && s.mobileInputMode == 'calculator'),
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
                          if (_lastError != null)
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
      children.add(Expanded(child: _buildCurrencyCard(i)));
      if (i < s.currencies.length - 1) {
        children.add(
          IconButton(
            icon: const Icon(Icons.swap_horiz),
            onPressed: () => _swapAdjacent(i),
          ),
        );
      }
    }
    if (s.currencies.length < 4) {
      children.add(
        IconButton.filledTonal(
          icon: const Icon(Icons.add),
          onPressed: _addColumn,
        ),
      );
    }
    return Row(crossAxisAlignment: CrossAxisAlignment.start, children: children);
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
    s.currencies.add(next);
    _syncControllers();
    s.save();
    _refreshRates();
  }

  String _formatCurrencyButtonText(CurrencyInfo cur, String lang, String mode) {
    final name = lang == 'pt_BR' ? cur.namePt : cur.nameEn;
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

    s.activeColumn = left;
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
            : BorderSide.none,
      ),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            Row(
              children: [
                SegmentedButton<String>(
                  showSelectedIcon: false,
                  segments: [
                    ButtonSegment(value: 'fiat', label: Text(tr(s.language, 'cat_fiat'))),
                    ButtonSegment(value: 'crypto', label: Text(tr(s.language, 'cat_crypto'))),
                  ],
                  selected: {isCrypto(s.currencies[idx]) ? 'crypto' : 'fiat'},
                  onSelectionChanged: (sel) {
                    final cat = sel.first;
                    final curIsCrypto = isCrypto(s.currencies[idx]);
                    if ((cat == 'crypto') != curIsCrypto) {
                      s.currencies[idx] = cat == 'crypto' ? 'BTC' : 'USD';
                      s.columnScales.remove('$idx');
                      s.sourceView = cat;
                      if (s.mode == 'advanced' && s.currencies.length == 2 && s.currencies[0] == s.currencies[1]) {
                        s.mode = 'simple';
                      }
                      s.save();
                      _recalculateAll();
                      _refreshRates();
                    }
                  },
                ),
                const Spacer(),
                if (s.currencies.length > 2)
                  IconButton(
                    icon: const Icon(Icons.close, size: 18),
                    onPressed: () {
                      s.currencies.removeAt(idx);
                      if (s.activeColumn >= s.currencies.length) s.activeColumn = 0;
                      _syncControllers();
                      s.save();
                      _recalculateAll();
                    },
                  ),
              ],
            ),
            Row(
              children: [
                Expanded(
                  child: Align(
                    alignment: Alignment.centerLeft,
                    child: OutlinedButton.icon(
                      onPressed: () => _pickCurrency(idx),
                      style: OutlinedButton.styleFrom(
                        side: BorderSide(
                          color: Theme.of(context).colorScheme.outline.withValues(alpha: 0.78),
                          width: 1.3,
                        ),
                        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(10)),
                        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
                      ),
                      icon: Text(cur.flag, style: const TextStyle(fontSize: 19)),
                      label: Text(
                        _formatCurrencyButtonText(cur, s.language, s.currencyDisplayMode),
                        overflow: TextOverflow.ellipsis,
                        maxLines: 1,
                        style: const TextStyle(fontWeight: FontWeight.bold),
                      ),
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: 6),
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
                    s.save();
                    _recalculateAll();
                  },
                ),
              ),
            TextField(
              controller: _controllers[idx],
              focusNode: idx < _focusNodes.length ? _focusNodes[idx] : null,
              readOnly: _isMobilePlatform && s.mobileInputMode == 'calculator',
              showCursor: true,
              keyboardType: (_isMobilePlatform && s.mobileInputMode == 'keyboard')
                  ? TextInputType.visiblePassword
                  : const TextInputType.numberWithOptions(decimal: true),
              style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold),
              decoration: InputDecoration(
                border: const OutlineInputBorder(),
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
                s.activeColumn = idx;
                s.lastAmount = val;
                s.save();
                _recalculateAll();
              },
            ),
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
            if (s.source == 'wise' && s.wiseWithTax && idx != s.activeColumn && _wiseFees.containsKey(s.currencies[idx]) && s.currencies[s.activeColumn] == _baseCurrency)
              Builder(builder: (_) {
                final wf = _wiseFees[s.currencies[idx]]!;
                final activeCode = s.currencies[s.activeColumn];
                final activeAmt = (MathEvaluator.evaluate(_controllers[s.activeColumn].text) ?? 0.0) *
                    getScaleFactor(activeCode, s.columnScales['${s.activeColumn}']);
                final feeVal = (wf.send == activeAmt && wf.fee > 0) ? wf.fee : (activeAmt * (wf.feePct / 100.0));
                if (feeVal <= 0 && wf.feePct <= 0) return const SizedBox.shrink();
                final sym = getCurrency(activeCode).symbol;
                return Padding(
                  padding: const EdgeInsets.only(bottom: 4),
                  child: Text(
                    '${tr(s.language, 'fee_info')}: -$sym${feeVal.toStringAsFixed(2)} (-${wf.feePct.toStringAsFixed(2)}%)',
                    style: TextStyle(fontSize: 12, color: Theme.of(context).colorScheme.primary),
                  ),
                );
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
                    if (unitRate == null) return const SizedBox.shrink();
                    return Text(
                      '1 ${cur.code} = ${MathEvaluator.formatAmount(unitRate, s.decimals)} $otherCode',
                      overflow: TextOverflow.ellipsis,
                      style: Theme.of(context).textTheme.bodySmall,
                    );
                  }),
                ),
                IconButton(
                  icon: const Icon(Icons.copy, size: 18),
                  tooltip: tr(s.language, 'copy_value'),
                  onPressed: () {
                    Clipboard.setData(ClipboardData(text: _controllers[idx].text));
                    ScaffoldMessenger.of(context).showSnackBar(
                      SnackBar(content: Text(tr(s.language, 'copied')), duration: const Duration(seconds: 1)),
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
                    final summary = '$srcVal $activeCode = $tgtVal ${cur.code} (${getProvider(isCrypto(cur.code) ? s.cryptoSource : s.source).name})';
                    Clipboard.setData(ClipboardData(text: summary));
                    ScaffoldMessenger.of(context).showSnackBar(
                      SnackBar(content: Text(tr(s.language, 'copied')), duration: const Duration(seconds: 1)),
                    );
                  },
                ),
              ],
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
            GridView.count(
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              crossAxisCount: 4,
              childAspectRatio: 2.2,
              mainAxisSpacing: 6,
              crossAxisSpacing: 6,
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
                  items: const ['hour', 'day', 'week', '15d', 'month', '3m', '6m', 'year', 'decade', '15y', '20y', '30y', 'custom'].map((p) {
                    final ok = info.supportedPeriods.contains(p);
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
                          if (v != null && info.supportedPeriods.contains(v)) {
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
            else if (!info.supportedPeriods.contains(s.chartPeriod) || _history.length < 2)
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
                            color: Theme.of(context).colorScheme.primary,
                            barWidth: 2.5,
                            belowBarData: BarAreaData(
                              show: true,
                              color: Theme.of(context).colorScheme.primary.withValues(alpha: 0.18),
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
          ],
        ),
      ),
    );
  }
}
