package com.shayn.app.core

import com.shayn.app.search.SearchMode

/**
 * Deterministic execution guard for Shayn's agent loop.
 *
 * The model never gets unlimited tool calls: routing, retrieval and fallback
 * decisions are bounded outside the model.
 */
data class ShaynExecutionPolicy(
    val maxToolCalls: Int = 2,
    val minUsefulResults: Int = 2,
    val maxEvidenceItems: Int = 12,
    val maxEvidenceChars: Int = 18_000
) {
    fun needsRetrieval(mode: SearchMode): Boolean = mode != SearchMode.NONE

    fun shouldRetryRetrieval(
        mode: SearchMode,
        resultCount: Int,
        sourceCount: Int,
        callsUsed: Int,
        answerability: Double = 1.0
    ): Boolean {
        if (!needsRetrieval(mode)) return false
        if (callsUsed >= maxToolCalls) return false
        return resultCount < minUsefulResults || sourceCount < 2 || answerability < 0.45
    }
}
