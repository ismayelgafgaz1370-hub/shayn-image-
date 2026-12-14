package com.shayn.native.chat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
class ChatViewModel {
    var state by mutableStateOf(ChatState()); private set
    var chats by mutableStateOf(listOf(ChatSummary("1","گفتگوی جدید"))); private set
    var selectedChatId by mutableStateOf("1"); private set
    private var nextId=1L
    fun send(text:String){ val t=text.trim(); if(t.isEmpty())return; state=state.copy(messages=state.messages+ChatMessage(nextId++,t,true)+ChatMessage(nextId++,"این اسکلت اولیه شاین است. اتصال به مدل هوش مصنوعی در مرحله بعد انجام می‌شود.",false)) }
    fun newChat(){ val id=(chats.size+1).toString(); chats=listOf(ChatSummary(id,"گفتگوی جدید"))+chats; selectedChatId=id; state=ChatState() }
    fun selectChat(id:String){ selectedChatId=id; state=ChatState() }
}
