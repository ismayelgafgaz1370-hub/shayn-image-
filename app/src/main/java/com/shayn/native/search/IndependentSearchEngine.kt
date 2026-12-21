package com.shayn.app.search

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.util.Locale
import java.text.SimpleDateFormat

data class SearchChartPoint(val label: String, val value: Double)

data class SearchResult(
    val title: String,
    val url: String,
    val snippet: String,
    val source: String,
    val imageUrl: String? = null,
    val publishedAt: Long? = null,
    val score: Double = 0.0,
    val chartPoints: List<SearchChartPoint> = emptyList()
)

data class SourceDiagnostic(
    val source: String,
    val status: String,
    val latencyMs: Long,
    val detail: String? = null
)

data class SearchReport(
    val query: String,
    val results: List<SearchResult>,
    val sourcesAttempted: List<String>,
    val sourcesSucceeded: List<String>,
    val latencyMs: Long,
    val diagnostics: List<SourceDiagnostic> = emptyList(),
    val answerability: Double = 0.0,
    val conflicts: List<String> = emptyList(),
    val fromCache: Boolean = false
)

class IndependentSearchEngine {
    private data class RawResult(
        val title: String,
        val url: String,
        val snippet: String,
        val source: String,
        val imageUrl: String? = null,
        val publishedAt: Long? = null,
        val chartPoints: List<SearchChartPoint> = emptyList()
    )

