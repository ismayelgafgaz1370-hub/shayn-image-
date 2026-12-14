package com.shayn.app.search

import java.util.Locale

enum class SearchMode { NONE, WEB, NEWS, LIVE_DATA }

class SearchIntentDetector {
    fun mode(text: String): SearchMode {
        val q = normalize(text)
        if (q.isBlank()) return SearchMode.NONE

        // Data that changes continuously should use a live-data source first.
        if (listOf(
                "قیمت امروز", "نرخ امروز", "قیمت الان", "الان چند", "وضعیت فعلی",
                "آب و هوا", "هوا در", "پیش بینی هوا", "دلار", "یورو", "بیت کوین",
                "اتریوم", "تتر", "سولانا", "bitcoin", "ethereum", "weather",
                "price today", "current price", "exchange rate"
            ).any(q::contains)
        ) return SearchMode.LIVE_DATA

        // News intent is explicit; a bare "امروز" is not enough because it can
        // also mean date/time or a normal conversational reference.
        if (listOf(
                "خبر", "اخبار", "آخرین اخبار", "جدیدترین اخبار", "خبر فوری",
                "خبرهای امروز", "اخبار امروز", "تازه ترین خبر", "breaking news",
                "latest news", "news today"
            ).any(q::contains)
        ) return SearchMode.NEWS

        // Current/public facts should be grounded on the web rather than guessed
        // from the local model's stale training knowledge.
        if (listOf(
                "الان", "در حال حاضر", "فعلا", "امسال", "سال جاری",
                "چه کسی رئیس جمهور", "کی رئیس جمهور", "رئیس جمهور فعلی",
                "نخست وزیر فعلی", "پادشاه فعلی", "قهرمان فعلی",
                "رتبه فعلی", "جدول فعلی", "نتیجه بازی", "نتیجه مسابقه",
                "امروز چند شنبه", "امروز چه روزی", "تاریخ امروز",
                "current", "currently", "today", "who is the president",
                "current president", "current prime minister", "latest result",
                "standings"
            ).any(q::contains)
        ) return SearchMode.WEB

        if (listOf(
                "جستجو", "سرچ", "بگرد", "پیدا کن", "در اینترنت", "در وب",
                "منبع", "منابع", "لینک", "وب", "اینترنت",
                "search", "find online", "on the web", "source", "sources"
            ).any(q::contains)
        ) return SearchMode.WEB

        return SearchMode.NONE
    }

    fun needsSearch(text: String): Boolean = mode(text) != SearchMode.NONE

    private fun normalize(text: String): String =
        text.trim()
            .replace("ي", "ی")
            .replace("ك", "ک")
            .replace("‌", " ")
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
}
