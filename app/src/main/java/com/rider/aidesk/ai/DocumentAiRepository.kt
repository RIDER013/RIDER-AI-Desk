package com.rider.aidesk.ai

import android.content.Context
import com.rider.aidesk.data.document.DocumentContent

object DocumentAiRepository {
    private const val MAX_CONTEXT_CHARS = 16_000

    suspend fun summarize(
        context: Context,
        document: DocumentContent,
        onChunk: (String) -> Unit
    ): String {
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

    suspend fun answer(
        context: Context,
        document: DocumentContent,
        question: String,
        onChunk: (String) -> Unit
    ): String {
        val excerpt = document.text.take(MAX_CONTEXT_CHARS)
        val prompt = """
            You are RIDER AI Desk's document question-answering assistant.
            Answer the user's question using only the document excerpt below.
            Cite relevant PDF page numbers using the exact [Page N] markers when available.
            If the answer is not present in the excerpt, say that clearly. Do not guess or invent citations.
            If the excerpt is truncated, mention that the answer is based on the available excerpt.

            DOCUMENT:
            $excerpt

            USER QUESTION:
            $question
        """.trimIndent()
        return LocalAiEngine.generate(context, prompt, onChunk)
    }
}
