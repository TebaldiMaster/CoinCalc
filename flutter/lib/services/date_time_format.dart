String resolveDateStyle(String lang, String dateFormat) {
  if (dateFormat == 'eu' || dateFormat == 'us') return dateFormat;
  if (lang == 'en') return 'us';
  if (lang == 'ja') return 'ymd';
  return 'eu';
}

String resolveTimeStyle(String lang, String timeFormat) {
  if (timeFormat == '24h' || timeFormat == '12h') return timeFormat;
  return lang == 'en' ? '12h' : '24h';
}

List<String> getDatePlaceholders(String lang, String dateFormat) {
  final style = resolveDateStyle(lang, dateFormat);
  if (style == 'us') return const ['MM', 'DD', 'YYYY'];
  if (style == 'ymd') return const ['YYYY', 'MM', 'DD'];
  return const ['DD', 'MM', 'YYYY'];
}

DateTime? parseAnyDateTime(String? raw) {
  if (raw == null || raw.trim().isEmpty) return null;
  final s = raw.trim();
  final iso = DateTime.tryParse(s);
  if (iso != null) return iso.isUtc ? iso.toLocal() : iso;
  final legacy = RegExp(r'^(\d{2})/(\d{2})/(\d{4})(?:\s+(\d{2}):(\d{2})(?::(\d{2}))?)?$').firstMatch(s);
  if (legacy != null) {
    final d = int.parse(legacy.group(1)!);
    final m = int.parse(legacy.group(2)!);
    final y = int.parse(legacy.group(3)!);
    final hh = int.tryParse(legacy.group(4) ?? '0') ?? 0;
    final mm = int.tryParse(legacy.group(5) ?? '0') ?? 0;
    final ss = int.tryParse(legacy.group(6) ?? '0') ?? 0;
    return DateTime(y, m, d, hh, mm, ss);
  }
  return null;
}

String _two(int v) => v.toString().padLeft(2, '0');

String formatAppDate(DateTime dt, String lang, String dateFormat) {
  final style = resolveDateStyle(lang, dateFormat);
  final dd = _two(dt.day);
  final mm = _two(dt.month);
  final yyyy = dt.year.toString().padLeft(4, '0');
  if (style == 'us') return '$mm/$dd/$yyyy';
  if (style == 'ymd') return '$yyyy/$mm/$dd';
  return '$dd/$mm/$yyyy';
}

String formatShortDate(DateTime dt, String lang, String dateFormat) {
  final style = resolveDateStyle(lang, dateFormat);
  final dd = _two(dt.day);
  final mm = _two(dt.month);
  return (style == 'us' || style == 'ymd') ? '$mm/$dd' : '$dd/$mm';
}

String formatAppTime(DateTime dt, String lang, String timeFormat, {bool withSeconds = true}) {
  final style = resolveTimeStyle(lang, timeFormat);
  if (style == '12h') {
    final ampm = dt.hour >= 12 ? 'PM' : 'AM';
    var h = dt.hour % 12;
    if (h == 0) h = 12;
    final base = '${_two(h)}:${_two(dt.minute)}';
    return withSeconds ? '$base:${_two(dt.second)} $ampm' : '$base $ampm';
  }
  final base = '${_two(dt.hour)}:${_two(dt.minute)}';
  return withSeconds ? '$base:${_two(dt.second)}' : base;
}

String formatAppDateTime(String raw, String lang, String dateFormat, String timeFormat, {bool withSeconds = true}) {
  final dt = parseAnyDateTime(raw);
  if (dt == null) return raw;
  return '${formatAppDate(dt, lang, dateFormat)} ${formatAppTime(dt, lang, timeFormat, withSeconds: withSeconds)}';
}

String formatHistoryPointLabel(
  int ts,
  String period,
  String lang,
  String dateFormat,
  String timeFormat, {
  int? spanDays,
}) {
  final dt = DateTime.fromMillisecondsSinceEpoch(ts * 1000);
  if (period == 'hour' || (period == 'custom' && spanDays != null && spanDays <= 2)) {
    return formatAppTime(dt, lang, timeFormat, withSeconds: false);
  }
  if (period == 'day' || period == 'week' || (period == 'custom' && spanDays != null && spanDays <= 14)) {
    return '${formatShortDate(dt, lang, dateFormat)} ${formatAppTime(dt, lang, timeFormat, withSeconds: false)}';
  }
  return formatAppDate(dt, lang, dateFormat);
}

(String, String) defaultCustomDatesIso() {
  final today = DateTime.now();
  final end = DateTime(today.year, today.month, today.day);
  final start = end.subtract(const Duration(days: 90));
  String iso(DateTime d) => '${d.year.toString().padLeft(4, '0')}-${_two(d.month)}-${_two(d.day)}';
  return (iso(start), iso(end));
}

List<String> splitIsoToParts(String iso, String lang, String dateFormat) {
  final dt = DateTime.tryParse(iso.trim());
  if (dt == null) return ['', '', ''];
  final style = resolveDateStyle(lang, dateFormat);
  final dd = _two(dt.day);
  final mm = _two(dt.month);
  final yyyy = dt.year.toString().padLeft(4, '0');
  if (style == 'us') return [mm, dd, yyyy];
  if (style == 'ymd') return [yyyy, mm, dd];
  return [dd, mm, yyyy];
}

String? partsToIso(String p1, String p2, String p3, String lang, String dateFormat) {
  final a = int.tryParse(p1.trim());
  final b = int.tryParse(p2.trim());
  final c = int.tryParse(p3.trim());
  if (a == null || b == null || c == null) return null;
  final style = resolveDateStyle(lang, dateFormat);
  late final int y, m, d;
  if (style == 'us') {
    m = a;
    d = b;
    y = c;
  } else if (style == 'ymd') {
    y = a;
    m = b;
    d = c;
  } else {
    d = a;
    m = b;
    y = c;
  }
  if (y < 1970 || y > 2100 || m < 1 || m > 12 || d < 1 || d > 31) return null;
  final dt = DateTime(y, m, d);
  if (dt.year != y || dt.month != m || dt.day != d) return null;
  return '${y.toString().padLeft(4, '0')}-${_two(m)}-${_two(d)}';
}

String? validateCustomDateRange(String startIso, String endIso) {
  final s = DateTime.tryParse(startIso.trim());
  final e = DateTime.tryParse(endIso.trim());
  if (s == null || e == null) return 'custom_date_invalid';
  final sDay = DateTime(s.year, s.month, s.day);
  final eDay = DateTime(e.year, e.month, e.day);
  if (!sDay.isBefore(eDay)) return 'custom_date_inverted';
  final now = DateTime.now();
  final today = DateTime(now.year, now.month, now.day);
  if (eDay.isAfter(today)) return 'custom_date_future';
  return null;
}
