package com.tebaldi.coincalc.service

import java.util.Locale

object MathEvaluator {
    private const val MAX_EXPR_LENGTH = 256
    private const val MAX_DEPTH = 16

    fun evaluate(raw: String): Double? {
        if (raw.length > MAX_EXPR_LENGTH) return null
        val cleaned = normalize(raw)
        if (cleaned.isEmpty()) return null
        return try {
            val parser = Parser(cleaned)
            val v = parser.parseExpression()
            if (parser.pos < parser.input.length || v.isNaN() || v.isInfinite()) null else v
        } catch (_: Exception) {
            null
        }
    }

    fun isMathExpression(raw: String): Boolean {
        val s = raw.trim()
        if (s.isEmpty()) return false
        val body = if (s.startsWith("-") || s.startsWith("+")) s.substring(1) else s
        return body.any { it in charArrayOf('+', '-', '*', '/', '×', '÷', '(', ')', '%') }
    }

    fun formatAmount(value: Double, decimals: Int): String = String.format(Locale.US, "%.${decimals}f", value)

    private fun normalize(expr: String): String {
        var s = expr.trim()
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
        if (s.isEmpty()) return ""
        s = Regex("\\d[\\d.,]*").replace(s) { m ->
            val tok = m.value
            when {
                tok.contains(',') && tok.contains('.') ->
                    if (tok.lastIndexOf(',') > tok.lastIndexOf('.')) tok.replace(".", "").replace(",", ".")
                    else tok.replace(",", "")
                tok.contains(',') -> {
                    val parts = tok.split(',')
                    if (parts.size == 2) tok.replace(",", ".") else tok.replace(",", "")
                }
                else -> tok
            }
        }
        s = Regex("(\\d+(?:\\.\\d+)?)\\s*%").replace(s) { "(${it.groupValues[1]}/100)" }
        return s.replace(" ", "")
    }

    private class Parser(val input: String) {
        var pos = 0
        private var depth = 0

        fun parseExpression(): Double {
            depth++
            if (depth > MAX_DEPTH) throw IllegalArgumentException("Max expression depth exceeded")
            return try {
                var left = parseTerm()
                while (pos < input.length) {
                    val ch = input[pos]
                    if (ch == '+' || ch == '-') {
                        pos++
                        val right = parseTerm()
                        left = if (ch == '+') left + right else left - right
                    } else {
                        break
                    }
                }
                left
            } finally {
                depth--
            }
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
                } else {
                    break
                }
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
