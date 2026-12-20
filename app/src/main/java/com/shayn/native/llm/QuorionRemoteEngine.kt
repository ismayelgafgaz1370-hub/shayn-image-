package com.shayn.app.llm

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONTokener
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class QuorionRemoteEngine(context: Context) {
    companion object {
        private const val ENGINE_URL =
            "https://ismayelgafgaz1370-hub.github.io/shayn-image-lab/"
    }

    private val webView: WebView = WebView(context)
    private var ready = false
    private val readyWaiters = mutableListOf<CancellableContinuation<Unit>>()
    private val history = mutableListOf<Pair<String, String>>()

    init {
        configure()
        webView.loadUrl(ENGINE_URL)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configure() {
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowContentAccess = true
        webView.settings.allowFileAccess = false
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                view.evaluateJavascript(
                    "(typeof window.quorionRespondEx === 'function' || typeof window.quorionRespond === 'function') ? 'ready' : 'waiting'"
                ) { result ->
                    if (result == "\"ready\"") {
                        ready = true
                        val waiters = readyWaiters.toList()
                        readyWaiters.clear()
                        waiters.forEach { if (it.isActive) it.resume(Unit) }
                    }
                }
            }
        }
    }

    suspend fun respond(prompt: String): String = withContext(Dispatchers.Main.immediate) {
        awaitReady()
        suspendCancellableCoroutine { continuation ->
            val arg = org.json.JSONObject.quote(prompt)
            val historyJson = historyJson()
            val js = if (isStructuredApiAvailable()) {
                "window.quorionRespondEx($arg,$historyJson)"
            } else {
                "window.quorionRespond($arg)"
            }
            webView.evaluateJavascript(js) { raw ->
                try {
                    val value = JSONTokener(raw).nextValue()
                    val reply = if (value is org.json.JSONObject) {
                        value.optString("reply").trim()
                    } else {
                        value?.toString()?.trim().orEmpty()
                    }
                    if (reply.isBlank()) {
                        continuation.resumeWithException(
                            IllegalStateException("Quorion returned an empty response")
                        )
                    } else {
                        history += "user" to prompt
                        history += "assistant" to reply
                        trimHistory()
                        continuation.resume(reply)
                    }
                } catch (e: Throwable) {
                    continuation.resumeWithException(e)
                }
            }
        }
    }

    suspend fun respondWithEvidence(prompt: String, evidence: String): String = withContext(Dispatchers.Main.immediate) {
        awaitReady()
        suspendCancellableCoroutine { continuation ->
            val p = org.json.JSONObject.quote(prompt)
            val e = org.json.JSONObject.quote(evidence)
            val historyJson = historyJson()
            val js = if (isStructuredApiAvailable()) {
                "window.quorionRespondWithEvidenceEx($p,$e,$historyJson)"
            } else {
                "window.quorionRespondWithEvidence($p,$e)"
            }
            webView.evaluateJavascript(js) { raw ->
                try {
                    val value = JSONTokener(raw).nextValue()
                    val reply = if (value is org.json.JSONObject) {
                        value.optString("reply").trim()
                    } else {
                        value?.toString()?.trim().orEmpty()
                    }
                    if (reply.isBlank()) continuation.resumeWithException(IllegalStateException("Quorion returned an empty grounded response"))
                    else {
                        history += "user" to prompt
                        history += "assistant" to reply
                        trimHistory()
                        continuation.resume(reply)
                    }
                } catch (e: Throwable) {
                    continuation.resumeWithException(e)
                }
            }
        }
    }

    suspend fun reset() = withContext(Dispatchers.Main.immediate) {
        history.clear()
        if (!ready) return@withContext
        webView.evaluateJavascript(
            "(typeof window.quorionReset === 'function') ? window.quorionReset() : true",
            null
        )
    }

    private fun isStructuredApiAvailable(): Boolean = ready

    private fun historyJson(): String {
        val array = org.json.JSONArray()
        history.forEach { (role, text) ->
            array.put(org.json.JSONObject().apply {
                put("role", role)
                put("text", text)
            })
        }
        return array.toString()
    }

    private fun trimHistory() {
        while (history.size > 20) history.removeAt(0)
    }

    private suspend fun awaitReady() {
        if (ready) return
        suspendCancellableCoroutine { continuation ->
            readyWaiters += continuation
            continuation.invokeOnCancellation { readyWaiters.remove(continuation) }
        }
    }
}