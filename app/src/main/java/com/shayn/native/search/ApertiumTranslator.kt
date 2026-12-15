package com.shayn.app.search

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class ApertiumTranslator {
    suspend fun translateEnglishToPersian(text: String): String = withContext(Dispatchers.IO) {
        val value = text.trim()
        if (value.isBlank() || !containsEnglish(value)) return@withContext value

        val encoded = URLEncoder.encode(value, Charsets.UTF_8.name())
        val url = URL("https://apertium.org/apy/translate?langpair=eng|pes&markUnknown=no&format=txt&q=$encoded")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 12000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }

        try {
            if (connection.responseCode !in 200..299) return@withContext value
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            JSONObject(body)
                .optJSONObject("responseData")
                ?.optString("translatedText")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: value
        } catch (_: Throwable) {
            value
        } finally {
            connection.disconnect()
        }
    }

    private fun containsEnglish(text: String): Boolean =
        Regex("[A-Za-z]").containsMatchIn(text)
}
