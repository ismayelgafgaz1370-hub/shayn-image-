package com.shayn.app.llm

data class ReasoningPlan(
    val thinking:Boolean,
    val maxTokens:Int,
    val instruction:String
)

class ReasoningRouter {
    fun plan(text:String):ReasoningPlan {
        val t = text.trim()
        val deep = Regex(
            "(تحلیل|استدلال|اثبات|مقایسه|چرا|چطور|حل کن|بررسی کن|اشکال|خطا|دیباگ|کد|برنامه|معماری|ریاضی|فیزیک|منطقی|مرحله به مرحله|دقیق|تحقیق|analy[sz]e|reason|debug|code|math)",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(t)
        val multiStep = t.length > 220 || Regex("(و بعد|سپس|اول.*بعد|چند مرحله|مرحله)", RegexOption.IGNORE_CASE).containsMatchIn(t)
        return if (deep || multiStep) {
            ReasoningPlan(true, 2048, "مسئله را دقیق تحلیل کن، فرض‌ها را جدا کن و سپس پاسخ نهایی روشن و قابل استفاده بده.")
        } else {
            ReasoningPlan(false, 1280, "منظور کاربر را از متن و زمینه بفهم و مستقیم و طبیعی پاسخ بده.")
        }
    }
}
