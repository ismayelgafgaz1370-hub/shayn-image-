package com.shayn.app.core
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class ShaynModelClient(context: Context) {
    private val prefs = context.getSharedPreferences("shayn_model", Context.MODE_PRIVATE)
    var apiKey: String
        get() = prefs.getString("api_key", "") ?: ""
        set(v) { prefs.edit().putString("api_key", v.trim()).apply() }
    var endpoint: String
        get() = prefs.getString("endpoint", DEFAULT_ENDPOINT) ?: DEFAULT_ENDPOINT
        set(v) { prefs.edit().putString("endpoint", v.trim()).apply() }
    var model: String
        get() = prefs.getString("model", DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(v) { prefs.edit().putString("model", v.trim()).apply() }

    suspend fun ask(history: List<Pair<Boolean,String>>, system: String): String? = withContext(Dispatchers.IO) {
        val key=apiKey
        if(key.isBlank()) return@withContext null
        val messages=JSONArray().put(JSONObject().put("role","system").put("content",system))
        history.forEach { (u,t) -> messages.put(JSONObject().put("role",if(u)"user" else "assistant").put("content",t)) }
        val body=JSONObject().put("model",model).put("messages",messages).put("temperature",0.2).put("max_tokens",1200)
        val c=(URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod="POST"; connectTimeout=15000; readTimeout=45000; doOutput=true
            setRequestProperty("Authorization","Bearer $key"); setRequestProperty("Content-Type","application/json")
        }
        try {
            c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code=c.responseCode
            val raw=(if(code in 200..299)c.inputStream else c.errorStream)?.bufferedReader()?.use{it.readText()}.orEmpty()
            if(code !in 200..299) return@withContext "خطای مدل ($code): "+errorText(raw)
            JSONObject(raw).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")?.takeIf{it.isNotBlank()}
        } catch(_:Exception){ null } finally { c.disconnect() }
    }
    private fun errorText(raw:String)=runCatching{JSONObject(raw).optJSONObject("error")?.optString("message").orEmpty()}.getOrDefault("").ifBlank{"پاسخ نامعتبر از سرویس مدل"}
    companion object {
        const val DEFAULT_ENDPOINT="https://api.groq.com/openai/v1/chat/completions"
        const val DEFAULT_MODEL="openai/gpt-oss-20b"
    }
}