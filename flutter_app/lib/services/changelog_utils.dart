import 'providers.dart';

String stripWarningsAndHeader(String mdText) {
  final lines = mdText.split('\n');
  final verRe = RegExp(r'^##\s+\[([^\]]+)\]');
  final idx = lines.indexWhere((l) => verRe.hasMatch(l.trim()));
  if (idx < 0) return mdText.trim();
  return lines.sublist(idx).join('\n').trim();
}

String extractVersionDiffMarkdown({
  required String changelogContent,
  required String installedVersion,
  required String latestVersion,
  String remoteBody = '',
}) {
  final versionsOnly = stripWarningsAndHeader(changelogContent);
  final verRe = RegExp(r'^##\s+\[([^\]]+)\]');
  final sections = <(String, String)>[];
  String? curVer;
  final buf = <String>[];

  for (final line in versionsOnly.split('\n')) {
    final m = verRe.firstMatch(line.trim());
    if (m != null) {
      if (curVer != null && buf.isNotEmpty) {
        sections.add((curVer, buf.join('\n').trim()));
      }
      curVer = m.group(1) ?? '';
      buf
        ..clear()
        ..add(line);
    } else if (curVer != null) {
      buf.add(line);
    }
  }
  if (curVer != null && buf.isNotEmpty) {
    sections.add((curVer, buf.join('\n').trim()));
  }

  final cleanLatest = latestVersion.replaceFirst(RegExp(r'^(windows|macos|ios|android|linux)-', caseSensitive: false), '');
  final missed = sections
      .where((e) => compareSemVer(e.$1, installedVersion) > 0 && compareSemVer(e.$1, cleanLatest) <= 0)
      .map((e) => e.$2)
      .toList();
  if (missed.isNotEmpty) return missed.join('\n\n');
  if (remoteBody.trim().isNotEmpty) return stripWarningsAndHeader(remoteBody);
  return sections.isNotEmpty ? sections.first.$2 : '';
}

List<String> extractShortUpdateBullets(String mdBody, {int maxItems = 4}) {
  final cleaned = stripWarningsAndHeader(mdBody);
  final out = <String>[];
  for (final raw in cleaned.split('\n')) {
    final s = raw.trim();
    if (s.isEmpty || s.startsWith('#') || s == '---') continue;
    if (s.startsWith('- ') || s.startsWith('* ')) {
      var item = s.substring(2).trim();
      item = item.replaceAll(RegExp(r'\*\*([^*]+)\*\*'), r'$1');
      item = item.replaceAll(RegExp(r'`([^`]+)`'), r'$1');
      item = item.replaceAllMapped(RegExp(r'\[([^\]]+)\]\([^)]+\)'), (m) => m.group(1) ?? '');
      if (item.length > 84) item = '${item.substring(0, 81).trimRight()}...';
      if (item.isNotEmpty && !out.contains(item)) {
        out.add(item);
        if (out.length >= maxItems) break;
      }
    }
  }
  return out;
}

(String, String) splitUpdatePreviewAndFull(String diffMd, {int previewLines = 7}) {
  final cleaned = stripWarningsAndHeader(diffMd);
  final lines = cleaned.split('\n').where((l) => l.trim() != '---').toList();
  if (lines.length <= previewLines) return (cleaned, cleaned);
  return (lines.take(previewLines).join('\n').trim(), cleaned);
}
