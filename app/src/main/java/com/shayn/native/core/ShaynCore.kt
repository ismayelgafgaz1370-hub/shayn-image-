package com.shayn.app.core

data class ShaynCoreResult(
    val text: String,
    val intent: ShaynIntent,
    val handledLocally: Boolean,
    val knowledgeRoute: ShaynKnowledgeRoute? = null
)

enum class ShaynIntent {
    GREETING,
    IDENTITY,
    HELP,
    SIMPLE_MATH,
    KNOWLEDGE_QUERY,
    UNKNOWN
}

class ShaynCore {

    fun respond(input: String): ShaynCoreResult {
        val text = normalize(input)
        val intent = detectIntent(text)
        val route = ShaynKnowledgeRouter.route(text)

        return when (intent) {
            ShaynIntent.GREETING ->
                ShaynCoreResult("سلام اسماعیل 🌹 در خدمتم.", intent, true, route)

            ShaynIntent.IDENTITY ->
                ShaynCoreResult("من شاین هستم؛ هسته محلی شاین فعلاً مسئول پردازش و پاسخ‌های پایه است.", intent, true, route)

            ShaynIntent.HELP ->
                ShaynCoreResult(
                    "هسته شاین پیام را تحلیل می‌کند، نیت را تشخیص می‌دهد و برای پرسش‌های دانشی مسیر موضوعی را تا سطح زیرحوزه مشخص می‌کند.",
                    intent,
                    true,
                    route
                )

            ShaynIntent.SIMPLE_MATH ->
                solveSimpleMath(text)?.let {
                    ShaynCoreResult(it, intent, true, route)
                } ?: fallback(intent, route)

            ShaynIntent.KNOWLEDGE_QUERY ->
                ShaynCoreResult(
                    knowledgeResponse(route),
                    intent,
                    false,
                    route
                )

            ShaynIntent.UNKNOWN ->
                fallback(intent, route)
        }
    }

    private fun normalize(value: String): String =
        value.trim()
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace(Regex("\\s+"), " ")

    private fun detectIntent(text: String): ShaynIntent = when {
        text.matches(Regex("^(سلام|درود|خوبی|چطوری|hello|hi).*$", RegexOption.IGNORE_CASE)) ->
            ShaynIntent.GREETING
        text.contains("اسمت چیه") || text.contains("تو کی هستی") ||
            (text.contains("شاین") && text.contains("کی")) ->
            ShaynIntent.IDENTITY
        text.contains("کمک") || text.contains("چه کار") || text.contains("قابلیت") ->
            ShaynIntent.HELP
        text.matches(Regex("^[0-9۰-۹+\\-*/().\\s]+$")) ->
            ShaynIntent.SIMPLE_MATH
        else ->
            if (ShaynKnowledgeRouter.route(text) != null) ShaynIntent.KNOWLEDGE_QUERY
            else ShaynIntent.UNKNOWN
    }

    private fun knowledgeResponse(route: ShaynKnowledgeRoute?): String =
        if (route != null) {
            "این پرسش در مسیر «" + route.domain + "» و زیرحوزه «" + route.subdomain +
                "» قرار گرفت. شاخص دانش شاین تا " + route.knowledgeCutoff +
                " تعریف شده و پاسخ factual باید از مدل، وب، فایل یا منبع متصل تأمین شود."
        } else {
            "برای این پرسش هنوز مسیر دانشی مشخصی پیدا نشد."
        }

    private fun solveSimpleMath(text: String): String? {
        val normalized = text
            .map { "۰۱۲۳۴۵۶۷۸۹".indexOf(it).takeIf { i -> i >= 0 }?.digitToChar() ?: it }
            .joinToString("")
            .replace(" ", "")

        val match = Regex("^([0-9]+)([+\\-*/])([0-9]+)$").matchEntire(normalized) ?: return null
        val a = match.groupValues[1].toLongOrNull() ?: return null
        val b = match.groupValues[3].toLongOrNull() ?: return null

        val result = when (match.groupValues[2]) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> if (b != 0L && a % b == 0L) a / b else return null
            else -> return null
        }
        return result.toString()
    }

    private fun fallback(intent: ShaynIntent, route: ShaynKnowledgeRoute?) =
        ShaynCoreResult(
            "پیام دریافت شد. برای پاسخ هوشمند به این درخواست، مدل هوش مصنوعی به هسته شاین متصل می‌شود.",
            intent,
            false,
            route
        )
}
