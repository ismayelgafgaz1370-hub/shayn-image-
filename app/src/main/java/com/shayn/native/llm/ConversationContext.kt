package com.shayn.app.llm

data class ContextMessage(val fromUser:Boolean,val text:String)

class ConversationContext {
    fun select(history:List<Pair<Boolean,String>>, current:String):List<ContextMessage> {
        val messages = history.map { ContextMessage(it.first,it.second.trim()) }.filter { it.text.isNotBlank() }
        if (messages.size <= 36) return messages

        val terms = tokenize(current)
        val scored = messages.mapIndexed { index, message ->
            val messageTerms = tokenize(message.text)
            val overlap = messageTerms.count { it in terms }
            val phraseBoost = if (terms.size >= 2 && terms.windowed(2).any { pair ->
                    val phrase = pair.joinToString(" ")
                    message.text.lowercase().contains(phrase)
                }) 2.0 else 0.0
            val recency = index.toDouble() / messages.size
            val score = overlap * 4.0 + phraseBoost + recency
            index to score
        }

        val anchors = scored.sortedByDescending { it.second }
            .take(20)
            .map { it.first }
            .toMutableSet()

        // Keep the other half of a useful exchange so the model does not receive
        // an orphaned user question without the assistant answer (or vice versa).
        val expanded = anchors.toMutableSet()
        anchors.forEach { index ->
            if (index > 0) expanded += index - 1
            if (index + 1 < messages.size) expanded += index + 1
        }

        val recentStart = (messages.size - 16).coerceAtLeast(0)
        for (index in recentStart until messages.size) expanded += index

        // Preserve chronological order after relevance selection.
        return messages.mapIndexedNotNull { index, message ->
            if (index in expanded) message else null
        }
    }

    private fun tokenize(text:String):Set<String> {
        val stop = setOf(
            "این", "آن", "من", "تو", "او", "ما", "شما", "آنها",
            "است", "هست", "بود", "شد", "شود", "که", "را", "به", "از",
            "در", "با", "برای", "و", "یا", "اگر", "اما", "هم", "یک",
            "چه", "چی", "چرا", "چطور", "میشه", "می", "کن", "کرد"
        )
        return text.lowercase()
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .split(" ")
            .filter { it.length >= 2 && it !in stop }
            .toSet()
    }
}
