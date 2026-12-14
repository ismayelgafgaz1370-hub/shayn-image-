package com.shayn.app.llm

import android.content.Context

class ShaynMemoryStore(context:Context) {
    private val prefs = context.getSharedPreferences("shayn_memory", Context.MODE_PRIVATE)

    fun rememberFrom(text:String) {
        val t = text.trim()
        Regex("(?i)(?:اسم من|نام من)\\s+([^،,.!؟?\\n]{1,60})").find(t)?.groupValues?.getOrNull(1)?.trim()?.let {
            if (it.isNotBlank()) prefs.edit().putString("user_name", it).apply()
        }
        Regex("(?i)(?:یادت باشه|به خاطر بسپار)[:：]?\\s*(.{2,200})").find(t)?.groupValues?.getOrNull(1)?.trim()?.let {
            prefs.edit().putString("note_latest", it).apply()
        }
    }

    fun context():String = buildString {
        prefs.getString("user_name", null)?.let { append("نام کاربر: ").append(it).append("\n") }
        prefs.getString("note_latest", null)?.let { append("یادداشت مهم اخیر: ").append(it).append("\n") }
    }
}
