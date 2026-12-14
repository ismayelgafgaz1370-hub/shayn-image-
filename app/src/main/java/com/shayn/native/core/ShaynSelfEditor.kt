package com.shayn.app.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SelfChange(val summary: String, val changed: Int)

class ShaynSelfEditor(context: Context) {
    private val prefs = context.getSharedPreferences("shayn_self", Context.MODE_PRIVATE)

    init {
        if (!prefs.contains("rules")) prefs.edit().putString("rules", "[]").putString(
            "system_addition",
            "همیشه پاسخ را به فارسی روشن و دقیق بده."
        ).apply()
    }

    fun rules(): List<Pair<String, String>> {
        val arr = JSONArray(prefs.getString("rules", "[]") ?: "[]")
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(o.optString("trigger") to o.optString("response"))
            }
        }
    }

    fun systemAddition(): String = prefs.getString("system_addition", "") ?: ""

    fun match(input: String): String? {
        val normalized = normalize(input)
        val candidates = rules()
            .map { it.first to it.second }
            .filter { normalized.contains(normalize(it.first)) }
            .sortedByDescending { normalize(it.first).length }
        return candidates.firstOrNull()?.second
    }

    fun learningSummary(): String {
        val rs = rules()
        return "قوانین رفتاری فعال: ${rs.size}؛ هسته یادگیری محلی آماده است."
    }

    fun clearRule(trigger: String): Boolean {
        val arr = JSONArray(prefs.getString("rules", "[]") ?: "[]")
        var changed = false
        for (i in arr.length() - 1 downTo 0) {
            if (normalize(arr.optJSONObject(i)?.optString("trigger").orEmpty()) == normalize(trigger)) {
                arr.remove(i)
                changed = true
            }
        }
        if (changed) prefs.edit().putString("rules", arr.toString()).apply()
        return changed
    }

    fun applyPlan(plan: JSONObject): SelfChange {
        val oldRules = rules()
        val rulesArray = JSONArray()
        for ((trigger, response) in oldRules) {
            rulesArray.put(JSONObject().put("trigger", trigger).put("response", response))
        }

        var changed = 0
        val remove = plan.optJSONArray("remove_rules") ?: JSONArray()
        for (i in 0 until remove.length()) {
            val trigger = remove.optString(i)
            for (j in rulesArray.length() - 1 downTo 0) {
                if (normalize(rulesArray.optJSONObject(j)?.optString("trigger").orEmpty()) == normalize(trigger)) {
                    rulesArray.remove(j)
                    changed++
                }
            }
        }

        val add = plan.optJSONArray("add_rules") ?: JSONArray()
        for (i in 0 until add.length()) {
            val item = add.optJSONObject(i) ?: continue
            val trigger = item.optString("trigger").trim()
            val response = item.optString("response").trim()
            if (trigger.isBlank() || response.isBlank()) continue
            var replaced = false
            for (j in 0 until rulesArray.length()) {
                val current = rulesArray.optJSONObject(j)
                if (normalize(current?.optString("trigger").orEmpty()) == normalize(trigger)) {
                    rulesArray.put(j, JSONObject().put("trigger", trigger).put("response", response))
                    replaced = true
                    changed++
                    break
                }
            }
            if (!replaced) {
                rulesArray.put(JSONObject().put("trigger", trigger).put("response", response))
                changed++
            }
        }

        val newSystem = plan.optString("system_addition", systemAddition()).trim()
        if (newSystem != systemAddition()) changed++

        prefs.edit()
            .putString("rules", rulesArray.toString())
            .putString("system_addition", newSystem)
            .apply()

        return SelfChange(plan.optString("summary", "رفتار داخلی شاین تغییر کرد."), changed)
    }

    fun snapshot(): String = JSONObject()
        .put("system_addition", systemAddition())
        .put("rules", JSONArray().also { a ->
            rules().forEach { (t, r) -> a.put(JSONObject().put("trigger", t).put("response", r)) }
        }).toString()

    private fun normalize(s: String) = s.trim()
        .replace('ي', 'ی').replace('ى', 'ی').replace('ك', 'ک')
        .replace("\u200c", "").replace("\u200f", "")
        .lowercase()
}
