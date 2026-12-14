package com.shayn.app.chat
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shayn.app.llm.ShaynLocalBrain
import kotlinx.coroutines.*
class ChatViewModel(context:Context) {
    var state by mutableStateOf(ChatState()); private set
    var chats by mutableStateOf(listOf(ChatSummary("1","گفتگوی جدید"))); private set
    var selectedChatId by mutableStateOf("1"); private set
    private var nextId=1L
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val brain=ShaynLocalBrain(context.applicationContext)
    fun send(text:String){
        val t=text.trim(); if(t.isEmpty()||state.busy)return
        val user=ChatMessage(nextId++,t,true)
        val history=state.messages.map{it.fromUser to it.text}
        val pending=ChatMessage(nextId++,"در حال آماده‌سازی پاسخ…",false,true)
        state=state.copy(messages=state.messages+user+pending,busy=true,status="در حال فکر کردن")
        scope.launch {
            try {
                state=state.copy(status=brain.modelStatus())
                val statusJob=launch {
                    while (isActive) {
                        state=state.copy(status=brain.modelStatus())
                        delay(400)
                    }
                }
                val answer=try { brain.answer(t,history) } finally { statusJob.cancel() }
                state=state.copy(messages=state.messages.dropLast(1)+ChatMessage(pending.id,answer,false),busy=false,status=null)
            } catch(e:Exception) {
                val msg=e.message ?: "خطای نامشخص"
                state=state.copy(messages=state.messages.dropLast(1)+ChatMessage(pending.id,"پاسخ‌گویی با خطا روبه‌رو شد: "+msg,false),busy=false,status=null)
            }
        }
    }
    fun newChat(){ val id=(chats.size+1).toString(); chats=listOf(ChatSummary(id,"گفتگوی جدید"))+chats; selectedChatId=id; state=ChatState() }
    fun selectChat(id:String){ selectedChatId=id; state=ChatState() }
}