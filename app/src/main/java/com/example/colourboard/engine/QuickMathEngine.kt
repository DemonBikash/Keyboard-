package com.example.colourboard.engine

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

data class QuickMathResult(
    val rawExpression: String,
    val formattedResult: String,
    val endsWithEquals: Boolean
)

/**
 * Safe recursive-descent math expression evaluator for ColourBoard's Quick Math Strip.
 * Detects trailing expressions such as "25+75=", "120*3=", or "(15+5)*4".
 */
object QuickMathEngine {

    private val exprRegex = Regex("""([0-9]+(?:\.[0-9]+)?(?:\s*[\+\-\*×/÷%\^]\s*\(?[0-9]+(?:\.[0-9]+)?\)?)+|\([0-9\.\+\-\*×/÷%\^\s\(\)]+\))(=?)$""")

    fun evaluateTrailing(textBeforeCursor: String): QuickMathResult? {
        if (textBeforeCursor.isBlank()) return null
        val tail = textBeforeCursor.takeLast(48).trimEnd()
        val match = exprRegex.find(tail) ?: return null
        val expression = match.groupValues[1].trim()
        val hasEquals = match.groupValues[2] == "="
        // Require at least one operator
        if (expression.none { it in "+-*×/÷%^" }) return null

        val normalized = expression
            .replace('×', '*')
            .replace('÷', '/')
            .replace(" ", "")

        val value = runCatching { Parser(normalized).parse() }.getOrNull() ?: return null
        if (value.isNaN() || value.isInfinite()) return null

        val formatted = formatNumber(value)
        return QuickMathResult(
            rawExpression = expression,
            formattedResult = formatted,
            endsWithEquals = hasEquals
        )
    }

    private fun formatNumber(value: Double): String {
        val roundedInt = round(value)
        if (abs(value - roundedInt) < 1e-9 && abs(roundedInt) < 1e15) {
            return roundedInt.toLong().toString()
        }
        val rounded = round(value * 1_000_000.0) / 1_000_000.0
        val str = rounded.toString()
        return if (str.contains('.')) str.trimEnd('0').trimEnd('.') else str
    }

    private class Parser(private val input: String) {
        private var pos = 0

        fun parse(): Double {
            val result = parseAddSub()
            if (pos != input.length) throw IllegalArgumentException("Unexpected char at $pos")
            return result
        }

        private fun parseAddSub(): Double {
            var left = parseMulDiv()
            while (pos < input.length) {
                when (input[pos]) {
                    '+' -> { pos++; left += parseMulDiv() }
                    '-' -> { pos++; left -= parseMulDiv() }
                    else -> return left
                }
            }
            return left
        }

        private fun parseMulDiv(): Double {
            var left = parsePower()
            while (pos < input.length) {
                when (input[pos]) {
                    '*' -> { pos++; left *= parsePower() }
                    '/' -> {
                        pos++
                        val divisor = parsePower()
                        if (abs(divisor) < 1e-12) throw ArithmeticException("Division by zero")
                        left /= divisor
                    }
                    '%' -> {
                        pos++
                        val divisor = parsePower()
                        if (abs(divisor) < 1e-12) throw ArithmeticException("Modulo by zero")
                        left %= divisor
                    }
                    else -> return left
                }
            }
            return left
        }

        private fun parsePower(): Double {
            var base = parseUnary()
            if (pos < input.length && input[pos] == '^') {
                pos++
                val expVal = parsePower()
                base = base.pow(expVal)
            }
            return base
        }

        private fun parseUnary(): Double {
            if (pos < input.length && input[pos] == '-') {
                pos++
                return -parseUnary()
            }
            if (pos < input.length && input[pos] == '+') {
                pos++
                return parseUnary()
            }
            return parsePrimary()
        }

        private fun parsePrimary(): Double {
            if (pos >= input.length) throw IllegalArgumentException("Unexpected end")
            if (input[pos] == '(') {
                pos++
                val inner = parseAddSub()
                if (pos >= input.length || input[pos] != ')') {
                    throw IllegalArgumentException("Missing closing paren")
                }
                pos++
                return inner
            }
            val start = pos
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                pos++
            }
            if (start == pos) throw IllegalArgumentException("Expected number at $pos")
            return input.substring(start, pos).toDouble()
        }
    }
}
