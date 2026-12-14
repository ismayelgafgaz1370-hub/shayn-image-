package com.shayn.app.chat

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.shayn.app.core.ShaynCore
import com.shayn.app.core.ShaynSelfEditor
import org.json.JSONArray
import org.json.JSONObject

class ChatViewModel(context: Context) : ViewModel() {
    var state by mutableStateOf(ChatState()); private set
    var chats by mutableStateOf(listOf(ChatSummary("1", "گفتگوی جدید"))); private set
    var selectedChatId by mutableStateOf("1"); private set
    var modelBusy by mutableStateOf(false); private set
    private var nextId = 1L

    private val appContext = context.applicationContext
    private val core = ShaynCore()
    private val selfEditor = ShaynSelfEditor(appContext)

    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty() || modelBusy) return

        state = state.copy(messages = state.messages + ChatMessage(nextId++, t, true))

        val selfReply = handleLocalSelfCommand(t)
        if (selfReply != null) {
            state = state.copy(messages = state.messages + ChatMessage(nextId++, selfReply, false))
            return
        }

        val savedRule = selfEditor.match(t)
        if (savedRule != null) {
            state = state.copy(messages = state.messages + ChatMessage(nextId++, savedRule, false))
            return
        }

        val local = core.respond(t)
        state = state.copy(messages = state.messages + ChatMessage(nextId++, local.text, false))
    }

    private fun handleLocalSelfCommand(input: String): String? {
        val t = input.trim()

        if (t == "قوانین خودت") {
            return selfEditor.learningSummary()
        }

        if (t.startsWith("قانون جدید")) {
            val body = t.substringAfter("قانون جدید").trim().removePrefix(":").trim()
            val parts = body.split("=>", limit = 2)
            if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) {
                return "قانون جدید را این‌طور بنویس: قانون جدید: محرک => پاسخ"
            }
            val plan = JSONObject()
                .put("summary", "افزودن قانون رفتاری")
                .put("add_rules", JSONArray().put(
                    JSONObject()
                        .put("trigger", parts[0].trim())
                        .put("response", parts[1].trim())
                ))
                .put("remove_rules", JSONArray())
                .put("system_addition", "")
            val result = selfEditor.applyPlan(plan)
            return "انجام شد. " + result.summary
        }

        if (t.startsWith("حذف قانون")) {
            val trigger = t.substringAfter("حذف قانون").trim().removePrefix(":").trim()
            if (trigger.isBlank()) return "نام قانون را بعد از «حذف قانون» بنویس."
            return if (selfEditor.clearRule(trigger)) {
                "قانون «$trigger» حذف شد."
            } else {
                "قانون «$trigger» پیدا نشد."
            }
        }

        if (t == "خودت رو تغییر بده" || t == "خودت را تغییر بده" ||
            t == "خودت رو اصلاح کن" || t == "خودت را اصلاح کن" ||
            t == "رفتارت رو تغییر بده" || t == "رفتارت را تغییر بده" ||
            t == "کد خودت" || t == "خودت را به‌روزرسانی کن" ||
            t == "خودت رو به‌روزرسانی کن"
        ) {
            return "برای تغییر رفتاری بدون کلید، دستور دقیق را به شکل «قانون جدید: محرک => پاسخ» بده. این قانون فقط داخل همین دستگاه ذخیره می‌شود."
        }

        return null
    }

    fun newChat() {
        val id = (chats.size + 1).toString()
        chats = listOf(ChatSummary(id, "گفتگوی جدید")) + chats
        selectedChatId = id
        state = ChatState()
    }

    fun selectChat(id: String) {
        selectedChatId = id
        state = ChatState()
    }
}
