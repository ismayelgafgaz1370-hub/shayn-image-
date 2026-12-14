package com.shayn.app.chat
data class ChatMessage(val id:Long,val text:String,val fromUser:Boolean,val pending:Boolean=false,val imageUrls:List<String> = emptyList())
data class ChatSummary(val id:String,val title:String)
data class ChatState(val messages:List<ChatMessage> = emptyList(),val busy:Boolean=false,val status:String?=null)