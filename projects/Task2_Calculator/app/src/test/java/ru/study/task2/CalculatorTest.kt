package ru.study.task2

import org.junit.Assert.assertEquals
import org.junit.Test

class CalculatorTest {
    private fun result(vararg keys: String): String =
        Calculator().apply { keys.forEach(::press) }.display

    @Test
    fun operations() {
        assertEquals("15", result("7", "+", "8", "="))
        assertEquals("-1", result("7", "−", "8", "="))
        assertEquals("56", result("7", "×", "8", "="))
        assertEquals("3.5", result("7", "÷", "2", "="))
    }

    @Test
    fun decimalAndChaining() {
        assertEquals("0.3", result("0", ".", "1", "+", "0", ".", "2", "="))
        assertEquals("20", result("2", "+", "3", "×", "4", "="))
        assertEquals("8", result("2", "+", "3", "=", "="))
        assertEquals("8", result("2", "+", "3", "=", "8", "="))
    }

    @Test
    fun correctionsAndErrors() {
        assertEquals("4", result("9", "+", "−", "5", "="))
        assertEquals("0", result("9", "C"))
        assertEquals("1", result("1", "2", "⌫"))
        assertEquals("-9", result("9", "±"))
        assertEquals("Ошибка", result("1", "÷", "0", "="))
        assertEquals("2", result("1", "÷", "0", "=", "2"))
    }

    @Test
    fun clearEntryAndComma() {
        assertEquals("12.5", result("9", "+", "8", "CE", "3", ",", "5", "="))
        assertEquals("9", result("9", "+", "8", "CE", "="))
        assertEquals("3", result("9", "+", "8", "C", "3", "="))
    }

    @Test
    fun percentages() {
        assertEquals("0.25", result("2", "5", "%"))
        assertEquals("220", result("2", "0", "0", "+", "1", "0", "%", "="))
        assertEquals("180", result("2", "0", "0", "−", "1", "0", "%", "="))
        assertEquals("20", result("2", "0", "0", "×", "1", "0", "%", "="))
        assertEquals("40", result("2", "0", "÷", "5", "0", "%", "="))
    }

    @Test
    fun stateRestoration() {
        val c =
            Calculator().apply {
                press("9")
                press("+")
            }
        val restored =
            Calculator().apply {
                restore(c.save())
                press("1")
                press("=")
            }
        assertEquals("10", restored.display)
    }
}
