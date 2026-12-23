import '../models/currency.dart';
import 'native_core.dart';

const copyStyles = ['pure', 'sides', 'terms'];

class MathEvaluator {
  static double? evaluate(String raw) =>
      double.tryParse(NativeCore.run(9, [raw]) ?? '');

  /// The text for the clipboard, or the typed text if it is not a valid expression.
  static String copiedFormula(String raw, String style, String code, String? unit, int decimals) {
    // Two places would turn a small crypto amount into zero.
    final places = isCrypto(code) && decimals < 8 ? 8 : decimals;
    return NativeCore.run(16, [raw, style, unit ?? code, places]) ?? raw;
  }

  static bool isMathExpression(String raw) {
    final s = raw.trim();
    if (s.isEmpty) return false;
    final body = (s.startsWith('-') || s.startsWith('+')) ? s.substring(1) : s;
    return body.contains('+') ||
        body.contains('-') ||
        body.contains('*') ||
        body.contains('/') ||
        body.contains('×') ||
        body.contains('÷') ||
        body.contains('(') ||
        body.contains(')') ||
        body.contains('%');
  }

  static String formatAmount(double value, int decimals) {
    return value.toStringAsFixed(decimals);
  }
}
