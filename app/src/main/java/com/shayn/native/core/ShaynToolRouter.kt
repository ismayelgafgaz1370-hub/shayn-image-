package com.shayn.app.core

import com.shayn.app.search.SearchIntentDetector
import com.shayn.app.search.SearchMode

enum class ShaynRoute { FAST, LOCAL, WEB, NEWS, LIVE_DATA }

class ShaynToolRouter(
    private val searchIntent: SearchIntentDetector = SearchIntentDetector()
) {
    fun route(prompt: String, fast: Boolean): ShaynRoute {
        if (fast) return ShaynRoute.FAST
        return when (searchIntent.mode(prompt)) {
            SearchMode.NEWS -> ShaynRoute.NEWS
            SearchMode.LIVE_DATA -> ShaynRoute.LIVE_DATA
            SearchMode.WEB -> ShaynRoute.WEB
            SearchMode.NONE -> ShaynRoute.LOCAL
        }
    }
}
