import 'package:flutter/material.dart';
import '../services/catalog.dart';
import '../services/date_time_format.dart';
import '../services/i18n.dart';
import '../services/logger.dart';
import '../services/settings_service.dart';

/// One window for everything that needs authorization. The answer is the chosen keys, or null if cancelled.
/// Item keys: rates, official, wise or the currency of a card, which has its name in [labels].
Future<List<String>?> askUpdate(
    BuildContext context, String lang, List<String> now, List<String> ask, Map<String, String> labels) {
  String name(String key) => switch (key) {
        'rates' => tr(lang, 'prefs_quotes'),
        'official' => tr(lang, 'card_official'),
        'wise' => tr(lang, 'wise_ask_title'),
        _ => labels[key] ?? '',
      };
  // Sending the amount is never chosen in advance.
  final chosen = {...ask}..remove('wise');
  return showDialog<List<String>>(
    context: context,
    builder: (ctx) => StatefulBuilder(
      builder: (ctx, setDialog) {
        Widget check(String label, bool value, void Function(bool) change, [String? help]) => CheckboxListTile(
              contentPadding: EdgeInsets.zero,
              controlAffinity: ListTileControlAffinity.leading,
              title: Text(label),
              subtitle: help == null ? null : Text(help),
              value: value,
              onChanged: (v) => setDialog(() => change(v ?? false)),
            );
        return AlertDialog(
          title: Text(tr(lang, 'update_ask_title')),
          scrollable: true,
          content: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              if (ask.length > 1)
                check(tr(lang, 'update_ask_all'), chosen.length == ask.length,
                    (v) => v ? chosen.addAll(ask) : chosen.clear()),
              for (final key in ask)
                check(name(key), chosen.contains(key), (v) => v ? chosen.add(key) : chosen.remove(key),
                    key == 'wise' ? tr(lang, 'wise_ask_body') : null),
              if (now.isNotEmpty) ...[
                const SizedBox(height: 12),
                Text(tr(lang, 'update_ask_auto'), style: Theme.of(ctx).textTheme.titleSmall),
                for (final key in now) Text(name(key)),
              ],
            ],
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(ctx), child: Text(tr(lang, 'update_cancel'))),
            FilledButton(
                onPressed: () => Navigator.pop(ctx, chosen.toList()), child: Text(tr(lang, 'update_ask_yes'))),
          ],
        );
      },
    ),
  );
}

class UpdateProgressDialog extends StatelessWidget {
  final String lang;
  final List<String> labels;
  final VoidCallback onCancel;
  const UpdateProgressDialog({super.key, required this.lang, required this.labels, required this.onCancel});

  @override
  Widget build(BuildContext context) => AlertDialog(
        title: Text(tr(lang, 'updating')),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            for (final label in labels) Text(label),
            const SizedBox(height: 12),
            const LinearProgressIndicator(),
          ],
        ),
        actions: [TextButton(onPressed: onCancel, child: Text(tr(lang, 'update_cancel')))],
      );
}

/// Lists the copies that can be used and restores the chosen one. The answer is the result, or null if nothing was chosen.
Future<bool?> askRestoreCatalog(BuildContext context, AppSettings s) async {
  final lang = s.language;
  final copies = await catalog.backups();
  if (!context.mounted) return null;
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
                if (catalog.damaged && copies.isNotEmpty) ...[
                  Text(tr(lang, 'catalog_damaged')),
                  const SizedBox(height: 12),
                ],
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
  if (confirmed == null) return null;
  try {
    return await catalog.restore(confirmed);
  } catch (e) {
    await SessionLogger.log('CATALOG_ERR', e.toString());
    return false;
  }
}

/// Window with a voluntary offer of feedback. The answer is the key of an action, 'feedback', or null.
/// The last of [actions] is the suggested one.
Future<String?> showNotice(
        BuildContext context, String lang, String title, String body, Map<String, String> actions) =>
    showDialog<String>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Text(title),
        scrollable: true,
        content: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(body),
            const SizedBox(height: 8),
            TextButton(onPressed: () => Navigator.pop(ctx, 'feedback'), child: Text(tr(lang, 'failure_feedback'))),
          ],
        ),
        actions: [
          for (final MapEntry(:key, :value) in actions.entries)
            key == actions.keys.last
                ? FilledButton(onPressed: () => Navigator.pop(ctx, key), child: Text(value))
                : TextButton(onPressed: () => Navigator.pop(ctx, key), child: Text(value)),
        ],
      ),
    );
