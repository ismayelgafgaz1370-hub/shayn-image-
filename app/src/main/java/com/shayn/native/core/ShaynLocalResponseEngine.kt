package com.shayn.app.core

import com.shayn.app.llm.ConversationContext
import com.shayn.app.llm.ReasoningPlan
import com.shayn.app.llm.ShaynMemoryStore

class ShaynLocalResponseEngine(
    private val memory: ShaynMemoryStore
) {
    private val fastRouter = FastResponseRouter(memory)
    private val context = ConversationContext()

    fun respond(
        prompt: String,
        history: List<Pair<Boolean, String>>,
        plan: ReasoningPlan
    ): String {
        fastRouter.resolve(prompt)?.let { return it.text }

        val selected = context.select(history, prompt)
        val normalized = normalize(prompt)
        val hasQuestionMark = prompt.trim().let { it.endsWith("?") || it.endsWith("؟") }

        if (isIdentityQuestion(normalized)) {
            return "من شاین هستم؛ دستیار خودت. می‌تونم با تکیه بر قابلیت‌های داخلی، حافظه، محاسبات و جست‌وجوی اینترنت کمکت کنم."
        }

        if (isHelpRequest(normalized)) {
            return "حتماً. بگو دقیقاً چه کاری می‌خوای انجام بدیم؛ مرحله‌به‌مرحله با خودت پیش می‌رم."
        }

        if (isFeelingQuestion(normalized)) {
            return "خوبم و آماده‌ام. بگو از کجا شروع کنیم."
        }

        if (isAcknowledgement(normalized)) {
            return "خوبه. متوجه شدم. ادامه بده؛ همین زمینه رو در مکالمه نگه می‌دارم و از همون‌جا پیش می‌ریم."
        }

        if (isFollowUp(normalized) && selected.isNotEmpty()) {
            return "بله، متوجه ادامه‌ی صحبتت شدم. بر اساس همین زمینه پیش می‌ریم؛ اگر منظورت بخش خاصی از صحبت قبلیه، همون رو بگو."
        }

        if (isQuestion(normalized, hasQuestionMark)) {
            return when {
                plan.thinking && selected.isNotEmpty() ->
                    "سؤالت رو گرفتم و زمینه‌ی صحبت قبلی رو هم در نظر گرفتم. در هسته فعلی شاین اطلاعات کافی برای پاسخ قطعی به این سؤال ذخیره نشده، بنابراین حدس نمی‌زنم."
                plan.thinking ->
                    "سؤالت رو گرفتم. برای پاسخ دقیق باید آن را از نظر منطقی و شواهد بررسی کنم. در هسته فعلی شاین اطلاعات کافی برای پاسخ قطعی به این سؤال ذخیره نشده، بنابراین حدس نمی‌زنم."
                else ->
                    "سؤالت رو گرفتم. برای این مورد در دانش داخلی فعلی شاین اطلاعات کافی ندارم و نمی‌خوام حدس بزنم."
            }
        }

        return when {
            normalized.length <= 80 ->
                "متوجه شدم. ادامه بده؛ زمینه‌ی صحبتت رو نگه می‌دارم و از همین‌جا پیش می‌ریم."
            else ->
                "متوجه شدم. موضوعت رو در زمینه‌ی مکالمه نگه داشتم. می‌تونیم قدم‌به‌قدم روی همین مسئله پیش بریم."
        }
    }

    private fun normalize(text: String): String =
        text.trim()
            .replace("‌", " ")
            .replace("ي", "ی")
            .replace("ك", "ک")
            .lowercase()
            .replace(Regex("[!?؟.,،؛:]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun isIdentityQuestion(text: String): Boolean =
        Regex("^(تو|شاین)\\s+(کی|چی)\\s+هستی$").matches(text) ||
            text.contains("خودت کی هستی") ||
            text.contains("شاین کیه")

    private fun isHelpRequest(text: String): Boolean =
        text == "کمک" || text.startsWith("کمکم کن") || text.startsWith("راهنمایی کن") ||
            text.contains("کمک لازم دارم") || text.contains("کمک میخوام") ||
            text.contains("کمک می‌خوام")

    private fun isFeelingQuestion(text: String): Boolean =
        text.contains("چطوری") || text.contains("حالت چطوره") || text.contains("خوبی") ||
            (text.contains("چه خبر") && text.length < 30)

    private fun isAcknowledgement(text: String): Boolean {
        if (text.isBlank()) return false

        val starts = listOf(
            "متوجه شدم", "فهمیدم", "گرفتم", "باشه فهمیدم", "باشه متوجه شدم",
            "درست شد", "اوکی فهمیدم", "حله", "حله فهمیدم"
        )
        if (starts.any { text == it || text.startsWith("$it ") }) return true

        val continuation = listOf(
            "ادامه بده", "ادامه بدیم", "بریم ادامه", "بریم جلو", "پیش بریم",
            "همین رو ادامه", "از همین جا", "از همین‌جا", "بزن بریم"
        )
        return continuation.any { text == it || text.startsWith("$it ") }
    }

    private fun isFollowUp(text: String): Boolean =
        text in setOf("خب", "بعدش", "پس چی", "یعنی چی", "درسته", "حالا چی") ||
            text.startsWith("خب ") || text.startsWith("پس ") || text.startsWith("حالا ")

    private fun isQuestion(text: String, hasQuestionMark: Boolean): Boolean =
        hasQuestionMark ||
            text.startsWith("چی ") || text.startsWith("چطور ") ||
            text.startsWith("چگونه ") || text.startsWith("چرا ") ||
            text.startsWith("آیا ") || text.startsWith("کدام ") ||
            text.startsWith("کدوم ") || text.startsWith("چقدر ") ||
            text.startsWith("چند ") || text.startsWith("کی ") ||
            text.startsWith("میشه ") || text.startsWith("میتونی ") ||
            text.startsWith("می‌تونی ") || text.startsWith("آیا میشه ")
}
