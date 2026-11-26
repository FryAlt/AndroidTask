package ru.study.task2

import java.math.BigDecimal
import java.math.MathContext

class Calculator {
    var display = "0"
        private set

    private var accumulator: BigDecimal? = null
    private var pending: String? = null
    private var fresh = true
    private var lastOp: String? = null
    private var lastValue: BigDecimal? = null

    fun save() =
        arrayListOf(
            display,
            accumulator?.toPlainString() ?: "",
            pending ?: "",
            fresh.toString(),
            lastOp ?: "",
            lastValue?.toPlainString() ?: "",
        )

    fun restore(s: ArrayList<String>?) {
        if (s == null) return
        display = s[0]
        accumulator = s[1].toBigDecimalOrNull()
        pending = s[2].ifEmpty { null }
        fresh = s[3].toBoolean()
        lastOp = s[4].ifEmpty { null }
        lastValue = s[5].toBigDecimalOrNull()
    }

    fun press(key: String) {
        if (key == "C") {
            display = "0"
            accumulator = null
            pending = null
            fresh = true
            lastOp = null
            lastValue = null
            return
        }
        if (display == "Ошибка") press("C")
        try {
            when {
                key.length == 1 && key[0].isDigit() -> {
                    if (fresh) {
                        if (pending == null) {
                            lastOp = null
                            lastValue = null
                        }
                        display = key
                        fresh = false
                    } else if (display.length < 16)
                        display = if (display == "0") key else display + key
                }
                key == "." || key == "," -> {
                    if (fresh) {
                        if (pending == null) {
                            lastOp = null
                            lastValue = null
                        }
                        display = "0."
                        fresh = false
                    } else if (!display.contains('.')) display += "."
                }
                key == "CE" -> {
                    display = "0"
                    fresh = false
                    lastOp = null
                    lastValue = null
                }
                key == "%" -> {
                    val fraction = display.toBigDecimal().movePointLeft(2)
                    val value = when (pending) {
                        "+", "−" -> accumulator!!.multiply(fraction, MathContext.DECIMAL64)
                        else -> fraction
                    }
                    show(value)
                    fresh = pending == null
                    lastOp = null
                    lastValue = null
                }
                key == "±" -> {
                    if (display.toBigDecimal().signum() != 0)
                        display = if (display.startsWith('-')) display.drop(1) else "-$display"
                    fresh = false
                }
                key == "⌫" -> {
                    if (!fresh)
                        display =
                            display.dropLast(1).takeUnless { it.isEmpty() || it == "-" } ?: "0"
                }
                key == "=" -> {
                    val op = pending ?: lastOp
                    val rhs = if (pending != null) display.toBigDecimal() else lastValue
                    if (op != null && rhs != null) {
                        show(calculate(accumulator ?: display.toBigDecimal(), rhs, op))
                        lastOp = op
                        lastValue = rhs
                        accumulator = null
                        pending = null
                    }
                    fresh = true
                }
                key in listOf("+", "−", "×", "÷") -> {
                    val value = display.toBigDecimal()
                    if (pending != null && !fresh) show(calculate(accumulator!!, value, pending!!))
                    accumulator = display.toBigDecimal()
                    pending = key
                    fresh = true
                    lastOp = null
                    lastValue = null
                }
            }
        } catch (_: ArithmeticException) {
            display = "Ошибка"
            accumulator = null
            pending = null
            lastOp = null
            lastValue = null
            fresh = true
        }
    }

    private fun show(value: BigDecimal) {
        display = value.stripTrailingZeros().toPlainString()
    }

    private fun calculate(a: BigDecimal, b: BigDecimal, op: String): BigDecimal =
        when (op) {
            "+" -> a.add(b, MathContext.DECIMAL64)
            "−" -> a.subtract(b, MathContext.DECIMAL64)
            "×" -> a.multiply(b, MathContext.DECIMAL64)
            else -> a.divide(b, MathContext.DECIMAL64)
        }
}
