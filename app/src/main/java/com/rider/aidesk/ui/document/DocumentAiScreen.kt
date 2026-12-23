package com.rider.aidesk.ui.document

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rider.aidesk.ai.DocumentAiRepository
import com.rider.aidesk.ai.DocumentTextTools
import com.rider.aidesk.ai.TaskExtractionRepository
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.rider.aidesk.data.document.DocumentContent
import com.rider.aidesk.data.document.DocumentExtractor
import com.rider.aidesk.data.chat.ChatDatabase
import com.rider.aidesk.data.saved.SavedItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

@Composable
fun DocumentAiScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var document by remember { mutableStateOf<DocumentContent?>(null) }
    var question by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var response by remember { mutableStateOf("") }
    var taskResponse by remember { mutableStateOf("") }
    var ocrText by remember { mutableStateOf("") }
    var ocrScript by remember { mutableStateOf("Latin") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Import a PDF or TXT document to begin.") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busy = true
                ocrText = ""
                status = "Reading image text on this device…"
                var recognizer: com.google.mlkit.vision.text.TextRecognizer? = null
                try {
                    val image = withContext(Dispatchers.IO) { InputImage.fromFilePath(context, uri) }
                    recognizer = if (ocrScript == "Devanagari") {\n                        TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())\n                    } else {\n                        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)\n                    }
                    recognizer.process(image)
                        .addOnSuccessListener { result ->
                            ocrText = result.text
                            status = if (result.text.isBlank()) "No readable text found in this image."
                                else "Image text extracted locally. Review it before saving or using it."
                            busy = false
                            recognizer?.close()
                        }
                        .addOnFailureListener { error ->
                            status = error.message ?: "Could not read text from this image."
                            busy = false
                            recognizer?.close()
                        }
                } catch (error: Exception) {
                    status = error.message ?: "Could not open this image."
                    busy = false
                    recognizer?.close()
                }
            }
        }
    }

    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                busy = true
                response = ""
                status = "Preparing document…"
                try {
                    document = DocumentExtractor.extract(context, uri) { progress -> status = progress }
                    val loaded = document
                    status = if (loaded != null) {
                        "Imported " + loaded.name + " • " +
                            (if (loaded.isPdf) loaded.pageCount.toString() + " PDF pages" else "Text document")
                    } else "Document import failed."
                } catch (error: Exception) {
                    document = null
                    status = error.message ?: "Could not import this document."
                } finally {
                    busy = false
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Understand your documents privately with your local AI model.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = { documentPicker.launch(arrayOf("application/pdf", "text/plain")) },
            enabled = !busy
        ) { Text(if (document == null) "Import PDF / TXT" else "Choose another document") }

        OutlinedButton(
            onClick = { imagePicker.launch(arrayOf("image/*")) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Extract text from image (OCR)") }
        Text("OCR script", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Latin", "Devanagari").forEach { script ->
                androidx.compose.material3.TextButton(
                    onClick = { ocrScript = script },
                    enabled = !busy
                ) { Text(if (ocrScript == script) "✓ $script" else script) }
            }
        }

        if (ocrText.isNotBlank()) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("IMAGE TEXT", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(ocrText, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.TextButton(onClick = {
                            clipboard.setText(AnnotatedString(ocrText))
                            status = "OCR text copied."
                        }) { Text("Copy") }
                        androidx.compose.material3.TextButton(onClick = {
                            val saved = ocrText
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        ChatDatabase.getInstance(context).savedItemDao().insert(
                                            SavedItemEntity(type = "file", title = "Image OCR", content = saved, createdAt = System.currentTimeMillis())
                                        )
                                    }
                                    status = "OCR text saved to Saved Items."
                                } catch (error: Exception) {
                                    status = error.message ?: "Could not save OCR text."
                                }
                            }
                        }) { Text("Save") }
                    }
                }
            }
        }

        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (busy) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator()
                Text("Working in the background…", modifier = Modifier.padding(top = 8.dp))
            }
        }

        document?.let { loaded ->
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(loaded.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (loaded.isPdf) "PDF • " + loaded.pageCount + " pages • text extracted locally"
                        else "TXT • text extracted locally",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(loaded.text.length.toString() + " characters extracted", style = MaterialTheme.typography.labelMedium)
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        ChatDatabase.getInstance(context).savedItemDao().insert(
                                            SavedItemEntity(
                                                type = "file",
                                                title = loaded.name,
                                                content = loaded.text,
                                                createdAt = System.currentTimeMillis()
                                            )
                                        )
                                    }
                                    status = "Extracted document text saved to Saved Items and can be inserted into chat."
                                } catch (error: Exception) {
                                    status = error.message ?: "Could not save the document text."
                                }
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save extracted text") }
                }
            }

            Text("Search inside document", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Find a word or phrase in all extracted pages…") },
                singleLine = true
            )
            if (searchQuery.isNotBlank()) {
                val matches = DocumentTextTools.findMatches(loaded.text, searchQuery)
                Text(
                    if (matches.isEmpty()) "No matching text found in the extracted document."
                    else "${matches.size} matching excerpt(s) found",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                matches.forEach { match ->
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Text(match, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        response = ""
                        status = "Generating document summary…"
                        try {
                            DocumentAiRepository.summarize(context, loaded) { chunk -> response += chunk }
                            status = "Summary complete."
                        } catch (error: Exception) {
                            response = error.message ?: "Could not generate the summary."
                            status = "Summary failed."
                        } finally { busy = false }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy
            ) { Text("Summarize document") }

            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        response = ""
                        status = "Extracting key information, dates and action items…"
                        try {
                            DocumentAiRepository.extractKeyInformation(context, loaded) { chunk -> response += chunk }
                            status = "Key information extraction complete."
                        } catch (error: Exception) {
                            response = error.message ?: "Could not extract key information."
                            status = "Key information extraction failed."
                        } finally { busy = false }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy
            ) { Text("Extract key information") }

            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        taskResponse = ""
                        status = "Extracting action items from the document with local AI…"
                        try {
                            TaskExtractionRepository.extract(context, loaded.text) { chunk -> taskResponse += chunk }
                            status = "Task extraction complete. Verify owners and dates against the document."
                        } catch (error: Exception) {
                            taskResponse = error.message ?: "Could not extract tasks."
                            status = "Task extraction failed."
                        } finally { busy = false }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy
            ) { Text("Extract tasks from document") }

            if (taskResponse.isNotBlank()) {
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("EXTRACTED TASKS", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(taskResponse, style = MaterialTheme.typography.bodyMedium)
                        androidx.compose.material3.TextButton(onClick = {
                            val saved = taskResponse
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    ChatDatabase.getInstance(context).savedItemDao().insert(
                                        SavedItemEntity(type = "task", title = "Document tasks: " + loaded.name, content = saved, createdAt = System.currentTimeMillis())
                                    )
                                }
                                status = "Extracted tasks saved to Saved Items."
                            }
                        }) { Text("Save tasks") }
                    }
                }
            }

            Text("Ask about this document", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Ask a question about the imported file…") },
                enabled = !busy,
                minLines = 2
            )
            Button(
                onClick = {
                    val prompt = question.trim()
                    if (prompt.isNotEmpty()) {
                        scope.launch {
                            busy = true
                            response = ""
                            status = "Searching the document with local AI…"
                            try {
                                DocumentAiRepository.answer(context, loaded, prompt) { chunk -> response += chunk }
                                status = "Answer complete."
                            } catch (error: Exception) {
                                response = error.message ?: "Could not answer this question."
                                status = "Question failed."
                            } finally { busy = false }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy && question.isNotBlank()
            ) { Text("Ask question") }
        }

        if (response.isNotBlank()) {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("RIDER AI", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(response, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.TextButton(onClick = {
                            clipboard.setText(AnnotatedString(response))
                            status = "Copied to clipboard."
                        }) { Text("Copy result") }
                        androidx.compose.material3.TextButton(onClick = {
                            val savedResponse = response
                            val title = document?.name?.let { "AI result: $it" } ?: "Document AI result"
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    ChatDatabase.getInstance(context).savedItemDao().insert(
                                        SavedItemEntity(
                                            type = "document",
                                            title = title,
                                            content = savedResponse,
                                            createdAt = System.currentTimeMillis()
                                        )
                                    )
                                }
                                status = "Document result saved on this device."
                            }
                        }) { Text("Save result") }
                    }
                }
            }
        }
        Text(
            "OCR uses a bundled on-device text recognition model. PDF OCR is available by importing the page image separately. AI answers use a limited document excerpt and may need verification.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
