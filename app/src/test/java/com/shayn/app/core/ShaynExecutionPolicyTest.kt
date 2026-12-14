package com.shayn.app.core

import com.shayn.app.search.SearchMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShaynExecutionPolicyTest {
    private val policy = ShaynExecutionPolicy()

    @Test
    fun normalModeNeverRetries() {
        assertFalse(policy.shouldRetryRetrieval(SearchMode.NONE, 0, 0, 0, 0.0))
    }

    @Test
    fun weakEvidenceRetriesWithinToolBudget() {
        assertTrue(policy.shouldRetryRetrieval(SearchMode.WEB, 1, 2, 1, 0.9))
        assertTrue(policy.shouldRetryRetrieval(SearchMode.NEWS, 4, 2, 1, 0.3))
    }

    @Test
    fun retryStopsAtToolLimit() {
        assertFalse(policy.shouldRetryRetrieval(SearchMode.WEB, 0, 0, 2, 0.0))
    }
}
