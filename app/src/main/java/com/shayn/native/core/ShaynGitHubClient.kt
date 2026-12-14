package com.shayn.app.core

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class GitHubFile(val path: String, val content: String, val sha: String)

class ShaynGitHubClient {
    var token: String = ""
    var repository: String = "ismayelgafgaz1370-hub/shayn-image-"
    var branch: String = "main"

    private fun request(method: String, url: String, body: String? = null): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.requestMethod = method
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("Authorization", "Bearer $token")
        c.setRequestProperty("X-GitHub-Api-Version", "2026-03-10")
        c.setRequestProperty("User-Agent", "Shayn-Native")
        c.connectTimeout = 15000
        c.readTimeout = 30000
        if (body != null) {
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val text = (if (c.responseCode in 200..299) c.inputStream else c.errorStream)
            ?.bufferedReader()?.use { it.readText() } ?: ""
        if (c.responseCode !in 200..299) throw IllegalStateException("GitHub ${c.responseCode}: $text")
        return text
    }

    fun listFiles(): List<String> {
        requireConfigured()
        val parts = repository.split("/")
        val url = "https://api.github.com/repos/${parts[0]}/${parts[1]}/git/trees/${java.net.URLEncoder.encode(branch, "UTF-8")}?recursive=1"
        val json = JSONObject(request("GET", url))
        val tree = json.optJSONArray("tree") ?: JSONArray()
        val result = mutableListOf<String>()
        for (i in 0 until tree.length()) {
            val item = tree.getJSONObject(i)
            if (item.optString("type") == "blob") result += item.optString("path")
        }
        return result
    }

    fun getFile(path: String): GitHubFile {
        requireConfigured()
        val parts = repository.split("/")
        val encodedPath = path.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8") }
        val url = "https://api.github.com/repos/${parts[0]}/${parts[1]}/contents/$encodedPath?ref=${java.net.URLEncoder.encode(branch, "UTF-8")}"
        val json = JSONObject(request("GET", url))
        val encoded = json.getString("content").replace("\n", "")
        val content = String(Base64.decode(encoded, Base64.DEFAULT), Charsets.UTF_8)
        return GitHubFile(json.getString("path"), content, json.getString("sha"))
    }

    fun updateFile(path: String, content: String, message: String): String {
        requireConfigured()
        val parts = repository.split("/")
        val current = getFile(path)
        val encoded = Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val body = JSONObject().put("message", message).put("content", encoded).put("sha", current.sha).put("branch", branch).toString()
        val encodedPath = path.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8") }
        val url = "https://api.github.com/repos/${parts[0]}/${parts[1]}/contents/$encodedPath"
        return JSONObject(request("PUT", url, body)).getJSONObject("commit").getString("sha")
    }

    private fun requireConfigured() {
        require(token.isNotBlank()) { "کلید GitHub در تنظیمات شاین وارد نشده است." }
        require(repository.count { it == "/"[0] } == 1) { "مخزن GitHub نامعتبر است." }
    }
}