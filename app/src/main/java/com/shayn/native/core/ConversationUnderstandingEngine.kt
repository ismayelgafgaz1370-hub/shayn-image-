package com.shayn.app.core

import com.shayn.app.llm.ContextMessage

enum class DialogueIntent { GREETING, THANKS, APOLOGY, IDENTITY, CAPABILITY, FEELING, QUESTION, FOLLOW_UP, COMMAND, STATEMENT, CASUAL }
enum class QuestionKind { NONE, DEFINITION, HOW_TO, WHY, COMPARISON, CHOICE, CAUSE, FACT, OPINION, FOLLOW_UP }

data class ConversationFrame(
    val normalized: String, val intent: DialogueIntent, val questionKind: QuestionKind,
    val topic: String, val goal: String, val references: List<String>,
    val context: List<ContextMessage>, val lastUser: String, val lastAssistant: String,
    val userName: String, val confidence: Double
)

class ConversationUnderstandingEngine {
    fun understand(prompt: String, context: List<ContextMessage>, userName: String): ConversationFrame {
        val normalized = normalize(prompt)
        val lastUser = context.lastOrNull { it.fromUser }?.text.orEmpty()
        val lastAssistant = context.lastOrNull { !it.fromUser }?.text.orEmpty()
        val question = hasQuestionMark(prompt) || looksLikeQuestion(normalized)
        val questionKind = detectQuestionKind(normalized, question)
        val intent = when {
            isGreeting(normalized) -> DialogueIntent.GREETING
            isThanks(normalized) -> DialogueIntent.THANKS
            isApology(normalized) -> DialogueIntent.APOLOGY
            isIdentity(normalized) -> DialogueIntent.IDENTITY
            isCapability(normalized) -> DialogueIntent.CAPABILITY
            isFeeling(normalized) -> DialogueIntent.FEELING
            isFollowUp(normalized) -> DialogueIntent.FOLLOW_UP
            question -> DialogueIntent.QUESTION
            isCommand(normalized) -> DialogueIntent.COMMAND
            isCasual(normalized) -> DialogueIntent.CASUAL
            else -> DialogueIntent.STATEMENT
        }
        val references = extractReferences(normalized)
        val topic = extractTopic(normalized, lastUser, lastAssistant, references)
        val goal = detectGoal(questionKind, intent)
        return ConversationFrame(normalized, intent, questionKind, topic, goal, references, context,
            lastUser, lastAssistant, userName, confidence(intent, topic, questionKind))
    }

    private fun detectQuestionKind(t: String, question: Boolean): QuestionKind {
        if (!question) return QuestionKind.NONE
        return when {
            t.contains("چرا") || t.contains("علت") || t.contains("دلیل") -> QuestionKind.WHY
            t.startsWith("چطور ") || t.startsWith("چگونه ") || t.contains(" چطور ") ||
                t.contains(" چگونه ") || t.contains("روش") || t.contains("راه ") -> QuestionKind.HOW_TO
            t.contains("فرق") || t.contains("تفاوت") || t.contains("مقایسه") -> QuestionKind.COMPARISON
            t.contains("کدوم") || t.contains("کدام") || t.contains("بهتره") || t.contains("بهتر است") -> QuestionKind.CHOICE
            t.contains("چیست") || t.contains("چیه") || t.startsWith("چی ") || t.startsWith("چه ") -> QuestionKind.DEFINITION
            t.contains("نظر") || t.contains("نظرت") -> QuestionKind.OPINION
            t.startsWith("خب ") || t == "بعدش" || t == "حالا چی" || t == "یعنی چی" -> QuestionKind.FOLLOW_UP
            else -> QuestionKind.FACT
        }
    }

    private fun detectGoal(kind: QuestionKind, intent: DialogueIntent): String = when {
        intent == DialogueIntent.COMMAND -> "انجام دادن درخواست"
        kind == QuestionKind.HOW_TO -> "یادگیری یا انجام کار"
        kind == QuestionKind.WHY -> "فهم علت و رابطه"
        kind == QuestionKind.COMPARISON || kind == QuestionKind.CHOICE -> "مقایسه و تصمیم"
        kind == QuestionKind.DEFINITION -> "فهم مفهوم"
        kind == QuestionKind.OPINION -> "ارزیابی و دیدگاه"
        kind == QuestionKind.FOLLOW_UP -> "ادامه دادن موضوع قبلی"
        kind == QuestionKind.FACT -> "دریافت اطلاعات"
        intent == DialogueIntent.STATEMENT -> "ادامه یا روشن کردن گفتگو"
        else -> "گفتگوی طبیعی"
    }

