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

        if (isIdentityQuestion(normalized)) {
            return "من شاین هستم؛ دستیار خودت. می‌تونم با تکیه بر قابلیت‌های داخلی، حافظه، محاسبات و جست‌وجوی اینترنت کمکت کنم."
        }

        if (isHelpRequest(normalized)) {
            return "حتماً. بگو دقیقاً چه کاری می‌خوای انجام بدیم؛ مرحله‌به‌مرحله با خودت پیش می‌رم."
        }

        if (isFeelingQuestion(normalized)) {
            return "خوبم و آماده‌ام. بگو از کجا شروع کنیم."
        }

        if (isFollowUp(normalized) && selected.isNotEmpty()) {
            return "بله، متوجه ادامه‌ی صحبتت شدم. بر اساس همین زمینه پیش می‌ریم؛ اگر منظورت بخش خاصی از صحبت قبلیه، همون رو بگو."
        }

        if (isQuestion(normalized)) {
            return when {
                plan.thinking -> "سؤالت رو گرفتم. برای پاسخ دقیق باید آن را از نظر منطقی و شواهد بررسی کنم. در هسته فعلی شاین اطلاعات کافی برای پاسخ قطعی به این سؤال ذخیره نشده، بنابراین حدس نمی‌زنم."
                else -> "سؤالت رو گرفتم. برای این مورد در دانش داخلی فعلی شاین اطلاعات کافی ندارم و نمی‌خوام حدس بزنم."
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
        text == "کمک" || text.startsWith("کمکم کن") || text.startsWith("راهنمایی کن")

    private fun isFeelingQuestion(text: String): Boolean =
        text.contains("چطوری") || text.contains("حالت چطوره") || text.contains("خوبی")

    private fun isFollowUp(text: String): Boolean =
        text in setOf("خب", "بعدش", "ادامه بده", "پس چی", "یعنی چی", "درسته") ||
            text.startsWith("خب ") || text.startsWith("پس ")

    private fun isQuestion(text: String): Boolean =
        text.endsWith("?") || text.endsWith("؟") ||
            text.startsWith("چی ") || text.startsWith("چطور ") ||
            text.startsWith("چگونه ") || text.startsWith("چرا ") ||
            text.startsWith("آیا ") || text.startsWith("کدام ") ||
            text.startsWith("کدوم ") || text.startsWith("چقدر ") ||
            text.startsWith("چند ") || text.startsWith("کی ")
}
