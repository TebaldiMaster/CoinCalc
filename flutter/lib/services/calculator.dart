import 'native_core.dart';

class MathEvaluator {
  static double? evaluate(String raw) =>
      double.tryParse(NativeCore.run(9, [raw]) ?? '');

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