    private fun extractTopic(t: String, lastUser: String, lastAssistant: String, references: List<String>): String {
        if (references.isNotEmpty()) {
            val base = listOf(lastUser, lastAssistant).firstOrNull { it.isNotBlank() }.orEmpty()
            val candidate = topicFrom(base)
            if (candidate.isNotBlank()) return candidate
        }
        val direct = topicFrom(t)
        if (direct.isNotBlank()) return direct
        return topicFrom(lastUser).ifBlank { topicFrom(lastAssistant) }
    }

    private fun topicFrom(text: String): String {
        val cleaned = normalize(text)
            .replace(Regex("^(چرا|چطور|چگونه|آیا|خب|پس|حالا|یعنی)\\s+"), "")
            .replace(Regex("\\s+(چیست|چیه|چطور|چگونه|چرا)\\s*$"), "").trim()
        if (cleaned.length < 3) return ""
        val stop = setOf("من","تو","او","ما","شما","این","اون","همون","یک","برای","با","به","از","در","را","که","می","میشه","میتونی")
        return cleaned.split(" ").filter { it.length > 1 && it !in stop }.take(8).joinToString(" ")
    }

    private fun extractReferences(t: String): List<String> = buildList {
        if (Regex("(^|\\s)(این|اون|همین|همون)(\\s|$)").containsMatchIn(t)) add("اشاره به موضوع قبلی")
        if (Regex("(^|\\s)(بعدش|حالا|پس)(\\s|$)").containsMatchIn(t)) add("ادامه مسیر قبلی")
        if (t.startsWith("چرا") || t == "یعنی چی") add("وابستگی به پاسخ قبلی")
    }

    private fun isCommand(t: String) = t.startsWith("انجام بده") || t.startsWith("درستش کن") ||
        t.startsWith("بساز") || t.startsWith("بررسی کن") || t.startsWith("چک کن") || t.startsWith("ادامه بده")
    private fun isCasual(t: String) = t in setOf("باشه","اوکی","خوبه","عالیه","حله","آره","اره","نه","بله","حتما","حتماً")
    private fun isGreeting(t: String) = t == "سلام" || t == "درود" || t == "های" || t == "hi" || t == "hello" || t.startsWith("سلام ") || t.startsWith("درود ")
    private fun isThanks(t: String) = t.contains("ممنون") || t.contains("مرسی") || t.contains("متشکرم") || t.contains("دمت گرم")
    private fun isApology(t: String) = t.contains("ببخشید") || t.contains("معذرت") || t.contains("شرمنده")
    private fun isIdentity(t: String) = t.contains("خودت کی هستی") || t.contains("شاین کیه") || Regex("^(تو|شاین)\\s+(کی|چی)\\s+هستی$").matches(t)
    private fun isCapability(t: String) = t.contains("چه کار") && (t.contains("بلدی") || t.contains("میتونی") || t.contains("می تونی"))
    private fun isFeeling(t: String) = t == "چطوری" || t == "حالت چطوره" || t == "خوبی" || t == "تو چطوری" || t == "حالت خوبه"
    private fun isFollowUp(t: String) = t in setOf("خب","بعدش","پس چی","یعنی چی","درسته","حالا چی") || t.startsWith("خب ") || t.startsWith("پس ") || t.startsWith("حالا ")
    private fun looksLikeQuestion(t: String) = t.startsWith("چی ") || t.startsWith("چطور ") || t.startsWith("چگونه ") ||
        t.startsWith("چرا ") || t.startsWith("آیا ") || t.startsWith("کدام ") || t.startsWith("کدوم ") ||
        t.startsWith("چقدر ") || t.startsWith("چند ") || t.startsWith("کی ") || t.startsWith("میشه ") ||
        t.startsWith("میتونی ") || t.contains(" میشه ") || t.contains(" میتونی ") || t.contains(" می‌تونی ")
    private fun hasQuestionMark(t: String) = t.trim().endsWith("?") || t.trim().endsWith("؟")
    private fun confidence(intent: DialogueIntent, topic: String, kind: QuestionKind): Double {
        var score = 0.55
        if (intent != DialogueIntent.STATEMENT) score += 0.15
        if (topic.isNotBlank()) score += 0.2
        if (kind != QuestionKind.NONE) score += 0.1
        return score.coerceAtMost(1.0)
    }
    private fun normalize(text: String) = text.trim().replace("‌", " ").replace("ي", "ی").replace("ك", "ک")
        .lowercase().replace(Regex("[!?؟.,،؛:]+"), " ").replace(Regex("\\s+"), " ").trim()
}
