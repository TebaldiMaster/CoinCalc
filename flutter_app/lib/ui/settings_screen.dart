import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;
import 'package:url_launcher/url_launcher.dart';
import '../services/i18n.dart';
import '../services/logger.dart';
import '../services/settings_service.dart';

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

  const SettingsScreen({super.key, required this.settings, required this.onChanged});

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> with SingleTickerProviderStateMixin {
  late final TabController _tabCtrl;
  final _feedbackCtrl = TextEditingController();
  String _updateStatus = '';

  @override
  void initState() {
    super.initState();
    _tabCtrl = TabController(length: 3, vsync: this);
  }

  Future<void> _checkGitHubUpdates() async {
    final lang = widget.settings.language;
    setState(() => _updateStatus = '...');
    try {
      final resp = await http
          .get(
            Uri.parse('https://api.github.com/repos/TebaldiMaster/CoinCalc/releases/latest'),
            headers: const {'Accept': 'application/vnd.github+json', 'User-Agent': 'CoinCalc/0.4.2'},
          )
          .timeout(const Duration(seconds: 8));
      if (resp.statusCode != 200) {
        setState(() => _updateStatus = '${tr(lang, 'updates_error')} (HTTP ${resp.statusCode})');
        return;
      }
      final data = jsonDecode(resp.body) as Map<String, dynamic>;
      final tag = (data['tag_name'] ?? '').toString();
      final isNewer = _compareVersions(tag, '0.4.2') > 0;
      setState(() {
        _updateStatus = isNewer
            ? '${tr(lang, 'updates_available')} $tag'
            : '${tr(lang, 'updates_up_to_date')} (v0.4.2)';
      });
    } catch (_) {
      setState(() => _updateStatus = tr(lang, 'updates_error'));
    }
  }

  int _compareVersions(String a, String b) {
    List<int> parse(String s) => s
        .replaceAll(RegExp(r'^[vV]'), '')
        .split('.')
        .map((p) => int.tryParse(p.replaceAll(RegExp(r'[^0-9]'), '')) ?? 0)
        .toList();
    final pa = parse(a);
    final pb = parse(b);
    final len = pa.length > pb.length ? pa.length : pb.length;
    for (var i = 0; i < len; i++) {
      final va = i < pa.length ? pa[i] : 0;
      final vb = i < pb.length ? pb[i] : 0;
      if (va != vb) return va.compareTo(vb);
    }
    return 0;
  }

  @override
  void dispose() {
    _tabCtrl.dispose();
    _feedbackCtrl.dispose();
    super.dispose();
  }

  Future<void> _save() async {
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
              SwitchListTile(
                title: Text(tr(lang, 'auto_check_updates')),
                value: s.autoCheckUpdates,
                onChanged: (v) {
                  s.autoCheckUpdates = v;
                  _save();
                },
              ),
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
              SwitchListTile(
                title: Text(tr(lang, 'persist_logs')),
                value: s.persistLogs,
                onChanged: (v) {
                  s.persistLogs = v;
                  SessionLogger.persistLogs = v;
                  _save();
                },
              ),
              SwitchListTile(
                title: Text(tr(lang, 'auto_fallback')),
                value: s.autoFallbackSource,
                onChanged: (v) {
                  s.autoFallbackSource = v;
                  _save();
                },
              ),
            ],
          ),

          // Tab 2: Appearance
          ListView(
            padding: const EdgeInsets.all(16),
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
                      onTap: () => showDialog(
                        context: context,
                        builder: (ctx) => AlertDialog(
                          title: Text(tr(lang, 'about')),
                          content: Column(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              const Icon(Icons.currency_exchange, size: 52),
                              const SizedBox(height: 8),
                              Text('CoinCalc', style: Theme.of(context).textTheme.titleLarge),
                              Text(tr(lang, 'about_version')),
                              const SizedBox(height: 6),
                              Row(
                                mainAxisAlignment: MainAxisAlignment.center,
                                children: [
                                  Text('${tr(lang, 'about_dev_prefix')} '),
                                  MouseRegion(
                                    cursor: SystemMouseCursors.click,
                                    child: GestureDetector(
                                      onTap: () => launchUrl(Uri.parse('https://github.com/TebaldiMaster')),
                                      child: const Text('Tebaldi'),
                                    ),
                                  ),
                                ],
                              ),
                              Text(tr(lang, 'about_assist'), style: Theme.of(context).textTheme.bodySmall),
                              const Divider(height: 20),
                              ListTile(
                                dense: true,
                                title: Text('${tr(lang, 'link_github')}:'),
                                trailing: const Text('TebaldiMaster/CoinCalc'),
                                onTap: () => launchUrl(Uri.parse('https://github.com/TebaldiMaster/CoinCalc')),
                              ),
                              ListTile(
                                dense: true,
                                title: Text('${tr(lang, 'link_flathub')}:'),
                                trailing: Text(tr(lang, 'coming_soon'), style: Theme.of(context).textTheme.bodySmall),
                              ),
                              ListTile(
                                dense: true,
                                title: Text('${tr(lang, 'link_mobile')}:'),
                                trailing: Text(tr(lang, 'coming_soon'), style: Theme.of(context).textTheme.bodySmall),
                              ),
                            ],
                          ),
                          actions: [
                            TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('OK')),
                          ],
                        ),
                      ),
                    ),
                    const Divider(height: 1),
                    ExpansionTile(
                      leading: const Icon(Icons.keyboard),
                      title: Text(tr(lang, 'shortcuts')),
                      children: const [
                        ListTile(title: Text('Ctrl+R'), trailing: Text('Refresh')),
                        ListTile(title: Text('Ctrl+M'), trailing: Text('Simple / Advanced')),
                        ListTile(title: Text('Ctrl+T'), trailing: Text('Calculator')),
                        ListTile(title: Text('Ctrl + Scroll / Ctrl+0'), trailing: Text('Zoom')),
                        ListTile(title: Text('Ctrl+, / Ctrl+S'), trailing: Text('Settings')),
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
                                    openMailto(subject: '[CoinCalc v0.4.2] Feedback', body: msg);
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
                        final text = await rootBundle.loadString(fileMap[lang] ?? 'assets/CHANGELOG.md');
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
