package com.rider.aidesk.ui.models

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rider.aidesk.ai.LocalAiEngine
import com.rider.aidesk.device.readDeviceCompatibility
import java.util.Locale

@Composable
fun LocalModelManagerScreen() {
    val context = LocalContext.current
    var device by remember { mutableStateOf(readDeviceCompatibility(context)) }
    val modelInstalled = remember { LocalAiEngine.modelFile(context).isFile }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                OutlinedButton(onClick = { device = readDeviceCompatibility(context) }) { Text("Refresh device check") }
            }
        }
        Text("Model manager", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (modelInstalled) "AI model file installed" else "No AI model installed",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    if (modelInstalled) "The selected model is stored in private app storage. LiteRT-LM initializes it when the first chat message is sent."
                    else "Open AI Chat and choose a compatible .litertlm model file. It will be copied into private app storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Engine status: LiteRT-LM integrated", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        Text("Compatibility guidance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text("RAM and free storage estimates are only an initial filter. Model size, quantization, supported CPU/GPU acceleration and runtime memory use must be tested before a model can be marked compatible.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
