package com.rider.aidesk.ai

import android.content.Context
import com.rider.aidesk.data.document.DocumentContent

object DocumentAiRepository {
    private const val MAX_CONTEXT_CHARS = 16_000

    suspend fun summarize(context: Context, document: DocumentContent, onChunk: (String) -> Unit): String {
        val excerpt = document.text.take(MAX_CONTEXT_CHARS)
        val prompt = """
            You are RIDER AI Desk's document assistant.
            Summarize the document below in clear, useful language.
            Preserve important facts, dates, names, decisions and action items.
            If the supplied text is truncated, clearly say the summary covers only the available excerpt.
            For PDF content, cite page numbers using the [Page N] markers. Never invent page references.
            Use the same language as the document unless the user asks otherwise.

            DOCUMENT:
            $excerpt
        """.trimIndent()
        return LocalAiEngine.generate(context, prompt, onChunk)
    }

    suspend fun answer(context: Context, document: DocumentContent, question: String, onChunk: (String) -> Unit): String {
        val excerpt = relevantContext(document.text, question)
        val truncated = document.text.length > excerpt.length
        val prompt = """
            You are RIDER AI Desk's document question-answering assistant.
            Answer the user's question using only the document passages below.
            Cite relevant PDF page numbers using the exact [Page N] markers when available.
            If the answer is not present in these passages, say that clearly. Do not guess or invent citations.
            The context may contain selected passages from different parts of the document. If it is insufficient, say so.
            ${if (truncated) "Only selected relevant passages are supplied; do not imply that every page was reviewed by the AI." else "The complete extracted text is supplied."}

            DOCUMENT PASSAGES:
            $excerpt

            USER QUESTION:
            $question
        """.trimIndent()
        return LocalAiEngine.generate(context, prompt, onChunk)
    }

    private fun relevantContext(text: String, question: String): String {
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
        val selected = blocks.sortedByDescending { it.second }.take(24).sortedBy { it.first }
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
}
