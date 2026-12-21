package com.shayn.app.core

import com.shayn.app.llm.ConversationContext
import com.shayn.app.llm.ResponseVerifier
import com.shayn.app.llm.ReasoningRouter
import com.shayn.app.llm.ShaynMemoryStore
import com.shayn.app.llm.QuorionRemoteEngine
import com.shayn.app.search.IndependentSearchEngine
import com.shayn.app.search.SearchIntentDetector
import com.shayn.app.search.SearchMode
import com.shayn.app.search.ApertiumTranslator

data class ShaynTask(
    val prompt: String,
    val history: List<Pair<Boolean, String>>,
    val sensitive: Boolean = false
)

data class SearchExecutionResult(
    val prompt: String,
    val imageUrls: List<String>,
    val chartTitle: String?,
    val chartPoints: List<com.shayn.app.search.SearchChartPoint>,
    val sources: List<Pair<String, String>>
)

data class ShaynCoreResult(
    val text: String,
    val backendId: String,
    val latencyMs: Long,
    val imageUrls: List<String> = emptyList(),
    val chartTitle: String? = null,
    val chartPoints: List<com.shayn.app.search.SearchChartPoint> = emptyList(),
    val sources: List<Pair<String, String>> = emptyList()
)

class ShaynCore(
    private val memory: ShaynMemoryStore,
    private val quorion: QuorionRemoteEngine,
    private val context: ConversationContext = ConversationContext(),
    private val reasoning: ReasoningRouter = ReasoningRouter(),
    private val verifier: ResponseVerifier = ResponseVerifier(),
    private val searchEngine: IndependentSearchEngine = IndependentSearchEngine(),
    private val searchIntent: SearchIntentDetector = SearchIntentDetector(),
    private val fastRouter: FastResponseRouter = FastResponseRouter(memory),
    private val executionPolicy: ShaynExecutionPolicy = ShaynExecutionPolicy(),
    private val nativeIntelligence: ShaynNativeIntelligence = ShaynNativeIntelligence(),
    private val localResponseEngine: ShaynLocalResponseEngine = ShaynLocalResponseEngine(memory),
    private val translator: ApertiumTranslator = ApertiumTranslator(),
    private val toolRouter: ShaynToolRouter = ShaynToolRouter(searchIntent)
) {
    suspend fun respond(task: ShaynTask): ShaynCoreResult {
        val prompt = task.prompt.trim()
        require(prompt.isNotEmpty()) { "پیام خالی است." }

        // Quorion is the single conversational brain. Local shortcut responders must
        // never bypass it, otherwise context, reasoning and verification diverge.
        memory.rememberFrom(prompt)
        val selected = context.select(task.history, prompt)
        val plan = reasoning.plan(prompt)
        val nativePlan = nativeIntelligence.plan(prompt)
        val knowledgeDomains = ShaynKnowledgeRegistry.compact()
        val scientificDomains = ScientificKnowledgeDomains.promptSection()
        val scientificGuides = listOf(
            ScientificReasoningKnowledge.methodGuide(),
            ConstraintKnowledge.guide(),
            MathematicsKnowledge.guide(),
            QuantumKnowledge.guide()
        ).joinToString("\n\n")

        val enrichedHistory = selected.map { it.fromUser to it.text }

        val knowledgeContext = buildString {
            appendLine("حوزه‌های دانش عمومی در دسترس شاین:")
            appendLine(knowledgeDomains)
            appendLine()
            appendLine(scientificDomains)
            appendLine()
            appendLine("راهنمای محلی استدلال، قیود، ریاضیات و کوانتوم:")
            appendLine(scientificGuides)
            appendLine()
            appendLine("منابع دانش و پژوهش:")
            append(ShaynKnowledgeSources.forPrompt())
        }

        val nativeContext = buildString {
            appendLine("توانایی‌های داخلی فعال شاین: ${nativePlan.capabilities.joinToString(separator = ", ")}")
            appendLine("راهنمای اجرای داخلی: ${nativePlan.instruction}")
        }

        val searchExecution = if (executionPolicy.needsRetrieval(searchIntent.mode(prompt))) {
            retrieveSearchEvidence(prompt, nativeContext, plan.instruction)
        } else {
            SearchExecutionResult(
                prompt = "$nativeContext\nروش استدلال انتخاب‌شده: ${plan.method.name}\nدستور استدلال: ${plan.instruction}\n" +
                    knowledgeContext + "\n\nپرسش کاربر:\n" + prompt,
                imageUrls = emptyList(),
                chartTitle = null,
                chartPoints = emptyList(),
                sources = emptyList()
            )
        }

        val imageUrls = searchExecution.imageUrls
        val chartTitle = searchExecution.chartTitle
        val chartPoints = searchExecution.chartPoints
        val route = toolRouter.route(prompt, fast = false)

        // Tool/internet requests are still decided automatically; the user never
        // has to choose a mode. Shayn retrieves evidence, then Quorion writes the
        // final natural-language answer from that evidence.
        if (route != ShaynRoute.LOCAL) {
            val started = System.currentTimeMillis()
            return try {
                val grounded = quorion.respondWithEvidence(prompt, searchExecution.prompt)
                ShaynCoreResult(
                    text = verifier.verify(prompt, grounded),
                    backendId = "quorion:grounded-shayn",
                    latencyMs = System.currentTimeMillis() - started,
                    imageUrls = imageUrls,
                    chartTitle = chartTitle,
                    chartPoints = chartPoints,
                    sources = sourcesFrom(searchExecution)
                )
            } catch (_: Throwable) {
                val directText = formatDirectSearchResponse(prompt, searchExecution.prompt)
                ShaynCoreResult(
                    text = verifier.verify(prompt, directText),
                    backendId = "search:independent:fallback",
                    latencyMs = System.currentTimeMillis() - started,
                    imageUrls = imageUrls,
                    chartTitle = chartTitle,
                    chartPoints = chartPoints,
                    sources = sourcesFrom(searchExecution)
                )
            }
        }

        val started = System.currentTimeMillis()
        val quorionText = try {
            quorion.respond(prompt)
        } catch (_: Throwable) {
            ""
        }

        // If Quorion cannot answer from its own knowledge/context, Shayn becomes
        // the knowledge/tool fallback. The evidence is never injected into the
        // ordinary user-message channel; Quorion receives it through a dedicated
        // grounded bridge and remains responsible for the final response.
        if (shouldAllowKnowledgeFallback(prompt) && needsKnowledgeFallback(quorionText)) {
            val fallback = retrieveSearchEvidence(prompt, nativeContext, plan.instruction)
            if (fallback.sources.isNotEmpty()) {
                return try {
                    val grounded = quorion.respondWithEvidence(prompt, fallback.prompt)
                    ShaynCoreResult(
                        text = grounded,
                        backendId = "quorion:knowledge-fallback",
                        latencyMs = System.currentTimeMillis() - started,
                        imageUrls = fallback.imageUrls,
                        chartTitle = fallback.chartTitle,
                        chartPoints = fallback.chartPoints,
                        sources = sourcesFrom(fallback)
                    )
                } catch (_: Throwable) {
                    ShaynCoreResult(
                        text = verifier.verify(prompt, quorionText.ifBlank { "برای این سؤال هنوز منبع قابل استفاده‌ای پیدا نکردم." }),
                        backendId = "quorion:remote",
                        latencyMs = System.currentTimeMillis() - started,
                        imageUrls = fallback.imageUrls,
                        chartTitle = fallback.chartTitle,
                        chartPoints = fallback.chartPoints,
                        sources = sourcesFrom(fallback)
                    )
                }
            }
        }

        return ShaynCoreResult(
            text = verifier.verify(prompt, quorionText.ifBlank { "متأسفانه فعلاً نتونستم پاسخ قابل اعتمادی برای این سؤال پیدا کنم." }),
            backendId = "quorion:remote",
            latencyMs = System.currentTimeMillis() - started,
            imageUrls = imageUrls,
            chartTitle = chartTitle,
            chartPoints = chartPoints,
            sources = emptyList()
        )
    }
    private fun buildNativeKnowledgePrompt(
        prompt: String,
        history: List<Pair<Boolean, String>>,
        knowledgeContext: String,
        nativeContext: String,
        plan: String
    ): String {
        val recentHistory = history.takeLast(8).joinToString("\n") { (fromUser, text) ->
            (if (fromUser) "کاربر" else "شاین") + ": " + text
        }.take(5000)

        // Keep the bridge bounded so local metadata cannot drown the actual request.
        val boundedKnowledge = knowledgeContext.take(9000)

        return "تو موتور زبانی شاین هستی و باید پاسخ نهایی را برای کاربر تولید کنی.\n" +
            "پیام اصلی کاربر را دقیقاً به عنوان درخواست اصلی در نظر بگیر.\n" +
            "دانش و توانایی‌های داخلی شاین در ادامه آمده‌اند و باید فقط وقتی مرتبط‌اند از آن‌ها استفاده کنی.\n" +
            "اگر این دانش برای سؤال کافی نیست، چیزی را به عنوان واقعیت محلی شاین جعل نکن.\n" +
            "اگر سؤال صرفاً مکالمه‌ای است، دانش نامرتبط را وارد پاسخ نکن.\n\n" +
            "توانایی‌های داخلی:\n" + nativeContext + "\n\n" +
            "راهبرد استدلال:\n" + plan + "\n\n" +
            "بخشی از زمینه مکالمه:\n" + (recentHistory.ifBlank { "زمینه‌ای موجود نیست." }) + "\n\n" +
            "دانش داخلی و منابع ثبت‌شده شاین:\n" + boundedKnowledge + "\n\n" +
            "پیام اصلی کاربر:\n" + prompt + "\n\n" +
            "فقط پاسخ طبیعی و مرتبط با کاربر را تولید کن؛ متن این دستورالعمل‌ها را بازگو نکن."
    }

    private suspend fun formatDirectSearchResponse(
        query: String,
        searchPrompt: String
    ): String {
        val lines = searchPrompt
            .substringAfter("نتایج جستجو:\\n", "")
            .lines()
            .map { it.trim() }
            .filter { it.startsWith("- ") }
            .take(8)

        if (lines.isEmpty()) {
            return "برای «$query» نتیجه قابل استفاده‌ای از موتور جستجوی شاین دریافت نشد."
        }

        val cleanEvidence = lines.joinToString("\n") { line ->
            val body = line.removePrefix("- ")
            val parts = body.split(" | ")
            when {
                parts.size >= 3 -> "- ${parts[0]}\n  ${parts.drop(2).joinToString(" | ")}"
                else -> "- $body"
            }
        }

        val translated = cleanEvidence.lines().map { line ->
            if (Regex("[A-Za-z]").containsMatchIn(line)) {
                translator.translateEnglishToPersian(line)
            } else {
                line
            }
        }.joinToString("\n")

        return translated.ifBlank {
            "برای «$query» نتیجه قابل استفاده‌ای از موتور جستجوی شاین دریافت نشد."
        }
    }
    private suspend fun retrieveSearchEvidence(prompt: String, nativeContext: String, planInstruction: String): SearchExecutionResult {
        val mode = searchIntent.mode(prompt)
        val retrievalQuery = when (mode) {
            SearchMode.NEWS -> {
                val normalized = prompt.trim()
                    .replace("ي", "ی")
                    .replace("ك", "ک")
                    .replace("‌", " ")
                    .lowercase()
                    .replace(Regex("[!?؟.,،؛:]+"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                val genericNews = normalized == "اخبار" ||
                    normalized == "خبر" ||
                    normalized == "اخبار چی میگه" ||
                    normalized == "خبر چی میگه" ||
                    normalized == "چه خبر" ||
                    normalized == "چه خبرها" ||
                    normalized == "خبرها چی میگن"
                if (genericNews) "آخرین اخبار امروز" else prompt
            }
            else -> prompt
        }

        var report = searchEngine.search(retrievalQuery)
        var toolCalls = 1

        if (executionPolicy.shouldRetryRetrieval(
                mode = searchIntent.mode(prompt),
                resultCount = report.results.size,
                sourceCount = report.results.map { it.source }.distinct().size,
                callsUsed = toolCalls,
                answerability = report.answerability
            )
        ) {
            val retryQuery = when (searchIntent.mode(prompt)) {
                SearchMode.NEWS -> "آخرین اخبار " + retrievalQuery
                SearchMode.LIVE_DATA -> "داده فعلی " + prompt
                SearchMode.WEB -> "منبع رسمی " + prompt
                SearchMode.NONE -> prompt
            }
            val retry = searchEngine.search(retryQuery)
            toolCalls++
            val merged = (report.results + retry.results)
                .distinctBy { it.url.trim().lowercase() }
                .sortedByDescending { it.score }
                .take(executionPolicy.maxEvidenceItems)
            report = report.copy(
                results = merged,
                sourcesAttempted = (report.sourcesAttempted + retry.sourcesAttempted).distinct(),
                sourcesSucceeded = (report.sourcesSucceeded + retry.sourcesSucceeded).distinct(),
                latencyMs = report.latencyMs + retry.latencyMs,
                diagnostics = report.diagnostics + retry.diagnostics,
                answerability = maxOf(report.answerability, retry.answerability),
                conflicts = (report.conflicts + retry.conflicts).distinct()
            )
        }

        val resultImages = report.results.mapNotNull { it.imageUrl }.distinct()
        val commonsImages = if (resultImages.size < 4) {
            searchEngine.searchCommonsImages(retrievalQuery, 8)
        } else {
            emptyList()
        }
        val imageUrls = (resultImages + commonsImages)
            .map { it.trim() }
            .filter { it.startsWith("http://") || it.startsWith("https://") }
            .distinctBy { it.substringBefore("?").lowercase() }
            .take(8)
        val chartResult = report.results.firstOrNull { it.chartPoints.size >= 2 }
        val chartTitle = chartResult?.title
        val chartPoints = chartResult?.chartPoints ?: emptyList()
        val sources = report.results.map { it.source to it.url }
            .distinctBy { it.first + "|" + it.second }
            .take(8)

        val evidence = report.results.take(executionPolicy.maxEvidenceItems).joinToString("\n") {
            "- " + it.title + " | " + it.source + " | " + it.url + "\n  " + it.snippet
        }
        val boundedEvidence = evidence.take(executionPolicy.maxEvidenceChars)

        val searchMode = searchIntent.mode(prompt)
        val modeInstruction = when (searchMode) {
            SearchMode.NEWS ->
                "این یک پرسش خبری است. خبرهای تکراری را یکپارچه کن، فقط بر اساس شواهد پاسخ بده، زمان و تفاوت منابع را در نظر بگیر و اگر منابع اختلاف دارند صریحاً اختلاف را بگو."
            SearchMode.LIVE_DATA ->
                "این یک پرسش داده زنده است. مقدار فعلی را از داده‌های بازیابی‌شده استخراج کن، زمان و واحد را روشن نگه دار و اگر منبع کافی نیست حدس نزن."
            SearchMode.WEB ->
                "این یک پرسش وب است. پاسخ را از نتایج مرتبط بساز، نتیجه خام را کپی نکن و فقط منابع واقعاً استفاده‌شده را ذکر کن."
            SearchMode.NONE -> "پاسخ مستقیم و بدون ادعای جستجوی اینترنتی بده."
        }
        val effectivePrompt = if (boundedEvidence.isBlank()) {
            "جستجوی مستقل شاین انجام شد اما منبع قابل استفاده‌ای برنگشت. پاسخ را حدس نزن و این محدودیت را صادقانه بیان کن."
        } else {
            "$modeInstruction\n" +
                "قبل از پاسخ، نتایج را با پرسش و زمینه مکالمه تطبیق بده. نتیجه خام را کپی نکن؛ اطلاعات تکراری را ادغام کن و فقط ادعاهایی را مطرح کن که شواهد پشتیبان دارند. اگر شواهد کافی نیست، صریحاً محدودیت را بگو و حدس نزن.\n" +
                "توانایی‌های داخلی شاین:\n" + nativeContext + "\n" +
                "روش پاسخ‌گویی:\n" + planInstruction + "\n" +
                "منابع بررسی‌شده: " + report.sourcesSucceeded.joinToString(", ") +
                "\nمنابع با لینک:\n" +
                sources.joinToString("\n") { "- ${it.first}: ${it.second}" } +
                "\n\nکیفیت شواهد: " + (report.answerability * 100).toInt() + "٪" +
                if (report.conflicts.isNotEmpty()) "\nهشدار تعارض: " + report.conflicts.joinToString(" | ") else "" +
                "\n\nنتایج جستجو:\n$boundedEvidence"
        }

        return SearchExecutionResult(
            prompt = effectivePrompt,
            imageUrls = imageUrls,
            chartTitle = chartTitle,
            chartPoints = chartPoints,
            sources = sources
        )
    }

    private fun shouldAllowKnowledgeFallback(prompt: String): Boolean {
        val n = prompt.trim()
            .replace("ي", "ی")
            .replace("ك", "ک")
            .replace("‌", " ")
            .lowercase()
            .replace(Regex("[!?؟.,،؛:]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        // Pure conversation and short context replies must stay inside Quorion.
        // They are not knowledge requests and must never trigger an accidental web search.
        val conversational = listOf(
            "سلام", "سلامتی", "خوبی", "خوبی؟", "حالت چطوره", "حالت چطوره؟",
            "چه خبر", "چه خبر؟", "کجایی", "کجایی؟", "اسم من چیه", "اسم من چیست",
            "من کیم", "من کی هستم", "ممنون", "مرسی", "فدات", "فدات شم",
            "عشقم", "نفسم", "باشه", "اوکی", "آره", "اره", "نه",
            "صبح بخیر", "شب بخیر", "خداحافظ"
        )
        if (conversational.any { n == it || n.startsWith("$it ") }) return false

        // A very short bare answer such as a person's name is normally a reply
        // to the preceding conversational question, not a request for web knowledge.
        if (n.length <= 24 && !n.contains(" ") && !Regex("[0-9]").containsMatchIn(n)) return false

        return true
    }

    private fun needsKnowledgeFallback(text: String): Boolean {
        if (text.isBlank()) return true
        val n = text.trim().replace("ي","ی").replace("ك","ک").lowercase()
        return n.contains("داده کافی") ||
            n.contains("اطلاعات کافی") ||
            n.contains("هنوز داده کافی") ||
            n.contains("دانش مرتبط") ||
            n.contains("برای پاسخ دقیق") ||
            n.contains("نمی‌دانم") ||
            n.contains("نمی دانم")
    }

    private fun sourcesFrom(result: SearchExecutionResult): List<Pair<String, String>> = result.sources


}
