package com.rider.aidesk.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.rider.aidesk.ai.TaskExtractionRepository
import com.rider.aidesk.data.chat.ChatDatabase
import com.rider.aidesk.data.saved.SavedItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TaskExtractionScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var source by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Paste notes, meeting minutes or document text to find actionable tasks.") }
    var busy by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Extract tasks with your active on-device AI model. Text stays on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = source,
            onValueChange = { source = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Source text") },
            placeholder = { Text("Paste meeting notes, plans, messages or requirements…") },
            minLines = 6,
            enabled = !busy
        )
        Button(
            onClick = {
                val input = source.trim()
                scope.launch {
                    busy = true
                    result = ""
                    status = "Extracting tasks with local AI…"
                    try {
                        TaskExtractionRepository.extract(context, input) { result += it }
                        status = "Task extraction complete. Check owners and dates against the source."
                    } catch (error: Exception) {
                        result = error.message ?: "Could not extract tasks."
                        status = "Task extraction failed."
                    } finally {
                        busy = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = source.isNotBlank() && !busy
        ) {
            Text(if (busy) "Extracting…" else "Extract tasks")
        }
        if (busy) CircularProgressIndicator()
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (result.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("EXTRACTED TASKS", style = MaterialTheme.typography.labelLarge)
                    Text(result, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            clipboard.setText(AnnotatedString(result))
                            status = "Tasks copied to clipboard."
                        }) { Text("Copy") }
                        TextButton(onClick = {
                            val saved = result
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        ChatDatabase.getInstance(context).savedItemDao().insert(
                                            SavedItemEntity(
                                                type = "task",
                                                title = "Extracted tasks",
                                                content = saved,
                                                createdAt = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                    status = "Tasks saved on this device."
                                } catch (error: Exception) {
                                    status = error.message ?: "Could not save tasks."
                                }
                            }
                        }) { Text("Save") }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
