/// Safe recursive-descent arithmetic expression evaluator for currency inputs.
class MathEvaluator {
  static const int _kMaxExprLength = 256;
  static const int _kMaxDepth = 16;

  static double? evaluate(String raw) {
    if (raw.length > _kMaxExprLength) return null;
    final cleaned = _normalize(raw);
    if (cleaned.isEmpty) return null;
    try {
      final parser = _Parser(cleaned);
      final val = parser.parseExpression();
      if (parser.pos < parser.input.length) return null;
      if (val.isNaN || val.isInfinite) return null;
      return val;
    } catch (_) {
      return null;
    }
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

  static String _normalize(String expr) {
    var s = expr.trim().replaceAll('×', '*').replaceAll('÷', '/').replaceAll('−', '-');
    if (s.isEmpty) return '';
    // Normalize decimal commas when no dot is present or comma is last separator.
    s = s.replaceAllMapped(RegExp(r'\d[\d.,]*'), (m) {
      final tok = m.group(0)!;
      if (tok.contains(',') && tok.contains('.')) {
        return tok.lastIndexOf(',') > tok.lastIndexOf('.')
            ? tok.replaceAll('.', '').replaceAll(',', '.')
            : tok.replaceAll(',', '');
      }
      if (tok.contains(',')) {
        final parts = tok.split(',');
        return parts.length == 2 ? tok.replaceAll(',', '.') : tok.replaceAll(',', '');
      }
      return tok;
    });
    // Convert trailing % on numbers to /100
    s = s.replaceAllMapped(RegExp(r'(\d+(?:\.\d+)?)\s*%'), (m) => '(${m.group(1)}/100)');
    return s.replaceAll(' ', '');
  }
}

class _Parser {
  final String input;
  int pos = 0;
  int _depth = 0;

  _Parser(this.input);

  double parseExpression() {
    _depth++;
    if (_depth > MathEvaluator._kMaxDepth) {
      throw Exception('Max depth exceeded');
    }
    try {
      var left = parseTerm();
      while (pos < input.length) {
        final ch = input[pos];
        if (ch == '+' || ch == '-') {
          pos++;
          final right = parseTerm();
          left = ch == '+' ? left + right : left - right;
        } else {
          break;
        }
      }
      return left;
    } finally {
      _depth--;
    }
  }

  double parseTerm() {
    var left = parseFactor();
    while (pos < input.length) {
      final ch = input[pos];
      if (ch == '*' || ch == '/') {
        pos++;
        final right = parseFactor();
        if (ch == '/') {
          if (right == 0) throw Exception('Division by zero');
          left = left / right;
        } else {
          left = left * right;
        }
      } else {
        break;
      }
    }
    return left;
  }

  double parseFactor() {
    if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) {
      final sign = input[pos] == '-' ? -1.0 : 1.0;
      pos++;
      return sign * parseFactor();
    }
    if (pos < input.length && input[pos] == '(') {
      pos++;
      final val = parseExpression();
      if (pos >= input.length || input[pos] != ')') {
        throw Exception('Unmatched parenthesis');
      }
      pos++;
      return val;
    }
    final start = pos;
    while (pos < input.length &&
        (RegExp(r'[0-9.]').hasMatch(input[pos]))) {
      pos++;
    }
    if (start == pos) throw Exception('Expected number');
    return double.parse(input.substring(start, pos));
  }
}
