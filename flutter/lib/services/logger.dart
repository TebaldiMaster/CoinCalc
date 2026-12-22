import 'dart:convert';
import 'dart:io';
import 'package:flutter/foundation.dart' show kIsWeb;
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';
import 'package:url_launcher/url_launcher.dart';
import 'date_time_format.dart';

const String kAppVersion = '0.5.3';
const String kFormspreeEndpoint = 'https://formspree.io/f/xbgykaap';
const String kGithubIssuesNewUrl = 'https://github.com/TebaldiMaster/CoinCalc/issues/new';

final RegExp _kEmailRe = RegExp(r'[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}');

class ErrorCatalogEntry {
  final String code;
  final String shortName;
  final String description;
  const ErrorCatalogEntry(this.code, this.shortName, this.description);
}

const Map<String, ErrorCatalogEntry> kErrorCatalog = {
  'CC-NET-001': ErrorCatalogEntry('CC-NET-001', 'QUOTE_TIMEOUT', 'Falha de rede ou timeout ao buscar cotações online na fonte selecionada.'),
  'CC-HIST-002': ErrorCatalogEntry('CC-HIST-002', 'CHART_HISTORY_FAILED', 'Falha ao carregar série histórica do gráfico para o par e período selecionados.'),
  'CC-SRC-003': ErrorCatalogEntry('CC-SRC-003', 'UNSUPPORTED_PAIR', 'Uma ou mais moedas selecionadas não possuem cotação disponível nesta fonte.'),
  'CC-UI-004': ErrorCatalogEntry('CC-UI-004', 'UNEXPECTED_UI_ERROR', 'Erro inesperado de execução ou interface no aplicativo.'),
  'CC-VAL-005': ErrorCatalogEntry('CC-VAL-005', 'INVALID_DATE_RANGE', 'Intervalo de datas inválido ou invertido (data inicial deve ser anterior à final).'),
  'CC-UPD-006': ErrorCatalogEntry('CC-UPD-006', 'UPDATE_CHECK_FAILED', 'Não foi possível consultar ou aplicar a atualização automática na plataforma.'),
  'CC-IO-007': ErrorCatalogEntry('CC-IO-007', 'STORAGE_IO_ERROR', 'Erro ao ler ou gravar configurações, atalho ou arquivos locais.'),
  'CC-CLIP-008': ErrorCatalogEntry('CC-CLIP-008', 'CLIPBOARD_UNAVAILABLE', 'Não foi possível gravar na área de transferência do sistema.'),
  'CC-DATA-009': ErrorCatalogEntry('CC-DATA-009', 'SOURCE_READ_STALLED', 'A fonte oficial de um cartão não pôde ser lida há mais de 48 horas.'),
  'CC-DATA-010': ErrorCatalogEntry('CC-DATA-010', 'SOURCE_RULE_REVOKED', 'Tarifa ou imposto de um cartão revogado pela fonte oficial.'),
  'CC-SRC-013': ErrorCatalogEntry('CC-SRC-013', 'INVALID_RESPONSE', 'A fonte respondeu com erro ou com dados inválidos.'),
  'CC-CRASH-001': ErrorCatalogEntry('CC-CRASH-001', 'UNHANDLED_EXCEPTION', 'Exceção não tratada capturada no encerramento inesperado da sessão anterior.'),
};

String sanitizeLogText(String text) {
  var cleaned = text.replaceAll(RegExp(r'[\x00-\x08\x0B\x0C\x0E-\x1F\x7F]'), '');
  if (!kIsWeb) {
    final home = Platform.environment['HOME'] ?? Platform.environment['USERPROFILE'] ?? '';
    if (home.length > 1) {
      cleaned = cleaned.replaceAll(home, '~');
    }
  }
  return cleaned.replaceAll(RegExp(r'(?<=sendAmount=)[^&\s]+'), '[redacted]');
}

class SessionLogger {
  static final List<(int, String)> _entries = [];
  static bool persistLogs = false;
  static bool deleteAfter7Days = true;
  static String _lang = 'pt_BR';
  static String _timeFormat = 'auto';

  static void setFormat(String lang, String timeFormat) {
    _lang = lang;
    _timeFormat = timeFormat;
  }

  static Future<void> pruneOldEntries() async {
    if (!deleteAfter7Days) return;
    final cutoffMs = DateTime.now().subtract(const Duration(days: 7)).millisecondsSinceEpoch;
    _entries.removeWhere((e) => e.$1 < cutoffMs);
    if (persistLogs) {
      final prefs = await SharedPreferences.getInstance();
      await prefs.setStringList(
        'persisted_log_entries',
        _entries.map((e) => '${e.$1}|${e.$2}').toList(),
      );
    }
  }

