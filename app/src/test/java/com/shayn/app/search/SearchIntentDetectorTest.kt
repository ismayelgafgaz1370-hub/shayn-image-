package com.shayn.app.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchIntentDetectorTest {
    private val detector = SearchIntentDetector()

    @Test
    fun normalConversationDoesNotSearch() {
        assertEquals(SearchMode.NONE, detector.mode("الان چیکار کنم؟"))
        assertEquals(SearchMode.NONE, detector.mode("امروز حالت چطوره؟"))
        assertFalse(detector.needsSearch("ممنون"))
    }

    @Test
    fun explicitNewsSearchUsesNewsMode() {
        assertEquals(SearchMode.NEWS, detector.mode("آخرین اخبار ایران"))
        assertEquals(SearchMode.NEWS, detector.mode("خبر فوری"))
    }

    @Test
    fun liveDataRequiresConcreteDataIntent() {
        assertEquals(SearchMode.LIVE_DATA, detector.mode("قیمت دلار الان چنده؟"))
        assertEquals(SearchMode.LIVE_DATA, detector.mode("آب و هوای تهران الان چطوره؟"))
        assertEquals(SearchMode.NONE, detector.mode("امروز چه خبر؟"))
    }

    @Test
    fun explicitWebSearchUsesWebMode() {
        assertEquals(SearchMode.WEB, detector.mode("در اینترنت درباره اندروید بگرد"))
        assertTrue(detector.needsSearch("منبع رسمی این ادعا را پیدا کن"))
    }
}
