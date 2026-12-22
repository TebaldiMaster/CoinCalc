import 'dart:io' show Platform;
import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:url_launcher/url_launcher.dart';
import '../services/catalog.dart';
import '../services/changelog_utils.dart';
import '../services/date_time_format.dart';
import '../services/i18n.dart';
import '../services/logger.dart';
import '../services/payments.dart';
import '../services/providers.dart';
import '../services/settings_service.dart';
import 'markdown_dialog.dart';

const List<int> kBgPresets = [
  0xFFFAFAFA,
  0xFFEEF2F6,
  0xFF18181B,
  0xFF060508,
  0xFF0F172A,
];

const List<int> kAccentPresets = [
  0xFF3584E4,
  0xFF2EC27E,
  0xFF9141AC,
  0xFFE66100,
  0xFFE01B24,
  0xFFD14D72,
  0xFF2190A4,
];

class SettingsScreen extends StatefulWidget {
  final AppSettings settings;
  final VoidCallback onChanged;
  final ReleaseUpdateInfo? pendingUpdate;
  final String autoUpdateError;
  final void Function(ReleaseUpdateInfo)? onTriggerUpdate;

  const SettingsScreen({
    super.key,
    required this.settings,
    required this.onChanged,
    this.pendingUpdate,
    this.autoUpdateError = '',
    this.onTriggerUpdate,
  });

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> with SingleTickerProviderStateMixin {
  late final TabController _tabCtrl;
  final _feedbackCtrl = TextEditingController();
  final _feedbackEmailCtrl = TextEditingController();
  bool _sendingFeedback = false;
  String _updateStatus = '';
  ReleaseUpdateInfo? _pendingUpdate;

  bool get _isDesktop => !kIsWeb && (Platform.isLinux || Platform.isWindows || Platform.isMacOS);

  @override
  void initState() {
    super.initState();
    _tabCtrl = TabController(length: 3, vsync: this);
    _pendingUpdate = widget.pendingUpdate;
  }

  Future<void> _checkGitHubUpdates() async {
    final lang = widget.settings.language;
    const appVer = kAppVersion;
    setState(() => _updateStatus = '...');
    final res = await checkLatestGitHubRelease(appVer);
    if (!mounted) return;
    setState(() {
      if (res.status == 'update_available') {
        _pendingUpdate = res;
        _updateStatus = '${tr(lang, 'updates_available')} ${res.latestVersion}';
      } else if (res.status == 'up_to_date') {
        _pendingUpdate = null;
        _updateStatus = '${tr(lang, 'updates_up_to_date')} (v$appVer)';
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text(_updateStatus)),
        );
      } else {
        _updateStatus = '${tr(lang, 'updates_error')} (${res.errorDetail})';
      }
    });
  }

  @override
  void dispose() {
    _tabCtrl.dispose();
    _feedbackCtrl.dispose();
    _feedbackEmailCtrl.dispose();
    super.dispose();
  }

  Future<void> _pickFreeColor(int initialHex, ValueChanged<int> onPicked) async {
    final lang = widget.settings.language;
    var hsv = HSVColor.fromColor(Color(initialHex));
    final chosen = await showDialog<int>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDlg) {
          final preview = hsv.toColor();
          final hex = preview.toARGB32();
          return AlertDialog(
            title: Text(tr(lang, 'custom_color_wheel')),
            content: SizedBox(
              width: 320,
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Container(
                    height: 44,
                    decoration: BoxDecoration(
                      color: preview,
                      borderRadius: BorderRadius.circular(10),
                      border: Border.all(color: Theme.of(ctx).dividerColor),
                    ),
                    alignment: Alignment.center,
                    child: Text(
                      '#${(hex & 0xFFFFFF).toRadixString(16).padLeft(6, '0').toUpperCase()}',
                      style: TextStyle(
                        fontWeight: FontWeight.bold,
                        color: preview.computeLuminance() > 0.42 ? Colors.black : Colors.white,
                      ),
                    ),
                  ),
                  const SizedBox(height: 12),
                  Slider(
                    min: 0,
                    max: 360,
                    value: hsv.hue,
                    onChanged: (v) => setDlg(() => hsv = hsv.withHue(v)),
                  ),
                  Slider(
                    min: 0,
                    max: 1,
                    value: hsv.saturation,
                    onChanged: (v) => setDlg(() => hsv = hsv.withSaturation(v)),
                  ),
                  Slider(
                    min: 0,
                    max: 1,
                    value: hsv.value,
                    onChanged: (v) => setDlg(() => hsv = hsv.withValue(v)),
                  ),
                ],
              ),
            ),
            actions: [
              TextButton(onPressed: () => Navigator.pop(ctx), child: Text(tr(lang, 'update_cancel'))),
              FilledButton(
                onPressed: () => Navigator.pop(ctx, hsv.toColor().toARGB32()),
                child: const Text('OK'),
              ),
            ],
          );
        },
      ),
    );
    if (chosen != null) onPicked(chosen);
  }

  Future<void> _restoreCatalog() async {
    final s = widget.settings;
    final lang = s.language;
    final copies = await catalog.backups();
    if (!mounted) return;
    String? chosen;
    final confirmed = await showDialog<String>(
      context: context,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setDlg) => AlertDialog(
          title: Text(tr(lang, 'catalog_restore_title')),
          content: SizedBox(
            width: 420,
            child: SingleChildScrollView(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(tr(lang, copies.isEmpty ? 'catalog_no_copy' : 'catalog_restore_body')),
                  RadioGroup<String>(
                    groupValue: chosen,
                    onChanged: (v) => setDlg(() => chosen = v),
                    child: Column(
                      children: [
                        for (final c in copies)
                          RadioListTile<String>(
                            contentPadding: EdgeInsets.zero,
                            value: c.digest,
                            title: Text(
                                '${tr(lang, c.fromApp ? 'catalog_from_app' : 'catalog_from_download')} · ${c.version}'),
                            subtitle: Text(formatAppDateTime(c.date, lang, s.dateFormat, s.timeFormat)),
                          ),
                      ],
                    ),
                  ),
                ],
              ),
            ),
          ),
          actions: [
            TextButton(
              onPressed: () => Navigator.pop(ctx),
              child: Text(copies.isEmpty ? 'OK' : tr(lang, 'update_cancel')),
            ),
            if (copies.isNotEmpty)
              FilledButton(
                onPressed: chosen == null ? null : () => Navigator.pop(ctx, chosen),
                child: Text(tr(lang, 'catalog_restore')),
              ),
          ],
        ),
      ),
    );
    if (confirmed == null) return;
    var restored = false;
    try {
      restored = await catalog.restore(confirmed);
    } catch (e) {
      await SessionLogger.log('CATALOG_ERR', e.toString());
    }
    if (!mounted) return;
    if (restored) widget.onChanged();
    setState(() {});
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text(tr(lang, restored ? 'catalog_restored' : 'catalog_restore_failed'))),
    );
  }

  Future<void> _save() async {
    SessionLogger.setFormat(widget.settings.language, widget.settings.timeFormat);
    await widget.settings.save();
    widget.onChanged();
    setState(() {});
  }

  /// The menu has its own line, because the options are long for a narrow screen.
  Widget _menu(String title, String prefix, List<String> values, String current, void Function(String) choose,
      [String? help]) {
    final lang = widget.settings.language;
    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 8),
      child: DropdownButtonFormField<String>(
        key: ValueKey('$title/$current'),
        initialValue: current,
        isExpanded: true,
        decoration: InputDecoration(
            labelText: tr(lang, title), helperText: help == null ? null : tr(lang, help), helperMaxLines: 4),
        items: [
          for (final v in values) DropdownMenuItem(value: v, child: Text(tr(lang, '${prefix}_$v'), softWrap: true)),
        ],
        onChanged: (v) {
          if (v == null) return;
          choose(v);
          _save();
        },
      ),
    );
  }

  Widget _count(String title, String help, int value, int max, void Function(int) change) {
    final lang = widget.settings.language;
    Widget button(IconData icon, String sign, int next) => IconButton(
          tooltip: '${tr(lang, title)} $sign',
          icon: Icon(icon),
          onPressed: next < 0 || next > max
              ? null
              : () {
                  change(next);
                  _save();
                },
        );
    return ListTile(
      title: Text(tr(lang, title)),
      subtitle: Text(tr(lang, help)),
      trailing: Row(mainAxisSize: MainAxisSize.min, children: [
        button(Icons.remove, '−', value - 1),
        Text('$value'),
        button(Icons.add, '+', value + 1),
      ]),
    );
  }

  Widget _globalPreference(String key) {
    final saved = widget.settings.cardPrefs;
    return _menu('card_$key', 'card_$key', cardPreferences[key]!, preference(saved, key).$1,
        (v) => setPreference(saved, '', key, v), 'card_prefs_sub');
  }

  Widget _reset(VoidCallback reset) => Align(
        alignment: AlignmentDirectional.centerEnd,
        child: TextButton(
          onPressed: () {
            reset();
            _save();
          },
          child: Text(tr(widget.settings.language, 'prefs_reset')),
        ),
      );

  @override
  Widget build(BuildContext context) {
    final s = widget.settings;
    final lang = s.language;

    return Scaffold(
      appBar: AppBar(
        title: Text(tr(lang, 'settings')),
        bottom: TabBar(
          controller: _tabCtrl,
          tabs: [
            Tab(icon: const Icon(Icons.tune), text: tr(lang, 'general')),
            Tab(icon: const Icon(Icons.palette_outlined), text: tr(lang, 'appearance')),
            Tab(icon: const Icon(Icons.help_outline), text: tr(lang, 'help')),
          ],
        ),
      ),
      body: TabBarView(
        controller: _tabCtrl,
        children: [
          // Tab 1: General
          ListView(
            padding: const EdgeInsets.all(16),
            children: [
              Text(tr(lang, 'group_app_behavior'), style: Theme.of(context).textTheme.titleSmall),
              const SizedBox(height: 6),
              Card(
                child: Column(
                  children: [
                    if (!kIsWeb && (Platform.isAndroid || Platform.isIOS))
                      ListTile(
                        title: Text(tr(lang, 'calc_behavior')),
                        trailing: DropdownButton<String>(
                          value: s.mobileInputMode,
                          items: [
                            DropdownMenuItem(value: 'calculator', child: Text(tr(lang, 'mobile_input_calculator'))),
                            DropdownMenuItem(value: 'keyboard', child: Text(tr(lang, 'mobile_input_keyboard'))),
                          ],
                          onChanged: (v) {
                            if (v != null) {
                              s.mobileInputMode = v;
                              _save();
                            }
                          },
                        ),
                      )
                    else
                      ListTile(
                        title: Text(tr(lang, 'calc_behavior')),
                        subtitle: Text(tr(lang, 'desktop_calc_sub')),
                        trailing: DropdownButton<String>(
                          value: s.desktopCalcBehavior,
                          items: [
                            DropdownMenuItem(value: 'manual', child: Text(tr(lang, 'calc_behavior_manual'))),
                            DropdownMenuItem(value: 'auto', child: Text(tr(lang, 'calc_behavior_auto'))),
                          ],
                          onChanged: (v) {
                            if (v != null) {
                              s.desktopCalcBehavior = v;
                              _save();
                            }
                          },
                        ),
                      ),
                    ExpansionTile(title: Text(tr(lang, 'prefs_quotes')), children: [
                      _menu('card_update', 'card_update', cardPreferences['update']!, s.rateUpdate, (v) => s.rateUpdate = v),
                      _count('quote_days', 'business_days_sub', s.quoteDays, 30, (v) => s.quoteDays = v),
                      _globalPreference('fallback'),
                      _menu('wise_share', 'wise_share', const ['tax', 'ask', 'never'], s.wiseShare, (v) {
                        s.wiseShare = v;
                        s.wiseConsent = null;
                      }, 'wise_share_sub'),
                      _reset(() {
                        final initial = AppSettings();
                        s.rateUpdate = initial.rateUpdate;
                        s.quoteDays = initial.quoteDays;
                        s.wiseShare = initial.wiseShare;
                        setPreference(s.cardPrefs, '', 'fallback', '');
                      }),
                    ]),
                    ExpansionTile(title: Text(tr(lang, 'prefs_tariffs')), children: [
                      _globalPreference('update'),
                      _count('tariff_days', 'business_days_sub', s.tariffToleranceDays, 30, (v) => s.tariffToleranceDays = v),
                      _count('catalog_backups', 'catalog_backups_sub', s.catalogBackups, 10, (v) => s.catalogBackups = v),
                      ListTile(
                        title: Text(tr(lang, 'catalog_title')),
                        subtitle: Text('${tr(lang, 'catalog_in_use')}: ${catalog.version}'),
                        trailing: OutlinedButton(onPressed: _restoreCatalog, child: Text(tr(lang, 'catalog_restore'))),
                      ),
                      _reset(() {
                        final initial = AppSettings();
                        s.tariffToleranceDays = initial.tariffToleranceDays;
                        s.catalogBackups = initial.catalogBackups;
                        setPreference(s.cardPrefs, '', 'update', '');
                      }),
                    ]),
                  ],
                ),
              ),
              const SizedBox(height: 14),
              Text(tr(lang, 'group_sources_charts'), style: Theme.of(context).textTheme.titleSmall),
              const SizedBox(height: 6),
              Card(
                child: Column(
                  children: [
                    ListTile(
                      title: Text(tr(lang, 'auto_fallback')),
                      trailing: DropdownButton<bool>(
                        value: s.autoFallbackSource,
                        items: [
                          DropdownMenuItem(value: false, child: Text(tr(lang, 'chart_fallback_manual'))),
                          DropdownMenuItem(value: true, child: Text(tr(lang, 'chart_fallback_auto'))),
                        ],
                        onChanged: (v) {
                          if (v != null) {
                            s.autoFallbackSource = v;
                            _save();
                          }
                        },
                      ),
                    ),
                    const Divider(height: 1),
                    ListTile(
                      title: Text(tr(lang, 'chart_fallback_mode')),
                      trailing: DropdownButton<String>(
                        value: s.chartFallbackMode,
                        items: [
                          DropdownMenuItem(value: 'manual', child: Text(tr(lang, 'chart_fallback_manual'))),
                          DropdownMenuItem(value: 'auto', child: Text(tr(lang, 'chart_fallback_auto'))),
                        ],
                        onChanged: (v) {
                          if (v != null) {
                            s.chartFallbackMode = v;
                            _save();
                          }
                        },
                      ),
                    ),
                    const Divider(height: 1),
                    ListTile(
                      title: Text(tr(lang, 'chart_sync_source')),
                      trailing: DropdownButton<String>(
                        value: s.chartSourceSync,
                        items: [
                          DropdownMenuItem(value: 'auto', child: Text(tr(lang, 'chart_fallback_auto'))),
                          DropdownMenuItem(value: 'manual', child: Text(tr(lang, 'chart_fallback_manual'))),
                        ],
                        onChanged: (v) {
                          if (v != null) {
                            s.chartSourceSync = v;
                            if (v == 'auto') s.chartSource = '';
                            _save();
                          }
                        },
                      ),
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 14),
              Text(tr(lang, 'group_updates_diag'), style: Theme.of(context).textTheme.titleSmall),
              const SizedBox(height: 6),
              Card(
                child: Column(
                  children: [
                    SwitchListTile(
                      title: Text(tr(lang, 'auto_check_updates')),
                      value: s.autoCheckUpdates,
                      onChanged: (v) {
                        s.autoCheckUpdates = v;
                        _save();
                      },
                    ),
                    const Divider(height: 1),
                    SwitchListTile(
                      title: Text(tr(lang, 'auto_update')),
                      value: s.autoUpdate,
                      onChanged: s.autoCheckUpdates
                          ? (v) {
                              s.autoUpdate = v;
                              _save();
                            }
                          : null,
                    ),
                    const Divider(height: 1),
                    SwitchListTile(
                      title: Text(tr(lang, 'persist_logs')),
                      value: s.persistLogs,
                      onChanged: (v) {
                        s.persistLogs = v;
                        SessionLogger.persistLogs = v;
                        SessionLogger.deleteAfter7Days = s.deleteLogsAfter7Days;
                        if (v && s.deleteLogsAfter7Days) {
                          SessionLogger.pruneOldEntries();
                        }
                        _save();
                      },
                    ),
                    const Divider(height: 1),
                    SwitchListTile(
                      title: Text(tr(lang, 'delete_logs_7d')),
                      subtitle: Text(tr(lang, 'delete_logs_7d_sub')),
                      value: s.deleteLogsAfter7Days,
                      onChanged: s.persistLogs
                          ? (v) {
                              s.deleteLogsAfter7Days = v;
                              SessionLogger.deleteAfter7Days = v;
                              if (v) SessionLogger.pruneOldEntries();
                              _save();
                            }
                          : null,
                    ),
                  ],
                ),
              ),
            ],
          ),

          // Tab 2: Appearance
          ListView(
            padding: const EdgeInsets.all(16),
            children: [
              Text(tr(lang, 'group_display_behavior'), style: Theme.of(context).textTheme.titleSmall),
              const SizedBox(height: 6),
              Card(
                child: Column(
                  children: [
                    ListTile(
                      title: Text(tr(lang, 'language')),
                      trailing: DropdownButton<String>(
                        value: s.language,
                        items: kLanguages
                            .map((e) => DropdownMenuItem(value: e.key, child: Text(e.value)))
                            .toList(),
                        onChanged: (v) {
                          if (v != null) {
                            s.language = v;
                            _save();
                          }
                        },
                      ),
                    ),
                    const Divider(height: 1),
                    ListTile(
                      title: Text(tr(lang, 'date_format')),
                      trailing: DropdownButton<String>(
                        value: s.dateFormat,
                        items: [
                          DropdownMenuItem(value: 'auto', child: Text(tr(lang, 'date_format_auto'))),
                          DropdownMenuItem(value: 'eu', child: Text(tr(lang, 'date_format_eu'))),
                          DropdownMenuItem(value: 'us', child: Text(tr(lang, 'date_format_us'))),
                        ],
                        onChanged: (v) {
                          if (v != null) {
                            s.dateFormat = v;
                            _save();
                          }
                        },
                      ),
                    ),
                    const Divider(height: 1),
                    ListTile(
                      title: Text(tr(lang, 'time_format')),
                      trailing: DropdownButton<String>(
                        value: s.timeFormat,
                        items: [
                          DropdownMenuItem(value: 'auto', child: Text(tr(lang, 'time_format_auto'))),
                          DropdownMenuItem(value: '24h', child: Text(tr(lang, 'time_format_24h'))),
                          DropdownMenuItem(value: '12h', child: Text(tr(lang, 'time_format_12h'))),
                        ],
                        onChanged: (v) {
                          if (v != null) {
                            s.timeFormat = v;
                            _save();
                          }
                        },
                      ),
                    ),
                    const Divider(height: 1),
                    ListTile(
                      title: Text(tr(lang, 'mode')),
                      trailing: DropdownButton<String>(
                        value: s.mode,
                        items: [
                          DropdownMenuItem(value: 'simple', child: Text(tr(lang, 'simple'))),
                          DropdownMenuItem(value: 'advanced', child: Text(tr(lang, 'advanced'))),
                        ],
                        onChanged: (v) {
                          if (v != null) {
                            s.mode = v;
                            _save();
                          }
                        },
                      ),
                    ),
                    const Divider(height: 1),
                    ListTile(
                      title: Text(tr(lang, 'currency_display')),
                      trailing: DropdownButton<String>(
                        value: s.currencyDisplayMode,
                        items: [
                          DropdownMenuItem(value: 'code', child: Text(tr(lang, 'display_code_only'))),
                          DropdownMenuItem(value: 'code_name', child: Text(tr(lang, 'display_code_name'))),
                          DropdownMenuItem(value: 'name', child: Text(tr(lang, 'display_name_only'))),
                        ],
                        onChanged: (v) {
                          if (v != null) {
                            s.currencyDisplayMode = v;
                            _save();
                          }
                        },
                      ),
                    ),
                    const Divider(height: 1),
                    ListTile(
                      title: Text(tr(lang, 'decimals')),
                      subtitle: Text('${s.decimals} (2–10)'),
                      trailing: SizedBox(
                        width: 180,
                        child: Slider(
                          min: 2,
                          max: 10,
                          divisions: 8,
                          value: s.decimals.toDouble(),
                          onChanged: (v) {
                            s.decimals = v.round();
                            _save();
                          },
                        ),
                      ),
                    ),
                    const Divider(height: 1),
                    ListTile(
                      title: Text(tr(lang, 'zoom')),
                      subtitle: Text('${s.zoomPercent}%'),
                      trailing: SizedBox(
                        width: 180,
                        child: Slider(
                          min: 75,
                          max: 150,
                          divisions: 15,
                          value: s.zoomPercent.toDouble(),
                          onChanged: (v) {
                            s.zoomPercent = v.round();
                            _save();
                          },
                        ),
                      ),
                    ),
                    if (_isDesktop) ...[
                      const Divider(height: 1),
                      SwitchListTile(
                        title: Text(tr(lang, 'settings_show_desktop_shortcut')),
                        value: s.showDesktopShortcutBtn,
                        onChanged: (v) {
                          s.showDesktopShortcutBtn = v;
                          _save();
                        },
                      ),
                    ],
                  ],
                ),
              ),
              const SizedBox(height: 14),
              Text(tr(lang, 'group_colors_themes'), style: Theme.of(context).textTheme.titleSmall),
              const SizedBox(height: 6),
              Card(
                child: Column(
                  children: [
                    ListTile(
                      title: Text(tr(lang, 'theme')),
                      trailing: DropdownButton<String>(
                        value: s.theme,
                        items: [
                          DropdownMenuItem(value: 'system', child: Text(tr(lang, 'theme_system'))),
                          DropdownMenuItem(value: 'light', child: Text(tr(lang, 'theme_light'))),
                          DropdownMenuItem(value: 'dark', child: Text(tr(lang, 'theme_dark'))),
                        ],
                        onChanged: (v) {
                          if (v != null) {
                            s.theme = v;
                            _save();
                          }
                        },
                      ),
                    ),
                    const Divider(height: 1),
                    Padding(
                      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(tr(lang, 'accent_color'), style: Theme.of(context).textTheme.titleMedium),
                          const SizedBox(height: 10),
                          Wrap(
                            spacing: 10,
                            runSpacing: 8,
                            children: [
                              ...kAccentPresets.map((hex) {
                                final selected = s.accentColor == hex;
                                return GestureDetector(
                                  onTap: () {
                                    s.accentColor = hex;
                                    _save();
                                  },
                                  child: CircleAvatar(
                                    radius: 16,
                                    backgroundColor: Color(hex),
                                    child: selected ? const Icon(Icons.check, color: Colors.white, size: 18) : null,
                                  ),
                                );
                              }),
                              ActionChip(
                                avatar: const Icon(Icons.colorize, size: 16),
                                label: Text(tr(lang, 'font_custom')),
                                onPressed: () => _pickFreeColor(s.accentColor, (c) {
                                  s.accentColor = c;
                                  _save();
                                }),
                              ),
                            ],
                          ),
                        ],
                      ),
                    ),
                    const Divider(height: 1),
                    ListTile(
                      title: Text(tr(lang, 'font_color')),
                      trailing: DropdownButton<String>(
                        value: s.fontColorMode,
                        items: [
                          DropdownMenuItem(value: 'auto', child: Text(tr(lang, 'font_auto'))),
                          DropdownMenuItem(value: 'custom', child: Text(tr(lang, 'font_custom'))),
                        ],
                        onChanged: (v) {
                          if (v != null) {
                            s.fontColorMode = v;
                            _save();
                          }
                        },
                      ),
                    ),
                    if (s.fontColorMode == 'custom')
                      Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
                        child: Wrap(
                          spacing: 10,
                          runSpacing: 8,
                          children: [
                            for (final hex in const [0xFF242424, 0xFFF8FAFC, 0xFF3584E4, 0xFF2EC27E, 0xFFE66100])
                              GestureDetector(
                                onTap: () {
                                  s.fontColor = hex;
                                  _save();
                                },
                                child: CircleAvatar(
                                  radius: 16,
                                  backgroundColor: Color(hex),
                                  child: s.fontColor == hex
                                      ? Icon(
                                          Icons.check,
                                          color: Color(hex).computeLuminance() > 0.4 ? Colors.black : Colors.white,
                                          size: 18,
                                        )
                                      : null,
                                ),
                              ),
                            ActionChip(
                              avatar: const Icon(Icons.colorize, size: 16),
                              label: Text(tr(lang, 'custom_color_wheel')),
                              onPressed: () => _pickFreeColor(s.fontColor, (c) {
                                s.fontColor = c;
                                _save();
                              }),
                            ),
                          ],
                        ),
                      ),
                    const Divider(height: 1),
                    ListTile(
                      title: Text(tr(lang, 'bg_color')),
                      trailing: DropdownButton<String>(
                        value: s.bgColorMode,
                        items: [
                          DropdownMenuItem(value: 'auto', child: Text(tr(lang, 'bg_auto'))),
                          DropdownMenuItem(value: 'custom', child: Text(tr(lang, 'bg_custom'))),
                        ],
                        onChanged: (v) {
                          if (v != null) {
                            s.bgColorMode = v;
                            _save();
                          }
                        },
                      ),
                    ),
                    if (s.bgColorMode == 'custom')
                      Padding(
                        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
                        child: Wrap(
                          spacing: 10,
                          runSpacing: 8,
                          children: [
                            ...kBgPresets.map((hex) {
                              final selected = s.bgColor == hex;
                              final darkSwatch = Color(hex).computeLuminance() < 0.4;
                              return GestureDetector(
                                onTap: () {
                                  s.bgColor = hex;
                                  _save();
                                },
                                child: CircleAvatar(
                                  radius: 16,
                                  backgroundColor: Color(hex),
                                  child: selected
                                      ? Icon(Icons.check, color: darkSwatch ? Colors.white : Colors.black, size: 18)
                                      : null,
                                ),
                              );
                            }),
                            ActionChip(
                              avatar: const Icon(Icons.colorize, size: 16),
                              label: Text(tr(lang, 'custom_color_wheel')),
                              onPressed: () => _pickFreeColor(s.bgColor, (c) {
                                s.bgColor = c;
                                _save();
                              }),
                            ),
                          ],
                        ),
                      ),
                    const Divider(height: 1),
                    SwitchListTile(
                      title: Text(tr(lang, 'settings_auto_contrast')),
                      subtitle: Text(tr(lang, 'settings_auto_contrast_sub')),
                      value: s.autoContrast,
                      onChanged: (v) {
                        s.autoContrast = v;
                        _save();
                      },
                    ),
                  ],
                ),
              ),
            ],
          ),

          // Tab 3: Help (About is clickable + all options grouped together)
          ListView(
            padding: const EdgeInsets.all(16),
            children: [
              Card(
                child: Column(
                  children: [
                    ListTile(
                      leading: const Icon(Icons.info_outline),
                      title: Text(tr(lang, 'about')),
                      subtitle: Text('CoinCalc · ${tr(lang, 'about_version')}'),
                      trailing: const Icon(Icons.chevron_right),
                      onTap: () {
                        final currentPlat = kIsWeb
                            ? ''
                            : (Platform.isLinux
                                ? 'linux'
                                : (Platform.isAndroid
                                    ? 'android'
                                    : (Platform.isIOS
                                        ? 'ios'
                                        : (Platform.isMacOS ? 'macos' : (Platform.isWindows ? 'windows' : '')))));
                        final otherPlatforms = const [
                          ('linux', 'Linux'),
                          ('android', 'Android'),
                          ('ios', 'iOS'),
                          ('macos', 'macOS'),
                          ('windows', 'Windows'),
                        ].where((e) => e.$1 != currentPlat).toList();
                        Navigator.of(context).push(
                          MaterialPageRoute(
                            builder: (_) => Scaffold(
                              appBar: AppBar(title: Text(tr(lang, 'about'))),
                              body: ListView(
                                padding: const EdgeInsets.all(20),
                                children: [
                                  Center(
                                    child: Column(
                                      children: [
                                        const Icon(Icons.currency_exchange, size: 64),
                                        const SizedBox(height: 10),
                                        Text('CoinCalc', style: Theme.of(context).textTheme.headlineSmall),
                                        const SizedBox(height: 4),
                                        Text(tr(lang, 'about_version')),
                                        const SizedBox(height: 8),
                                        Row(
                                          mainAxisAlignment: MainAxisAlignment.center,
                                          children: [
                                            Text('${tr(lang, 'about_dev_prefix')} '),
                                            MouseRegion(
                                              cursor: SystemMouseCursors.click,
                                              child: GestureDetector(
                                                onTap: () => launchUrl(Uri.parse('https://github.com/TebaldiMaster'), mode: LaunchMode.externalApplication),
                                                child: Text(
                                                  'Tebaldi',
                                                  style: TextStyle(color: Theme.of(context).colorScheme.primary),
                                                ),
                                              ),
                                            ),
                                          ],
                                        ),
                                        const SizedBox(height: 4),
                                        Text(
                                          tr(lang, 'about_assist'),
                                          style: Theme.of(context).textTheme.bodySmall,
                                          textAlign: TextAlign.center,
                                        ),
                                      ],
                                    ),
                                  ),
                                  const SizedBox(height: 20),
                                  Card(
                                    child: Column(
                                      children: [
                                        ListTile(
                                          title: Text('${tr(lang, 'link_website')}:'),
                                          trailing: Text('tebaldimaster.github.io', style: TextStyle(color: Theme.of(context).colorScheme.primary)),
                                          onTap: () => launchUrl(Uri.parse('https://tebaldimaster.github.io/CoinCalc/'), mode: LaunchMode.externalApplication),
                                        ),
                                        const Divider(height: 1),
                                        ListTile(
                                          title: Text('${tr(lang, 'link_github')}:'),
                                          trailing: Text('TebaldiMaster/CoinCalc', style: TextStyle(color: Theme.of(context).colorScheme.primary)),
                                          onTap: () => launchUrl(Uri.parse('https://github.com/TebaldiMaster/CoinCalc'), mode: LaunchMode.externalApplication),
                                        ),
                                        const Divider(height: 1),
                                        ListTile(
                                          title: Text('${tr(lang, 'link_flathub')}:'),
                                          trailing: Text(tr(lang, 'coming_soon'), style: Theme.of(context).textTheme.bodySmall),
                                        ),
                                        const Divider(height: 1),
                                        ExpansionTile(
                                          title: Text('${tr(lang, 'other_platforms')}:'),
                                          children: otherPlatforms
                                              .map(
                                                (p) => ListTile(
                                                  title: Text(p.$2),
                                                  trailing: Text(tr(lang, 'link_website'), style: TextStyle(color: Theme.of(context).colorScheme.primary)),
                                                  onTap: () => launchUrl(Uri.parse('https://tebaldimaster.github.io/CoinCalc/#downloads'), mode: LaunchMode.externalApplication),
                                                ),
                                              )
                                              .toList(),
                                        ),
                                      ],
                                    ),
                                  ),
                                ],
                              ),
                            ),
                          ),
                        );
                      },
                    ),
                    const Divider(height: 1),
                    ExpansionTile(
                      leading: const Icon(Icons.keyboard),
                      title: Text(tr(lang, 'shortcuts')),
                      children: [
                        ListTile(title: const Text('Ctrl+R'), trailing: Text(tr(lang, 'shortcut_refresh'))),
                        ListTile(title: const Text('Ctrl+G'), trailing: Text(tr(lang, 'shortcut_mode'))),
                        ListTile(title: const Text('Ctrl+H'), trailing: Text(tr(lang, 'shortcut_help'))),
                        ListTile(title: const Text('Ctrl+T'), trailing: Text(tr(lang, 'shortcut_keypad'))),
                        ListTile(title: const Text('Ctrl + Scroll / Ctrl+0'), trailing: Text(tr(lang, 'shortcut_zoom'))),
                        ListTile(title: const Text('Ctrl+, / Ctrl+S'), trailing: Text(tr(lang, 'shortcut_settings'))),
                      ],
                    ),
                    const Divider(height: 1),
                    ExpansionTile(
                      leading: const Icon(Icons.mail_outline),
                      title: Text(tr(lang, 'send_feedback')),
                      children: [
                        Padding(
                          padding: const EdgeInsets.all(12),
                          child: Column(
                            crossAxisAlignment: CrossAxisAlignment.stretch,
                            children: [
                              TextField(
                                controller: _feedbackEmailCtrl,
                                keyboardType: TextInputType.emailAddress,
                                decoration: InputDecoration(
                                  border: const OutlineInputBorder(),
                                  hintText: tr(lang, 'reply_email_hint'),
                                ),
                              ),
                              const SizedBox(height: 8),
                              TextField(
                                controller: _feedbackCtrl,
                                maxLines: 3,
                                decoration: InputDecoration(
                                  border: const OutlineInputBorder(),
                                  hintText: tr(lang, 'feedback_hint'),
                                ),
                              ),
                              const SizedBox(height: 8),
                              Wrap(
                                spacing: 8,
                                runSpacing: 8,
                                alignment: WrapAlignment.end,
                                children: [
                                  OutlinedButton.icon(
                                    icon: const Icon(Icons.open_in_new, size: 16),
                                    label: Text(tr(lang, 'error_open_github_issue')),
                                    onPressed: () {
                                      final msg = _feedbackCtrl.text.trim();
                                      openExternalGithubIssue(
                                        title: '[Feedback] CoinCalc v$kAppVersion',
                                        body: msg.isNotEmpty ? msg : 'Feedback submitted from CoinCalc Settings -> Help.',
                                        labels: 'feedback',
                                      );
                                    },
                                  ),
                                  FilledButton.icon(
                                    icon: const Icon(Icons.send),
                                    label: Text(_sendingFeedback ? tr(lang, 'feedback_sending') : tr(lang, 'send')),
                                    onPressed: _sendingFeedback
                                        ? null
                                        : () async {
                                            final msg = _feedbackCtrl.text.trim();
                                            if (msg.isEmpty) return;
                                            final email = _feedbackEmailCtrl.text.trim();
                                            setState(() => _sendingFeedback = true);
                                            final (ok, _err) = await sendFormspreeReport(
                                              reportType: 'Feedback',
                                              subject: 'CoinCalc Feedback',
                                              messageBody: buildFeedbackReportBody(msg, replyEmail: email),
                                              replyEmail: email,
                                            );
                                            if (!mounted) return;
                                            setState(() => _sendingFeedback = false);
                                            if (ok) {
                                              _feedbackCtrl.clear();
                                              ScaffoldMessenger.of(context).showSnackBar(
                                                SnackBar(content: Text(tr(lang, 'feedback_sent'))),
                                              );
                                            } else {
                                              showDialog(
                                                context: context,
                                                builder: (ctx) => AlertDialog(
                                                  title: Text(tr(lang, 'error_title')),
                                                  content: Text(tr(lang, 'feedback_send_failed_body')),
                                                  actions: [
                                                    TextButton(
                                                      onPressed: () => Navigator.pop(ctx),
                                                      child: Text(tr(lang, 'update_cancel')),
                                                    ),
                                                    FilledButton(
                                                      onPressed: () {
                                                        Navigator.pop(ctx);
                                                        openExternalGithubIssue(
                                                          title: '[Feedback] CoinCalc v$kAppVersion',
                                                          body: msg,
                                                          labels: 'feedback',
                                                        );
                                                      },
                                                      child: Text(tr(lang, 'yes_btn')),
                                                    ),
                                                  ],
                                                ),
                                              );
                                            }
                                          },
                                  ),
                                ],
                              ),
                            ],
                          ),
                        ),
                      ],
                    ),
                    const Divider(height: 1),
                    ListTile(
                      leading: const Icon(Icons.system_update),
                      title: Text(tr(lang, 'check_updates')),
                      subtitle: _updateStatus.isNotEmpty ? Text(_updateStatus) : null,
                      trailing: FilledButton.tonal(
                        onPressed: _checkGitHubUpdates,
                        child: Text(tr(lang, 'check_updates')),
                      ),
                    ),
                    if (_pendingUpdate != null && _pendingUpdate!.status == 'update_available') ...[
                      ListTile(
                        leading: const Icon(Icons.upgrade),
                        title: Text(tr(lang, 'update_invite_title')),
                        subtitle: Text(
                          'v$kAppVersion → ${_pendingUpdate!.latestVersion}'
                          '${widget.autoUpdateError.isNotEmpty ? ' · ${tr(lang, 'update_auto_failed_title')}' : ''}',
                        ),
                        trailing: FilledButton(
                          onPressed: () {
                            final upd = _pendingUpdate!;
                            if (widget.onTriggerUpdate != null) {
                              widget.onTriggerUpdate!(upd);
                            } else if (upd.releaseUrl.isNotEmpty) {
                              launchUrl(Uri.parse(upd.releaseUrl), mode: LaunchMode.externalApplication);
                            }
                          },
                          child: Text(tr(lang, 'update_now')),
                        ),
                      ),
                      ListTile(
                        leading: const Icon(Icons.notes),
                        title: Builder(builder: (_) {
                          final upd = _pendingUpdate!;
                          final bullets = extractShortUpdateBullets(
                            upd.changelogBody.isNotEmpty ? upd.changelogBody : upd.summary,
                            maxItems: 4,
                          );
                          return Text(
                            bullets.isNotEmpty
                                ? bullets.map((b) => '• $b').join('\n')
                                : (upd.summary.isNotEmpty ? upd.summary : tr(lang, 'update_summary_fallback')),
                          );
                        }),
                        trailing: OutlinedButton(
                          onPressed: () async {
                            final upd = _pendingUpdate!;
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
                            var diffMd = extractVersionDiffMarkdown(
                              changelogContent: localCh,
                              installedVersion: kAppVersion,
                              latestVersion: upd.latestVersion,
                              remoteBody: upd.changelogBody,
                            );
                            if (diffMd.isEmpty) {
                              diffMd = upd.summary.isNotEmpty ? upd.summary : tr(lang, 'update_summary_fallback');
                            }
                            if (upd.releaseUrl.isNotEmpty) {
                              diffMd = '$diffMd\n\n[${tr(lang, 'update_open_release')}](${upd.releaseUrl})';
                            }
                            if (!context.mounted) return;
                            showFormattedMarkdownModal(
                              context,
                              title: '${tr(lang, 'update_changelog_title')} (${upd.latestVersion})',
                              markdown: diffMd,
                            );
                          },
                          child: Text(tr(lang, 'update_view_changes')),
                        ),
                      ),
                    ],
                    const Divider(height: 1),
                    ListTile(
                      leading: const Icon(Icons.description_outlined),
                      title: Text(tr(lang, 'license')),
                      subtitle: const Text('MIT License'),
                      trailing: const Icon(Icons.chevron_right),
                      onTap: () async {
                        final text = await rootBundle.loadString('assets/LICENSE');
                        if (!context.mounted) return;
                        showDialog(
                          context: context,
                          builder: (ctx) => AlertDialog(
                            title: Text(tr(lang, 'license')),
                            content: SizedBox(
                              width: 480,
                              child: SingleChildScrollView(child: SelectableText(text)),
                            ),
                            actions: [
                              TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('OK')),
                            ],
                          ),
                        );
                      },
                    ),
                    const Divider(height: 1),
                    ListTile(
                      leading: const Icon(Icons.history),
                      title: Text(tr(lang, 'changelog')),
                      trailing: const Icon(Icons.chevron_right),
                      onTap: () async {
                        final fileMap = {
                          'pt_BR': 'assets/CHANGELOG.pt-BR.md',
                          'es': 'assets/CHANGELOG.es.md',
                          'de': 'assets/CHANGELOG.de.md',
                          'fr': 'assets/CHANGELOG.fr.md',
                          'ja': 'assets/CHANGELOG.ja.md',
                          'en': 'assets/CHANGELOG.md',
                        };
                        final raw = await rootBundle.loadString(fileMap[lang] ?? 'assets/CHANGELOG.md');
                        if (!context.mounted) return;
                        showFormattedMarkdownModal(
                          context,
                          title: tr(lang, 'changelog'),
                          markdown: raw,
                        );
                      },
                    ),
                  ],
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}
