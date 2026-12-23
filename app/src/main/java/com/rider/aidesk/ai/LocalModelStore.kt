package com.rider.aidesk.ai

import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.Locale
import kotlinx.coroutines.ensureActive

data class LocalModelEntry(
    val fileName: String,
    val displayName: String,
    val sizeBytes: Long,
    val isActive: Boolean
)

object LocalModelStore {
    private const val PREFS = "rider_local_models"
    private const val ACTIVE_KEY = "active_model"
    private const val MODEL_DIR = "models"

    private fun directory(context: Context): File =
        File(context.applicationContext.filesDir, MODEL_DIR).apply { mkdirs() }

    private fun preferences(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun activeFile(context: Context): File? {
        val dir = directory(context)
        val prefs = preferences(context)
        val selected = prefs.getString(ACTIVE_KEY, null)
        if (!selected.isNullOrBlank() && !selected.contains('/') && !selected.contains('\\')) {
            val candidate = File(dir, selected)
            if (candidate.isFile && candidate.length() > 0L) return candidate
        }

        val legacy = File(context.applicationContext.filesDir, LocalAiEngine.MODEL_FILE_NAME)
        if (legacy.isFile && legacy.length() > 0L) {
            val migrated = File(dir, LocalAiEngine.MODEL_FILE_NAME)
            if (migrated.isFile && migrated.length() > 0L) {
                prefs.edit().putString(ACTIVE_KEY, migrated.name).apply()
                return migrated
            }
            if (legacy.renameTo(migrated)) {
                prefs.edit().putString(ACTIVE_KEY, migrated.name).apply()
                return migrated
            }
            return legacy
        }

        val fallback = dir.listFiles()
            .orEmpty()
            .filter { it.isFile && it.extension.equals("litertlm", true) && it.length() > 0L }
            .minByOrNull { it.name.lowercase(Locale.ROOT) }
        if (fallback != null) prefs.edit().putString(ACTIVE_KEY, fallback.name).apply()
        return fallback
    }

    fun list(context: Context): List<LocalModelEntry> {
        val modelDirectory = directory(context)
        val staleBefore = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
        modelDirectory.listFiles().orEmpty()
            .filter { it.isFile && it.name.endsWith(".partial", ignoreCase = true) && it.lastModified() < staleBefore }
            .forEach { it.delete() }
        val active = activeFile(context)?.name
        return modelDirectory.listFiles()
            .orEmpty()
            .filter { it.isFile && it.extension.equals("litertlm", true) && it.length() > 0L }
            .sortedBy { it.name.lowercase(Locale.ROOT) }
            .map {
                LocalModelEntry(
                    fileName = it.name,
                    displayName = it.name.removeSuffix(".litertlm"),
                    sizeBytes = it.length(),
                    isActive = it.name == active
                )
            }
    }

    fun import(context: Context, uri: Uri): LocalModelEntry {
        val appContext = context.applicationContext
        val displayName = appContext.contentResolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: uri.lastPathSegment.orEmpty()
        require(displayName.endsWith(".litertlm", ignoreCase = true)) {
            "Choose a .litertlm model file."
        }
        val sourceBytes = appContext.contentResolver.query(
            uri, arrayOf(OpenableColumns.SIZE), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else -1L
        } ?: -1L
        val freeBytes = StatFs(Environment.getDataDirectory().absolutePath).availableBytes
        require(sourceBytes <= 0L || (freeBytes >= 256L * 1024L * 1024L && sourceBytes <= freeBytes - 256L * 1024L * 1024L)) {
            "Not enough free storage to safely import this model. Free some space and try again."
        }
        val directory = directory(appContext)
        val base = displayName.substringBeforeLast('.')
            .replace(Regex("[^A-Za-z0-9._-]+"), "-")
            .trim('-', '.', '_')
            .take(48)
            .ifBlank { "local-model" }
        var target = File(directory, "$base.litertlm")
        var suffix = 2
        while (target.exists()) {
            target = File(directory, "$base-$suffix.litertlm")
            suffix++
        }
        val temporary = File(directory, target.name + ".partial")
        try {
            val source = appContext.contentResolver.openInputStream(uri)
                ?: error("Could not open the selected model file.")
            var copiedBytes = 0L
            source.use { input ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(1024 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        copiedBytes += count
                        val currentFree = StatFs(Environment.getDataDirectory().absolutePath).availableBytes
                        require(currentFree >= 256L * 1024L * 1024L) {
                            "Storage became too low during import. Partial data was discarded."
                        }
                        output.write(buffer, 0, count)
                    }
                }
            }
            check(copiedBytes > 0L && temporary.isFile && temporary.length() > 0L) {
                "The selected model file is empty."
            }
            require(sourceBytes <= 0L || copiedBytes == sourceBytes) {
                "The selected model file could not be read completely. Please retry."
            }
            check(temporary.renameTo(target)) { "Could not save the imported model." }
        } finally {
            if (temporary.exists()) temporary.delete()
        }
        preferences(appContext).edit().putString(ACTIVE_KEY, target.name).apply()
        return LocalModelEntry(target.name, base, target.length(), true)
    }

