package com.shayn.app.core

import com.shayn.app.llm.ConversationContext
import com.shayn.app.llm.ContextMessage
import com.shayn.app.llm.ReasoningPlan
import com.shayn.app.llm.ShaynMemoryStore

/**
 * Conversation-first orchestration layer.
 * Interprets the message with conversation context before selecting a response path.
 * Local/deterministic: no external LLM, API, GPU or cloud dependency.
 */
class ChatConversationOrchestrator(
    private val memory: ShaynMemoryStore
) {
    private val context = ConversationContext()
    private val fastRouter = FastResponseRouter(memory)

    fun respond(
        prompt: String,
        history: List<Pair<Boolean, String>>,
        plan: ReasoningPlan
    ): String {
        val normalized = normalize(prompt)
        if (normalized.isBlank()) return "بگو؛ گوش می‌دم."

        val selected = context.select(history, prompt)
        val state = ConversationState.from(selected, normalized, prompt, memory)

        // Specialized deterministic paths are selected only after context inspection.
        fastRouter.resolve(prompt)
            ?.takeIf { it.kind == "calculation" }
            ?.let { return it.text }

        return when (state.intent) {
            ConversationIntent.GREETING -> greeting(state)
            ConversationIntent.THANKS -> thanks(state)
            ConversationIntent.APOLOGY -> "اشکالی نداره. ادامه بدیم."
            ConversationIntent.IDENTITY -> identity()
            ConversationIntent.CAPABILITY -> capability()
            ConversationIntent.FEELING -> feeling(state)
            ConversationIntent.ACKNOWLEDGEMENT -> acknowledgement(state)
            ConversationIntent.FOLLOW_UP -> followUp(state)
            ConversationIntent.QUESTION -> question(state, plan)
            ConversationIntent.CONTINUATION -> continuation(state)
            ConversationIntent.CASUAL -> casual(state)
            ConversationIntent.STATEMENT -> statement(state)
        }
    }

    private fun greeting(state: ConversationState): String =
        if (state.name.isNotBlank()) "سلام ${state.name}! 👋 خوش اومدی. بگو ببینم امروز از کجا شروع کنیم."
        else "سلام! 👋 خوش اومدی. بگو ببینم امروز از کجا شروع کنیم."

    private fun thanks(state: ConversationState): String =
        if (state.hasRecentAssistant) "خواهش می‌کنم 😊 ادامه بدیم." else "خواهش می‌کنم 🌹"

    private fun identity(): String =
        "من شاینم؛ دستیار خودت. سعی می‌کنم قبل از جواب دادن منظور و زمینه‌ی حرفت رو بفهمم و اگر ابزار یا توانایی مناسب لازم باشه، همون مسیر رو انتخاب کنم."

    private fun capability(): String =
        "می‌تونم باهات گفت‌وگو کنم، زمینه‌ی مکالمه و حافظه رو نگه دارم، محاسبه و استدلال انجام بدم و برای اطلاعات روز از مسیر جست‌وجوی مستقل استفاده کنم."

    private fun feeling(state: ConversationState): String =
        if (state.hasRecentAssistant) "خوبم 😊 هنوز همین‌جام و بحثمون رو هم نگه داشتم. تو چطوری؟"
        else "خوبم 😊 تو چطوری؟"

    private fun acknowledgement(state: ConversationState): String =
        when {
            state.lastAssistant.isNotBlank() -> "آره، گرفتم. همون زمینه رو نگه داشتم؛ از همین‌جا ادامه می‌دیم."
            state.lastUser.isNotBlank() -> "گرفتم. ادامه‌ی حرفت رو بگو."
            else -> "حتماً. بریم جلو."
        }

    private fun followUp(state: ConversationState): String =
        when {
            state.normalized == "بعدش" || state.normalized == "حالا چی" ->
                if (state.lastAssistant.isNotBlank())
                    "بعد از همون مرحله‌ای که گفتیم، قدم بعدی اینه که نتیجه رو بررسی کنیم و ببینیم چه چیزی هنوز باقی مونده."
                else
                    "بگو منظور از «بعدش» کدوم بخشه تا دقیق از همون‌جا ادامه بدم."
            state.normalized == "یعنی چی" ->
                if (state.lastAssistant.isNotBlank())
                    "منظورم اینه که حرف قبلی رو در کنار سؤال جدیدت در نظر بگیریم، نه اینکه سؤال رو جدا از مکالمه جواب بدیم."
                else
                    "منظورت از «یعنی چی» رو بگو تا دقیق همون بخش رو توضیح بدم."
            state.normalized == "درسته" ->
                "اگر منظورت حرف قبلیمه، می‌تونم همون ادعا رو دقیق‌تر بررسی کنم؛ بگو کدوم بخشش برات مهمه."
            else -> acknowledgement(state)
        }

    private fun question(state: ConversationState, plan: ReasoningPlan): String {
        if (state.isNameQuestion) {
            return if (state.name.isNotBlank()) "آره، اسمت ${state.name} هست."
            else "هنوز اسمت رو در حافظه‌ام ندارم."
        }

        if (state.isCapabilityQuestion) return capability()

        return when {
            state.lastAssistant.isNotBlank() ->
                "سؤالت رو در ادامه‌ی همین بحث می‌بینم. برای جواب دقیق، باید خود موضوع سؤال رو بررسی کنم؛ نمی‌خوام فقط از روی چند کلمه حدس بزنم."
            plan.thinking ->
                "سؤالت رو گرفتم. این مورد نیاز به بررسی و استدلال داره؛ بدون اطلاعات کافی جواب قطعی نمی‌سازم."
            else ->
                "سؤالت رو گرفتم. برای اینکه جواب بی‌ربط ندم، باید موضوع دقیقش رو مشخص کنم؛ اگر منظورت همون بحث قبلیه، از همون زمینه ادامه می‌دم."
        }
    }

    private fun continuation(state: ConversationState): String =
        when {
            state.lastAssistant.isNotBlank() -> "آره، منظورت رو در ادامه‌ی بحث گرفتم. لازم نیست از اول توضیح بدی؛ از همین زمینه جلو می‌ریم."
            state.lastUser.isNotBlank() -> "گرفتم. ادامه‌ی حرفت رو بگو تا همین مسیر رو دنبال کنیم."
            else -> "حتماً، ادامه بده."
        }

    private fun casual(state: ConversationState): String =
        when {
            state.normalized == "باشه" || state.normalized == "اوکی" -> "باشه، گرفتم."
            state.normalized == "خوبه" || state.normalized == "عالیه" -> "عالیه 😊"
            state.normalized == "حله" -> "حله، بریم جلو."
            else -> "آره، بگو."
        }

    private fun statement(state: ConversationState): String =
        if (state.hasRecentAssistant)
            "گرفتم. این حرفت رو کنار چیزی که قبل‌تر گفتی می‌ذارم تا پاسخ بعدی از موضوع خارج نشه."
        else
            "گرفتم. موضوع رو در نظر می‌گیرم؛ ادامه بده تا دقیق‌تر جلو بریم."

    private fun normalize(text: String): String =
        text.trim().replace("‌", " ").replace("ي", "ی").replace("ك", "ک")
            .lowercase().replace(Regex("[!?؟.,،؛:]+"), " ")
            .replace(Regex("\\s+"), " ").trim()

    private enum class ConversationIntent {
        GREETING, THANKS, APOLOGY, IDENTITY, CAPABILITY, FEELING,
        ACKNOWLEDGEMENT, FOLLOW_UP, QUESTION, CONTINUATION, CASUAL, STATEMENT
    }

    private data class ConversationState(
        val normalized: String,
        val selected: List<ContextMessage>,
        val lastAssistant: String,
        val lastUser: String,
        val name: String,
        val hasRecentAssistant: Boolean,
        val isNameQuestion: Boolean,
        val isCapabilityQuestion: Boolean,
        val intent: ConversationIntent
    ) {
        companion object {
            fun from(
                selected: List<ContextMessage>,
                normalized: String,
                originalPrompt: String,
                memory: ShaynMemoryStore
            ): ConversationState {
                val lastAssistant = selected.lastOrNull { !it.fromUser }?.text.orEmpty()
                val lastUser = selected.lastOrNull { it.fromUser }?.text.orEmpty()
                val name = Regex("نام کاربر:\\s*(.+)").find(memory.context())
                    ?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val questionMark = originalPrompt.trim().endsWith("?") || originalPrompt.trim().endsWith("؟")
                val nameQuestion = normalized.contains("اسم من") || normalized.contains("نام من")
                val capabilityQuestion = normalized.contains("چه کار") &&
                    (normalized.contains("بلدی") || normalized.contains("میتونی") || normalized.contains("می تونی"))

                val intent = when {
                    isGreeting(normalized) -> ConversationIntent.GREETING
                    isThanks(normalized) -> ConversationIntent.THANKS
                    isApology(normalized) -> ConversationIntent.APOLOGY
                    isIdentity(normalized) -> ConversationIntent.IDENTITY
                    nameQuestion || capabilityQuestion -> ConversationIntent.QUESTION
                    isCapability(normalized) -> ConversationIntent.CAPABILITY
                    isFeeling(normalized) -> ConversationIntent.FEELING
                    isAcknowledgement(normalized) -> ConversationIntent.ACKNOWLEDGEMENT
                    isFollowUp(normalized) -> ConversationIntent.FOLLOW_UP
                    isQuestion(normalized, questionMark) -> ConversationIntent.QUESTION
                    isContinuation(normalized) && selected.isNotEmpty() -> ConversationIntent.CONTINUATION
                    isCasual(normalized) -> ConversationIntent.CASUAL
                    else -> ConversationIntent.STATEMENT
                }

                return ConversationState(
                    normalized, selected, lastAssistant, lastUser, name,
                    lastAssistant.isNotBlank(), nameQuestion, capabilityQuestion, intent
                )
            }

            private fun isGreeting(t: String) =
                t == "سلام" || t == "درود" || t == "های" || t == "hello" || t == "hi" ||
                    t.startsWith("سلام ") || t.startsWith("درود ")

            private fun isThanks(t: String) =
                t.contains("ممنون") || t.contains("مرسی") || t.contains("متشکرم") || t.contains("دمت گرم")

            private fun isApology(t: String) =
                t.contains("ببخشید") || t.contains("معذرت") || t.contains("شرمنده")

            private fun isIdentity(t: String) =
                t.contains("خودت کی هستی") || t.contains("شاین کیه") ||
                    Regex("^(تو|شاین)\\s+(کی|چی)\\s+هستی$").matches(t)

            private fun isCapability(t: String) =
                t.contains("چه کارهایی") &&
                    (t.contains("بلدی") || t.contains("میتونی") || t.contains("می تونی"))

            private fun isFeeling(t: String) =\n                t == "چطوری" || t == "حالت چطوره" || t == "خوبی" ||\n                    t == "تو چطوری" || t == "حالت خوبه"

            private fun isAcknowledgement(t: String) =
                listOf("متوجه شدم", "فهمیدم", "گرفتم", "باشه فهمیدم", "اوکی فهمیدم", "درست شد", "حله")
                    .any { t == it || t.startsWith("$it ") } ||
                    listOf("ادامه بده", "ادامه بدیم", "بریم ادامه", "بریم جلو", "پیش بریم", "از همین جا", "از همین‌جا")
                        .any { t == it || t.startsWith("$it ") }

            private fun isFollowUp(t: String) =
                t in setOf("خب", "بعدش", "پس چی", "یعنی چی", "درسته", "حالا چی") ||
                    t.startsWith("خب ") || t.startsWith("پس ") || t.startsWith("حالا ")

            private fun isQuestion(t: String, mark: Boolean) =
                mark || t.startsWith("چی ") || t.startsWith("چطور ") || t.startsWith("چگونه ") ||
                    t.startsWith("چرا ") || t.startsWith("آیا ") || t.startsWith("کدام ") ||
                    t.startsWith("کدوم ") || t.startsWith("چقدر ") || t.startsWith("چند ") ||
                    t.startsWith("کی ") || t.startsWith("میشه ") || t.startsWith("میتونی ") ||
                    t.startsWith("می‌تونی ") || t.contains(" میشه ") || t.contains(" می‌تونی ")

            private fun isContinuation(t: String) =
                t.startsWith("پس ") || t.startsWith("یعنی ") || t.startsWith("منظورم ") ||
                    t.startsWith("همون ") || t.startsWith("این ") || t.startsWith("اون ")

            private fun isCasual(t: String) =\n                t in setOf("باشه", "اوکی", "خوبه", "عالیه", "حله", "آره", "اره", "نه", "بله")
        }
    }
}
