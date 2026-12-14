package com.shayn.app.search

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.util.Locale
import java.util.regex.Pattern

data class SearchResult(
    val title: String,
    val url: String,
    val snippet: String,
    val source: String,
    val score: Double = 0.0
)

data class SearchReport(
    val query: String,
    val results: List<SearchResult>,
    val sourcesAttempted: List<String>,
    val sourcesSucceeded: List<String>,
    val latencyMs: Long
)

class IndependentSearchEngine {
    private data class RawResult(
        val title: String,
        val url: String,
        val snippet: String,
        val source: String
    )

    suspend fun search(query: String, limit: Int = 8): SearchReport = coroutineScope {
        val clean = query.trim()
        require(clean.isNotEmpty()) { "عبارت جستجو خالی است." }

        val started = System.currentTimeMillis()
        val jobs = listOf(
            async(Dispatchers.IO) { wikipedia(clean) },
            async(Dispatchers.IO) { duckDuckGo(clean) },
            async(Dispatchers.IO) { googleNews(clean) }
        )
        val sourceNames = listOf("Wikipedia", "DuckDuckGo", "Google News RSS")
        val results = jobs.mapIndexed { index, job ->
            runCatching { index to job.await() }.getOrElse { index to emptyList() }
        }

        val succeeded = results.filter { it.second.isNotEmpty() }.map { sourceNames[it.first] }
        val merged = results.flatMap { it.second }
            .map { it.normalized() }
            .filter { it.url.isNotBlank() && it.title.isNotBlank() }
            .distinctBy { canonicalUrl(it.url) }
            .map { rank(it, clean) }
            .sortedByDescending { it.score }
            .take(limit.coerceIn(1, 20))

        SearchReport(
            query = clean,
            results = merged,
            sourcesAttempted = sourceNames,
            sourcesSucceeded = succeeded,
            latencyMs = System.currentTimeMillis() - started
        )
    }

    private fun wikipedia(query: String): List<RawResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://fa.wikipedia.org/w/api.php?action=query&list=search&srsearch=$encoded&format=json&utf8=1&srlimit=5"
        val json = get(url)
        val rows = json.optJSONObject("query")?.optJSONArray("search") ?: JSONArray()
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val title = row.optString("title").trim()
                if (title.isBlank()) continue
                add(RawResult(
                    title = title,
                    url = "https://fa.wikipedia.org/wiki/" + URLEncoder.encode(title.replace(" ", "_"), "UTF-8"),
                    snippet = stripHtml(row.optString("snippet")),
                    source = "Wikipedia"
                ))
            }
        }
    }

    private fun duckDuckGo(query: String): List<RawResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = get("https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1")
        val out = mutableListOf<RawResult>()
        val abstractText = json.optString("AbstractText").trim()
        val abstractUrl = json.optString("AbstractURL").trim()
        val heading = json.optString("Heading").trim()
        if (abstractText.isNotBlank() && abstractUrl.isNotBlank()) {
            out += RawResult(heading.ifBlank { query }, abstractUrl, abstractText, "DuckDuckGo")
        }
        fun collect(items: JSONArray?) {
            if (items == null) return
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val text = item.optString("Text").trim()
                val first = item.optString("FirstURL").trim()
                if (text.isNotBlank() && first.isNotBlank()) {
                    out += RawResult(text.substringBefore(" - ").ifBlank { text }, first, text, "DuckDuckGo")
                }
                collect(item.optJSONArray("Topics"))
            }
        }
        collect(json.optJSONArray("RelatedTopics"))
        return out.take(6)
    }

    private fun googleNews(query: String): List<RawResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val xml = getText("https://news.google.com/rss/search?q=$encoded&hl=fa&gl=IR&ceid=IR:fa")
        val items = Regex("<item>([\\s\\S]*?)</item>", Pattern.MULTILINE).findAll(xml).take(8)
        return items.mapNotNull { match ->
            val block = match.groupValues[1]
            val title = xmlTag(block, "title")
            val link = xmlTag(block, "link")
            val description = stripHtml(xmlTag(block, "description"))
            if (title.isBlank() || link.isBlank()) null
            else RawResult(title, link, description, "Google News RSS")
        }.toList()
    }

    private fun rank(result: RawResult, query: String): SearchResult {
        val terms = tokenize(query)
        val haystack = (result.title + " " + result.snippet).lowercase(Locale.ROOT)
        val matches = terms.count { haystack.contains(it) }
        val sourceBoost = when (result.source) {
            "Wikipedia" -> 0.08
            "Google News RSS" -> 0.10
            else -> 0.04
        }
        return SearchResult(
            title = result.title,
            url = result.url,
            snippet = result.snippet,
            source = result.source,
            score = matches.toDouble() / terms.size.coerceAtLeast(1) + sourceBoost
        )
    }

    private fun RawResult.normalized() = copy(
        title = stripHtml(title).replace(Regex("\\s+"), " ").trim(),
        snippet = stripHtml(snippet).replace(Regex("\\s+"), " ").trim()
    )

    private fun get(url: String): org.json.JSONObject = org.json.JSONObject(getText(url))

    private fun getText(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7000
            readTimeout = 9000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "ShaynSearch/1.0 Android")
            setRequestProperty("Accept", "application/json,application/xml,text/xml,text/plain")
        }
        return try {
            if (connection.responseCode !in 200..299) error("HTTP " + connection.responseCode)
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun xmlTag(xml: String, tag: String): String =
        Regex("<" + tag + "(?:\\s[^>]*)?>([\\s\\S]*?)</" + tag + ">", Pattern.MULTILINE)
            .find(xml)?.groupValues?.getOrNull(1)?.trim().orEmpty()

    private fun stripHtml(value: String): String =
        value.replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")

    private fun tokenize(text: String): List<String> =
        text.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .split(" ")
            .filter { it.length >= 2 }

    private fun canonicalUrl(url: String): String =
        url.trim().lowercase(Locale.ROOT).removeSuffix("/").substringBefore("#")
}
