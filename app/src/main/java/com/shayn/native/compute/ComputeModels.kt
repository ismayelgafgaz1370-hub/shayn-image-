package com.shayn.app.compute

data class ComputeRequest(
    val prompt: String,
    val history: List<Pair<Boolean, String>>,
    val sensitive: Boolean = false,
    val maxTokens: Int = 1280
)

data class ComputeResult(val text: String, val backendId: String, val latencyMs: Long)

data class ComputeNode(
    val id: String,
    val kind: ComputeKind,
    val endpoint: String? = null,
    val model: String? = null,
    val vramGb: Int = 0,
    val tokensPerSecond: Double = 0.0,
    val latencyMs: Long = Long.MAX_VALUE,
    val loadPercent: Int = 100,
    val streaming: Boolean = false,
    val trusted: Boolean = false,
    val enabled: Boolean = true
)

enum class ComputeKind { LOCAL, AIS_HOME, MONKEY_TROOP, JIMBO_MESH, GENERIC_OPENAI }

interface ComputeBackend {
    val node: ComputeNode
    suspend fun isAvailable(): Boolean
    suspend fun complete(request: ComputeRequest): ComputeResult
}
