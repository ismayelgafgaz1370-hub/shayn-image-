package com.shayn.app.core

data class ShaynKnowledgeRoute(
    val domain: String,
    val subdomain: String,
    val knowledgeCutoff: String
)

object ShaynKnowledgeRouter {
    fun route(input: String): ShaynKnowledgeRoute? {
        val text = normalize(input)
        var best: ShaynKnowledgeRoute? = null
        var bestScore = 0

        for ((domain, topics) in ShaynKnowledge.domains) {
            for (topic in topics) {
                val keywords = topic.split(Regex("\\s+|،|,|/")).filter { it.length >= 2 }
                val score = keywords.count { text.contains(it, ignoreCase = true) }
                if (score > bestScore) {
                    bestScore = score
                    best = ShaynKnowledgeRoute(domain, topic, ShaynKnowledge.knowledgeCutoff)
                }
            }
        }
        return best
    }

    private fun normalize(value: String): String =
        value.trim()
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace(Regex("\\s+"), " ")
}
