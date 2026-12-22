package com.rider.aidesk.ai

/**
 * Pure document text utilities shared by document search and AI context retrieval.
 * Kept independent of Android APIs so the core behaviour can be covered by JVM tests.
 */
object DocumentTextTools {
    const val MAX_CONTEXT_CHARS = 16_000

    fun relevantContext(text: String, question: String): String {
        if (text.length <= MAX_CONTEXT_CHARS) return text
        val terms = question.lowercase()
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length >= 3 }
            .distinct()
        if (terms.isEmpty()) return text.take(MAX_CONTEXT_CHARS)

        // Keep each PDF page marker attached to its page text so retrieved passages retain citations.
        val blocks = (if (text.contains("[Page ")) {
            Regex("(?=\\[Page \\d+\\])").split(text)
        } else {
            text.split(Regex("\\n\\s*\\n"))
        }).mapIndexedNotNull { index, block ->
            val clean = block.trim()
            if (clean.isEmpty()) null
            else {
                val lower = clean.lowercase()
                val score = terms.sumOf { term ->
                    var count = 0
                    var from = 0
                    while (true) {
                        val found = lower.indexOf(term, from)
                        if (found < 0) break
                        count++
                        from = found + term.length
                    }
                    count
                }
                if (score > 0) Triple(index, score, clean) else null
            }
        }
        // A single unusually long PDF page or TXT paragraph must not lose a match
        // merely because the matching text occurs after the context window.
        val selected = blocks.mapNotNull { (index, score, block) ->
            if (block.length <= 4_000) Triple(index, score, block)
            else {
                val lower = block.lowercase()
                val firstMatch = terms.mapNotNull { term ->
                    lower.indexOf(term).takeIf { it >= 0 }
                }.minOrNull() ?: return@mapNotNull null
                val pageMarker = Regex("^\\[Page \\d+\\]").find(block)?.value
                val contentStart = pageMarker?.length ?: 0
                val start = (firstMatch - 1_400).coerceAtLeast(contentStart)
                val end = (start + 4_000).coerceAtMost(block.length)
                val excerpt = if (pageMarker != null) {
                    pageMarker + "\\n" + block.substring(start, end)
                } else {
                    block.substring(start, end)
                }
                Triple(index, score, excerpt)
            }
        }.sortedByDescending { it.second }.take(24).sortedBy { it.first }
        if (selected.isEmpty()) return text.take(MAX_CONTEXT_CHARS)

        val result = StringBuilder()
        for ((_, _, block) in selected) {
            if (result.isNotEmpty()) result.append("\n\n")
            if (result.length + block.length > MAX_CONTEXT_CHARS) {
                val remaining = MAX_CONTEXT_CHARS - result.length
                if (remaining > 0) result.append(block.take(remaining))
                break
            }
            result.append(block)
        }
        return result.toString()
    }

    fun findMatches(text: String, query: String): List<String> {
        val needle = query.trim()
        if (needle.isEmpty()) return emptyList()
        val matches = mutableListOf<String>()
        var from = 0
        while (matches.size < 30) {
            val index = text.indexOf(needle, from, ignoreCase = true)
            if (index < 0) break
            val start = (index - 100).coerceAtLeast(0)
            val end = (index + needle.length + 140).coerceAtMost(text.length)
            val excerpt = text.substring(start, end).replace(Regex("\\s+"), " ").trim()
            val pageStart = text.lastIndexOf("[Page ", index).takeIf { it >= 0 }
            val pageEnd = pageStart?.let { text.indexOf(']', it) } ?: -1
            val pageLabel = if (pageStart != null && pageEnd > pageStart) {
                text.substring(pageStart, pageEnd + 1)
            } else {
                "Text excerpt"
            }
            matches += "$pageLabel • $excerpt"
            from = index + needle.length.coerceAtLeast(1)
        }
        return matches
    }
}
