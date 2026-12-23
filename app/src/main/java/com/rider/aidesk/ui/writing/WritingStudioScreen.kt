package com.rider.aidesk.ui.writing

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.rider.aidesk.ai.LocalAiEngine
import com.rider.aidesk.data.chat.ChatDatabase
import com.rider.aidesk.data.saved.SavedItemEntity
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

@Composable
fun WritingStudioScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val database = remember { ChatDatabase.getInstance(context) }
    val clipboard = LocalClipboardManager.current
    var task by remember { mutableStateOf("Draft an email") }
    var outputLanguage by remember { mutableStateOf("Same as input") }
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Uses the installed on-device AI model.") }
    var busy by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Writing Studio", style = MaterialTheme.typography.titleLarge)
        Text("Choose a writing task and describe what you need.", style = MaterialTheme.typography.bodyMedium)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Draft an email", "Draft a message", "Improve text").forEach { option ->
                    TextButton(onClick = { task = option }, enabled = !busy) { Text(if (task == option) "✓ $option" else option) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Grammar check", "Make it shorter").forEach { option ->
                    TextButton(onClick = { task = option }, enabled = !busy) { Text(if (task == option) "✓ $option" else option) }
                }
            }
        }
        Text("Output language", style = MaterialTheme.typography.labelLarge)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Same as input", "English").forEach { language ->
                    TextButton(onClick = { outputLanguage = language }, enabled = !busy) {
                        Text(if (outputLanguage == language) "✓ $language" else language)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Hindi", "Marathi").forEach { language ->
                    TextButton(onClick = { outputLanguage = language }, enabled = !busy) {
                        Text(if (outputLanguage == language) "✓ $language" else language)
                    }
                }
            }
        }
        OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Your text or instructions") }, minLines = 4, enabled = !busy)
        Button(onClick = {
            val taskPrompt = when (task) {
                "Draft an email" -> "Write a clear, polite email based on these instructions. Do not invent facts."
                "Draft a message" -> "Write a natural, concise message based on these instructions. Do not invent facts."
                "Improve text" -> "Improve clarity and flow while preserving the original meaning."
                "Grammar check" -> "Correct grammar and spelling, preserving meaning. Briefly list important corrections."
                else -> "Make this text concise while preserving all important information."
            }
            val languagePrompt = if (outputLanguage == "Same as input") {
                "Use the same language as the user's input or instructions."
            } else {
                "Write the result in $outputLanguage."
            }
            val prompt = "$languagePrompt\n\n$taskPrompt\n\n$input"
            scope.launch {
                busy = true; result = ""
                try { LocalAiEngine.generate(context, prompt) { result += it }; status = "Completed on device." }
                catch (e: Exception) { status = e.message ?: "Generation failed." }
                finally { busy = false }
            }
        }, enabled = input.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Working…" else "Generate") }
        if (busy) CircularProgressIndicator()
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (result.isNotBlank()) {
            Text("RESULT", style = MaterialTheme.typography.labelLarge)
            Text(result, modifier = Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { clipboard.setText(AnnotatedString(result)); status = "Copied to clipboard." }) { Text("Copy") }
                Button(onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) { database.savedItemDao().insert(SavedItemEntity(type = "writing", title = task, content = result, createdAt = System.currentTimeMillis())) }
                        status = "Draft saved on this device."
                    }
                }) { Text("Save draft") }
            }
        }
    }
}
