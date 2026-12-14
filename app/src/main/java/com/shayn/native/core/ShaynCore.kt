package com.shayn.app.core

import com.shayn.app.compute.ComputeRequest
import com.shayn.app.compute.ComputeResult
import com.shayn.app.compute.ShaynComputeGateway
import com.shayn.app.llm.ConversationContext
import com.shayn.app.llm.ResponseVerifier
import com.shayn.app.llm.ReasoningRouter
import com.shayn.app.llm.ShaynMemoryStore

data class ShaynTask(
    val prompt: String,
    val history: List<Pair<Boolean, String>>,
    val sensitive: Boolean = false
)

data class ShaynCoreResult(
    val text: String,
    val backendId: String,
    val latencyMs: Long
)

class ShaynCore(
    private val gateway: ShaynComputeGateway,
    private val memory: ShaynMemoryStore,
    private val context: ConversationContext = ConversationContext(),
    private val reasoning: ReasoningRouter = ReasoningRouter(),
    private val verifier: ResponseVerifier = ResponseVerifier()
) {
    suspend fun respond(task: ShaynTask): ShaynCoreResult {
        val prompt = task.prompt.trim()
        require(prompt.isNotEmpty()) { "پیام خالی است." }

        memory.rememberFrom(prompt)

        val selected = context.select(task.history, prompt)
        val plan = reasoning.plan(prompt)

        val enrichedHistory = selected.map { it.fromUser to it.text }

        val result: ComputeResult = gateway.complete(
            ComputeRequest(
                prompt = prompt,
                history = enrichedHistory,
                sensitive = task.sensitive,
                maxTokens = plan.maxTokens
            )
        )

        val verified = verifier.verify(prompt, result.text)

        return ShaynCoreResult(
            text = verified,
            backendId = result.backendId,
            latencyMs = result.latencyMs
        )
    }
}