    suspend fun download(
        context: Context,
        sourceUrl: String,
        expectedSha256: String,
        onProgress: (Long, Long) -> Unit
    ): LocalModelEntry = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val parsedUrl = java.net.URL(sourceUrl.trim())
        require(parsedUrl.protocol.equals("https", true)) { "Model downloads require a secure HTTPS link." }
        val expectedHash = expectedSha256.trim()
        require(expectedHash.isBlank() || expectedHash.matches(Regex("[A-Fa-f0-9]{64}"))) {
            "SHA-256 must contain exactly 64 hexadecimal characters."
        }

        val appContext = context.applicationContext
        var currentUrl = parsedUrl
        var connection: java.net.HttpURLConnection? = null
        val directory = directory(appContext)
        var temporary: File? = null
        try {
            var redirects = 0
            while (true) {
                val nextConnection = currentUrl.openConnection() as java.net.HttpURLConnection
                connection = nextConnection
                nextConnection.apply {
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    instanceFollowRedirects = false
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "RIDER-AI-Desk/1.0")
                }
                nextConnection.connect()
                val responseCode = nextConnection.responseCode
                if (responseCode in 300..399) {
                    val location = nextConnection.getHeaderField("Location")
                        ?: error("Model host returned a redirect without a destination.")
                    val redirectUrl = java.net.URL(currentUrl, location)
                    require(redirectUrl.protocol.equals("https", true)) {
                        "The model host redirected to an insecure connection. Download stopped."
                    }
                    redirects++
                    require(redirects <= 5) { "Too many model download redirects. Please use a direct HTTPS link." }
                    nextConnection.disconnect()
                    connection = null
                    currentUrl = redirectUrl
                    continue
                }
                require(responseCode == java.net.HttpURLConnection.HTTP_OK) {
                    "Model host returned HTTP $responseCode; a complete HTTP 200 file response is required."
                }
                break
            }

            val activeConnection = connection ?: error("Could not establish the model download connection.")
            val fileName = currentUrl.path.substringAfterLast('/')
            require(fileName.endsWith(".litertlm", ignoreCase = true)) {
                "The download link must point directly to a .litertlm file."
            }
            val safeBase = fileName.substringBeforeLast('.')
                .replace(Regex("[^A-Za-z0-9._-]+"), "-")
                .trim('-', '.', '_')
                .take(48)
                .ifBlank { "downloaded-model" }
            val totalBytes = activeConnection.contentLengthLong
            val freeBytes = StatFs(Environment.getDataDirectory().absolutePath).availableBytes
            require(totalBytes <= 0L || totalBytes <= freeBytes - 256L * 1024L * 1024L) {
                "Not enough free storage for this model and a safety buffer."
            }

            var target = File(directory, "$safeBase.litertlm")
            var suffix = 2
            while (target.exists()) {
                target = File(directory, "$safeBase-$suffix.litertlm")
                suffix++
            }
            val partialFile = File(directory, target.name + ".partial")
            temporary = partialFile
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            var received = 0L
            var lastReportedBytes = 0L
            activeConnection.inputStream.use { input ->
                partialFile.outputStream().buffered().use { output ->
                    val buffer = ByteArray(1024 * 1024)
                    while (true) {
                        kotlinx.coroutines.currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        received += count
                        val currentFree = StatFs(Environment.getDataDirectory().absolutePath).availableBytes
                        require(currentFree >= 256L * 1024L * 1024L) {
                            "Storage became too low during download. Partial data was discarded."
                        }
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                        if (received - lastReportedBytes >= 4L * 1024L * 1024L) {
                            onProgress(received, totalBytes)
                            lastReportedBytes = received
                        }
                    }
                }
            }
            onProgress(received, totalBytes)
            check(received > 0L) { "The downloaded model file is empty." }
            require(totalBytes <= 0L || received == totalBytes) { "The download was incomplete. Please retry." }
            val actualSha256 = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
            require(expectedHash.isBlank() || actualSha256.equals(expectedHash, true)) {
                "SHA-256 verification failed. The downloaded file was discarded."
            }
            check(partialFile.renameTo(target)) { "Could not save the downloaded model." }
            preferences(appContext).edit().putString(ACTIVE_KEY, target.name).apply()
            LocalModelEntry(target.name, safeBase, target.length(), true)
        } finally {
            temporary?.takeIf { it.exists() }?.delete()
            connection?.disconnect()
        }
    }

    fun select(context: Context, fileName: String): Boolean {
        if (fileName.contains('/') || fileName.contains('\\')) return false
        val file = File(directory(context), fileName)
        if (!file.isFile || file.length() <= 0L || !file.extension.equals("litertlm", true)) return false
        preferences(context).edit().putString(ACTIVE_KEY, file.name).apply()
        return true
    }

    fun delete(context: Context, fileName: String): Boolean {
        if (fileName.contains('/') || fileName.contains('\\')) return false
        val active = preferences(context).getString(ACTIVE_KEY, null)
        require(active != fileName) { "Select another model before deleting the active model." }
        val file = File(directory(context), fileName)
        if (!file.isFile || !file.extension.equals("litertlm", true)) return false
        return file.delete()
    }
}
