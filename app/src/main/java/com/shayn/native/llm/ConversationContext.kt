package com.shayn.app.llm

data class ContextMessage(val fromUser:Boolean,val text:String)

class ConversationContext {
    fun select(history:List<Pair<Boolean,String>>, current:String):List<ContextMessage> {
        val messages = history.map { ContextMessage(it.first,it.second.trim()) }.filter { it.text.isNotBlank() }
        if (messages.size <= 36) return messages
        val terms = tokenize(current)
        val scored = messages.mapIndexed { index, message ->
            val overlap = tokenize(message.text).count { it in terms }
            val recency = index.toDouble() / messages.size
            val score = overlap * 4.0 + recency
            index to score
        }
        val keep = scored.sortedByDescending { it.second }.take(20).map { it.first }.toSet()
        val recentStart = (messages.size - 16).coerceAtLeast(0)
        val recent = (recentStart until messages.size).toSet()
        return messages.mapIndexedNotNull { index, message ->
            if (index in keep || index in recent) message else null
        }
    }

    private fun tokenize(text:String):Set<String> =
        text.lowercase()
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .split(" ")
            .filter { it.length >= 2 }
            .toSet()
}
