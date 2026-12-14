package com.shayn.app.chat

data class ChatChartPoint(val label: String, val value: Double)
data class ChatSource(val name: String, val url: String)

data class ChatMessage(
    val id: Long,
    val text: String,
    val fromUser: Boolean,
    val pending: Boolean = false,
    val imageUrls: List<String> = emptyList(),
    val chartTitle: String? = null,
    val chartPoints: List<ChatChartPoint> = emptyList(),
    val sources: List<ChatSource> = emptyList()
)

data class ChatSummary(val id: String, val title: String)
data class ChatState(val messages: List<ChatMessage> = emptyList(), val busy: Boolean = false, val status: String? = null)
