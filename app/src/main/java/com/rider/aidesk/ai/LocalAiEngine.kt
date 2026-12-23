package com.rider.aidesk.ai

import android.app.ActivityManager
import android.content.Context
import com.google.ai.edge.litertlm.Backend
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
    private const val MIN_AVAILABLE_RAM_BYTES = 384L * 1024L * 1024L

    private val mutex = Mutex()
    private var engine: Engine? = null
    private var conversation: Conversation? = null

    fun modelFile(context: Context): File =
        LocalModelStore.activeFile(context)
            ?: File(context.applicationContext.filesDir, MODEL_FILE_NAME)

    suspend fun generate(
        context: Context,
        prompt: String,
        onChunk: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        mutex.withLock {
            val appContext = context.applicationContext
            val model = modelFile(appContext)
            check(model.isFile && model.length() > 0L) {
                "AI model not installed. Import a compatible .litertlm model first."
            }

            val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) }
            check(memoryInfo.availMem >= MIN_AVAILABLE_RAM_BYTES) {
                "Low available memory. Close unused apps, refresh device compatibility and try again. Your model file is safe."
            }

            if (engine == null || conversation == null) {
                var candidate: Engine? = null
                try {
                    if (engine == null) {
                        candidate = Engine(
                            EngineConfig(
                                modelPath = model.absolutePath,
                                backend = Backend.CPU(),
                                cacheDir = appContext.cacheDir.absolutePath
                            )
                        )
                        candidate.initialize()
                        engine = candidate
                        candidate = null
                    }
                    if (conversation == null) {
                        conversation = engine!!.createConversation()
                    }
                } catch (error: OutOfMemoryError) {
                    try { candidate?.close() } catch (_: Exception) { }
                    try { conversation?.close() } catch (_: Exception) { }
                    try { engine?.close() } catch (_: Exception) { }
                    engine = null
                    conversation = null
                    throw IllegalStateException(
                        "This model needs more memory than is currently available. Try a smaller quantized model or close other apps.",
                        error
                    )
                } catch (error: Exception) {
                    try { candidate?.close() } catch (_: Exception) { }
                    try { conversation?.close() } catch (_: Exception) { }
                    try { engine?.close() } catch (_: Exception) { }
                    engine = null
                    conversation = null
                    throw error
                }
            }

            val output = StringBuilder()
            try {
                conversation!!.sendMessageAsync(prompt).collect { message ->
                    val chunk = message.toString()
                    if (chunk.isNotEmpty()) {
                        output.append(chunk)
                        withContext(Dispatchers.Main) { onChunk(chunk) }
                    }
                }
            } catch (error: OutOfMemoryError) {
                try { conversation?.close() } catch (_: Exception) { }
                try { engine?.close() } catch (_: Exception) { }
                conversation = null
                engine = null
                throw IllegalStateException(
                    "The model ran out of memory while generating. Try a smaller model or close other apps. Your saved data is unchanged.",
                    error
                )
            } finally {
                // Keep each workspace request isolated. Chat supplies its own saved history as prompt context.
                try { conversation?.close() } finally { conversation = null }
            }
            output.toString()
        }
    }

    suspend fun validateModel(context: Context) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val appContext = context.applicationContext
            val model = modelFile(appContext)
            check(model.isFile && model.length() > 0L) { "Import a .litertlm model before testing compatibility." }

            val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo().also { activityManager.getMemoryInfo(it) }
            check(memoryInfo.availMem >= MIN_AVAILABLE_RAM_BYTES) {
                "Not enough available RAM to test this model safely. Close unused apps and try again."
            }

            try { conversation?.close() } finally {
                conversation = null
                try { engine?.close() } finally { engine = null }
            }

            var candidate: Engine? = null
            try {
                candidate = Engine(
                    EngineConfig(
                        modelPath = model.absolutePath,
                        backend = Backend.CPU(),
                        cacheDir = appContext.cacheDir.absolutePath
                    )
                )
                candidate.initialize()
                candidate.createConversation().close()
                engine = candidate
                candidate = null
            } catch (error: OutOfMemoryError) {
                throw IllegalStateException(
                    "The model could not initialize with the available memory. Try a smaller quantized model.",
                    error
                )
            } finally {
                try { candidate?.close() } catch (_: Exception) { }
            }
        }
    }

    suspend fun reset() = withContext(Dispatchers.IO) {
        mutex.withLock {
            try { conversation?.close() } finally {
                conversation = null
                try { engine?.close() } finally { engine = null }
            }
        }
    }
}
