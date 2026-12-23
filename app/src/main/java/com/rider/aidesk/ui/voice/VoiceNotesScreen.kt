package com.rider.aidesk.ui.voice

import android.content.Intent
import android.os.Build
import android.speech.SpeechRecognizer
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import com.rider.aidesk.ai.TaskExtractionRepository
import com.rider.aidesk.data.chat.ChatDatabase
import com.rider.aidesk.data.saved.SavedItemEntity
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun VoiceNotesScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val database = remember { ChatDatabase.getInstance(context) }
    val clipboard = LocalClipboardManager.current
    var transcript by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var taskResult by remember { mutableStateOf("") }
    var speechLanguage by remember { mutableStateOf("System default") }
    val onDeviceSpeechAvailable = Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
    var status by remember { mutableStateOf(if (onDeviceSpeechAvailable) "On-device speech recognition is available; offline processing will be preferred." else "On-device speech recognition is not confirmed. The installed speech service may require a network connection.") }
    var busy by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) { transcript = if (transcript.isBlank()) spoken else "$transcript\n$spoken"; status = "Transcription received. You can edit it before organizing." }
        else if (result.resultCode != android.app.Activity.RESULT_CANCELED) status = "No speech text was returned."
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            if (Build.VERSION.SDK_INT < 31) {
                status = "Audio-file transcription needs Android 12 or later and a speech service that supports imported audio. Live speech input is still available."
            } else {
                val languageTag = when (speechLanguage) {
                    "English" -> "en"
                    "Hindi" -> "hi"
                    "Marathi" -> "mr"
                    else -> Locale.getDefault().toLanguageTag()
                }
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                    putExtra(RecognizerIntent.EXTRA_AUDIO_INJECT_SOURCE, uri)
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Transcribing selected audio")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                try {
                    status = "Sending the selected audio to the installed Android speech service. Offline support depends on the service and language pack."
                    speechLauncher.launch(intent)
                } catch (_: Exception) {
                    status = "This device's speech service does not support imported audio."
                }
            }
        }
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Voice Notes", style = MaterialTheme.typography.titleLarge)
        Text("Use the installed Android speech service, then organize the transcript with local AI. Offline recognition is only available when the device speech service and language pack support it.", style = MaterialTheme.typography.bodyMedium)
        Text("Speech language", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("System default", "English", "Hindi", "Marathi").forEach { language ->
                TextButton(onClick = { speechLanguage = language }, enabled = !busy) {
                    Text(if (speechLanguage == language) "✓ $language" else language)
                }
            }
        }
        Button(
            onClick = { audioPicker.launch(arrayOf("audio/*")) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Import audio file to transcribe") }
        Text("Imported audio support requires Android 12+ and a speech service that accepts audio-file input. The service may use network processing; offline use depends on its installed model.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = {
            val languageTag = when (speechLanguage) {
                "English" -> "en"
                "Hindi" -> "hi"
                "Marathi" -> "mr"
                else -> Locale.getDefault().toLanguageTag()
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your note")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
            try { speechLauncher.launch(intent) } catch (_: Exception) { status = "No compatible speech-recognition service is available on this device." }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Start speech input") }
        OutlinedTextField(value = transcript, onValueChange = { transcript = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Transcript (editable)") }, minLines = 5, enabled = !busy)
        Button(onClick = {
            val prompt = "Turn this transcript into a clear, structured note. Add a short title and bullet points. Keep the same language as the transcript. Preserve all facts and mark unclear details rather than guessing.\n\n$transcript"
            scope.launch {
                busy = true; note = ""
                try { LocalAiEngine.generate(context, prompt) { note += it }; status = "Note organized on device." }
                catch (e: Exception) { status = e.message ?: "Could not organize the note." }
                finally { busy = false }
            }
        }, enabled = transcript.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Organizing…" else "Organize with AI") }
        Button(onClick = {
            val source = transcript.trim()
            if (source.isNotEmpty()) {
                scope.launch {
                    busy = true
                    note = ""
                    try {
                        val prompt = "Summarize this speech transcript in the same language. Give a short title, a concise summary and the most important points. Preserve facts and do not guess.\n\n$source"
                        LocalAiEngine.generate(context, prompt) { note += it }
                        status = "Transcript summary completed on device."
                    } catch (e: Exception) {
                        status = e.message ?: "Could not summarize the transcript."
                    } finally { busy = false }
                }
            }
        }, enabled = transcript.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (busy) "Working…" else "Summarize transcript")
        }
        Button(onClick = {
            val source = transcript.trim()
            if (source.isNotEmpty()) {
                scope.launch {
                    busy = true
                    taskResult = ""
                    try {
                        TaskExtractionRepository.extract(context, source) { taskResult += it }
                        status = "Tasks extracted locally. Verify any suggested dates and owners."
                    } catch (error: Exception) {
                        taskResult = error.message ?: "Could not extract tasks."
                        status = "Task extraction failed."
                    } finally { busy = false }
                }
            }
        }, enabled = transcript.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (busy) "Extracting…" else "Extract tasks from transcript")
        }
        if (taskResult.isNotBlank()) {
            Text("EXTRACTED TASKS", style = MaterialTheme.typography.labelLarge)
            Text(taskResult, modifier = Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { clipboard.setText(AnnotatedString(taskResult)); status = "Tasks copied." }) { Text("Copy tasks") }
                TextButton(onClick = {
                    val saved = taskResult
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            database.savedItemDao().insert(SavedItemEntity(type = "task", title = "Voice note tasks", content = saved, createdAt = System.currentTimeMillis()))
                        }
                        status = "Extracted tasks saved on this device."
                    }
                }) { Text("Save tasks") }
            }
        }
        if (busy) CircularProgressIndicator()
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (note.isNotBlank()) {
            Text("ORGANIZED NOTE", style = MaterialTheme.typography.labelLarge)
            Text(note, modifier = Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { clipboard.setText(AnnotatedString(note)); status = "Copied to clipboard." }) { Text("Copy") }
                Button(onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) { database.savedItemDao().insert(SavedItemEntity(type = "voice", title = "Voice note", content = note, createdAt = System.currentTimeMillis())) }
                        status = "Voice note saved on this device."
                    }
                }) { Text("Save voice note") }
            }
            TextButton(onClick = { transcript = ""; note = ""; taskResult = ""; status = "Ready for a new note." }) { Text("Clear note") }
        }
    }
}
