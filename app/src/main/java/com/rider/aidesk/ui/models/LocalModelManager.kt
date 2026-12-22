package com.rider.aidesk.ui.models

import android.net.Uri
import android.os.Environment
import android.os.StatFs
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rider.aidesk.ai.LocalAiEngine
import com.rider.aidesk.device.readDeviceCompatibility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun LocalModelManagerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var device by remember { mutableStateOf(readDeviceCompatibility(context)) }
    var modelInstalled by remember { mutableStateOf(LocalAiEngine.modelFile(context).isFile) }
    var modelBytes by remember { mutableStateOf(LocalAiEngine.modelFile(context).takeIf { it.isFile }?.length() ?: 0L) }
    var importing by remember { mutableStateOf(false) }
    var validating by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Import a compatible LiteRT-LM .litertlm model. Model downloads are not bundled with this app.") }

    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                importing = true
                status = "Copying model into private app storage…"
                try {
                    val displayName = withContext(Dispatchers.IO) {
                        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                            ?.use { cursor ->
                                if (cursor.moveToFirst()) cursor.getString(0) else null
                            } ?: uri.lastPathSegment.orEmpty()
                    }
                    require(displayName.endsWith(".litertlm", ignoreCase = true)) {
                        "Choose a .litertlm model file. Other file types are not accepted."
                    }
                    val sourceBytes = withContext(Dispatchers.IO) {
                        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)
                            ?.use { cursor ->
                                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else -1L
                            } ?: -1L
                    }
                    val freeBytes = withContext(Dispatchers.IO) {
                        StatFs(Environment.getDataDirectory().absolutePath).availableBytes
                    }
                    require(sourceBytes <= 0L || sourceBytes + 256L * 1024L * 1024L <= freeBytes) {
                        "Not enough free storage to safely import this model. Free some space and try again."
                    }
                    val bytes = withContext(Dispatchers.IO) {
                        val destination = LocalAiEngine.modelFile(context)
                        val temporary = File(context.filesDir, "${LocalAiEngine.MODEL_FILE_NAME}.partial")
                        val backup = File(context.filesDir, "${LocalAiEngine.MODEL_FILE_NAME}.backup")
                        context.contentResolver.openInputStream(uri)?.use { source ->
                            temporary.outputStream().use { target -> source.copyTo(target) }
                        } ?: error("Could not open the selected model file.")
                        check(temporary.isFile && temporary.length() > 0L) { "The selected model file is empty." }
                        if (backup.exists()) backup.delete()
                        val hadPrevious = destination.exists()
                        if (hadPrevious) check(destination.renameTo(backup)) {
                            temporary.delete()
                            "Could not preserve the previous model file."
                        }
                        if (!temporary.renameTo(destination)) {
                            if (hadPrevious) backup.renameTo(destination)
                            temporary.delete()
                            error("Could not finish saving the model file. The previous model was preserved.")
                        }
                        backup.delete()
                        destination.length()
                    }
                    LocalAiEngine.reset()
                    modelBytes = bytes
                    modelInstalled = true
                    status = "Model imported. File format and hardware compatibility will be confirmed when LiteRT-LM initializes it."
                } catch (error: Exception) {
                    status = error.message ?: "Model import failed."
                } finally {
                    importing = false
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Device compatibility", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                InfoRow("Android", "${device.androidVersion} (API ${device.apiLevel})")
                InfoRow("Total RAM", "${device.totalRamGb.formatOne()} GB")
                InfoRow("Available RAM", "${device.availableRamGb.formatOne()} GB")
                InfoRow("App memory class", "${device.appMemoryClassMb} MB")
                InfoRow("Free storage", "${device.availableStorageGb.formatOne()} GB")
                Spacer(Modifier.height(4.dp))
                Text(device.recommendation, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                Text(device.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { device = readDeviceCompatibility(context) }, enabled = !importing && !validating) { Text("Refresh device check") }
            }
        }

        Text("Model manager", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (modelInstalled) "AI model file installed" else "No AI model installed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (modelInstalled) {
                    InfoRow("Model file size", "${(modelBytes.toDouble() / 1_073_741_824.0).formatOne()} GB")
                    Text("Stored in private app storage. Replacing the model resets the current inference engine.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text("Import a model file from your device. The app does not silently download large model files.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { modelPicker.launch(arrayOf("*/*")) }, enabled = !importing && !validating, modifier = Modifier.fillMaxWidth()) {
                    Text(if (importing) "Importing…" else if (modelInstalled) "Replace model" else "Import .litertlm model")
                }
                if (importing) CircularProgressIndicator()
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            validating = true
                            status = "Testing model initialization with LiteRT-LM…"
                            try {
                                LocalAiEngine.validateModel(context)
                                status = "Model initialized successfully. This confirms runtime loading, but generation speed and long prompts still depend on device memory."
                            } catch (error: Exception) {
                                status = error.message ?: "Model compatibility test failed."
                            } finally {
                                validating = false
                            }
                        }
                    },
                    enabled = modelInstalled && !importing && !validating,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (validating) "Testing model…" else "Test model compatibility") }
                if (validating) CircularProgressIndicator()
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text("Compatibility guidance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            "RAM and storage are preliminary checks only. The model's architecture, quantization, supported acceleration and runtime memory use determine actual compatibility. This app does not label a model compatible until the runtime successfully initializes it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

private fun Double.formatOne(): String = String.format(Locale.US, "%.1f", this)
