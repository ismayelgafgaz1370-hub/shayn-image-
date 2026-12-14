package com.shayn.native.chat
data class ChatMessage(val id:Long,val text:String,val fromUser:Boolean)
data class ChatSummary(val id:String,val title:String)
data class ChatState(val messages:List<ChatMessage> = emptyList())