  static Future<void> init(bool persist, {bool deleteAfter7d = true}) async {
    persistLogs = persist;
    deleteAfter7Days = deleteAfter7d;
    _entries.clear();
    if (persist) {
      final prefs = await SharedPreferences.getInstance();
      final timed = prefs.getStringList('persisted_log_entries') ?? [];
      final cutoffMs = DateTime.now().subtract(const Duration(days: 7)).millisecondsSinceEpoch;
      for (final raw in timed) {
        final sep = raw.indexOf('|');
        if (sep > 0) {
          final ts = int.tryParse(raw.substring(0, sep)) ?? 0;
          if (!deleteAfter7d || ts >= cutoffMs) {
            _entries.add((ts, raw.substring(sep + 1)));
          }
        }
      }
      if (deleteAfter7d) {
        await prefs.setStringList(
          'persisted_log_entries',
          _entries.map((e) => '${e.$1}|${e.$2}').toList(),
        );
      }
    }
    await log('APP', 'Session started (${kIsWeb ? 'web' : Platform.operatingSystem})');
  }

  static Future<void> log(String category, String message) async {
    final now = DateTime.now();
    final ts = formatAppTime(now, _lang, _timeFormat, withSeconds: true);
    final line = '[$ts] [$category] ${sanitizeLogText(message)}';
    _entries.add((now.millisecondsSinceEpoch, line));
    if (_entries.length > 80) _entries.removeAt(0);
    if (persistLogs) {
      final prefs = await SharedPreferences.getInstance();
      await prefs.setStringList(
        'persisted_log_entries',
        _entries.map((e) => '${e.$1}|${e.$2}').toList(),
      );
    }
  }

  static String recent({int maxLines = 35}) {
    final start = _entries.length > maxLines ? _entries.length - maxLines : 0;
    return _entries.sublist(start).map((e) => e.$2).join('\n');
  }

  static Future<void> recordCrashReport(String excType, String stack) async {
    try {
      final prefs = await SharedPreferences.getInstance();
      final cleanStack = sanitizeLogText(stack);
      final trimmedStack = cleanStack.length > 2000 ? cleanStack.substring(0, 2000) : cleanStack;
      await prefs.setString(
        'pending_crash_json',
        jsonEncode({
          'code': 'CC-CRASH-001',
          'exception': sanitizeLogText(excType),
          'traceback': trimmedStack,
          'logs': sanitizeLogText(recent()),
          'timestamp': DateTime.now().toIso8601String(),
        }),
      );
    } catch (_) {}
  }

  static Future<Map<String, dynamic>?> consumePendingCrash() async {
    try {
      final prefs = await SharedPreferences.getInstance();
      final raw = prefs.getString('pending_crash_json');
      if (raw == null || raw.isEmpty) return null;
      await prefs.remove('pending_crash_json');
      return jsonDecode(raw) as Map<String, dynamic>;
    } catch (_) {
      return null;
    }
  }
}

class ErrorReport {
  final String code;
  final String summary;
  final String details;
  final String source;
  final String currencies;
  final String extraLogs;

  const ErrorReport({
    required this.code,
    required this.summary,
    required this.details,
    required this.source,
    required this.currencies,
    this.extraLogs = '',
  });
}

String errorSubjectLine(String code) {
  final entry = kErrorCatalog[code];
  final short = entry?.shortName ?? 'APP_ERROR';
  return '$code $short'.replaceAll(RegExp(r'[\r\n]'), ' ').trim();
}

String _silentPlatformLabel() {
  if (kIsWeb) return 'Web • CoinCalc v$kAppVersion';
  return '${Platform.operatingSystem} ${Platform.operatingSystemVersion} • CoinCalc v$kAppVersion (Flutter)';
}

