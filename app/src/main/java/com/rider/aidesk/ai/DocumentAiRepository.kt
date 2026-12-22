package com.rider.aidesk.ai

import android.content.Context
import com.rider.aidesk.data.document.DocumentContent

object DocumentAiRepository {
    suspend fun summarize(context: Context, document: DocumentContent, onChunk: (String) -> Unit): String {
        val excerpt = document.text.take(DocumentTextTools.MAX_CONTEXT_CHARS)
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
        val excerpt = DocumentTextTools.relevantContext(document.text, question)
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


    suspend fun extractKeyInformation(context: Context, document: DocumentContent, onChunk: (String) -> Unit): String {
        val excerpt = DocumentTextTools.relevantContext(
            document.text,
            "important facts key information names dates amounts deadlines decisions tasks risks contact details"
        )
        val truncated = document.text.length > excerpt.length
        val prompt = """
            You are RIDER AI Desk's document analysis assistant.
            Extract the most useful key information from the supplied document.
            Organize the result under these headings when information is available:
            - Main topic and purpose
            - Important people, organizations and contact details
            - Dates, deadlines and time periods
            - Amounts, figures and measurements
            - Key facts, decisions and requirements
            - Action items and responsibilities
            - Risks, warnings or unresolved questions
            Do not invent missing details. Omit headings with no supported information.
            Preserve exact numbers and names. Cite PDF page numbers using only the exact [Page N] markers supplied.
            ${if (truncated) "Only selected passages are supplied. Clearly state that this extraction may not cover the entire document." else "The complete extracted text is supplied."}
            DOCUMENT:
            $excerpt
        """.trimIndent()
        return LocalAiEngine.generate(context, prompt, onChunk)
    }

}
