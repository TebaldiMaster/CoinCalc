import 'package:fl_chart/fl_chart.dart';
import 'package:flutter/gestures.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import '../models/currency.dart';
import '../services/calculator.dart';
import '../services/i18n.dart';
import '../services/logger.dart';
import '../services/providers.dart';
import '../services/settings_service.dart';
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
  Map<String, double> _rates = {};
  Map<String, WiseFeeInfo> _wiseFees = {};
  String _baseCurrency = 'USD';
  String _updatedAt = '';
  bool _loading = false;
  bool _offline = false;
  ErrorReport? _lastError;
  List<HistoryPoint> _history = [];

  @override
  void initState() {
    super.initState();
    _syncControllers();
    _loadCacheAndRefresh();
  }

  void _syncControllers() {
    while (_controllers.length < widget.settings.currencies.length) {
      _controllers.add(TextEditingController());
    }
    while (_controllers.length > widget.settings.currencies.length) {
      _controllers.removeLast().dispose();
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
      final missing = s.currencies.where((c) => !res.rates.containsKey(c)).toList();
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
    final hasCrypto = isCrypto(base) || isCrypto(target);
    final src = hasCrypto ? s.cryptoSource : s.source;
    final candidates = [
      src,
      if (s.autoFallbackSource)
        ...(hasCrypto ? ['coingecko', 'binance', 'yahoo_crypto'] : ['yahoo', 'frankfurter', 'awesome']).where((x) => x != src),
    ];
    String? lastErr;
    for (final cand in candidates) {
      try {
        final pts = await fetchHistory(source: cand, base: base, target: target, period: s.chartPeriod);
        if (pts.length >= 2) {
          if (mounted) setState(() => _history = pts);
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
                subject: '[CoinCalc v0.4.2] ${err.code}: ${err.summary}',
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
        const SingleActivator(LogicalKeyboardKey.keyM, control: true): () {
          s.mode = s.mode == 'simple' ? 'advanced' : 'simple';
          s.save();
          setState(() {});
          _refreshHistory();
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
              IconButton(icon: const Icon(Icons.refresh), tooltip: tr(lang, 'refresh'), onPressed: _refreshRates),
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
                tooltip: tr(lang, s.mode == 'advanced' ? 'advanced' : 'simple'),
                onPressed: () {
                  s.mode = s.mode == 'simple' ? 'advanced' : 'simple';
                  s.save();
                  setState(() {});
                  _refreshHistory();
                },
              ),
              IconButton(
                icon: const Icon(Icons.settings),
                tooltip: tr(lang, 'settings'),
                onPressed: () async {
                  await Navigator.push(
                    context,
                    MaterialPageRoute(
                      builder: (_) => SettingsScreen(settings: s, onChanged: () {
                        widget.onThemeChanged();
                        _recalculateAll();
                        setState(() {});
                      }),
                    ),
                  );
                },
              ),
            ],
          ),
          body: LayoutBuilder(
            builder: (ctx, constraints) {
              final isWide = constraints.maxWidth >= 720;
              return SingleChildScrollView(
                padding: const EdgeInsets.all(14),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    isWide ? _buildWideColumns() : _buildMobileColumns(),
                    if (s.keypadVisible) _buildKeypad(),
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
                                : (_updatedAt.isNotEmpty ? '${tr(lang, 'last_update')} $_updatedAt' : ''),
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
                        (s.currencies.length >= 2 && (isCrypto(s.currencies[0]) || isCrypto(s.currencies[1])))
                            ? getProvider(s.cryptoSource)
                            : ((s.autoFallbackSource && providerInfo.supportedPeriods.isEmpty)
                                ? getProvider('yahoo')
                                : providerInfo),
                      ),
                  ],
                ),
              );
            },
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

  Widget _buildMobileColumns() {
    final s = widget.settings;
    final children = <Widget>[];
    for (var i = 0; i < s.currencies.length; i++) {
      children.add(_buildCurrencyCard(i));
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

  void _addColumn() {
    final s = widget.settings;
    if (s.currencies.length >= 4) return;
    final next = ['EUR', 'GBP', 'JPY', 'CHF', 'USD', 'BRL'].firstWhere(
      (c) => !s.currencies.contains(c),
      orElse: () => 'EUR',
    );
    s.currencies.add(next);
    _syncControllers();
    s.save();
    _refreshRates();
  }

  void _swapAdjacent(int left) {
    final s = widget.settings;
    final tmp = s.currencies[left];
    s.currencies[left] = s.currencies[left + 1];
    s.currencies[left + 1] = tmp;
    s.save();
    _recalculateAll();
    _refreshHistory();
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
                TextButton.icon(
                  onPressed: () => _pickCurrency(idx),
                  icon: Text(cur.flag, style: const TextStyle(fontSize: 20)),
                  label: Text(cur.code, style: const TextStyle(fontWeight: FontWeight.bold)),
                ),
              ],
            ),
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
              keyboardType: const TextInputType.numberWithOptions(decimal: true),
              style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold),
              decoration: const InputDecoration(border: OutlineInputBorder(), isDense: true),
              onTap: () {
                s.activeColumn = idx;
                setState(() {});
              },
              onChanged: (val) {
                s.activeColumn = idx;
                s.lastAmount = val;
                s.save();
                _recalculateAll();
              },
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
              mainAxisAlignment: MainAxisAlignment.end,
              children: [
                IconButton(
                  icon: const Icon(Icons.copy, size: 18),
                  onPressed: () {
                    Clipboard.setData(ClipboardData(text: _controllers[idx].text));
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
    final keys = ['C', '(', ')', '⌫', '7', '8', '9', '÷', '4', '5', '6', '×', '1', '2', '3', '−', '0', '.', '=', '+'];
    return Card(
      margin: const EdgeInsets.only(top: 10),
      child: Padding(
        padding: const EdgeInsets.all(8),
        child: GridView.count(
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
                  items: ['hour', 'day', 'week', 'month', 'year', 'decade'].map((p) {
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
                            _refreshHistory();
                          }
                        },
                ),
              ],
            ),
            const SizedBox(height: 12),
            if (s.currencies.length > 2)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 28),
                child: Text(tr(lang, 'chart_disabled_multi'), textAlign: TextAlign.center),
              )
            else if (!info.supportedPeriods.contains(s.chartPeriod))
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 28),
                child: Text(tr(lang, 'chart_no_support'), textAlign: TextAlign.center),
              )
            else if (_history.length < 2)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 28),
                child: Text(tr(lang, 'chart_unavailable'), textAlign: TextAlign.center),
              )
            else
              SizedBox(
                height: 200,
                child: LineChart(
                  LineChartData(
                    titlesData: const FlTitlesData(show: false),
                    borderData: FlBorderData(show: false),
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
      ),
    );
  }
}
