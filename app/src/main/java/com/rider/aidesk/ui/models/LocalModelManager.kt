package com.rider.aidesk.ui.models

import android.net.Uri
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
import androidx.compose.material3.TextButton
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
import com.rider.aidesk.ai.LocalModelEntry
import com.rider.aidesk.ai.LocalModelStore
import com.rider.aidesk.device.readDeviceCompatibility
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun LocalModelManagerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var device by remember { mutableStateOf(readDeviceCompatibility(context)) }
    var models by remember { mutableStateOf(LocalModelStore.list(context)) }
    var importing by remember { mutableStateOf(false) }
    var validating by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Import compatible .litertlm files to keep a private on-device model library.") }

    fun refreshModels() { models = LocalModelStore.list(context) }

    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            importing = true
            status = "Importing model into private app storage…"
            try {
                val imported = withContext(Dispatchers.IO) { LocalModelStore.import(context, uri) }
                LocalAiEngine.reset()
                refreshModels()
                status = "${imported.displayName} imported and selected. Runtime compatibility still needs testing."
            } catch (error: Exception) {
                status = error.message ?: "Model import failed."
            } finally { importing = false }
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

        Text("Private model library", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Keep multiple .litertlm files, switch the active model, and remove unused inactive models.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = { modelPicker.launch(arrayOf("*/*")) }, enabled = !importing && !validating, modifier = Modifier.fillMaxWidth()) {
            Text(if (importing) "Importing…" else "Import another .litertlm model")
        }
        if (importing) CircularProgressIndicator()
        if (models.isEmpty()) {
            Text("No model files imported yet.")
        } else {
            models.forEach { model ->
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(model.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            if (model.isActive) Text("ACTIVE", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                        }
                        InfoRow("File size", "${(model.sizeBytes.toDouble() / 1_073_741_824.0).formatOne()} GB")
                        if (!model.isActive) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    if (LocalModelStore.select(context, model.fileName)) {
                                        scope.launch { LocalAiEngine.reset(); refreshModels(); status = "${model.displayName} selected. Test compatibility before use." }
                                    }
                                }, enabled = !importing && !validating) { Text("Select model") }
                                TextButton(onClick = {
                                    scope.launch {
                                        try {
                                            val deleted = withContext(Dispatchers.IO) { LocalModelStore.delete(context, model.fileName) }
                                            refreshModels()
                                            status = if (deleted) "Inactive model deleted." else "Could not delete model file."
                                        } catch (error: Exception) { status = error.message ?: "Delete failed." }
                                    }
                                }, enabled = !importing && !validating) { Text("Delete") }
                            }
                        } else {
                            Text("The active model cannot be deleted. Select another model first.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = {
                scope.launch {
                    validating = true
                    status = "Testing selected model initialization with LiteRT-LM…"
                    try {
                        LocalAiEngine.validateModel(context)
                        status = "Selected model initialized successfully. This confirms loading, not generation quality or speed."
                    } catch (error: Exception) {
                        status = error.message ?: "Model compatibility test failed."
                    } finally { validating = false }
                }
            },
            enabled = models.any { it.isActive } && !importing && !validating,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (validating) "Testing model…" else "Test active model compatibility") }
        if (validating) CircularProgressIndicator()
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Text("Model downloads are not built in. Import files you already have; the app has no internet permission and does not contact model-hosting services.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("RAM and storage are preliminary checks. Actual compatibility depends on model architecture, quantization, acceleration support and runtime memory use.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
