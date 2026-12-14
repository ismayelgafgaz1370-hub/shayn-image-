package com.shayn.app.chat

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shayn.app.llm.ShaynLocalBrain
import com.shayn.app.compute.AIsHomeBackend
import com.shayn.app.compute.ComputeRequest
import com.shayn.app.compute.ShaynComputeGateway
import kotlinx.coroutines.*

class ChatViewModel(context:Context) {
    var state by mutableStateOf(ChatState()); private set
    var chats by mutableStateOf(listOf(ChatSummary("1","گفتگوی جدید"))); private set
    var selectedChatId by mutableStateOf("1"); private set
    private var nextId=1L
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val appContext=context.applicationContext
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

    fun send(text:String){
        val t=text.trim(); if(t.isEmpty()||state.busy)return
        val user=ChatMessage(nextId++,t,true)
        val history=state.messages.map{it.fromUser to it.text}
        val pending=ChatMessage(nextId++,"در حال آماده‌سازی پاسخ…",false,true)
        state=state.copy(messages=state.messages+user+pending,busy=true,status="در حال آماده‌سازی مدل…")
        scope.launch {
            val statusJob=launch {
                while (isActive) {
                    state=state.copy(status=brain.modelStatus())
                    delay(250)
                }
            }
            try {
                val answer=computeGateway.complete(ComputeRequest(prompt=t, history=history)).text
                state=state.copy(messages=state.messages.dropLast(1)+ChatMessage(pending.id,answer,false),busy=false,status=null)
            } catch(e:Exception) {
                val msg=e.message ?: "خطای نامشخص"
                state=state.copy(messages=state.messages.dropLast(1)+ChatMessage(pending.id,"پاسخ‌گویی با خطا روبه‌رو شد: "+msg,false),busy=false,status=null)
            } finally {
                statusJob.cancel()
            }
        }
    }
    fun newChat(){ val id=(chats.size+1).toString(); chats=listOf(ChatSummary(id,"گفتگوی جدید"))+chats; selectedChatId=id; state=ChatState() }
    fun selectChat(id:String){ selectedChatId=id; state=ChatState() }
}
