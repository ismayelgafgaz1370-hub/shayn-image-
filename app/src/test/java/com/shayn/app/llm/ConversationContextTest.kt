package com.shayn.app.llm

import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationContextTest {
    @Test fun longHistoryKeepsRelevantExchangeAndRecentTurns() {
        val history = (1..45).map { i ->
            (i % 2 == 1) to if (i == 12) "نام پروژه شاین و تنظیمات اصلی" else "پیام قدیمی شماره $i"
        }
        val selected = ConversationContext().select(history, "تنظیمات اصلی شاین")
        assertTrue(selected.any { it.text.contains("تنظیمات اصلی شاین") })
        assertTrue(selected.any { it.text.contains("پیام قدیمی شماره 45") })
    }

    @Test fun shortHistoryPreservesChronologicalOrder() {
        val history = listOf(true to "اول", false to "دوم", true to "سوم")
        val selected = ConversationContext().select(history, "سوم")
        assertTrue(selected.map { it.text } == listOf("اول", "دوم", "سوم"))
    }
}