String buildErrorReportBody(
  ErrorReport err, {
  String replyEmail = '',
  String userContext = '',
}) {
  final entry = kErrorCatalog[err.code];
  final subjToken = errorSubjectLine(err.code);
  final desc = entry?.description ?? err.summary;
  final cleanReply = replyEmail.replaceAll(RegExp(r'[\r\n]'), '').trim();
  final contact = cleanReply.isNotEmpty
      ? (cleanReply.length > 120 ? cleanReply.substring(0, 120) : cleanReply)
      : 'Anônimo';
  final safeCtx = sanitizeLogText(userContext).trim();
  final logs = sanitizeLogText(err.extraLogs.isNotEmpty ? err.extraLogs : SessionLogger.recent());

  final buf = StringBuffer()
    ..writeln('━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━')
    ..writeln('▎ ERRO DETECTADO')
    ..writeln('━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━')
    ..writeln('Código: $subjToken')
    ..writeln('Descrição: $desc')
    ..writeln('')
    ..writeln('━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━')
    ..writeln('▎ CONTATO')
    ..writeln('━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━')
    ..writeln('E-mail para resposta: $contact')
    ..writeln('')
    ..writeln('━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━')
    ..writeln('▎ RESUMO & PLATAFORMA')
    ..writeln('━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━')
    ..writeln('Resumo: ${sanitizeLogText(err.summary)}')
    ..writeln('Fonte: ${err.source.isNotEmpty ? err.source : '-'}')
    ..writeln('Moedas: ${err.currencies.isNotEmpty ? err.currencies : '-'}')
    ..writeln('Plataforma: ${_silentPlatformLabel()}')
    ..writeln('')
    ..writeln('━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━')
    ..writeln('▎ CONTEXTO DO USUÁRIO')
    ..writeln('━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━')
    ..writeln(safeCtx.isNotEmpty ? safeCtx : '(não informado)')
    ..writeln('')
    ..writeln('━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━')
    ..writeln('▎ LOGS RECENTES')
    ..writeln('━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━')
    ..writeln(logs.isNotEmpty ? logs : '(sem logs recentes)');

  final det = sanitizeLogText(err.details).trim();
  if (det.isNotEmpty) {
    buf.writeln('\nDetalhes técnicos:\n$det');
  }
  return buf.toString();
}

String buildFeedbackReportBody(String message, {String replyEmail = ''}) {
  final cleanReply = replyEmail.replaceAll(RegExp(r'[\r\n]'), '').trim();
  final contact = cleanReply.isNotEmpty
      ? (cleanReply.length > 120 ? cleanReply.substring(0, 120) : cleanReply)
      : 'Anônimo';
  return [
    '━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━',
    '▎ FEEDBACK DO USUÁRIO',
    '━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━',
    sanitizeLogText(message).trim(),
    '',
    '━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━',
    '▎ CONTATO & PLATAFORMA',
    '━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━',
    'E-mail para resposta: $contact',
    'Plataforma: ${_silentPlatformLabel()}',
  ].join('\n');
}

Future<(bool, String)> sendFormspreeReport({
  required String reportType,
  required String subject,
  required String messageBody,
  String replyEmail = '',
}) async {
  final cleanSubject = subject.replaceAll(RegExp(r'[\r\n]'), ' ').trim();
  final cleanEmail = replyEmail.replaceAll(RegExp(r'[\r\n]'), '').trim();
  final payload = <String, dynamic>{
    'type': reportType,
    'subject': cleanSubject,
    '_subject': cleanSubject,
    'message': messageBody,
  };
  if (cleanEmail.isNotEmpty && _kEmailRe.hasMatch(cleanEmail)) {
    payload['email'] = cleanEmail;
  }
  try {
    final res = await http
        .post(
          Uri.parse(kFormspreeEndpoint),
          headers: const {
            'Content-Type': 'application/json',
            'Accept': 'application/json',
            'User-Agent': 'CoinCalc/$kAppVersion',
          },
          body: jsonEncode(payload),
        )
        .timeout(const Duration(seconds: 10));
    if (res.statusCode >= 200 && res.statusCode < 300) {
      return (true, '');
    }
    return (false, 'HTTP ${res.statusCode}');
  } catch (e) {
    return (false, e.toString());
  }
}

Future<bool> openExternalGithubIssue({
  required String title,
  required String body,
  String labels = 'report bug',
}) async {
  final safeTitle = sanitizeLogText(title)
      .replaceAll(_kEmailRe, '[redacted-email]')
      .replaceAll(RegExp(r'[\r\n]'), ' ')
      .trim();
  final safeBody = sanitizeLogText(body).replaceAll(_kEmailRe, '[redacted-email]');
  final trimmedBody = safeBody.length > 2200 ? safeBody.substring(0, 2200) : safeBody;
  final uri = Uri.parse(kGithubIssuesNewUrl).replace(queryParameters: {
    'title': safeTitle.length > 120 ? safeTitle.substring(0, 120) : safeTitle,
    'body': trimmedBody,
    'labels': labels,
  });
  return launchUrl(uri, mode: LaunchMode.externalApplication);
}
