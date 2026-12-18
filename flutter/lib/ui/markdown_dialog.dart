import 'package:flutter/gestures.dart';
import 'package:flutter/material.dart';
import 'package:url_launcher/url_launcher.dart';

class MarkdownBlockView extends StatelessWidget {
  final String markdown;
  const MarkdownBlockView({super.key, required this.markdown});

  List<InlineSpan> _parseInline(String line, TextStyle baseStyle, Color linkColor) {
    final pattern = RegExp(r'(\[[^\]]+\]\([^)\s]+\)|`[^`]+`|\*\*[^*]+\*\*|\*[^*]+\*)');
    final spans = <InlineSpan>[];
    var pos = 0;
    for (final m in pattern.allMatches(line)) {
      if (m.start > pos) {
        spans.add(TextSpan(text: line.substring(pos, m.start), style: baseStyle));
      }
      final tok = m.group(0)!;
      if (tok.startsWith('[')) {
        final sep = tok.indexOf('](');
        final label = tok.substring(1, sep);
        var url = tok.substring(sep + 2, tok.length - 1);
        if (!url.startsWith('http://') && !url.startsWith('https://')) {
          final rel = url.replaceFirst(RegExp(r'^\./'), '');
          url = 'https://github.com/TebaldiMaster/CoinCalc/blob/main/$rel';
        }
        final targetUrl = url;
        spans.add(
          TextSpan(
            text: label,
            style: baseStyle.copyWith(color: linkColor, decoration: TextDecoration.underline),
            recognizer: TapGestureRecognizer()
              ..onTap = () {
                final uri = Uri.tryParse(targetUrl);
                if (uri != null) {
                  launchUrl(uri, mode: LaunchMode.externalApplication);
                }
              },
          ),
        );
      } else if (tok.startsWith('`')) {
        spans.add(
          TextSpan(
            text: tok.substring(1, tok.length - 1),
            style: baseStyle.copyWith(fontFamily: 'monospace'),
          ),
        );
      } else if (tok.startsWith('**')) {
        spans.add(
          TextSpan(
            text: tok.substring(2, tok.length - 2),
            style: baseStyle.copyWith(fontWeight: FontWeight.bold),
          ),
        );
      } else {
        spans.add(
          TextSpan(
            text: tok.substring(1, tok.length - 1),
            style: baseStyle.copyWith(fontStyle: FontStyle.italic),
          ),
        );
      }
      pos = m.end;
    }
    if (pos < line.length) {
      spans.add(TextSpan(text: line.substring(pos), style: baseStyle));
    }
    return spans;
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final baseStyle = theme.textTheme.bodyMedium ?? const TextStyle(fontSize: 14);
    final linkColor = theme.colorScheme.primary;
    final rawLines = markdown.split('\n');
    while (rawLines.isNotEmpty && (rawLines.first.trim().isEmpty || rawLines.first.trimLeft().startsWith('🌐'))) {
      rawLines.removeAt(0);
    }

    final widgets = <Widget>[];
    for (final raw in rawLines) {
      final s = raw.trim();
      if (s.isEmpty) {
        widgets.add(const SizedBox(height: 6));
        continue;
      }
      if (s == '---') {
        widgets.add(const Divider(height: 14));
        continue;
      }
      final indent = raw.length - raw.trimLeft().length;
      if (s.startsWith('# ')) {
        widgets.add(
          Padding(
            padding: const EdgeInsets.only(bottom: 6),
            child: RichText(
              text: TextSpan(
                children: _parseInline(
                  s.substring(2).trim(),
                  (theme.textTheme.titleLarge ?? baseStyle).copyWith(fontWeight: FontWeight.bold),
                  linkColor,
                ),
              ),
            ),
          ),
        );
      } else if (s.startsWith('## ')) {
        widgets.add(
          Padding(
            padding: const EdgeInsets.only(top: 10, bottom: 4),
            child: RichText(
              text: TextSpan(
                children: _parseInline(
                  s.substring(3).trim(),
                  (theme.textTheme.titleMedium ?? baseStyle).copyWith(fontWeight: FontWeight.bold),
                  linkColor,
                ),
              ),
            ),
          ),
        );
      } else if (s.startsWith('### ')) {
        widgets.add(
          Padding(
            padding: const EdgeInsets.only(top: 6, bottom: 2),
            child: RichText(
              text: TextSpan(
                children: _parseInline(
                  s.substring(4).trim(),
                  baseStyle.copyWith(fontWeight: FontWeight.bold),
                  linkColor,
                ),
              ),
            ),
          ),
        );
      } else if (s.startsWith('- ') || s.startsWith('* ')) {
        widgets.add(
          Padding(
            padding: EdgeInsets.only(left: indent >= 2 ? 18 : 8, bottom: 3),
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text('•  ', style: baseStyle),
                Expanded(
                  child: RichText(
                    text: TextSpan(children: _parseInline(s.substring(2).trim(), baseStyle, linkColor)),
                  ),
                ),
              ],
            ),
          ),
        );
      } else if (s.startsWith('> ')) {
        widgets.add(
          Padding(
            padding: const EdgeInsets.only(left: 10, bottom: 4),
            child: RichText(
              text: TextSpan(
                children: _parseInline(
                  s.substring(2).trim(),
                  baseStyle.copyWith(fontStyle: FontStyle.italic, color: theme.colorScheme.onSurfaceVariant),
                  linkColor,
                ),
              ),
            ),
          ),
        );
      } else {
        widgets.add(
          Padding(
            padding: const EdgeInsets.only(bottom: 4),
            child: RichText(
              text: TextSpan(children: _parseInline(s, baseStyle, linkColor)),
            ),
          ),
        );
      }
    }

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: widgets,
    );
  }
}

void showFormattedMarkdownModal(BuildContext context, {required String title, required String markdown}) {
  showDialog(
    context: context,
    builder: (ctx) => AlertDialog(
      title: Text(title),
      content: SizedBox(
        width: 520,
        child: SingleChildScrollView(child: MarkdownBlockView(markdown: markdown)),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('OK')),
      ],
    ),
  );
}
