package com.shayn.app.core

import com.shayn.app.llm.ConversationContext
import com.shayn.app.llm.ReasoningPlan
import com.shayn.app.llm.ShaynMemoryStore

/**
 * Central conversation path:
 * context -> semantic understanding -> response composition.
 * No external LLM, API, GPU or cloud inference is used.
 */
class ChatConversationOrchestrator(
    private val memory: ShaynMemoryStore
) {
    private val context = ConversationContext()
    private val understanding = ConversationUnderstandingEngine()
    private val composer = LocalResponseComposer()
    private val fastRouter = FastResponseRouter(memory)

    fun respond(
        prompt: String,
        history: List<Pair<Boolean, String>>,
        plan: ReasoningPlan
    ): String {
        if (prompt.trim().isBlank()) return "بگو؛ گوش می‌دم."

        val selected = context.select(history, prompt)
        val userName = Regex("نام کاربر:\\s*(.+)")
            .find(memory.context())?.groupValues?.getOrNull(1)?.trim().orEmpty()

        // Calculation is the only fast deterministic specialization and is
        // selected after context is available.
        fastRouter.resolve(prompt)
            ?.takeIf { it.kind == "calculation" }
            ?.let { return it.text }

        val frame = understanding.understand(
            prompt = prompt,
            context = selected,
            userName = userName
        )
        return composer.compose(frame, plan)
    }
}
