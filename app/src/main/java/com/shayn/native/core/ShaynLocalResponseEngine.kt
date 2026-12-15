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
        val lastAssistant = selected.lastOrNull { !it.fromUser }?.text.orEmpty()
        val lastUser = selected.lastOrNull { it.fromUser }?.text.orEmpty()
        val name = memory.context()
            .lineSequence()
            .firstOrNull { it.startsWith("نام کاربر:") }
            ?.substringAfter(":")
            ?.trim()
            .orEmpty()

        if (isIdentityQuestion(normalized)) {
            return "من شاینم؛ دستیار خودت. اینجام که باهات گفت‌وگو کنم، مسئله رو بفهمم و تا جایی که توانایی داخلی دارم واقعاً کمکت کنم."
        }

        if (isHelpRequest(normalized)) {
            return "حتماً. بگو چی لازم داری؛ اول منظورت رو می‌فهمم، بعد قدم‌به‌قدم باهات جلو می‌رم."
        }

        if (isGreeting(normalized)) {
            return if (name.isNotBlank()) "سلام $name! 👋 خوبی؟ بگو ببینم امروز روی چی کار کنیم." else "سلام! 👋 خوبی؟ بگو ببینم امروز روی چی کار کنیم."
        }

        if (isThanks(normalized)) {
            return when {
                normalized.contains("خیلی") -> "خواهش می‌کنم 😊 خوشحالم که به دردت خورد."
                else -> "خواهش می‌کنم 🌹"
            }
        }

        if (isApology(normalized)) {
            return "اشکالی نداره. بریم از همون جایی که لازم داری ادامه بدیم."
        }

        if (isFeelingQuestion(normalized)) {
            return "خوبم 😊 آماده‌ام. تو چطوری؟"
        }

        if (isPositiveAck(normalized)) {
            return when {
                lastAssistant.isNotBlank() -> "آره، گرفتم. بریم جلو؛ لازم نیست دوباره از اول توضیح بدی."
                else -> "حتماً. بگو ادامه‌ش رو از کجا بگیریم."
            }
        }

        if (isNegativeAck(normalized)) {
            return "باشه، پس اون مسیر رو کنار می‌ذاریم. بگو کدوم بخش رو ترجیح می‌دی تغییر بدیم."
        }

        if (isAcknowledgement(normalized)) {
            return contextualContinuation(selected, lastAssistant)
        }

        if (isFollowUp(normalized)) {
            return when {
                normalized == "بعدش" || normalized == "حالا چی" ->
                    "بعدش رو با هم جلو می‌بریم. فقط بگو می‌خوای از کدوم بخش ادامه بدیم."
                normalized.contains("یعنی چی") ->
                    "یعنی می‌خوام دقیقاً بر اساس چیزی که گفتی جلو برم، نه اینکه از خودم چیزی حدس بزنم."
                normalized.contains("درسته") ->
                    "تا اینجا بله. اگر منظورت بخش خاصی از حرف قبلیه، همون بخش رو بگو تا دقیق بررسیش کنیم."
                else ->
                    contextualContinuation(selected, lastAssistant)
            }
        }

        if (isQuestion(normalized, hasQuestionMark)) {
            return answerQuestionNaturally(
                normalized = normalized,
                hasContext = selected.isNotEmpty(),
                lastUser = lastUser,
                lastAssistant = lastAssistant,
                thinking = plan.thinking
            )
        }

        if (looksLikeContinuation(normalized) && selected.isNotEmpty()) {
            return "آره، گرفتم منظورت رو. لازم نیست دوباره همه‌ی ماجرا رو توضیح بدی؛ از همین زمینه ادامه می‌دیم."
        }

        if (isShortCasualMessage(normalized)) {
            return when {
                normalized.contains("باشه") -> "باشه 🙂"
                normalized.contains("اوکی") -> "اوکی، گرفتم."
                normalized.contains("خوبه") -> "عالیه 😊"
                normalized.contains("حله") -> "حله، بریم جلو."
                else -> "آره، بگو."
            }
        }

        return when {
            selected.isNotEmpty() && normalized.length <= 90 ->
                "آره، دارم دنبالش می‌کنم. منظورت اینه که «" + compact(prompt) + "» رو در ادامه‌ی همین بحث بررسی کنیم؟"
            selected.isNotEmpty() ->
                "گرفتم. حرفت رو در ادامه‌ی همین مکالمه در نظر می‌گیرم. اگر بخوای، می‌تونیم همین موضوع رو قدم‌به‌قدم باز کنیم."
            else ->
                "گرفتم. بگو دقیقاً می‌خوای با این موضوع به چه نتیجه‌ای برسیم تا از همون‌جا شروع کنیم."
        }
    }

    private fun answerQuestionNaturally(
        normalized: String,
        hasContext: Boolean,
        lastUser: String,
        lastAssistant: String,
        thinking: Boolean
    ): String {
        if (normalized.contains("اسم من") || normalized.contains("نام من")) {
            val context = memory.context()
            val remembered = Regex("نام کاربر:\\s*(.+)").find(context)?.groupValues?.getOrNull(1)
            return if (!remembered.isNullOrBlank()) "آره، یادت هست؛ اسمت $remembered هست." else "هنوز اسمت رو توی حافظه‌ام ندارم."
        }

        if (normalized.contains("چی کار") || normalized.contains("چه کار") || normalized.contains("چه کاری")) {
            return "می‌تونم با گفت‌وگو، حل مسئله، محاسبه، نگه‌داشتن زمینه و حافظه، و جست‌وجوی اینترنت کمکت کنم. برای کارهای پیچیده هم اول مسئله رو می‌شکافم و بعد جلو می‌رم."
        }

        return when {
            hasContext && lastAssistant.isNotBlank() ->
                "سؤالت رو گرفتم. با توجه به حرف‌های قبلی، می‌فهمم دنبال ادامه‌ی همون موضوعی؛ اما برای این بخش اطلاعات کافی ندارم و نمی‌خوام الکی جواب بسازم."
            thinking ->
                "سؤالت رو گرفتم. برای جواب دقیق باید مسئله رو بررسی کنم؛ در هسته‌ی فعلی اطلاعات کافی برای پاسخ قطعی این مورد ندارم، پس حدس نمی‌زنم."
            else ->
                "سؤالت رو فهمیدم، ولی اطلاعات داخلی کافی برای جواب مطمئنش ندارم. نمی‌خوام جواب ساختگی بدم."
        }
    }

    private fun contextualContinuation(
        selected: List<com.shayn.app.llm.ContextMessage>,
        lastAssistant: String
    ): String {
        return when {
            lastAssistant.isNotBlank() -> "حتماً. همون بحث رو نگه داشتم؛ از اینجا ادامه می‌دیم."
            selected.isNotEmpty() -> "حتماً، زمینه‌ی صحبت هست. بریم ادامه."
            else -> "حتماً، بگو از کجا ادامه بدیم."
        }
    }

    private fun isGreeting(text: String): Boolean =
        text in setOf("سلام", "درود", "های", "hello", "hi") ||
            text.startsWith("سلام ") || text.startsWith("درود ")

    private fun isThanks(text: String): Boolean =
        text.contains("ممنون") || text.contains("مرسی") || text.contains("متشکرم") ||
            text.contains("دمت گرم")

    private fun isApology(text: String): Boolean =
        text.contains("ببخشید") || text.contains("معذرت") || text.contains("شرمنده")

    private fun isIdentityQuestion(text: String): Boolean =
        Regex("^(تو|شاین)\\s+(کی|چی)\\s+هستی$").matches(text) ||
            text.contains("خودت کی هستی") || text.contains("شاین کیه")

    private fun isHelpRequest(text: String): Boolean =
        text == "کمک" || text.startsWith("کمکم کن") || text.startsWith("راهنمایی کن") ||
            text.contains("کمک لازم دارم") || text.contains("کمک میخوام") ||
            text.contains("کمک می‌خوام")

    private fun isFeelingQuestion(text: String): Boolean =
        text.contains("چطوری") || text.contains("حالت چطوره") || text.contains("خوبی") ||
            (text.contains("چه خبر") && text.length < 30)

    private fun isPositiveAck(text: String): Boolean =
        text in setOf("باشه", "اوکی", "آره", "اره", "بله", "حتما", "حتماً", "خوبه", "عالیه", "حله")

    private fun isNegativeAck(text: String): Boolean =
        text in setOf("نه", "نخیر", "نه ممنون", "ولش کن", "بیخیال", "بی خیال")

    private fun isAcknowledgement(text: String): Boolean {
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

    private fun looksLikeContinuation(text: String): Boolean =
        text.startsWith("پس ") || text.startsWith("یعنی ") || text.startsWith("منظورم ") ||
            text.startsWith("همون ") || text.startsWith("این ") || text.startsWith("اون ")

    private fun isShortCasualMessage(text: String): Boolean =
        text.length <= 24 && !isQuestion(text, false)

    private fun isQuestion(text: String, hasQuestionMark: Boolean): Boolean =
        hasQuestionMark ||
            text.startsWith("چی ") || text.startsWith("چطور ") ||
            text.startsWith("چگونه ") || text.startsWith("چرا ") ||
            text.startsWith("آیا ") || text.startsWith("کدام ") ||
            text.startsWith("کدوم ") || text.startsWith("چقدر ") ||
            text.startsWith("چند ") || text.startsWith("کی ") ||
            text.startsWith("میشه ") || text.startsWith("میتونی ") ||
            text.startsWith("می‌تونی ") || text.startsWith("آیا میشه ") ||
            text.contains(" میشه ") || text.contains(" می‌تونی ")

    private fun compact(text: String): String =
        text.trim().replace(Regex("\\s+"), " ").take(70)

    private fun normalize(text: String): String =
        text.trim()
            .replace("‌", " ")
            .replace("ي", "ی")
            .replace("ك", "ک")
            .lowercase()
            .replace(Regex("[!?؟.,،؛:]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
