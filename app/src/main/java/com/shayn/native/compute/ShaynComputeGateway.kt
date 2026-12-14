package com.shayn.app.compute

import com.shayn.app.llm.ShaynLocalBrain

class ShaynComputeGateway(
    private val localBrain: ShaynLocalBrain,
    private val externalBackends: List<ComputeBackend> = emptyList()
) {
    private val localNode = ComputeNode(
        id = "local",
        kind = ComputeKind.LOCAL,
        model = "local-qwen",
        trusted = true
    )
    private val router = ComputeRouter()

    suspend fun complete(request: ComputeRequest): ComputeResult {
        val local = object : ComputeBackend {
            override val node: ComputeNode = localNode
            override suspend fun isAvailable() = true
            override suspend fun complete(request: ComputeRequest): ComputeResult {
                val started = System.currentTimeMillis()
                return ComputeResult(
                    localBrain.answer(request.prompt, request.history),
                    localNode.id,
                    System.currentTimeMillis() - started
                )
            }
        }

        val backends = listOf(local) + externalBackends
        val byId = backends.associateBy { it.node.id }
        var lastError: Exception? = null
        for (node in router.order(backends.map { it.node }, request)) {
            val backend = byId[node.id] ?: continue
            try {
                if (!backend.isAvailable()) continue
                return backend.complete(request)
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("هیچ مسیر محاسباتی در دسترس نیست.")
    }
}
