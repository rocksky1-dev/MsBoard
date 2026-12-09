package com.rocksky.msboard.utils

import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object MathEvaluator {

    fun evaluateRaw(expression: String): Double? {
        val clean = expression.trim().lowercase()
            .replace("×", "*")
            .replace("÷", "/")
            .replace(" ", "")
        if (clean.isEmpty()) return null
        return runCatching { Parser(clean).parse() }.getOrNull()
    }

    fun evaluate(expression: String): String {
        val clean = expression.trim().lowercase()
            .replace("×", "*")
            .replace("÷", "/")
            .replace(" ", "")
        if (clean.isEmpty()) return "Enter an expression like (25*4)+sqrt(144)"
        return try {
            val res = Parser(clean).parse()
            if (res % 1.0 == 0.0 && res in -1e12..1e12) {
                "= ${res.toLong()}"
            } else {
                "= ${"%.4f".format(res).trimEnd('0').trimEnd('.')}"
            }
        } catch (e: Exception) {
            "Could not parse expression. Try e.g. 12*8+5, sqrt(256), sin(30)"
        }
    }

    private class Parser(private val str: String) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) throw RuntimeException("Unexpected: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> x /= parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                eat(')'.code)
            } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                x = str.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code) {
                while (ch in 'a'.code..'z'.code) nextChar()
                val func = str.substring(startPos, pos)
                x = parseFactor()
                x = when (func) {
                    "sqrt" -> sqrt(x)
                    "sin" -> sin(Math.toRadians(x))
                    "cos" -> cos(Math.toRadians(x))
                    "tan" -> tan(Math.toRadians(x))
                    else -> throw RuntimeException("Unknown func: $func")
                }
            } else {
                throw RuntimeException("Unexpected: ${ch.toChar()}")
            }

            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}
