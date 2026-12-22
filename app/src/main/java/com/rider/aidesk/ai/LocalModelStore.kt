package com.rider.aidesk.ai

import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.util.Locale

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
        val selected = preferences(context).getString(ACTIVE_KEY, null)
        if (!selected.isNullOrBlank()) {
            val candidate = File(dir, selected)
            if (candidate.isFile && candidate.length() > 0L) return candidate
        }
        val legacy = File(context.applicationContext.filesDir, LocalAiEngine.MODEL_FILE_NAME)
        if (legacy.isFile && legacy.length() > 0L) {
            val migrated = File(dir, LocalAiEngine.MODEL_FILE_NAME)
            if (!migrated.exists() && legacy.renameTo(migrated)) {
                preferences(context).edit().putString(ACTIVE_KEY, migrated.name).apply()
                return migrated
            }
            return legacy
        }
        return null
    }

    fun list(context: Context): List<LocalModelEntry> {
        val active = activeFile(context)?.name
        return directory(context).listFiles()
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
        require(sourceBytes <= 0L || sourceBytes + 256L * 1024L * 1024L <= freeBytes) {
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
            appContext.contentResolver.openInputStream(uri)?.use { source ->
                temporary.outputStream().use { output -> source.copyTo(output) }
            } ?: error("Could not open the selected model file.")
            check(temporary.isFile && temporary.length() > 0L) { "The selected model file is empty." }
            check(temporary.renameTo(target)) { "Could not save the imported model." }
        } finally {
            if (temporary.exists()) temporary.delete()
        }
        preferences(appContext).edit().putString(ACTIVE_KEY, target.name).apply()
        return LocalModelEntry(target.name, base, target.length(), true)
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
