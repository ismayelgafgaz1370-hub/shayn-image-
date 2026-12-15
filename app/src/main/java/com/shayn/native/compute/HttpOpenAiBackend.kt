package com.shayn.app.compute

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

open class HttpOpenAiBackend(
    override val node: ComputeNode,
    private val apiKey: String? = null
) : ComputeBackend {
    override suspend fun isAvailable(): Boolean = withContext(Dispatchers.IO) {
        val endpoint = node.endpoint ?: return@withContext false
        if (apiKey.isNullOrBlank()) return@withContext false
        try {
            val connection = (URL(endpoint.trimEnd('/') + "/models").openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 5000
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            try { connection.responseCode in 200..399 } finally { connection.disconnect() }
        } catch (_: Exception) { false }
    }

    override suspend fun complete(request: ComputeRequest): ComputeResult = withContext(Dispatchers.IO) {
        val endpoint = node.endpoint ?: error("Backend " + node.id + " endpoint is not configured.")
        if (apiKey.isNullOrBlank()) error("Backend " + node.id + " API key is not configured.")
        val connection = (URL(endpoint.trimEnd('/') + "/chat/completions").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 120000
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        val body = JSONObject().apply {
            put("model", node.model ?: "default")
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", "تو شاین هستی؛ یک دستیار فارسی‌زبان طبیعی، دقیق و محاوره‌ای. پاسخ را مستقیم به پرسش کاربر بده، زمینه مکالمه را حفظ کن، از تکرار بی‌دلیل خودداری کن، و اگر پاسخ را نمی‌دانی حدس نزن. متن را تا حد ممکن روان و فارسی نگه دار.")
                })
                request.history.forEach { (fromUser, text) ->
                    put(JSONObject().apply {
                        put("role", if (fromUser) "user" else "assistant")
                        put("content", text)
                    })
                }
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", request.prompt)
                })
            })
            put("max_tokens", request.maxTokens)
            put("stream", false)
        }.toString()

        val started = System.currentTimeMillis()
        try {
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            if (code !in 200..299) error("Backend " + node.id + " returned HTTP " + code)
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            val first = JSONObject(response).optJSONArray("choices")?.optJSONObject(0)
                ?: error("Backend " + node.id + " returned no choices.")
            val text = first.optJSONObject("message")?.optString("content").orEmpty().trim()
            if (text.isBlank()) error("Backend " + node.id + " returned an empty answer.")
            ComputeResult(text, node.id, System.currentTimeMillis() - started)
        } finally { connection.disconnect() }
    }
}
