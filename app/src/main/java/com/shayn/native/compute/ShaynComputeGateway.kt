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

        // Local-first: ordinary chat must not wait for external network checks.
        try {
            return local.complete(request)
        } catch (localError: Exception) {
            var lastError: Exception = localError
            val backends = listOf(local) + externalBackends
            val byId = backends.associateBy { it.node.id }

            for (node in router.order(backends.map { it.node }, request)
                .filter { it.kind != ComputeKind.LOCAL }) {
                val backend = byId[node.id] ?: continue
                try {
                    if (!backend.isAvailable()) continue
                    return backend.complete(request)
                } catch (e: Exception) {
                    lastError = e
                }
            }
            throw lastError
        }
    }
}
