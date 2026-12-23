import 'dart:io' show Platform;
import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:flutter/material.dart';
import 'package:url_launcher/url_launcher.dart';
import '../services/i18n.dart';

// Shared by the help of the main screen and by Settings.

/// Disabled until the tutorial is released.
class TutorialsTile extends StatelessWidget {
  final String lang;
  const TutorialsTile(this.lang, {super.key});

  @override
  Widget build(BuildContext context) => ListTile(
        enabled: false,
        leading: const Icon(Icons.school_outlined),
        title: Text(tr(lang, 'tutorials')),
        subtitle: Text(tr(lang, 'coming_soon')),
      );
}

class ShortcutsTile extends StatelessWidget {
  final String lang;
  const ShortcutsTile(this.lang, {super.key});

  @override
  Widget build(BuildContext context) {
    final mobile = !kIsWeb && (Platform.isAndroid || Platform.isIOS);
    final colors = Theme.of(context).colorScheme;
    return ExpansionTile(
      leading: const Icon(Icons.keyboard),
      title: Text(tr(lang, 'shortcuts')),
      expansionAnimationStyle: mobile ? AnimationStyle.noAnimation : null,
      children: [
        if (mobile) ListTile(dense: true, title: Text(tr(lang, 'shortcuts_keyboard'))),
        for (final (key, keys) in const [
          ('refresh', 'Ctrl+R'),
          ('mode', 'Ctrl+G'),
          ('help', 'Ctrl+H'),
          ('keypad', 'Ctrl+T'),
          ('zoom', 'Ctrl + Scroll / Ctrl+0'),
          ('settings', 'Ctrl+, / Ctrl+S'),
        ])
          ListTile(
            dense: true,
            title: Row(spacing: 12, children: [
              Expanded(child: Text(tr(lang, 'shortcut_$key'))),
              Flexible(
                child: Text(keys,
                    textAlign: TextAlign.end,
                    style: TextStyle(fontFamily: 'monospace', color: colors.onSurfaceVariant)),
              ),
            ]),
          ),
      ],
    );
  }
}

class AboutTile extends StatelessWidget {
  final String lang;
  const AboutTile(this.lang, {super.key});

  @override
  Widget build(BuildContext context) {
    return ListTile(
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
    );
  }
}
