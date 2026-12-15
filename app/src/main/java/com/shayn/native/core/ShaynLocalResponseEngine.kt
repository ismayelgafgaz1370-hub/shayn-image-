package com.shayn.app.core

import com.shayn.app.llm.ReasoningPlan
import com.shayn.app.llm.ShaynMemoryStore

/**
 * Local response facade.
 *
 * Conversation behavior is delegated to ChatConversationOrchestrator so the
 * entry point stays small and the conversation architecture remains centralized.
 */
class ShaynLocalResponseEngine(
    memory: ShaynMemoryStore
) {
    private val orchestrator = ChatConversationOrchestrator(memory)

    fun respond(
        prompt: String,
        history: List<Pair<Boolean, String>>,
        plan: ReasoningPlan
    ): String = orchestrator.respond(prompt, history, plan)
}
