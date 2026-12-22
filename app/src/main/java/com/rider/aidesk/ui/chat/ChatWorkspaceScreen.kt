package com.rider.aidesk.ui.chat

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rider.aidesk.ai.LocalAiEngine
import com.rider.aidesk.data.chat.ChatDatabase
import com.rider.aidesk.data.chat.ChatMessageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ChatWorkspaceScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val database = remember { ChatDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val messages = remember { mutableStateListOf<ChatMessageEntity>() }
    val listState = rememberLazyListState()
    var input by remember { mutableStateOf("") }
    var streamingText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var modelInstalled by remember { mutableStateOf(LocalAiEngine.modelFile(context).isFile) }
    var status by remember { mutableStateOf("Select a compatible .litertlm model to start chatting.") }

    val modelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                importing = true
                status = "Copying model into private app storage…"
                try {
                    withContext(Dispatchers.IO) {
                        val destination = LocalAiEngine.modelFile(context)
                        val temporary = File(context.filesDir, "${LocalAiEngine.MODEL_FILE_NAME}.partial")
                        val source = context.contentResolver.openInputStream(uri)
                            ?: error("Could not open the selected model file.")
                        source.use { inputStream ->
                            temporary.outputStream().use { outputStream ->
                                inputStream.copyTo(outputStream)
                            }
                        }
                        check(temporary.length() > 0L) { "The selected model file is empty." }
                        if (destination.exists()) check(destination.delete()) {
                            "Could not replace the previous model file."
                        }
                        check(temporary.renameTo(destination)) {
                            "Could not finish saving the model file."
                        }
                    }
                    LocalAiEngine.reset()
                    modelInstalled = true
                    status = "Model file is ready. The engine will initialize on the first message."
                } catch (error: Exception) {
                    status = error.message ?: "Model import failed."
                } finally {
                    importing = false
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        val saved = withContext(Dispatchers.IO) { database.chatDao().getAllMessages() }
        messages.addAll(saved)
    }

    LaunchedEffect(messages.size, streamingText) {
        if (messages.isNotEmpty() || streamingText.isNotEmpty()) {
            listState.animateScrollToItem(
                (messages.size - 1 + if (streamingText.isNotEmpty()) 1 else 0).coerceAtLeast(0)
            )
        }
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    if (!busy && !importing) {
                        scope.launch {
                            withContext(Dispatchers.IO) { database.chatDao().clear() }
                            messages.clear()
                            streamingText = ""
                            status = "New chat started. Previous chat history cleared."
                        }
                    }
                },
                enabled = !busy && !importing
            ) { Text("New chat") }
            OutlinedButton(
                onClick = { modelPicker.launch(arrayOf("*/*")) },
                enabled = !busy && !importing
            ) {
                Text(if (modelInstalled) "Replace model" else "Choose model")
            }
            Text(
                if (modelInstalled) "Model file ready" else "No model installed",
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (modelInstalled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                MessageCard(message = message)
            }
            if (streamingText.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("RIDER AI", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(streamingText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Marathi, Hindi or English madhye vichara…") },
            enabled = !busy && !importing,
            maxLines = 4
        )
        Button(
            onClick = {
                val prompt = input.trim()
                if (prompt.isNotEmpty()) {
                    input = ""
                    scope.launch {
                        busy = true
                        streamingText = ""
                        val userMessage = ChatMessageEntity(
                            role = "user",
                            content = prompt,
                            createdAt = System.currentTimeMillis()
                        )
                        val userId = withContext(Dispatchers.IO) {
                            database.chatDao().insert(userMessage)
                        }
                        messages.add(userMessage.copy(id = userId))

                        var finalReply = ""
                        try {
                            finalReply = LocalAiEngine.generate(context, prompt) { chunk ->
                                streamingText += chunk
                            }
                            status = "On-device reply complete."
                        } catch (error: Exception) {
                            finalReply = error.message ?: "The local AI engine could not respond."
                            status = finalReply
                        }

                        val assistantMessage = ChatMessageEntity(
                            role = "assistant",
                            content = finalReply,
                            createdAt = System.currentTimeMillis()
                        )
                        val assistantId = withContext(Dispatchers.IO) {
                            database.chatDao().insert(assistantMessage)
                        }
                        messages.add(assistantMessage.copy(id = assistantId))
                        streamingText = ""
                        busy = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = input.isNotBlank() && !busy && !importing
        ) {
            Text(if (busy) "Generating…" else "Send message")
        }
    }

    if (historyOpen) {
        AlertDialog(
            onDismissRequest = { historyOpen = false },
            title = { Text("Chat history") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (sessions.isEmpty()) {
                        Text("No saved chats yet.")
                    } else {
                        sessions.forEach { session ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                androidx.compose.material3.TextButton(
                                    onClick = { sessionId = session.id; historyOpen = false },
                                    modifier = Modifier.weight(1f)
                                ) { Text(session.title, maxLines = 1) }
                                androidx.compose.material3.TextButton(onClick = {
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            database.chatDao().clearSession(session.id)
                                            database.chatDao().deleteSession(session.id)
                                        }
                                        sessions.remove(session)
                                        if (sessionId == session.id) {
                                            val next = sessions.firstOrNull()
                                            if (next != null) {
                                                sessionId = next.id
                                            } else {
                                                val fresh = ChatSessionEntity(UUID.randomUUID().toString(), "New chat", System.currentTimeMillis())
                                                withContext(Dispatchers.IO) { database.chatDao().insertSession(fresh) }
                                                sessions.add(fresh)
                                                sessionId = fresh.id
                                            }
                                        }
                                    }
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { historyOpen = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun MessageCard(message: ChatMessageEntity) {
    val clipboard = LocalClipboardManager.current
    val isUser = message.role == "user"
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUser) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                if (isUser) "YOU" else "RIDER AI",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(message.content, style = MaterialTheme.typography.bodyMedium)
            androidx.compose.material3.TextButton(onClick = {
                clipboard.setText(AnnotatedString(message.content))
            }) { Text("Copy") }
        }
    }
}
