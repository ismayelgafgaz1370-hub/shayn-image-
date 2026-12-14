package com.shayn.app.llm

data class ReasoningPlan(
    val thinking: Boolean,
    val maxTokens: Int,
    val instruction: String,
    val method: ReasoningMethod = ReasoningMethod.MENTAL_MODEL
)

class ReasoningRouter(
    private val methodSelector: ReasoningMethodSelector = ReasoningMethodSelector()
) {
    fun plan(text: String): ReasoningPlan {
        val t = text.trim()
        val selection = methodSelector.select(t)
        val deep = Regex(
            "(تحلیل|استدلال|اثبات|مقایسه|چرا|چطور|حل کن|بررسی کن|اشکال|خطا|دیباگ|کد|برنامه|معماری|ریاضی|فیزیک|منطقی|مرحله به مرحله|دقیق|تحقیق|analy[sz]e|reason|debug|code|math)",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(t)
        val multiStep = t.length > 220 || Regex("(و بعد|سپس|اول.*بعد|چند مرحله|مرحله)", RegexOption.IGNORE_CASE).containsMatchIn(t)
        val needsDeep = deep || multiStep || selection.method != ReasoningMethod.MENTAL_MODEL

        return if (needsDeep) {
            ReasoningPlan(
                thinking = true,
                maxTokens = 1536,
                instruction = selection.instruction,
                method = selection.method
            )
        } else {
            ReasoningPlan(
                thinking = false,
                maxTokens = 768,
                instruction = selection.instruction,
                method = selection.method
            )
        }
    }
}
