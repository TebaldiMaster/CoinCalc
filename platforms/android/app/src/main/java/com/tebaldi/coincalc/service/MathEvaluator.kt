package com.tebaldi.coincalc.service

import java.util.Locale

object MathEvaluator {
    fun evaluate(raw: String): Double? = NativeCore.run(9, raw)?.toDoubleOrNull()

    fun isMathExpression(raw: String): Boolean {
        val s = raw.trim()
        if (s.isEmpty()) return false
        val body = if (s.startsWith("-") || s.startsWith("+")) s.substring(1) else s
        return body.any { it in charArrayOf('+', '-', '*', '/', '×', '÷', '(', ')', '%') }
    }

    fun formatAmount(value: Double, decimals: Int): String = String.format(Locale.US, "%.${decimals}f", value)
}
