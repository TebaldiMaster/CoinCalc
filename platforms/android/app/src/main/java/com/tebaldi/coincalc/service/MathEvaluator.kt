package com.tebaldi.coincalc.service

import com.tebaldi.coincalc.model.isCrypto
import java.util.Locale

val copyStyles = listOf("pure", "sides", "terms")

object MathEvaluator {
    fun evaluate(raw: String): Double? = NativeCore.run(9, raw)?.toDoubleOrNull()

    /** The text for the clipboard, or the typed text if it is not a valid expression. */
    fun copiedFormula(raw: String, style: String, code: String, unit: String?, decimals: Int): String {
        // Two places would turn a small crypto amount into zero.
        val places = if (isCrypto(code)) maxOf(decimals, 8) else decimals
        return NativeCore.run(16, raw, style, unit ?: code, places) ?: raw
    }

    fun isMathExpression(raw: String): Boolean {
        val s = raw.trim()
        if (s.isEmpty()) return false
        val body = if (s.startsWith("-") || s.startsWith("+")) s.substring(1) else s
        return body.any { it in charArrayOf('+', '-', '*', '/', '×', '÷', '(', ')', '%') }
    }

    fun formatAmount(value: Double, decimals: Int): String = String.format(Locale.US, "%.${decimals}f", value)
}
