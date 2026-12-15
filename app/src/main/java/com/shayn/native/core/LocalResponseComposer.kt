package com.shayn.app.core

import com.shayn.app.llm.ReasoningPlan

/**
 * Builds responses from semantic intent, topic and context.
 * It avoids a one-template-per-phrase routing table.
 */
class LocalResponseComposer {
    fun compose(frame: ConversationFrame, plan: ReasoningPlan): String = when (frame.intent) {
        DialogueIntent.GREETING -> greeting(frame)
        DialogueIntent.THANKS -> if (frame.lastAssistant.isNotBlank()) "خواهش می‌کنم 😊 ادامه بدیم." else "خواهش می‌کنم 😊"
        DialogueIntent.APOLOGY -> "اشکالی نداره؛ ادامه بده."
        DialogueIntent.IDENTITY -> "من شاینم؛ دستیار خودت. سعی می‌کنم منظور، زمینه و هدفت رو از کل مکالمه در نظر بگیرم، نه فقط چند کلمه از پیام آخر."
        DialogueIntent.CAPABILITY -> capability()
        DialogueIntent.FEELING -> "خوبم 😊 حواسم به گفت‌وگومون هست. تو چطوری؟"
        DialogueIntent.CASUAL -> casual(frame)
        DialogueIntent.FOLLOW_UP -> followUp(frame)
        DialogueIntent.COMMAND -> command(frame)
        DialogueIntent.QUESTION -> answerQuestion(frame, plan)
        DialogueIntent.STATEMENT -> respondToStatement(frame)
    }

    private fun greeting(frame: ConversationFrame): String =
        if (frame.userName.isNotBlank()) "سلام \${frame.userName}! 👋 خوش اومدی. \${continuationHint(frame)}"
        else "سلام! 👋 خوش اومدی. \${continuationHint(frame)}"

    private fun continuationHint(frame: ConversationFrame): String =
        if (frame.topic.isNotBlank()) "موضوع «\${frame.topic}» رو هم در نظر می‌گیرم؛ بگو از کدوم بخش شروع کنیم."
        else "بگو امروز روی چی کار کنیم."

    private fun capability(): String =
        "می‌تونم گفت‌وگو رو در زمینه نگه دارم، حافظه و محاسبه داخلی داشته باشم، مسئله رو مرحله‌به‌مرحله بررسی کنم و برای اطلاعات روز یا اطلاعاتی که باید از اینترنت بررسی بشه از موتور جست‌وجوی مستقل استفاده کنم."

    private fun casual(frame: ConversationFrame): String = when (frame.normalized) {
        "باشه", "اوکی" -> if (frame.lastAssistant.isNotBlank()) "باشه، از همون‌جا ادامه می‌دیم." else "باشه، بگو."
        "خوبه", "عالیه" -> "خوبه 😊 بریم جلو."
        "حله" -> "حله، ادامه می‌دیم."
        else -> "حتماً."
    }

    private fun followUp(frame: ConversationFrame): String = when {
        frame.topic.isNotBlank() && frame.lastAssistant.isNotBlank() ->
            "آره، ادامه‌ی همون موضوع «\${frame.topic}»؛ از آخرین نکته‌ای که گفتیم جلو می‌ریم."
        frame.lastAssistant.isNotBlank() ->
            "ادامه می‌دیم؛ لازم نیست از اول توضیح بدی. بگو روی کدوم بخش پاسخ قبلی تمرکز کنیم."
        else -> "بگو منظورت از ادامه کدوم بخشه تا همون مسیر رو دنبال کنم."
    }

    private fun command(frame: ConversationFrame): String =
        if (frame.topic.isNotBlank())
            "باشه. درخواستت درباره «\${frame.topic}» رو گرفتم. مسیر انجامش رو مشخص می‌کنم و قدم‌های لازم رو جلو می‌بریم."
        else
            "باشه. درخواستت رو گرفتم؛ از همین‌جا مرحله‌به‌مرحله جلو می‌ریم."

