import 'package:flutter/material.dart';
import '../services/i18n.dart';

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
