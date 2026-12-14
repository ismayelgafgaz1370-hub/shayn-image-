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
        val route = ShaynKnowledgeRouter.route(text)
        val intent = detectIntent(text)

        return when (intent) {
            ShaynIntent.GREETING ->
                ShaynCoreResult("سلام اسماعیل 🌹 در خدمتم.", intent, true, route)

            ShaynIntent.IDENTITY ->
                ShaynCoreResult("من شاین هستم؛ هسته محلی و پایگاه دانش داخلی شاین را در اختیار دارم.", intent, true, route)

            ShaynIntent.HELP ->
                ShaynCoreResult(
                    "هسته شاین می‌تواند پیام را تحلیل کند، محاسبات پایه انجام دهد و از پایگاه دانش داخلی خودش برای مفاهیم علمی و تخصصی استفاده کند.",
                    intent,
                    true,
                    route
                )

            ShaynIntent.SIMPLE_MATH ->
                solveSimpleMath(text)?.let { ShaynCoreResult(it, intent, true, route) }
                    ?: fallback(intent, route)

            ShaynIntent.KNOWLEDGE_QUERY -> {
                val matches = ShaynKnowledgeBase.search(text)
                if (matches.isNotEmpty()) {
                    ShaynCoreResult(
                        knowledgeResponse(matches.first(), matches.drop(1)),
                        intent,
                        true,
                        route
                    )
                } else {
                    fallback(intent, route)
                }
            }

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
        ShaynKnowledgeBase.search(text, 1).isNotEmpty() ||
            ShaynKnowledgeRouter.route(text) != null ->
            ShaynIntent.KNOWLEDGE_QUERY
        else -> ShaynIntent.UNKNOWN
    }

    private fun knowledgeResponse(
        entry: ShaynKnowledgeEntry,
        related: List<ShaynKnowledgeEntry>
    ): String {
        val facts = if (entry.facts.isEmpty()) "" else
            "\n\n" + entry.facts.joinToString("\n") { "• " + it }
        val relatedText = if (related.isEmpty()) "" else
            "\n\nموضوعات مرتبط: " + related.joinToString("، ") { it.title }
        return "«" + entry.title + "»\n" +
            entry.summary +
            facts +
            relatedText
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
            "این موضوع در پایگاه دانش داخلی فعلی پاسخ کامل ندارد؛ مسیر آن در هسته شاین شناسایی شد.",
            intent,
            false,
            route
        )
}
