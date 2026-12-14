package com.shayn.app.search

import java.util.Locale

class SearchIntentDetector {
    fun needsSearch(text: String): Boolean {
        val q = text.trim().lowercase(Locale.ROOT)
        if (q.isBlank()) return false

        val explicit = listOf(
            "جستجو", "سرچ", "بگرد", "پیدا کن", "در اینترنت", "در وب",
            "اخبار", "خبرهای", "آخرین", "امروز", "الان", "جدیدترین",
            "قیمت امروز", "نرخ امروز", "وضعیت فعلی", "به‌روز", "به روز"
        )
        if (explicit.any { q.contains(it) }) return true

        return q.startsWith("what is ") ||
            q.startsWith("who is ") ||
            q.startsWith("latest ") ||
            q.startsWith("search ")
    }
}
