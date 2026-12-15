package com.tebaldi.coincalc.service

object MathEvaluator {
    fun evaluate(raw: String): Double? {
        val cleaned = raw.trim()
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace(",", ".")
            .replace(" ", "")
        if (cleaned.isEmpty()) return null
        return try {
            val parser = Parser(cleaned)
            val v = parser.parseExpression()
            if (parser.pos < parser.input.length || v.isNaN() || v.isInfinite()) null else v
        } catch (_: Exception) {
            null
        }
    }

    fun formatAmount(value: Double, decimals: Int): String = "%.${decimals}f".format(value)

    private class Parser(val input: String) {
        var pos = 0

        fun parseExpression(): Double {
            var left = parseTerm()
            while (pos < input.length) {
                val ch = input[pos]
                if (ch == '+' || ch == '-') {
                    pos++
                    val right = parseTerm()
                    left = if (ch == '+') left + right else left - right
                } else break
            }
            return left
        }

        fun parseTerm(): Double {
            var left = parseFactor()
            while (pos < input.length) {
                val ch = input[pos]
                if (ch == '*' || ch == '/') {
                    pos++
                    val right = parseFactor()
                    if (ch == '/' && right == 0.0) throw ArithmeticException("Division by zero")
                    left = if (ch == '*') left * right else left / right
                } else break
            }
            return left
        }

        fun parseFactor(): Double {
            if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) {
                val neg = input[pos] == '-'
                pos++
                val v = parseFactor()
                return if (neg) -v else v
            }
            if (pos < input.length && input[pos] == '(') {
                pos++
                val v = parseExpression()
                if (pos >= input.length || input[pos] != ')') throw IllegalArgumentException("Unmatched (")
                pos++
                return v
            }
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("Expected number")
            return input.substring(start, pos).toDouble()
        }
    }
}
