package com.shayn.app.search

import java.util.Locale

enum class SearchMode { NONE, WEB, NEWS, LIVE_DATA }

class SearchIntentDetector {
    fun mode(text: String): SearchMode {
        val q = normalize(text)
        if (q.isBlank()) return SearchMode.NONE

        // Live data: require a concrete changing-data subject. Generic words such
        // as "الان" or "امروز" alone must never force a web request.
        if (
            hasAny(q, listOf(
                "قیمت", "نرخ", "دلار", "یورو", "پوند", "طلا", "سکه",
                "بیت کوین", "اتریوم", "تتر", "سولانا", "bitcoin", "ethereum",
                "weather", "آب و هوا", "هوا در", "پیش بینی هوا", "exchange rate",
                "current price"
            )) &&
            hasAny(q, listOf(
                "امروز", "الان", "فعلی", "فعلا", "در حال حاضر", "چنده",
                "چند است", "چقدر", "وضعیت", "قیمت", "نرخ", "weather",
                "هوا", "exchange rate", "current price"
            ))
        ) return SearchMode.LIVE_DATA

        // Explicit news intent. Avoid matching conversational phrases such as
        // "خبرت چیه؟" as a news search unless the user clearly asks for news.
        if (
            q == "خبر" ||
            hasAny(q, listOf(
                "خبر فوری", "خبرهای امروز", "اخبار امروز", "آخرین اخبار",
                "جدیدترین اخبار", "تازه ترین خبر", "تازه‌ترین خبر",
                "اخبار", "breaking news", "latest news", "news today"
            ))
        ) return SearchMode.NEWS

        // Current/public facts should be grounded on the web, but only when
        // "current" is attached to a factual subject. Generic temporal words
        // such as "امروز" and "الان" are intentionally not enough.
        if (
            hasAny(q, listOf(
                "چه کسی رئیس جمهور", "کی رئیس جمهور", "رئیس جمهور فعلی",
                "نخست وزیر فعلی", "پادشاه فعلی", "قهرمان فعلی",
                "رتبه فعلی", "جدول فعلی", "نتیجه بازی", "نتیجه مسابقه",
                "امروز چند شنبه", "امروز چه روزی", "تاریخ امروز",
                "current president", "current prime minister", "latest result",
                "standings"
            ))
        ) return SearchMode.WEB

        // Explicit web/search requests always use the existing search path.
        if (hasAny(q, listOf(
                "جستجو", "سرچ", "بگرد", "پیدا کن", "در اینترنت", "در وب",
                "منبع", "منابع", "لینک", "وب", "اینترنت",
                "search", "find online", "on the web", "source", "sources"
            ))
        ) return SearchMode.WEB

        return SearchMode.NONE
    }

    fun needsSearch(text: String): Boolean = mode(text) != SearchMode.NONE

    private fun hasAny(text: String, phrases: List<String>): Boolean =
        phrases.any { text.contains(it) }

    private fun normalize(text: String): String =
        text.trim()
            .replace("ي", "ی")
            .replace("ك", "ک")
            .replace("‌", " ")
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
}
