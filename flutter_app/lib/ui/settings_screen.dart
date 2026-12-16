import 'dart:io' show Platform;
import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:url_launcher/url_launcher.dart';
import '../services/i18n.dart';
import '../services/logger.dart';
import '../services/providers.dart';
import '../services/settings_service.dart';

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
  String _updateStatus = '';
  ReleaseUpdateInfo? _pendingUpdate;

  @override
  void initState() {
    super.initState();
    _tabCtrl = TabController(length: 3, vsync: this);
    _pendingUpdate = widget.pendingUpdate;
  }

  Future<void> _checkGitHubUpdates() async {
    final lang = widget.settings.language;
    final appVer = '0.5.1';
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
    super.dispose();
  }

  Future<void> _save() async {
    SessionLogger.setFormat(widget.settings.language, widget.settings.timeFormat);
    await widget.settings.save();
    widget.onChanged();
    setState(() {});
  }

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
                  ],
                ),
              ),
              const SizedBox(height: 14),
              Text(tr(lang, 'group_sources_charts'), style: Theme.of(context).textTheme.titleSmall),
              const SizedBox(height: 6),
              Card(
                child: Column(
                  children: [
                    SwitchListTile(
                      title: Text(tr(lang, 'auto_fallback')),
                      value: s.autoFallbackSource,
                      onChanged: (v) {
                        s.autoFallbackSource = v;
                        _save();
                      },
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
                        _save();
                      },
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
                            children: kAccentPresets.map((hex) {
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
                            }).toList(),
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
                          children: kBgPresets.map((hex) {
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
                          }).toList(),
                        ),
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
                                                onTap: () => launchUrl(Uri.parse('https://github.com/TebaldiMaster')),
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
                                          onTap: () => launchUrl(Uri.parse('https://tebaldimaster.github.io/CoinCalc/')),
                                        ),
                                        const Divider(height: 1),
                                        ListTile(
                                          title: Text('${tr(lang, 'link_github')}:'),
                                          trailing: Text('TebaldiMaster/CoinCalc', style: TextStyle(color: Theme.of(context).colorScheme.primary)),
                                          onTap: () => launchUrl(Uri.parse('https://github.com/TebaldiMaster/CoinCalc')),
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
                                                  onTap: () => launchUrl(Uri.parse('https://tebaldimaster.github.io/CoinCalc/#downloads')),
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
                                controller: _feedbackCtrl,
                                maxLines: 3,
                                decoration: InputDecoration(
                                  border: const OutlineInputBorder(),
                                  hintText: tr(lang, 'feedback_hint'),
                                ),
                              ),
                              const SizedBox(height: 8),
                              FilledButton.icon(
                                icon: const Icon(Icons.send),
                                label: Text(tr(lang, 'send')),
                                onPressed: () {
                                  final msg = _feedbackCtrl.text.trim();
                                  if (msg.isNotEmpty) {
                                    openMailto(subject: '[CoinCalc v0.5.1] Feedback', body: msg);
                                  }
                                },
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
                          'v0.5.1 → ${_pendingUpdate!.latestVersion}'
                          '${widget.autoUpdateError.isNotEmpty ? ' · ${tr(lang, 'update_auto_failed_title')}' : ''}',
                        ),
                        trailing: FilledButton(
                          onPressed: () {
                            final upd = _pendingUpdate!;
                            if (widget.onTriggerUpdate != null) {
                              widget.onTriggerUpdate!(upd);
                            } else if (upd.releaseUrl.isNotEmpty) {
                              launchUrl(Uri.parse(upd.releaseUrl));
                            }
                          },
                          child: Text(tr(lang, 'update_now')),
                        ),
                      ),
                      ListTile(
                        leading: const Icon(Icons.notes),
                        title: Text(
                          _pendingUpdate!.summary.isNotEmpty
                              ? _pendingUpdate!.summary
                              : tr(lang, 'update_summary_fallback'),
                        ),
                        trailing: OutlinedButton(
                          onPressed: () {
                            final upd = _pendingUpdate!;
                            showDialog(
                              context: context,
                              builder: (ctx) => AlertDialog(
                                title: Text('${tr(lang, 'update_changelog_title')} (${upd.latestVersion})'),
                                content: SizedBox(
                                  width: 480,
                                  child: SingleChildScrollView(
                                    child: SelectableText(
                                      upd.changelogBody.isNotEmpty
                                          ? upd.changelogBody
                                          : tr(lang, 'update_summary_fallback'),
                                    ),
                                  ),
                                ),
                                actions: [
                                  if (upd.releaseUrl.isNotEmpty)
                                    TextButton(
                                      onPressed: () => launchUrl(Uri.parse(upd.releaseUrl)),
                                      child: Text(tr(lang, 'update_open_release')),
                                    ),
                                  TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('OK')),
                                ],
                              ),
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
                        final cleanedLines = raw.split('\n').where((l) => !l.trimLeft().startsWith('🌐')).toList();
                        final text = cleanedLines
                            .join('\n')
                            .replaceAllMapped(RegExp(r'\[([^\]]+)\]\([^)\s]+\)'), (m) => m.group(1) ?? '')
                            .trim();
                        if (!context.mounted) return;
                        showDialog(
                          context: context,
                          builder: (ctx) => AlertDialog(
                            title: Text(tr(lang, 'changelog')),
                            content: SizedBox(
                              width: 520,
                              child: SingleChildScrollView(child: SelectableText(text)),
                            ),
                            actions: [
                              TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('OK')),
                            ],
                          ),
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
