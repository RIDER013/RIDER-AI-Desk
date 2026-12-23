package com.rider.aidesk.ai

import android.content.Context

/**
 * Extracts actionable tasks using only the user's selected text and the active local model.
 * No text is sent to a remote service.
 */
object TaskExtractionRepository {
    suspend fun extract(context: Context, sourceText: String, onChunk: (String) -> Unit): String {
        val source = sourceText.trim()
        require(source.isNotEmpty()) { "Add or import some text before extracting tasks." }
        val excerpt = source.take(MAX_SOURCE_CHARS)
        val wasTruncated = source.length > excerpt.length
        val prompt = """
            You are RIDER AI Desk's task extraction assistant.
            Find actionable tasks explicitly stated or clearly required by the supplied text.
            Return a concise checklist. For each task include:
            - Task
            - Owner (only when explicitly stated)
            - Due date (only when explicitly stated)
            - Priority (only when clearly indicated; otherwise write Not specified)
            Separate confirmed tasks from optional suggestions. Do not turn general information into invented tasks.
            If there are no actionable tasks, say "No actionable tasks found."
            Preserve names, dates and amounts exactly. Never invent owners, deadlines or commitments.
            ${if (wasTruncated) "The source was truncated. State that the extraction covers only the supplied excerpt." else "The complete supplied text is available."}

            SOURCE TEXT:
            $excerpt
        """.trimIndent()
        return LocalAiEngine.generate(context, prompt, onChunk)
    }

    private const val MAX_SOURCE_CHARS = 16_000
}
