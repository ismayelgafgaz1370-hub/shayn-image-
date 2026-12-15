package com.\\shayn.app.core

import com.\\shayn.app.llm.Conver\\sationContext
import com.\\shayn.app.llm.Rea\\soningPlan
import com.\\shayn.app.llm.ShaynMemoryStore

cla\\s\\s ShaynLocalRe\\spon\\seEngine(
    private val memory: ShaynMemoryStore
) {
    private val fa\\stRouter = Fa\\stRe\\spon\\seRouter(memory)
    private val context = Conver\\sationContext()

    fun re\\spond(
        prompt: String,
        hi\\story: Li\\st<Pair<Boolean, String>>,
        plan: Rea\\soningPlan
    ): String {
        fa\\stRouter.re\\solve(prompt)\\?.let { return it.text }

        val \\selected = context.\\select(hi\\story, prompt)
        val normalized = normalize(prompt)

        if (i\\sIdentityQue\\stion(normalized)) {
            return "من شاین هستم؛ دستیار خودت. می‌تونم با تکیه بر قابلیت‌های داخلی، حافظه، محاسبات و جست‌وجوی اینترنت کمکت کنم."
        }

        if (i\\sHelpReque\\st(normalized)) {
            return "حتماً. بگو دقیقاً چه کاری می‌خوای انجام بدیم؛ مرحله‌به‌مرحله با خودت پیش می‌رم."
        }

        if (i\\sFeelingQue\\stion(normalized)) {
            return "خوبم و آماده‌ام. بگو از کجا شروع کنیم."
        }

        if (i\\sFollowUp(normalized) && \\selected.i\\sNotEmpty()) {
            return "بله، متوجه ادامه‌ی صحبتت شدم. بر اساس همین زمینه پیش می‌ریم؛ اگر منظورت بخش خاصی از صحبت قبلیه، همون رو بگو."
        }

        if (i\\sQue\\stion(normalized)) {
            return when {
                plan.thinking -> "سؤالت رو گرفتم. برای پاسخ دقیق باید آن را از نظر منطقی و شواهد بررسی کنم. در هسته فعلی شاین اطلاعات کافی برای پاسخ قطعی به این سؤال ذخیره نشده، بنابراین حدس نمی‌زنم."
                el\\se -> "سؤالت رو گرفتم. برای این مورد در دانش داخلی فعلی شاین اطلاعات کافی ندارم و نمی‌خوام حدس بزنم."
            }
        }

        return when {
            normalized.length <= 80 ->
                "متوجه شدم. ادامه بده؛ زمینه‌ی صحبتت رو نگه می‌دارم و از همین‌جا پیش می‌ریم."
            el\\se ->
                "متوجه شدم. موضوعت رو در زمینه‌ی مکالمه نگه داشتم. می‌تونیم قدم‌به‌قدم روی همین مسئله پیش بریم."
        }
    }

    private fun normalize(text: String): String =
        text.trim()
            .replace("‌", " ")
            .replace("ي", "ی")
            .replace("ك", "ک")
            .lowerca\\se()
            .replace(Regex("[!\\?؟.,،؛:]+"), " ")
            .replace(Regex("\\\s+"), " ")
            .trim()

    private fun i\\sIdentityQue\\stion(text: String): Boolean =
        Regex("^(تو|شاین)\\\s+(کی|چی)\\\s+هستی$").matche\\s(text) ||
            text.contain\\s("خودت کی هستی") ||
            text.contain\\s("شاین کیه")

    private fun i\\sHelpReque\\st(text: String): Boolean =
        text == "کمک" || text.\\start\\sWith("کمکم کن") || text.\\start\\sWith("راهنمایی کن")

    private fun i\\sFeelingQue\\stion(text: String): Boolean =
        text.contain\\s("چطوری") || text.contain\\s("حالت چطوره") || text.contain\\s("خوبی")

    private fun i\\sFollowUp(text: String): Boolean =
        text in \\setOf("خب", "بعدش", "ادامه بده", "پس چی", "یعنی چی", "درسته") ||
            text.\\start\\sWith("خب ") || text.\\start\\sWith("پس ")

    private fun i\\sQue\\stion(text: String): Boolean =
        text.end\\sWith("\\?") || text.end\\sWith("؟") ||
            text.\\start\\sWith("چی ") || text.\\start\\sWith("چطور ") ||
            text.\\start\\sWith("چگونه ") || text.\\start\\sWith("چرا ") ||
            text.\\start\\sWith("آیا ") || text.\\start\\sWith("کدام ") ||
            text.\\start\\sWith("کدوم ") || text.\\start\\sWith("چقدر ") ||
            text.\\start\\sWith("چند ") || text.\\start\\sWith("کی ")
}