    private fun answerQuestion(frame: ConversationFrame, plan: ReasoningPlan): String {
        if (frame.topic.isBlank()) {
            return if (frame.lastAssistant.isNotBlank())
                "سؤالت به پاسخ قبلی وابسته به نظر می‌رسه، اما موضوع مشخصی در خود پیام نیست. همون بخش قبلی که منظورت هست رو بگو تا دقیق ادامه بدم."
            else
                "موضوع اصلی سؤال داخل پیام مشخص نیست. اسم موضوع یا چیزی که می‌خوای درباره‌اش بدونی رو بگو تا دقیق جواب بدم."
        }
        val topic = frame.topic
        return when (frame.questionKind) {
            QuestionKind.DEFINITION ->
                "اگر منظورت «\$topic» هست، سؤال تو درباره مفهومشه. اول تعریف دقیقش رو می‌دیم، بعد ویژگی‌های اصلی و یک مثال مرتبط رو بررسی می‌کنیم."
            QuestionKind.HOW_TO ->
                "برای «\$topic» هدفت روش انجام کاره. پاسخ مناسب باید از پیش‌نیاز شروع بشه، بعد مراحل اصلی رو به ترتیب بده و در پایان نتیجه یا خطاهای رایج رو بررسی کنه."
            QuestionKind.WHY, QuestionKind.CAUSE ->
                "در مورد «\$topic» سؤال تو دنبال علت و رابطه است. باید علت‌های اصلی رو از نتیجه جدا کنیم و اگر چند عامل وجود داره، نقش هرکدوم رو مشخص کنیم."
            QuestionKind.COMPARISON, QuestionKind.CHOICE ->
                "برای «\$topic» باید معیارهای مقایسه رو کنار هم بذاریم؛ بعد مزایا، محدودیت‌ها و شرایط مناسب هر گزینه رو بررسی کنیم تا انتخاب فقط بر اساس یک ویژگی نباشه."
            QuestionKind.OPINION ->
                "درباره «\$topic» می‌شه دیدگاه داد، ولی بهتره بین واقعیت قابل بررسی و نظر شخصی جدا کنیم. اگر موضوع تصمیم‌گیریه، معیارها رو هم وارد مقایسه می‌کنیم."
            QuestionKind.FOLLOW_UP -> followUp(frame)
            QuestionKind.FACT, QuestionKind.NONE ->
                if (plan.thinking)
                    "سؤال درباره «\$topic» است و نیاز به بررسی چند بخش دارد. اول موضوع را دقیق می‌کنیم، سپس شواهد یا قواعد مرتبط را کنار هم می‌گذاریم و نتیجه را بدون حدس بیان می‌کنیم."
                else
                    "سؤال درباره «\$topic» است. می‌تونم پاسخ رو بر اساس همین زمینه جلو ببرم؛ اگر منظورت بخش خاصی از «\$topic» است، همان بخش را مشخص کن."
        }
    }

    private fun respondToStatement(frame: ConversationFrame): String = when {
        frame.topic.isNotBlank() && frame.references.isNotEmpty() ->
            "گرفتم؛ منظورت همچنان «\${frame.topic}» است. این پیام رو کنار حرف قبلی می‌ذارم تا از موضوع خارج نشیم."
        frame.topic.isNotBlank() ->
            "گرفتم؛ موضوع صحبتت «\${frame.topic}» است. می‌تونیم از همین‌جا ادامه بدیم و وارد جزئیاتش بشیم."
        frame.lastAssistant.isNotBlank() ->
            "گرفتم. حرفت رو در ادامه‌ی پاسخ قبلی در نظر می‌گیرم تا مسیر گفتگو حفظ بشه."
        else -> "گرفتم. ادامه بده؛ موضوع رو از روی پیام‌های بعدی دقیق‌تر می‌کنم."
    }
}
