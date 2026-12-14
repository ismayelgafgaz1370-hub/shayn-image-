package com.shayn.app.compute

class ShaynComputeGateway(
    private val externalBackends: List<ComputeBackend> = emptyList()
) {
    private val router = ComputeRouter()

    suspend fun complete(request: ComputeRequest): ComputeResult {
        var lastError: Exception? = null

        for (node in router.order(externalBackends.map { it.node }, request)) {
            val backend = externalBackends.firstOrNull { it.node.id == node.id } ?: continue
            try {
                if (!backend.isAvailable()) continue
                return backend.complete(request)
            } catch (e: Exception) {
                lastError = e
            }
        }

        throw lastError ?: IllegalStateException("هیچ موتور محاسباتی خارجی در دسترس نیست.")
    }
}
