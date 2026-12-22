package com.rider.aidesk.ui.translator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
fun TranslatorScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val database = remember { ChatDatabase.getInstance(context) }
    val clipboard = LocalClipboardManager.current
    var source by remember { mutableStateOf("Auto-detect") }
    var target by remember { mutableStateOf("English") }
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Translation uses your installed local AI model.") }
    var busy by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Translator", style = MaterialTheme.typography.titleLarge)
        Text("Source language: $source", style = MaterialTheme.typography.labelLarge)
        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Auto-detect", "English", "Hindi", "Marathi").forEach { lang ->
                androidx.compose.material3.TextButton(onClick = { source = lang }, enabled = !busy) { Text(if (source == lang) "✓ $lang" else lang) }
            }
        }
        Text("Translate into: $target", style = MaterialTheme.typography.labelLarge)
        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("English", "Hindi", "Marathi").forEach { lang ->
                androidx.compose.material3.TextButton(onClick = { target = lang }, enabled = !busy) { Text(if (target == lang) "✓ $lang" else lang) }
            }
        }
        OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Enter text to translate") }, minLines = 4, enabled = !busy)
        Button(onClick = {
            val prompt = "Translate the following text from $source into $target. Preserve meaning, tone and formatting. Return only the translation. If source is Auto-detect, identify it yourself.\n\n$input"
            scope.launch {
                busy = true; result = ""
                try { LocalAiEngine.generate(context, prompt) { result += it }; status = "Translation completed on device." }
                catch (e: Exception) { status = e.message ?: "Translation failed." }
                finally { busy = false }
            }
        }, enabled = input.isNotBlank() && !busy && source != target, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Translating…" else "Translate") }
        if (busy) CircularProgressIndicator()
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (result.isNotBlank()) {
            Text("TRANSLATION", style = MaterialTheme.typography.labelLarge)
            Text(result, modifier = Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { clipboard.setText(AnnotatedString(result)); status = "Copied to clipboard." }) { Text("Copy") }
                Button(onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) { database.savedItemDao().insert(SavedItemEntity(type = "translation", title = source + " to " + target, content = result, createdAt = System.currentTimeMillis())) }
                        status = "Translation saved on this device."
                    }
                }) { Text("Save translation") }
            }
        }
    }
}
