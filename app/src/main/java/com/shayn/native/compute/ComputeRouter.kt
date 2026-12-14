package com.shayn.app.compute

class ComputeRouter {
    fun order(nodes: List<ComputeNode>, request: ComputeRequest): List<ComputeNode> {
        return nodes.filter { it.enabled }
            .filter { !request.sensitive || it.kind == ComputeKind.LOCAL || it.trusted }
            .filter { it.kind == ComputeKind.LOCAL || !it.endpoint.isNullOrBlank() }
            .sortedWith(
                compareByDescending<ComputeNode> { it.kind == ComputeKind.LOCAL && request.sensitive }
                    .thenByDescending { it.trusted }
                    .thenBy { it.loadPercent }
                    .thenBy { it.latencyMs }
                    .thenByDescending { it.tokensPerSecond }
                    .thenByDescending { it.vramGb }
            )
    }
}
