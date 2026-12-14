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
                    add(ChatMessage(o.getLong("id"), o.getString("text"), o.getBoolean("user"), imageUrls = buildList {
                        val images = o.optJSONArray("images") ?: JSONArray()
                        for (j in 0 until images.length()) add(images.optString(j))
                    }.filter { it.isNotBlank() }))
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
            })
        }
        chatPrefs.edit().putString("messages", a.toString()).apply()
    }

    private fun updateState(newState: ChatState) {
        state = newState
        saveMessages(newState.messages)
    }

    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val brain=ShaynLocalBrain(appContext)

    private val aisHomeKey: String?
        get() = appContext.getSharedPreferences("shayn_compute", Context.MODE_PRIVATE)
            .getString("aisathome_api_key", null)

    private val computeGateway = ShaynComputeGateway(
        localBrain = brain,
        externalBackends = listOf(
            AIsHomeBackend(
                endpoint = "https://api.aisathome.org/v1",
                model = "deep",
                apiKey = aisHomeKey
            )
        )
    )

    private val core = ShaynCore(
        gateway = computeGateway,
        memory = ShaynMemoryStore(appContext),
        context = ConversationContext(),
        reasoning = ReasoningRouter(),
        verifier = ResponseVerifier()
    )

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
                    messages=state.messages.dropLast(1)+ChatMessage(pending.id,result.text,false,imageUrls=result.imageUrls),
                    busy=false,
                    status=null
                ))
            } catch(e:Exception) {
                val msg=e.message ?: "خطای نامشخص"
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
