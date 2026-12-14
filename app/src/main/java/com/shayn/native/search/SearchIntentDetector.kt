package com.shayn.app.search

import java.util.Locale

enum class SearchMode { NONE, WEB, NEWS, LIVE_DATA }

class SearchIntentDetector {
    fun mode(text: String): SearchMode {
        val q = text.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) return SearchMode.NONE

        if (listOf(
                "قیمت امروز", "نرخ امروز", "قیمت الان", "الان چند", "وضعیت فعلی",
                "آب و هوا", "هوا در", "دلار", "یورو", "بیت کوین", "اتریوم",
                "bitcoin", "ethereum", "weather", "price today", "current price"
            ).any(q::contains)
        ) return SearchMode.LIVE_DATA

        if (listOf(
                "خبر", "اخبار", "آخرین", "جدیدترین", "امروز", "فوری",
                "news", "latest", "breaking"
            ).any(q::contains)
        ) return SearchMode.NEWS

        if (listOf(
                "جستجو", "سرچ", "بگرد", "پیدا کن", "در اینترنت", "در وب",
                "منبع", "منابع", "لینک", "وب", "اینترنت",
                "search", "find online", "on the web"
            ).any(q::contains)
        ) return SearchMode.WEB

        return SearchMode.NONE
    }

    fun needsSearch(text: String): Boolean = mode(text) != SearchMode.NONE
}