    suspend fun search(query: String, limit: Int = 8): SearchReport = coroutineScope {
        val clean = query.trim()
        require(clean.isNotEmpty()) { "عبارت جستجو خالی است." }

        val started = System.currentTimeMillis()
        val cacheKey = cacheKey(clean, limit)
        cacheGet(cacheKey)?.let { cached ->
            return@coroutineScope cached.copy(
                latencyMs = System.currentTimeMillis() - started,
                fromCache = true
            )
        }
        val jobs = mutableListOf<Pair<String, suspend () -> List<RawResult>>>()

        jobs += "Wikipedia" to suspend { wikipedia(clean) }
        jobs += "DuckDuckGo" to suspend { duckDuckGo(clean) }
        jobs += "Google News" to suspend { googleNews(clean) }
        queryVariants(clean).forEachIndexed { index, variant -> jobs += "Google News Search $index" to suspend { googleNews(variant) } }
        category(clean)?.let { cat -> jobs += "News:" + cat to suspend { googleNews(cat + " " + clean) } }
        if (looksLikeIranianNews(clean)) iranianSites.forEach { (name, domain) -> jobs += name to suspend { googleNews("site:" + domain + " " + clean) } }
        if (looksLikeMedia(clean)) mediaSites.forEach { (name, domain) -> jobs += name to suspend { googleNews("site:" + domain + " " + clean) } }
        if (looksLikeReference(clean)) referenceSites.forEach { (name, domain) -> jobs += name to suspend { googleNews("site:" + domain + " " + clean) } }
        majorNewsSources.forEach { (name, domain) ->
            if (looksLikeNews(clean)) jobs += name to suspend { googleNews("site:" + domain + " " + clean) }
        }
        if (looksLikeRecords(clean)) jobs += "Guinness World Records" to suspend { googleNews("site:guinnessworldrecords.com " + clean) }
        if (looksLikeCinema(clean)) cinemaSites.forEach { (name, domain) -> jobs += name to suspend { googleNews("site:" + domain + " " + clean) } }
        if (looksLikeShopping(clean)) shoppingSites.forEach { (name, domain) -> jobs += name to suspend { googleNews("site:" + domain + " " + clean) } }
        if (looksLikeTravel(clean)) travelSites.forEach { (name, domain) -> jobs += name to suspend { googleNews("site:" + domain + " " + clean) } }
        relevantRssSources(clean).forEach { (name, feed) -> jobs += name to suspend { rssFeed(feed, name) } }
        if (looksLikeCrypto(clean)) {
            jobs += "CoinGecko" to suspend { crypto(clean) }
            jobs += "CoinPaprika" to suspend { cryptoPaprika(clean) }
        }
        if (looksLikeWeather(clean)) jobs += "Open-Meteo" to suspend { weather(clean) }
        if (looksLikeAcademic(clean)) {
            jobs += "OpenAlex" to suspend { openAlex(clean) }
            jobs += "Crossref" to suspend { crossref(clean) }
        }

        val semaphore = Semaphore(permits = 6)
        val results = jobs.map { (name, task) ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    val sourceStarted = System.currentTimeMillis()
                    val outcome = runCatching { task() }
                    val diagnostic = when {
                        outcome.isSuccess && outcome.getOrNull().orEmpty().isNotEmpty() ->
                            SourceDiagnostic(name, "SUCCESS", System.currentTimeMillis() - sourceStarted)
                        outcome.isSuccess ->
                            SourceDiagnostic(name, "EMPTY", System.currentTimeMillis() - sourceStarted)
                        else -> SourceDiagnostic(
                            name,
                            classifyFailure(outcome.exceptionOrNull()),
                            System.currentTimeMillis() - sourceStarted,
                            outcome.exceptionOrNull()?.message?.take(180)
                        )
                    }
                    Triple(name, outcome.getOrElse { emptyList() }, diagnostic)
                }
            }
        }.map { it.await() }

        val succeeded = results.filter { it.second.isNotEmpty() }.map { it.first }.distinct()
        val merged = results.flatMap { it.second }
            .map { it.normalized() }
            .filter { it.url.isNotBlank() && it.title.isNotBlank() }
            .let { diversifyAndDeduplicate(it) }
            .let { enrichImages(it) }
            .map { rank(it, clean) }
            .sortedByDescending { it.score }
            .take(limit.coerceIn(1, 20))

        val answerability = answerability(merged, clean)
        val conflicts = detectConflicts(merged)
        val report = SearchReport(
            query = clean,
            results = merged,
            sourcesAttempted = jobs.map { it.first }.distinct(),
            sourcesSucceeded = succeeded,
            latencyMs = System.currentTimeMillis() - started,
            diagnostics = results.map { it.third },
            answerability = answerability,
            conflicts = conflicts
        )
        cachePut(cacheKey, report)
        report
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
                    source = "Wikipedia",
                    imageUrl = wikipediaImage(title)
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

    private fun category(query: String): String? {
        val q = query.lowercase(Locale.ROOT)
        return when {
            listOf("سیاست", "سیاسی", "دولت", "مجلس", "رئیس جمهور", "انتخابات", "جنگ").any(q::contains) -> "اخبار سیاسی"
            listOf("ورزش", "ورزشی", "فوتبال", "بسکتبال", "تنیس", "المپیک", "لیگ", "جام جهانی").any(q::contains) -> "اخبار ورزشی"
            listOf("اقتصاد", "اقتصادی", "بورس", "دلار", "طلا", "نفت", "تورم").any(q::contains) -> "اخبار اقتصادی"
            listOf("علم", "علمی", "پژوهش", "دانشگاه", "فضا", "ناسا").any(q::contains) -> "اخبار علمی"
            listOf("تکنولوژی", "فناوری", "هوش مصنوعی", "اندروید", "آیفون", "گوگل", "مایکروسافت").any(q::contains) -> "اخبار فناوری"
            else -> null
        }
    }

    private fun googleNews(query: String): List<RawResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val xml = getText("https://news.google.com/rss/search?q=$encoded&hl=fa&gl=IR&ceid=IR:fa")
        val items = Regex("<item>([\\s\\S]*?)</item>").findAll(xml).take(8)
        return items.mapNotNull { match ->
            val block = match.groupValues[1]
            val title = xmlTag(block, "title")
            val link = xmlTag(block, "link")
            val description = stripHtml(xmlTag(block, "description"))
            val publisher = stripHtml(xmlTag(block, "source"))
            val published = parseDate(xmlTag(block, "pubDate"))
            val image = xmlAttr(block, "media:content", "url")
                .ifBlank { xmlAttr(block, "media:thumbnail", "url") }
                .ifBlank { xmlAttr(block, "enclosure", "url") }
            if (title.isBlank() || link.isBlank()) null
            else RawResult(title, link, description, publisher.ifBlank { "Google News RSS" }, image.ifBlank { null }, published)
        }.toList()
    }

    private fun crypto(query: String): List<RawResult> {
        val symbol = Regex("\\b(bitcoin|btc|ethereum|eth|solana|sol|tether|usdt)\\b", RegexOption.IGNORE_CASE)
            .find(query)?.value?.lowercase() ?: when {
                query.contains("بیت کوین") -> "bitcoin"
                query.contains("اتریوم") -> "ethereum"
                query.contains("سولانا") -> "solana"
                query.contains("تتر") -> "tether"
                else -> return cryptoOverview()
            }
        val id = when (symbol) {
            "btc", "bitcoin" -> "bitcoin"
            "eth", "ethereum" -> "ethereum"
            "sol", "solana" -> "solana"
            else -> "tether"
        }
        val json = get("https://api.coingecko.com/api/v3/simple/price?ids=" + id + "&vs_currencies=usd,irr&include_24hr_change=true")
        val coin = json.optJSONObject(id) ?: return emptyList()
        val usd = coin.optDouble("usd", Double.NaN)
        val irr = coin.optDouble("irr", Double.NaN)
        val change = coin.optDouble("usd_24h_change", Double.NaN)
        val chart = runCatching { cryptoChart(id) }.getOrElse { emptyList() }
        val text = "قیمت فعلی " + id + ": USD=" + usd + "، IRR=" + irr + "، تغییر ۲۴ساعته=" + change + "%"
        return listOf(RawResult("قیمت " + id, "https://www.coingecko.com/en/coins/" + id, text, "CoinGecko", null, System.currentTimeMillis(), chart))
    }

    private fun cryptoOverview(): List<RawResult> {
        val ids = "bitcoin,ethereum,tether,bnb,ripple,solana,dogecoin"
        val json = org.json.JSONArray(getText("https://api.coingecko.com/api/v3/coins/markets?vs_currency=usd&ids=" + ids + "&order=market_cap_desc&per_page=7&page=1&sparkline=false&price_change_percentage=24h"))
        return buildList {
            for (i in 0 until json.length()) {
                val coin = json.optJSONObject(i) ?: continue
                val id = coin.optString("id")
                val name = coin.optString("name")
                val symbol = coin.optString("symbol").uppercase(Locale.ROOT)
                val price = coin.optDouble("current_price", Double.NaN)
                val change = coin.optDouble("price_change_percentage_24h", Double.NaN)
                if (id.isBlank() || name.isBlank() || !price.isFinite()) continue
                val chart = if (id == "bitcoin") runCatching { cryptoChart(id) }.getOrElse { emptyList() } else emptyList()
                add(RawResult(
                    title = "$name ($symbol)",
                    url = "https://www.coingecko.com/en/coins/$id",
                    snippet = "قیمت فعلی $name: USD=$price، تغییر ۲۴ساعته=$change%",
                    source = "CoinGecko",
                    publishedAt = System.currentTimeMillis(),
                    chartPoints = chart
                ))
            }
        }
    }

    private fun cryptoChart(id: String): List<SearchChartPoint> {
        val json = get("https://api.coingecko.com/api/v3/coins/" + id + "/market_chart?vs_currency=usd&days=1&interval=hourly")
        val prices = json.optJSONArray("prices") ?: return emptyList()
        val format = SimpleDateFormat("HH:mm", Locale.US)
        return buildList {
            for (i in 0 until prices.length()) {
                val row = prices.optJSONArray(i) ?: continue
                val time = row.optLong(0, -1L)
                val value = row.optDouble(1, Double.NaN)
                if (time > 0 && value.isFinite()) add(SearchChartPoint(format.format(java.util.Date(time)), value))
            }
        }.takeLast(24)
    }

    private fun cryptoPaprika(query: String): List<RawResult> {
        val symbol = Regex("\\b(bitcoin|btc|ethereum|eth|solana|sol)\\b", RegexOption.IGNORE_CASE)
            .find(query)?.value?.lowercase() ?: when {
                query.contains("بیت کوین") -> "bitcoin"
                query.contains("اتریوم") -> "ethereum"
                query.contains("سولانا") -> "solana"
                else -> return emptyList()
            }
        val id = when (symbol) {
            "btc", "bitcoin" -> "btc-bitcoin"
            "eth", "ethereum" -> "eth-ethereum"
            else -> "sol-solana"
        }
        val json = get("https://api.coinpaprika.com/v1/tickers/" + id)
        val coin = json.optJSONObject("quotes")?.optJSONObject("USD") ?: return emptyList()
        val usd = coin.optDouble("price", Double.NaN)
        val change = coin.optDouble("percent_change_24h", Double.NaN)
        val text = "تأیید CoinPaprika: USD=" + usd + "، تغییر ۲۴ساعته=" + change + "%"
        return listOf(RawResult("تأیید قیمت " + id, "https://coinpaprika.com/coin/" + id + "/", text, "CoinPaprika", null, System.currentTimeMillis()))
    }

    private fun weather(query: String): List<RawResult> {
        val city = extractCity(query) ?: return emptyList()
        val encoded = URLEncoder.encode(city, "UTF-8")
        val geo = get("https://geocoding-api.open-meteo.com/v1/search?name=" + encoded + "&count=1&language=fa&format=json")
        val location = geo.optJSONArray("results")?.optJSONObject(0) ?: return emptyList()
        val lat = location.optDouble("latitude")
        val lon = location.optDouble("longitude")
        val forecast = get("https://api.open-meteo.com/v1/forecast?latitude=" + lat + "&longitude=" + lon + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=auto")
        val current = forecast.optJSONObject("current") ?: return emptyList()
        val text = "آب‌وهوای " + city + ": دما " + current.optDouble("temperature_2m") + "°C، احساس دما " +
            current.optDouble("apparent_temperature") + "°C، رطوبت " + current.optInt("relative_humidity_2m") +
            "٪، سرعت باد " + current.optDouble("wind_speed_10m") + " km/h"
        return listOf(RawResult("آب‌وهوای " + city, "https://open-meteo.com/", text + " | منبع: Open-Meteo (داده‌های چندمدلی هواشناسی)", "Open-Meteo", null, System.currentTimeMillis()))
    }

    private fun extractCity(query: String): String? {
        val normalized = query.replace("؟", " ").trim()
        val match = Regex("(?:هوا(?:ی|یِ)?|آب.?و.?هوا)\\s+(?:در|ی)\\s+([^،,?؟]+)", RegexOption.IGNORE_CASE).find(normalized)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
            ?: Regex("weather\\s+(?:in\\s+)?(.+)", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.getOrNull(1)?.trim()
    }

    private fun looksLikeCrypto(q: String): Boolean =
        listOf("ارز دیجیتال", "کریپتو", "بیت کوین", "bitcoin", "btc", "اتریوم", "ethereum", "eth", "تتر", "usdt").any(q.lowercase(Locale.ROOT)::contains)

    private fun looksLikeAcademic(q: String): Boolean =
        listOf("مقاله", "مقالات", "تحقیق", "تحقیقات", "پژوهش", "پژوهش‌ها", "دانشگاه", "ژورنال", "مقاله علمی", "paper", "papers", "research", "study", "doi", "علمی").any(q.lowercase(Locale.ROOT)::contains)

    private fun openAlex(query: String): List<RawResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = get("https://api.openalex.org/works?search=" + encoded + "&per-page=5")
        val rows = json.optJSONArray("results") ?: return emptyList()
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val title = row.optString("title").trim()
                val url = row.optString("doi").ifBlank { row.optString("id") }.trim()
                if (title.isBlank() || url.isBlank()) continue
                val authors = row.optJSONArray("authorships")?.let { a ->
                    (0 until minOf(a.length(), 3)).mapNotNull { a.optJSONObject(it)?.optJSONObject("author")?.optString("display_name")?.takeIf(String::isNotBlank) }.joinToString(", ")
                }.orEmpty()
                val year = row.optInt("publication_year", 0)
                add(RawResult(title, url, "نویسندگان: $authors${if (year > 0) " | سال انتشار: $year" else ""}", "OpenAlex", publishedAt = if (year > 0) SimpleDateFormat("yyyy", Locale.US).parse(year.toString())?.time else null))
            }
        }
    }

    private fun crossref(query: String): List<RawResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = get("https://api.crossref.org/works?query.bibliographic=" + encoded + "&rows=5")
        val rows = json.optJSONObject("message")?.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val title = row.optJSONArray("title")?.optString(0)?.trim().orEmpty()
                val url = row.optString("URL").trim()
                if (title.isBlank() || url.isBlank()) continue
                val authors = row.optJSONArray("author")?.let { a ->
                    (0 until minOf(a.length(), 3)).mapNotNull { a.optJSONObject(it)?.optString("family")?.takeIf(String::isNotBlank) }.joinToString(", ")
                }.orEmpty()
                val published = row.optJSONObject("published")?.optJSONArray("date-parts")?.optJSONArray(0)?.optInt(0, 0) ?: 0
                add(RawResult(title, url, "نویسندگان: $authors${if (published > 0) " | سال انتشار: $published" else ""}", "Crossref", publishedAt = if (published > 0) SimpleDateFormat("yyyy", Locale.US).parse(published.toString())?.time else null))
            }
        }
    }

    private fun looksLikeCinema(q: String): Boolean =
        listOf("بازیگر", "بازیگران", "بازیگری", "سینما", "فیلم", "کارگردان", "سریال", "هنرمند", "بازیگر ایرانی", "iranian actor", "cinema", "film").any(q.lowercase(Locale.ROOT)::contains)

    private fun looksLikeNews(q: String): Boolean =
        listOf("خبر", "اخبار", "فوری", "سیاسی", "اقتصادی", "تکنولوژی", "فناوری", "ورزش", "کریپتو", "ارز دیجیتال", "news", "latest news", "breaking news", "politics", "economy", "technology", "sports", "crypto").any(q.lowercase(Locale.ROOT)::contains)

    private fun looksLikeRecords(q: String): Boolean =
        listOf("گینس", "رکورد جهانی", "رکوردهای جهان", "world record", "guinness", "guinness world records").any(q.lowercase(Locale.ROOT)::contains)

    private fun looksLikeTravel(q: String): Boolean =
        listOf("بلیط", "بلیت", "پرواز", "هواپیما", "قطار", "اتوبوس", "کشتی", "فری", "شناور", "ترمینال", "فرودگاه", "سفر", "رزرو", "کیش").any(q.lowercase(Locale.ROOT)::contains)

    private fun looksLikeWeather(q: String): Boolean =
        listOf("هوا", "آب و هوا", "آب‌وهوا", "weather", "دما", "بارش", "رطوبت").any(q.lowercase(Locale.ROOT)::contains)

    private fun diversifyAndDeduplicate(results: List<RawResult>): List<RawResult> {
        val unique = results.distinctBy { canonicalUrl(it.url) }
        val byTitle = unique.distinctBy { normalizeTitle(it.title) }
        val perDomain = mutableMapOf<String, Int>()
        return byTitle.sortedByDescending { sourcePriority(it.source) }.filter { item ->
            val domain = runCatching { URL(item.url).host.lowercase(Locale.ROOT).removePrefix("www.") }.getOrDefault(item.source.lowercase(Locale.ROOT))
            val count = perDomain[domain] ?: 0
            if (count >= 2) false else {
                perDomain[domain] = count + 1
                true
            }
        }
    }

    private fun normalizeTitle(title: String): String =
        title.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()

    private fun sourcePriority(source: String): Int = when (source) {
        "Wikipedia", "OpenAlex", "Crossref", "Open-Meteo", "White House", "White House Historical Association",
        "Miller Center", "Real Madrid", "UEFA", "FIFA", "Biography.com", "Nobel Prize" -> 3
        "Reuters", "AP News", "BBC", "Al Jazeera", "CNBC", "Bloomberg", "IRNA", "ISNA", "Mehr", "Tasnim", "Fars" -> 2
        else -> 1
    }

    private fun rank(result: RawResult, query: String): SearchResult {
        val terms = tokenize(query)
        val haystack = (result.title + " " + result.snippet).lowercase(Locale.ROOT)
        val matches = terms.count { haystack.contains(it) }
        val sourceBoost = when {
            result.source == "Wikipedia" -> 0.08
            result.source == "Open-Meteo" || result.source == "CoinGecko" || result.source == "CoinPaprika" -> 0.30
            result.source == "OpenAlex" || result.source == "Crossref" -> 0.24
            result.source in iranianSites.map { it.first } -> 0.16
            result.source in mediaSites.map { it.first } -> 0.12
            result.source in referenceSites.map { it.first } -> 0.18
            result.source in shoppingSites.map { it.first } -> 0.20
            else -> 0.10
        }
        return SearchResult(
            title = result.title,
            url = result.url,
            snippet = result.snippet,
            source = result.source,
            imageUrl = result.imageUrl,
            publishedAt = result.publishedAt,
            score = matches.toDouble() / terms.size.coerceAtLeast(1) + sourceBoost + freshnessBoost(result.publishedAt),
            chartPoints = result.chartPoints
        )
    }

    private fun RawResult.normalized() = copy(
        title = stripHtml(title).replace(Regex("\\s+"), " ").trim(),
        snippet = stripHtml(snippet).replace(Regex("\\s+"), " ").trim()
    )

    private fun queryVariants(query: String): List<String> {
        val q = query.trim()
        if (!looksLikeNews(q)) return listOf(q)
        val variants = linkedSetOf<String>()
        variants += q
        if (!q.contains("اخبار") && !q.contains("خبر")) variants += "$q اخبار"
        if (!q.contains("آخرین") && !q.contains("امروز")) variants += "آخرین $q"
        if (q.contains("ایران") || q.contains("ایرانی")) variants += "$q ایران"
        return variants.take(3)
    }

    private fun relevantRssSources(query: String): List<Pair<String, String>> {
        val q = query.lowercase(Locale.ROOT)
        return rssSources.filter { (name, _) ->
            when {
                listOf("ورزش", "ورزشی", "فوتبال", "بسکتبال", "تنیس", "sports", "football").any(q::contains) -> name == "ESPN"
                listOf("کریپتو", "ارز دیجیتال", "بیت کوین", "bitcoin", "crypto").any(q::contains) -> name == "CoinDesk"
                listOf("تکنولوژی", "فناوری", "هوش مصنوعی", "tech", "technology").any(q::contains) -> name in setOf("Ars Technica", "The Verge", "TechCrunch")
                listOf("علم", "علمی", "پژوهش", "فضا", "ناسا", "science", "nasa").any(q::contains) -> name in setOf("NASA", "ScienceDaily")
                else -> looksLikeNews(q) && name in setOf("Ars Technica", "The Verge", "TechCrunch")
            }
        }
    }

    private fun looksLikeIranianNews(q: String): Boolean =
        listOf("ایران", "ایرانی", "مجلس", "دولت", "رئیس جمهور", "ریال", "تومان").any(q.lowercase(Locale.ROOT)::contains)

    private fun looksLikeMedia(q: String): Boolean =
        listOf("ویدیو", "ویدئو", "آپارات", "یوتیوب", "اینستاگرام", "video", "youtube", "instagram").any(q.lowercase(Locale.ROOT)::contains)

    private fun looksLikeReference(q: String): Boolean =
        listOf("رئیس جمهور", "رییس جمهور", "زندگینامه", "بیوگرافی", "رکورد", "نوبل", "champion", "real madrid", "uefa", "fifa", "biography").any(q.lowercase(Locale.ROOT)::contains)

    private fun looksLikeShopping(q: String): Boolean =
        listOf("خرید", "مقایسه قیمت", "دیجی کالا", "ترب", "دیواره", "اسنپ شاپ", "تکنولایف", "torob", "digikala").any(q.lowercase(Locale.ROOT)::contains)

    private fun rssFeed(feed: String, source: String): List<RawResult> {
        val xml = getText(feed)
        val items = Regex("<item>([\\s\\S]*?)</item>").findAll(xml).take(10)
        return items.mapNotNull { match ->
            val block = match.groupValues[1]
            val title = xmlTag(block, "title")
            val link = xmlTag(block, "link")
            val description = stripHtml(xmlTag(block, "description"))
            val published = parseDate(xmlTag(block, "pubDate"))
            if (title.isBlank() || link.isBlank()) null
            else RawResult(title, link, description, source, null, published)
        }.toList()
    }

    private suspend fun enrichImages(results: List<RawResult>): List<RawResult> = coroutineScope {
        results.take(6).map { result ->
            async(Dispatchers.IO) {
        if (!result.imageUrl.isNullOrBlank()) result else runCatching {
            val html = getText(result.url)
            val image = Regex("""<meta[^>]+(?:property|name)=["\'](?:og:image|twitter:image)["\'][^>]+content=["\']([^"\']+)["\']""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)?.trim()
                ?: Regex("""<meta[^>]+content=["\']([^"\']+)["\'][^>]+(?:property|name)=["\'](?:og:image|twitter:image)["\']""", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1)?.trim()
            result.copy(imageUrl = image)
            }.getOrElse { result }
            }
        }.awaitAll() + results.drop(6)
    }

    private fun parseDate(value: String): Long? {
        val v = value.trim()
        if (v.isBlank()) return null
        return runCatching { SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US).parse(v)?.time }.getOrNull()
    }

    private fun get(url: String): org.json.JSONObject = org.json.JSONObject(getText(url))

    private fun getText(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 3500
            readTimeout = 5500
            requestMethod = "GET"
            setRequestProperty("User-Agent", "ShaynSearch/1.0 Android")
            setRequestProperty("Accept", "application/json,application/xml,text/xml,text/plain")
        }
        return try {
            if (connection.responseCode !in 200..299) error("HTTP " + connection.responseCode)
            connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val out = StringBuilder()
                val buffer = CharArray(8192)
                var total = 0
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 1_000_000) break
                    out.append(buffer, 0, count)
                }
                out.toString()
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun xmlTag(xml: String, tag: String): String =
        Regex("<" + tag + "(?:\\s[^>]*)?>([\\s\\S]*?)</" + tag + ">")
            .find(xml)?.groupValues?.getOrNull(1)?.trim().orEmpty()

    /**
     * Image-focused fallback. Search results above often expose the same og:image
     * for several pages; Commons gives us independent, query-relevant image URLs.
     */
    suspend fun searchCommonsImages(query: String, limit: Int = 8): List<String> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://commons.wikimedia.org/w/api.php?action=query&generator=search" +
                "&gsrsearch=$encoded&gsrnamespace=6&gsrlimit=" + limit.coerceIn(1, 12) +
                "&prop=imageinfo&iiprop=url&iiurlwidth=1200&format=json"
            val json = get(url)
            val pages = json.optJSONObject("query")?.optJSONObject("pages") ?: return@runCatching emptyList<String>()
            val out = mutableListOf<String>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val image = info.optString("thumburl").ifBlank { info.optString("url") }.trim()
                if (image.isNotBlank()) out += image
            }
            out.distinctBy { canonicalImageUrl(it) }.take(limit.coerceIn(1, 12))
        }.getOrElse { emptyList() }
    }

    private fun canonicalImageUrl(url: String): String =
        url.trim().lowercase(Locale.ROOT).substringBefore("?")

    private fun wikipediaImage(title: String): String? {
        return runCatching {
            val encoded = URLEncoder.encode(title, "UTF-8")
            val json = get("https://fa.wikipedia.org/w/api.php?action=query&prop=pageimages&piprop=original&titles=$encoded&format=json")
            val pages = json.optJSONObject("query")?.optJSONObject("pages") ?: return null
            val keys = pages.keys()
            if (!keys.hasNext()) return null
            pages.optJSONObject(keys.next())?.optJSONObject("original")?.optString("source")?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun xmlAttr(xml: String, tag: String, attr: String): String {
        val pattern = Regex("""<${Regex.escape(tag)}\b[^>]*\b${Regex.escape(attr)}=["\']([^"\']+)["\'][^>]*>""", RegexOption.IGNORE_CASE)
        return pattern.find(xml)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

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

    private fun freshnessBoost(publishedAt: Long?): Double {
        val ageHours = publishedAt?.let { ((System.currentTimeMillis() - it).coerceAtLeast(0L) / 3_600_000.0) } ?: return 0.0
        return when { ageHours < 6 -> 0.20; ageHours < 24 -> 0.12; ageHours < 72 -> 0.05; else -> 0.0 }
    }

    private fun canonicalUrl(url: String): String =
        url.trim().lowercase(Locale.ROOT).removeSuffix("/").substringBefore("#")

    private fun classifyFailure(error: Throwable?): String {
        val message = (error?.message ?: "").lowercase(Locale.ROOT)
        return when {
            error is java.net.SocketTimeoutException || message.contains("timeout") -> "TIMEOUT"
            message.contains("403") || message.contains("429") || message.contains("captcha") ||
                message.contains("forbidden") || message.contains("blocked") -> "BLOCKED"
            message.contains("http ") -> "HTTP_ERROR"
            error is java.net.UnknownHostException || message.contains("unable to resolve") ||
                message.contains("network") -> "NETWORK_ERROR"
            else -> "PARSE_ERROR"
        }
    }

    private fun answerability(results: List<SearchResult>, query: String): Double {
        if (results.isEmpty()) return 0.0
        val terms = tokenize(query)
        val strong = results.count { result ->
            val text = (result.title + " " + result.snippet).lowercase(Locale.ROOT)
            val hits = terms.count { text.contains(it) }
            hits >= maxOf(1, terms.size / 3)
        }
        val diversity = results.map { it.source }.distinct().size.coerceAtMost(4) / 4.0
        return ((strong.toDouble() / results.size.coerceAtLeast(1)) * 0.7 + diversity * 0.3).coerceIn(0.0, 1.0)
    }

    private fun detectConflicts(results: List<SearchResult>): List<String> {
        val numeric = results.mapNotNull { result ->
            val numbers = Regex("""(?<![A-Za-z])[-+]?\d+(?:[.,]\d+)?%?""").findAll(result.snippet)
                .map { it.value.replace(",", ".") }.toList()
            if (numbers.isEmpty()) null else result.source to numbers.take(8)
        }
        if (numeric.size < 2) return emptyList()
        val unique = numeric.flatMap { it.second }.distinct()
        return if (unique.size > 1 && numeric.map { it.second.firstOrNull() }.filterNotNull().distinct().size > 1) {
            listOf("منابع جستجو درباره برخی اعداد/مقادیر اختلاف دارند؛ قبل از پاسخ نهایی باید این اختلاف بررسی شود.")
        } else emptyList()
    }

    private fun cacheKey(query: String, limit: Int): String =
        query.lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").trim() + "|" + limit

    private fun cacheGet(key: String): SearchReport? = synchronized(cacheLock) {
        val entry = cache[key] ?: return@synchronized null
        if (System.currentTimeMillis() - entry.first > CACHE_TTL_MS) {
            cache.remove(key)
            null
        } else entry.second
    }

    private fun cachePut(key: String, report: SearchReport) = synchronized(cacheLock) {
        cache[key] = System.currentTimeMillis() to report
        while (cache.size > CACHE_MAX_ENTRIES) {
            cache.remove(cache.entries.minByOrNull { it.value.first }?.key)
        }
    }

    companion object {
        private const val CACHE_TTL_MS = 60_000L
        private const val CACHE_MAX_ENTRIES = 24
        private val cacheLock = Any()
        private val cache = LinkedHashMap<String, Pair<Long, SearchReport>>()

        private val majorNewsSources = listOf(
        "Reuters" to "reuters.com",
        "AP News" to "apnews.com",
        "BBC" to "bbc.com",
        "Al Jazeera" to "aljazeera.com",
        "CNBC" to "cnbc.com",
        "Bloomberg" to "bloomberg.com"
    )

    private val rssSources = listOf(
            "Ars Technica" to "https://feeds.arstechnica.com/arstechnica/index",
            "The Verge" to "https://www.theverge.com/rss/index.xml",
            "TechCrunch" to "https://techcrunch.com/feed/",
            "NASA" to "https://www.nasa.gov/feed/",
            "ScienceDaily" to "https://www.sciencedaily.com/rss/all.xml",
            "ESPN" to "https://www.espn.com/espn/rss/news",
            "CoinDesk" to "https://www.coindesk.com/arc/outboundfeeds/rss/"
        )

        private val iranianSites = listOf(
            "IRNA" to "irna.ir",
            "ISNA" to "isna.ir",
            "Mehr" to "mehrnews.com",
            "Tasnim" to "tasnimnews.com",
            "Fars" to "farsnews.ir",
            "Khabar Online" to "khabaronline.ir",
            "Tabnak" to "tabnak.ir",
            "Entekhab" to "entekhab.ir",
            "Etemad" to "etemadonline.com",
            "Donya-e Eqtesad" to "donya-e-eqtesad.com",
            "Digiato" to "digiato.com",
            "Zoomit" to "zoomit.ir"
        )

        private val mediaSites = listOf(
            "Aparat" to "aparat.com",
            "YouTube" to "youtube.com",
            "Instagram" to "instagram.com"
        )

        private val shoppingSites = listOf(
            "Snapp" to "snapp.ir",
            "Divar" to "divar.ir",
            "Digikala" to "digikala.com",
            "Torob" to "torob.com",
            "Technolife" to "technolife.ir",
            "Emalls" to "emalls.ir",
            "MoboNews" to "mobonews.net",
            "19Kala" to "19kala.com",
            "Kalatik" to "kalatik.com"
        )

        private val cinemaSites = listOf(
            "IMDb" to "imdb.com",
            "The Movie Database" to "themoviedb.org",
            "Iranian Movies" to "iranianmovies.com",
            "Cinematicket" to "cinematicket.org",
            "Filmnet" to "filmnet.ir"
        )

        private val travelSites = listOf(
            "Alibaba Travel" to "alibaba.ir",
            "Flightio" to "flightio.com",
            "FlyToday" to "flytoday.ir",
            "SnappTrip" to "snapptrip.com",
            "MisterBilit" to "mrbilit.com",
            "Ghasedak24" to "ghasedak24.com",
            "Safarmarket" to "safarmarket.com",
            "TikBan" to "tikban.ir",
            "Respina24" to "respina24.ir",
            "Samtik" to "samtik.com",
            "Raja" to "raja.ir",
            "Payaneh" to "payaneh.ir"
        )

        private val referenceSites = listOf(
            "Guinness World Records" to "guinnessworldrecords.com",
            "White House" to "whitehouse.gov",
            "White House Historical Association" to "whitehousehistory.org",
            "Miller Center" to "millercenter.org",
            "Real Madrid" to "realmadrid.com",
            "UEFA" to "uefa.com",
            "FIFA" to "fifa.com",
            "Biography.com" to "biography.com",
            "Nobel Prize" to "nobelprize.org"
        )
    }
}
