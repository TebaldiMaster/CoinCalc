import 'dart:io';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:url_launcher/url_launcher.dart';
import 'date_time_format.dart';

const String kFeedbackEmail = '36236888+TebaldiMaster@users.noreply.github.com';

class SessionLogger {
  static final List<String> _buffer = [];
  static bool persistLogs = false;
  static String _lang = 'pt_BR';
  static String _timeFormat = 'auto';

  static void setFormat(String lang, String timeFormat) {
    _lang = lang;
    _timeFormat = timeFormat;
  }

  static Future<void> init(bool persist) async {
    persistLogs = persist;
    _buffer.clear();
    if (persist) {
      final prefs = await SharedPreferences.getInstance();
      final prev = prefs.getStringList('persisted_logs') ?? [];
      _buffer.addAll(prev.take(40));
    }
    await log('APP', 'Session started (${Platform.operatingSystem})');
  }

  static Future<void> log(String category, String message) async {
    final ts = formatAppTime(DateTime.now(), _lang, _timeFormat, withSeconds: true);
    final line = '[$ts] [$category] $message';
    _buffer.add(line);
    if (_buffer.length > 80) _buffer.removeAt(0);
    if (persistLogs) {
      final prefs = await SharedPreferences.getInstance();
      await prefs.setStringList('persisted_logs', _buffer);
    }
  }

  static String recent({int maxLines = 35}) {
    final start = _buffer.length > maxLines ? _buffer.length - maxLines : 0;
    return _buffer.sublist(start).join('\n');
  }
}

class ErrorReport {
  final String code;
  final String summary;
  final String details;
  final String source;
  final String currencies;

  const ErrorReport({
    required this.code,
    required this.summary,
    required this.details,
    required this.source,
    required this.currencies,
  });
}

Future<bool> openMailto({required String subject, required String body}) async {
  final uri = Uri(
    scheme: 'mailto',
    path: kFeedbackEmail,
    queryParameters: {'subject': subject, 'body': body},
  );
  return launchUrl(uri);
}

String buildErrorEmailBody(ErrorReport err, {String replyEmail = ''}) {
  final cleanReply = replyEmail.replaceAll(RegExp(r'[\r\n]'), '').trim();
  final safeReply = cleanReply.length > 120 ? cleanReply.substring(0, 120) : cleanReply;
  final replyLine = safeReply.isNotEmpty ? 'E-mail para resposta: $safeReply\n' : '';
  return 'App: CoinCalc v0.5.1 (Flutter)\n'
      'OS: ${Platform.operatingSystem} ${Platform.operatingSystemVersion}\n'
      '$replyLine'
      'Código do erro: ${err.code}\n'
      'Fonte: ${err.source}\n'
      'Moedas: ${err.currencies}\n'
      'Resumo: ${err.summary}\n\n'
      'Detalhes:\n${err.details}\n\n'
      'Log da sessão:\n${SessionLogger.recent()}\n';
}
