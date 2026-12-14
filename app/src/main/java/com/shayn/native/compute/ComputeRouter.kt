package com.shayn.app.compute

class ComputeRouter {
    fun order(nodes: List<ComputeNode>, request: ComputeRequest): List<ComputeNode> {
        return nodes.filter { it.enabled }
            .filter { !request.sensitive || it.kind == ComputeKind.LOCAL || it.trusted }
            .filter { it.kind == ComputeKind.LOCAL || !it.endpoint.isNullOrBlank() }
            .sortedWith(
                compareByDescending<ComputeNode> { request.sensitive && it.kind == ComputeKind.LOCAL }
                    .thenByDescending { !request.sensitive && it.kind != ComputeKind.LOCAL }
                    .thenBy { it.loadPercent }
                    .thenBy { it.latencyMs }
                    .thenByDescending { it.tokensPerSecond }
                    .thenByDescending { it.vramGb }
                    .thenByDescending { it.trusted }
            )
    }
}
