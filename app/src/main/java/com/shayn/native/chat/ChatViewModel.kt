package com.shayn.app.chat

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shayn.app.compute.AIsHomeBackend
import com.shayn.app.compute.ShaynComputeGateway
import com.shayn.app.core.ShaynCore
import com.shayn.app.core.ShaynTask
import com.shayn.app.llm.ShaynLocalBrain
import com.shayn.app.llm.ShaynMemoryStore
import com.shayn.app.llm.ConversationContext
import com.shayn.app.llm.ReasoningRouter
import com.shayn.app.llm.ResponseVerifier
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

class ChatViewModel(context:Context) {
    var state by mutableStateOf(ChatState()); private set
    var chats by mutableStateOf(listOf(ChatSummary("1","گفتگوی جدید"))); private set
    var selectedChatId by mutableStateOf("1"); private set
    private var nextId=1L
    private val appContext: Context = context.applicationContext
    private val chatPrefs = appContext.getSharedPreferences("shayn_chat_history", Context.MODE_PRIVATE)

    init {
        state = state.copy(messages = loadMessages())
        nextId = (state.messages.maxOfOrNull { it.id } ?: 0L) + 1L
    }

    private fun loadMessages(): List<ChatMessage> {
        val raw = chatPrefs.getString("messages", null) ?: return emptyList()
        return try {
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
        } catch (_: Exception) { emptyList() }
    }

    private fun saveMessages(messages: List<ChatMessage>) {
        val a = JSONArray()
        messages.filterNot { it.pending }.forEach { m ->
            a.put(JSONObject().apply {
                put("id", m.id)
                put("text", m.text)
                put("user", m.fromUser)
                put("images", JSONArray(m.imageUrls))
                put("chartTitle", m.chartTitle ?: "")
                put("chartPoints", JSONArray().apply { m.chartPoints.forEach { p -> put(JSONObject().apply { put("label", p.label); put("value", p.value) }) } })
                put("sources", JSONArray().apply { m.sources.forEach { s -> put(JSONObject().apply { put("name", s.name); put("url", s.url) }) } })
            })
        }
        chatPrefs.edit().putString("messages", a.toString()).apply()
    }

    private fun updateState(newState: ChatState) {
        state = newState
        saveMessages(newState.messages)
    }

    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)

    // مدل و موتور بومی هنگام اولین فریم برنامه ساخته نمی‌شوند.
    // بارگذاری native Llama فقط بعد از ارسال اولین پیام شروع می‌شود.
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

    fun send(text:String){
        val t=text.trim(); if(t.isEmpty()||state.busy)return
        val user=ChatMessage(nextId++,t,true)
        val history=state.messages.map{it.fromUser to it.text}
        val pending=ChatMessage(nextId++,"در حال آماده‌سازی پاسخ…",false,true)
        updateState(state.copy(messages=state.messages+user+pending,busy=true,status="در حال آماده‌سازی مدل…"))
        scope.launch {
            val statusJob=launch {
                while (isActive) {
                    state=state.copy(status=brain.modelStatus())
                    delay(250)
                }
            }
            try {
                val result=core.respond(ShaynTask(prompt=t, history=history))
                updateState(state.copy(
                    messages=state.messages.dropLast(1)+ChatMessage(pending.id,result.text,false,imageUrls=result.imageUrls,chartTitle=result.chartTitle,chartPoints=result.chartPoints.map { ChatChartPoint(it.label,it.value) },sources=result.sources.map { ChatSource(it.first,it.second) }),
                    busy=false,
                    status=null
                ))
            } catch(e:Throwable) {
                val msg=e.message ?: e.javaClass.simpleName.ifBlank { "خطای نامشخص" }
                updateState(state.copy(
                    messages=state.messages.dropLast(1)+ChatMessage(pending.id,"پاسخ‌گویی با خطا روبه‌رو شد: "+msg,false),
                    busy=false,
                    status=null
                ))
            } finally {
                statusJob.cancel()
            }
        }
    }

    fun newChat(){
        val id=(chats.size+1).toString()
        chats=listOf(ChatSummary(id,"گفتگوی جدید"))+chats
        selectedChatId=id
        updateState(ChatState())
    }

    fun selectChat(id:String){
        selectedChatId=id
        updateState(ChatState())
    }
}
