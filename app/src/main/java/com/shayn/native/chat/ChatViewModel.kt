package com.shayn.app.chat
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shayn.app.core.ShaynCore
import com.shayn.app.core.ShaynModelClient
import kotlinx.coroutines.launch

class ChatViewModel(context: Context) : ViewModel() {
    var state by mutableStateOf(ChatState()); private set
    var chats by mutableStateOf(listOf(ChatSummary("1","گفتگوی جدید"))); private set
    var selectedChatId by mutableStateOf("1"); private set
    var modelBusy by mutableStateOf(false); private set
    private var nextId=1L
    private val core=ShaynCore()
    private val model=ShaynModelClient(context.applicationContext)
    fun send(text:String){
        val t=text.trim()
        if(t.isEmpty()||modelBusy)return
        state=state.copy(messages=state.messages+ChatMessage(nextId++,t,true))
        val local=core.respond(t)
        if(local.intent!=com.shayn.app.core.ShaynIntent.UNKNOWN){
            state=state.copy(messages=state.messages+ChatMessage(nextId++,local.text,false)); return
        }
        modelBusy=true
        viewModelScope.launch {
            val answer=model.ask(state.messages.map{it.fromUser to it.text},"تو شاین هستی؛ یک دستیار فارسی دقیق، منطقی و صریح. برای سؤال‌های استدلالی تحلیل عمیق انجام بده و نتیجه روشن بده. اگر مطمئن نیستی صریح بگو.")
            state=state.copy(messages=state.messages+ChatMessage(nextId++,answer?:"برای پاسخ هوشمند، کلید مدل را در تنظیمات شاین وارد کن.",false))
            modelBusy=false
        }
    }
    fun setModelConfig(e:String,k:String,m:String){model.endpoint=e;model.apiKey=k;model.model=m}
    fun getModelConfig()=Triple(model.endpoint,model.apiKey,model.model)
    fun newChat(){val id=(chats.size+1).toString();chats=listOf(ChatSummary(id,"گفتگوی جدید"))+chats;selectedChatId=id;state=ChatState()}
    fun selectChat(id:String){selectedChatId=id;state=ChatState()}
}