package com.shayn.app.chat

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shayn.app.compute.AIsHomeBackend
import com.shayn.app.compute.ShaynComputeGateway
import com.shayn.app.core.ShaynCore
import com.shayn.app.core.ShaynTask
import com.shayn.app.llm.ConversationContext
import com.shayn.app.llm.ReasoningRouter
import com.shayn.app.llm.ResponseVerifier
import com.shayn.app.llm.ShaynLocalBrain
import com.shayn.app.llm.ShaynMemoryStore
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

class ChatViewModel(context: Context) {
    var state by mutableStateOf(ChatState()); private set
    var chats by mutableStateOf(listOf(ChatSummary("1", "گفتگوی جدید"))); private set
    var selectedChatId by mutableStateOf("1"); private set
    private var nextId = 1L
    private val appContext = context.applicationContext
    private val chatPrefs = appContext.getSharedPreferences("shayn_chat_history", Context.MODE_PRIVATE)

    init {
        chats = loadChatSummaries()
        selectedChatId = chats.firstOrNull()?.id ?: "1"
        state = state.copy(messages = loadMessages(selectedChatId))
        nextId = (state.messages.maxOfOrNull { it.id } ?: 0L) + 1L
    }

    private fun loadChatSummaries(): List<ChatSummary> {
        val raw = chatPrefs.getString("chat_summaries", null)
        if (raw.isNullOrBlank()) {
            migrateLegacyHistory()
            return listOf(ChatSummary("1", "گفتگوی جدید"))
        }
        return runCatching {
            val a = JSONArray(raw)
            buildList {
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    val id = o.optString("id").trim()
                    if (id.isNotBlank()) add(ChatSummary(id, o.optString("title").ifBlank { "گفتگوی جدید" }))
                }
            }.ifEmpty { listOf(ChatSummary("1", "گفتگوی جدید")) }
        }.getOrElse { listOf(ChatSummary("1", "گفتگوی جدید")) }
    }

    private fun saveChatSummaries() {
        val a = JSONArray()
        chats.forEach { chat ->
            a.put(JSONObject().apply {
                put("id", chat.id)
                put("title", chat.title)
            })
        }
        chatPrefs.edit().putString("chat_summaries", a.toString()).apply()
    }

    private fun chatKey(id: String) = "messages_$id"

    private fun migrateLegacyHistory() {
        val legacy = chatPrefs.getString("messages", null) ?: return
        if (legacy.isNotBlank() && chatPrefs.getString(chatKey("1"), null) == null) {
            chatPrefs.edit()
                .putString(chatKey("1"), legacy)
                .remove("messages")
                .apply()
        }
    }

    private fun loadMessages(chatId: String): List<ChatMessage> {
        val raw = chatPrefs.getString(chatKey(chatId), null) ?: return emptyList()
        return runCatching {
            val a = JSONArray(raw)
            buildList {
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    add(ChatMessage(
                        id = o.getLong("id"),
                        text = o.getString("text"),
                        fromUser = o.getBoolean("user"),
                        imageUrls = buildList {
                            val images = o.optJSONArray("images") ?: JSONArray()
                            for (j in 0 until images.length()) add(images.optString(j))
                        }.filter { it.isNotBlank() },
                        chartTitle = o.optString("chartTitle").takeIf { it.isNotBlank() },
                        chartPoints = buildList {
                            val points = o.optJSONArray("chartPoints") ?: JSONArray()
                            for (j in 0 until points.length()) {
                                val p = points.optJSONObject(j) ?: continue
                                add(ChatChartPoint(p.optString("label"), p.optDouble("value", Double.NaN)))
                            }
                        }.filter { it.label.isNotBlank() && it.value.isFinite() },
                        sources = buildList {
                            val src = o.optJSONArray("sources") ?: JSONArray()
                            for (j in 0 until src.length()) {
                                val s = src.optJSONObject(j) ?: continue
                                add(ChatSource(s.optString("name"), s.optString("url")))
                            }
                        }.filter { it.name.isNotBlank() && it.url.isNotBlank() }
                    ))
                }
            }
        }.getOrElse { emptyList() }
    }

    private fun saveMessages(chatId: String, messages: List<ChatMessage>) {
        val a = JSONArray()
        messages.filterNot { it.pending }.forEach { m ->
            a.put(JSONObject().apply {
                put("id", m.id)
                put("text", m.text)
                put("user", m.fromUser)
                put("images", JSONArray(m.imageUrls))
                put("chartTitle", m.chartTitle ?: "")
                put("chartPoints", JSONArray().apply {
                    m.chartPoints.forEach { p ->
                        put(JSONObject().apply {
                            put("label", p.label)
                            put("value", p.value)
                        })
                    }
                })
                put("sources", JSONArray().apply {
                    m.sources.forEach { s ->
                        put(JSONObject().apply {
                            put("name", s.name)
                            put("url", s.url)
                        })
                    }
                })
            })
        }
        chatPrefs.edit().putString(chatKey(chatId), a.toString()).apply()
    }

    private fun updateState(newState: ChatState) {
        state = newState
        saveMessages(selectedChatId, newState.messages)
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val brain: ShaynLocalBrain by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        ShaynLocalBrain(appContext)
    }

    private val aisHomeKey: String?
        get() = appContext.getSharedPreferences("shayn_compute", Context.MODE_PRIVATE)
            .getString("aisathome_api_key", null)

    private val computeGateway: ShaynComputeGateway by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        ShaynComputeGateway(
            localBrain = brain,
            externalBackends = listOf(
                AIsHomeBackend(
                    endpoint = "https://api.aisathome.org/v1",
                    model = "deep",
                    apiKey = aisHomeKey
                )
            )
        )
    }

    private val core: ShaynCore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        ShaynCore(
            gateway = computeGateway,
            memory = ShaynMemoryStore(appContext),
            context = ConversationContext(),
            reasoning = ReasoningRouter(),
            verifier = ResponseVerifier()
        )
    }

    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty() || state.busy) return
        val chatId = selectedChatId
        val user = ChatMessage(nextId++, t, true)
        val history = state.messages.map { it.fromUser to it.text }
        val pending = ChatMessage(nextId++, "در حال آماده‌سازی پاسخ…", false, true)
        updateState(state.copy(messages = state.messages + user + pending, busy = true, status = "در حال آماده‌سازی مدل…"))

        scope.launch {
            val statusJob = launch {
                while (isActive && selectedChatId == chatId) {
                    state = state.copy(status = brain.modelStatus())
                    delay(250)
                }
            }
            try {
                val result = core.respond(ShaynTask(prompt = t, history = history))
                if (selectedChatId == chatId) {
                    updateState(state.copy(
                        messages = state.messages.dropLast(1) + ChatMessage(
                            pending.id,
                            result.text,
                            false,
                            imageUrls = result.imageUrls,
                            chartTitle = result.chartTitle,
                            chartPoints = result.chartPoints.map { ChatChartPoint(it.label, it.value) },
                            sources = result.sources.map { ChatSource(it.first, it.second) }
                        ),
                        busy = false,
                        status = null
                    ))
                }
            } catch (e: Throwable) {
                if (selectedChatId == chatId) {
                    val msg = e.message ?: e.javaClass.simpleName.ifBlank { "خطای نامشخص" }
                    updateState(state.copy(
                        messages = state.messages.dropLast(1) + ChatMessage(pending.id, "پاسخ‌گویی با خطا روبه‌رو شد: $msg", false),
                        busy = false,
                        status = null
                    ))
                }
            } finally {
                statusJob.cancel()
            }
        }
    }

    fun newChat() {
        val id = ((chats.mapNotNull { it.id.toLongOrNull() }.maxOrNull() ?: 0L) + 1L).toString()
        val newSummary = ChatSummary(id, "گفتگوی جدید")
        chats = listOf(newSummary) + chats
        selectedChatId = id
        saveChatSummaries()
        updateState(ChatState())
    }

    fun selectChat(id: String) {
        if (id == selectedChatId) return
        selectedChatId = id
        val messages = loadMessages(id)
        nextId = (messages.maxOfOrNull { it.id } ?: 0L) + 1L
        state = ChatState(messages = messages)
    }
}
