package com.shayn.app.core

import com.shayn.app.llm.ShaynMemoryStore
import java.util.Locale
import kotlin.math.abs

data class FastResponse(
    val text: String,
    val kind: String
)

class FastResponseRouter(
    private val memory: ShaynMemoryStore
) {
    fun resolve(input: String): FastResponse? {
        val text = input.trim()
        if (text.isBlank()) return null

        greeting(text)?.let { return FastResponse(it, "greeting") }
        acknowledgement(text)?.let { return FastResponse(it, "conversation") }
        nameQuestion(text)?.let { return FastResponse(it, "memory") }
        capabilityQuestion(text)?.let { return FastResponse(it, "capability") }
        arithmetic(text)?.let { return FastResponse(it, "calculation") }

        return null
    }

    private fun greeting(text: String): String? = when (normalizeConversationText(text)) {
        "سلام", "سلام!", "سلام.", "سلام؟", "درود", "درود!", "درود.", "های", "hi", "hello" ->
            "سلام اسماعیل 🌹 در خدمتم."
        "خوبی", "خوبی؟", "حالت خوبه", "حالت خوبه؟" ->
            "ممنون، خوبم 🌹 در خدمتم."
        "خداحافظ", "خدانگهدار", "فعلا", "فعلاً" ->
            "خدانگهدار اسماعیل 🌹"
        else -> null
    }

    private fun acknowledgement(text: String): String? = when (normalizeConversationText(text)) {
        "باشه", "اوکی", "آره", "اره", "بله", "حتما", "حتماً", "ممنون", "مرسی", "خوبه", "خیلی خوب" ->
            when (normalizeConversationText(text)) {
                "ممنون", "مرسی" -> "خواهش می‌کنم 🌹"
                "خوبه", "خیلی خوب" -> "عالیه."
                "باشه", "اوکی" -> "باشه."
                else -> "حتماً."
            }
        else -> null
    }

    private fun capabilityQuestion(text: String): String? {
        val q = normalizeConversationText(text)
        if (!Regex("^(تو|شاین)\\s+(چی|چه)\\s+(کارهایی|کارهایی رو|کارا)\\s*(بلدی|میتونی|می تونی)\\??$").matches(q) &&
            !Regex("^(چه|چی)\\s+کارهایی\\s+(بلدی|میتونی|می تونی)\\??$").matches(q)
        ) return null
        return "می‌تونم در گفت‌وگو، حل مسئله، محاسبه، نگه‌داری زمینه و حافظه، جست‌وجوی وب، خبر و داده‌های زنده کمکت کنم."
    }

    private fun normalizeConversationText(text: String): String =
        text.trim()
            .replace("‌", " ")
            .replace("ي", "ی")
            .replace("ك", "ک")
            .lowercase(Locale.ROOT)
            .replace(Regex("[!?؟.,،؛:]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun nameQuestion(text: String): String? {
        val normalized = normalizeConversationText(text)

        if (!Regex("^(اسم|نام)\\s+(من\\s+)?(چیه|چیست|چی|یادت هست|یادت میاد)\\??$").matches(normalized)) {
            return null
        }

        val context = memory.context()
        val name = Regex("نام کاربر:\\s*(.+)").find(context)?.groupValues?.getOrNull(1)?.trim()
        return if (!name.isNullOrBlank()) "اسمت $name هست." else "هنوز اسمت رو در حافظه‌ام ندارم."
    }

    private fun arithmetic(text: String): String? {
        val normalized = text
            .replace("‌", "")
            .replace("٬", "")
            .replace(",", "")
            .replace("،", "")
            .replace("÷", "/")
            .replace("×", "*")
            .replace("−", "-")
            .replace("٫", ".")
            .map { persianDigit(it) }
            .joinToString("")

        val expression = normalized
            .removePrefix("حساب کن")
            .removePrefix("محاسبه کن")
            .removePrefix("جواب")
            .trim()

        if (expression.isEmpty() || expression.length > 80) return null
        if (!Regex("^[0-9+\\-*/%.()\\s]+$").matches(expression)) return null
        if (!Regex("[0-9]").containsMatchIn(expression)) return null

        return try {
            val value = ArithmeticParser(expression).parse()
            if (!value.isFinite() || abs(value) > 1e15) return null
            val formatted = if (abs(value - value.toLong()) < 1e-10) {
                value.toLong().toString()
            } else {
                String.format(Locale.US, "%.10f", value)
                    .trimEnd('0')
                    .trimEnd('.')
            }
            formatted
        } catch (_: Exception) {
            null
        }
    }

    private fun persianDigit(c: Char): Char = when (c) {
        '۰' -> '0'; '۱' -> '1'; '۲' -> '2'; '۳' -> '3'; '۴' -> '4'
        '۵' -> '5'; '۶' -> '6'; '۷' -> '7'; '۸' -> '8'; '۹' -> '9'
        else -> c
    }
}

private class ArithmeticParser(private val source: String) {
    private var index = 0

    fun parse(): Double {
        val value = expression()
        skipSpaces()
        if (index != source.length) error("unexpected")
        return value
    }

    private fun expression(): Double {
        var value = term()
        while (true) {
            skipSpaces()
            value = when {
                consume('+') -> value + term()
                consume('-') -> value - term()
                else -> return value
            }
        }
    }

    private fun term(): Double {
        var value = factor()
        while (true) {
            skipSpaces()
            value = when {
                consume('*') -> value * factor()
                consume('/') -> value / factor().also { if (it == 0.0) error("zero") }
                consume('%') -> value % factor()
                else -> return value
            }
        }
    }

    private fun factor(): Double {
        skipSpaces()
        if (consume('+')) return factor()
        if (consume('-')) return -factor()
        if (consume('(')) {
            val value = expression()
            if (!consume(')')) error("missing )")
            return value
        }

        val start = index
        var dots = 0
        while (index < source.length && (source[index].isDigit() || source[index] == '.')) {
            if (source[index] == '.') dots++
            if (dots > 1) error("number")
            index++
        }
        if (start == index) error("number")
        return source.substring(start, index).toDouble()
    }

    private fun consume(char: Char): Boolean {
        skipSpaces()
        if (index < source.length && source[index] == char) {
            index++
            return true
        }
        return false
    }

    private fun skipSpaces() {
        while (index < source.length && source[index].isWhitespace()) index++
    }
}
