package com.example.applocker

/**
 * Gerçekten çalışan, basit bir hesap makinesi motoru.
 * Sadece +, -, x, ÷ ve tek işlemlik zincirleri destekler (örn. 12 + 7 x 2 soldan sağa).
 */
class CalculatorEngine {

    private var expression = StringBuilder()

    fun currentExpression(): String = expression.toString()

    fun onDigit(digit: Char) {
        expression.append(digit)
    }

    fun onOperator(op: Char) {
        if (expression.isEmpty()) return
        val last = expression.last()
        if (last in "+-x÷") {
            expression.setCharAt(expression.length - 1, op)
        } else {
            expression.append(op)
        }
    }

    fun onDot() {
        val lastNumber = expression.split(Regex("[+\\-x÷]")).lastOrNull() ?: ""
        if (!lastNumber.contains('.')) expression.append('.')
    }

    fun onClear() {
        expression = StringBuilder()
    }

    fun onBackspace() {
        if (expression.isNotEmpty()) expression.deleteCharAt(expression.length - 1)
    }

    /** = tuşuna basınca sonucu hesaplar ve expression'ı sonuca eşitler. */
    fun evaluate(): String {
        val raw = expression.toString()
        if (raw.isEmpty()) return "0"

        val tokens = Regex("(\\d+\\.?\\d*)|([+\\-x÷])").findAll(raw).map { it.value }.toList()
        if (tokens.isEmpty()) return "0"

        var result = tokens[0].toDoubleOrNull() ?: 0.0
        var i = 1
        while (i < tokens.size - 1) {
            val op = tokens[i]
            val next = tokens[i + 1].toDoubleOrNull() ?: 0.0
            result = when (op) {
                "+" -> result + next
                "-" -> result - next
                "x" -> result * next
                "÷" -> if (next != 0.0) result / next else Double.NaN
                else -> result
            }
            i += 2
        }

        val formatted = if (result == result.toLong().toDouble()) {
            result.toLong().toString()
        } else {
            result.toString()
        }
        expression = StringBuilder(formatted)
        return formatted
    }
}
