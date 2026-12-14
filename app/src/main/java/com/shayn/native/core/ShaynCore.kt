package com.shayn.app.core

import com.shayn.app.compute.ComputeRequest
import com.shayn.app.compute.ComputeResult
import com.shayn.app.compute.ShaynComputeGateway
import com.shayn.app.llm.ConversationContext
import com.shayn.app.core.FastResponseRouter
import com.shayn.app.llm.ResponseVerifier
import com.shayn.app.llm.ReasoningRouter
import com.shayn.app.llm.ShaynMemoryStore
import com.shayn.app.search.IndependentSearchEngine
import com.shayn.app.search.SearchIntentDetector

data class ShaynTask(
    val prompt: String,
    val history: List<Pair<Boolean, String>>,
    val sensitive: Boolean = false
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
    private val gateway: ShaynComputeGateway,
    private val memory: ShaynMemoryStore,
    private val context: ConversationContext = ConversationContext(),
    private val reasoning: ReasoningRouter = ReasoningRouter(),
    private val verifier: ResponseVerifier = ResponseVerifier(),
    private val searchEngine: IndependentSearchEngine = IndependentSearchEngine(),
    private val searchIntent: SearchIntentDetector = SearchIntentDetector(),
    private val fastRouter = FastResponseRouter(memory),
    private val toolRouter = ShaynToolRouter(searchIntent)
) {
    suspend fun respond(task: ShaynTask): ShaynCoreResult {
        val prompt = task.prompt.trim()
        require(prompt.isNotEmpty()) { "پیام خالی است." }

        memory.rememberFrom(prompt)

        val routeHint = toolRouter.route(prompt, false)
        fastRouter.resolve(prompt)?.let { fast ->
            return ShaynCoreResult(
                text = fast.text,
                backendId = "fast:${fast.kind}",
                latencyMs = 0L
            )
        }

        val selected = context.select(task.history, prompt)
        val plan = reasoning.plan(prompt)

        val enrichedHistory = selected.map { it.fromUser to it.text }

        var imageUrls = emptyList<String>()
        var chartTitle: String? = null
        var chartPoints = emptyList<com.shayn.app.search.SearchChartPoint>()
        var sources = emptyList<Pair<String, String>>()
        val effectivePrompt = if (searchIntent.needsSearch(prompt)) {
            val report = searchEngine.search(prompt)
            imageUrls = report.results.mapNotNull { it.imageUrl }.distinct().take(6)
            val chartResult = report.results.firstOrNull { it.chartPoints.size >= 2 }
            chartTitle = chartResult?.title
            chartPoints = chartResult?.chartPoints ?: emptyList()
            sources = report.results.map { it.source to it.url }.distinctBy { it.first + "|" + it.second }.take(8)
            val evidence = report.results.joinToString("\n") {
                "- " + it.title + " | " + it.source + " | " + it.url + "\n  " + it.snippet
            }
            if (evidence.isBlank()) {
                "جستجوی مستقل شاین انجام شد اما منبع قابل استفاده‌ای برنگشت. پاسخ را حدس نزن و این محدودیت را صادقانه بیان کن.\n\nپرسش کاربر: " + prompt
            } else {
                "از شاین خواسته شده است بر پایه نتایج جستجوی مستقل پاسخ بدهد.\nمنابع بررسی‌شده: " +
                    report.sourcesSucceeded.joinToString(", ") +
                    "\nمنابع با لینک:\n" + sources.joinToString("\n") { "- ${it.first}: ${it.second}" } +
                    "\n\nنتایج جستجو:\n" + evidence +
                    "\n\nپرسش کاربر:\n" + prompt
            }
        } else {
            prompt
        }

        val result: ComputeResult = gateway.complete(
            ComputeRequest(
                prompt = effectivePrompt,
                history = enrichedHistory,
                sensitive = task.sensitive,
                maxTokens = plan.maxTokens
            )
        )

        val verified = verifier.verify(prompt, result.text)

        return ShaynCoreResult(
            text = verified,
            backendId = "${routeHint.name.lowercase()}:${result.backendId}",
            latencyMs = result.latencyMs,
            imageUrls = imageUrls,
            chartTitle = chartTitle,
            chartPoints = chartPoints,
            sources = sources
        )
    }
}
