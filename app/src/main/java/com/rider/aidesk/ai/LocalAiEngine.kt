package com.rider.aidesk.ai

import android.content.Context
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Owns one LiteRT-LM engine and conversation for the lifetime of the app process.
 * Engine initialization and token generation are serialized on a background dispatcher.
 */
object LocalAiEngine {
    const val MODEL_FILE_NAME = "rider-assistant.litertlm"

    private val mutex = Mutex()
    private var engine: Engine? = null
    private var conversation: Conversation? = null

    fun modelFile(context: Context): File =
        File(context.applicationContext.filesDir, MODEL_FILE_NAME)

    suspend fun generate(
        context: Context,
        prompt: String,
        onChunk: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        mutex.withLock {
            val model = modelFile(context)
            check(model.isFile && model.length() > 0L) {
                "AI model not installed. Choose a .litertlm model file first."
            }

            if (engine == null || conversation == null) {
                val candidate = Engine(
                    EngineConfig(
                        modelPath = model.absolutePath,
                        cacheDir = context.applicationContext.cacheDir.absolutePath
                    )
                )
                try {
                    candidate.initialize()
                    val candidateConversation = candidate.createConversation()
                    engine = candidate
                    conversation = candidateConversation
                } catch (error: Throwable) {
                    candidate.close()
                    throw error
                }
            }

            val output = StringBuilder()
            conversation!!.sendMessageAsync(prompt).collect { chunk ->
                output.append(chunk)
                withContext(Dispatchers.Main) {
                    onChunk(chunk)
                }
            }
            output.toString()
        }
    }

    suspend fun reset() = withContext(Dispatchers.IO) {
        mutex.withLock {
            conversation?.close()
            conversation = null
            engine?.close()
            engine = null
        }
    }
}
