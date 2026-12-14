package com.shayn.app.chat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shayn.app.core.ShaynCore
class ChatViewModel {
    var state by mutableStateOf(ChatState()); private set
    var chats by mutableStateOf(listOf(ChatSummary("1","گفتگوی جدید"))); private set
    var selectedChatId by mutableStateOf("1"); private set
    private var nextId=1L
    private val core = ShaynCore()

    fun send(text:String){
        val t=text.trim()
        if(t.isEmpty()) return
        val result = core.respond(t)
        state = state.copy(messages = state.messages + ChatMessage(nextId++, t, true) + ChatMessage(nextId++, result.text, false))
    }
    fun newChat(){ val id=(chats.size+1).toString(); chats=listOf(ChatSummary(id,"گفتگوی جدید"))+chats; selectedChatId=id; state=ChatState() }
    fun selectChat(id:String){ selectedChatId=id; state=ChatState() }
}
