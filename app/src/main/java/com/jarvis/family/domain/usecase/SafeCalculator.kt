package com.jarvis.family.domain.usecase

import kotlin.math.pow

/** Recursive-descent arithmetic evaluator. Never uses scripting or dynamic code execution. */
object SafeCalculator {
    fun evaluate(raw: String): Double? = Parser(raw).parse()

    private class Parser(inputRaw: String) {
        private val input = inputRaw.replace(Regex("[^0-9.+\\-*/^()\\s]"), "").trim()
        private var pos = 0

        private fun peek(): Char? = input.getOrNull(pos)
        private fun skipSpaces() { while (peek()?.isWhitespace() == true) pos++ }

        fun parse(): Double? {
            if (input.isEmpty() || !input.any { it.isDigit() }) return null
            val result = expression() ?: return null
            skipSpaces()
            return if (pos == input.length) result else null
        }

        private fun expression(): Double? {
            var left = term() ?: return null
            skipSpaces()
            while (peek() == '+' || peek() == '-') {
                val op = input[pos++]
                val right = term() ?: return null
                left = if (op == '+') left + right else left - right
                if (left.isNaN() || left.isInfinite()) return null
            }
            return left
        }

        private fun term(): Double? {
            var left = power() ?: return null
            skipSpaces()
            while (peek() == '*' || peek() == '/') {
                val op = input[pos++]
                val right = power() ?: return null
                left = if (op == '*') left * right else {
                    if (right == 0.0) return null
                    left / right
                }
                if (left.isNaN() || left.isInfinite()) return null
            }
            return left
        }

        private fun power(): Double? {
            var left = factor() ?: return null
            skipSpaces()
            while (peek() == '^') {
                pos++
                val right = power() ?: return null
                left = left.pow(right)
                if (left.isNaN() || left.isInfinite()) return null
            }
            return left
        }

        private fun factor(): Double? {
            skipSpaces()
            if (peek() == '+') { pos++; return factor()?.let { +it } }
            if (peek() == '-') { pos++; return factor()?.let { -it } }
            if (peek() == '(') {
                pos++
                val value = expression() ?: return null
                skipSpaces()
                if (peek() != ')') return null
                pos++
                return value
            }
            val start = pos
            while (peek()?.let { it.isDigit() || it == '.' } == true) pos++
            return input.substring(start, pos).toDoubleOrNull()
        }
    }
}
