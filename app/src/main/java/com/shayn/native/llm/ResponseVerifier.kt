package com.shayn.app.llm

class ResponseVerifier {
    fun verify(userText:String, answer:String):String {
        var result = answer
            .replace(Regex("""<think>[\\s\\S]*?</think>"""), "")
            .replace(Regex("""(?m)^\\s*(assistant|شاین)\\s*:\\s*"""), "")
            .trim()

        if (result.isBlank()) return "نتوانستم پاسخ قابل اعتمادی تولید کنم."
        if (result.length > 12000) result = result.take(12000).trimEnd()

        val repeatedLines = result.lines().filter { it.isNotBlank() }
            .groupingBy { it.trim() }.eachCount().any { it.value >= 3 && it.key.length > 20 }
        if (repeatedLines) {
            result = result.lines().distinct().joinToString("\n").trim()
        }

        if (result.length < 3 && userText.trim().length > 8) {
            return "پاسخ کافی برای این درخواست تولید نشد."
        }
        return result
    }
}
