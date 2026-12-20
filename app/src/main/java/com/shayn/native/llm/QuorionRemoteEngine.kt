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
                    "(typeof window.quorionRespond === 'function') ? 'ready' : 'waiting'"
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
            webView.evaluateJavascript(
                "window.quorionRespond($arg)"
            ) { raw ->
                try {
                    val value = JSONTokener(raw).nextValue()
                    val reply = value?.toString()?.trim().orEmpty()
                    if (reply.isBlank()) {
                        continuation.resumeWithException(
                            IllegalStateException("Quorion returned an empty response")
                        )
                    } else {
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
            webView.evaluateJavascript(
                "window.quorionRespondWithEvidence($p,$e)"
            ) { raw ->
                try {
                    val value = JSONTokener(raw).nextValue()
                    val reply = value?.toString()?.trim().orEmpty()
                    if (reply.isBlank()) continuation.resumeWithException(IllegalStateException("Quorion returned an empty grounded response"))
                    else continuation.resume(reply)
                } catch (e: Throwable) {
                    continuation.resumeWithException(e)
                }
            }
        }
    }

    suspend fun reset() = withContext(Dispatchers.Main.immediate) {
        if (!ready) return@withContext
        webView.evaluateJavascript("window.quorionReset()", null)
    }

    private suspend fun awaitReady() {
        if (ready) return
        suspendCancellableCoroutine { continuation ->
            readyWaiters += continuation
            continuation.invokeOnCancellation { readyWaiters.remove(continuation) }
        }
    }
}