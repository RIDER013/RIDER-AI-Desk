package com.rider.aidesk.ui.chat

import android.net.Uri
import android.os.Environment
import android.os.StatFs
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rider.aidesk.ai.LocalAiEngine
import com.rider.aidesk.data.chat.ChatDatabase
import com.rider.aidesk.data.chat.ChatMessageEntity
import com.rider.aidesk.data.chat.ChatSessionEntity
import com.rider.aidesk.data.saved.SavedItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun ChatWorkspaceScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val database = remember { ChatDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val messages = remember { mutableStateListOf<ChatMessageEntity>() }
    val sessions = remember { mutableStateListOf<ChatSessionEntity>() }
    val listState = rememberLazyListState()
    var sessionId by remember { mutableStateOf<String?>(null) }
    var historyOpen by remember { mutableStateOf(false) }
    var savedPickerOpen by remember { mutableStateOf(false) }
    val savedItems = remember { mutableStateListOf<SavedItemEntity>() }
    var input by remember { mutableStateOf("") }
    var streamingText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var modelInstalled by remember { mutableStateOf(LocalAiEngine.modelFile(context).isFile) }
    var status by remember { mutableStateOf("Choose a compatible .litertlm model to start chatting.") }

    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                importing = true
                status = "Importing model into private app storage…"
                try {
                    withContext(Dispatchers.IO) {
                        val displayName = context.contentResolver.query(
                            uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
                        )?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null } ?: uri.lastPathSegment.orEmpty()
                        check(displayName.endsWith(".litertlm", ignoreCase = true)) { "Choose a .litertlm model file." }
                        val sourceBytes = context.contentResolver.query(
                            uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null
                        )?.use { cursor ->
                            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else -1L
                        } ?: -1L
                        val freeBytes = StatFs(Environment.getDataDirectory().absolutePath).availableBytes
                        check(sourceBytes <= 0L || sourceBytes + 256L * 1024L * 1024L <= freeBytes) {
                            "Not enough free storage to import this model. Free some space and try again."
                        }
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
                    }
                    LocalAiEngine.reset()
                    modelInstalled = true
                    status = "Model file imported. Runtime compatibility is checked when the first prompt runs."
                } catch (error: Exception) {
                    status = error.message ?: "Model import failed."
                } finally {
                    importing = false
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { database.chatDao().getSessions() }
        sessions.clear()
        sessions.addAll(loaded)
        if (loaded.isEmpty()) {
            val fresh = ChatSessionEntity(UUID.randomUUID().toString(), "New chat", System.currentTimeMillis())
            withContext(Dispatchers.IO) { database.chatDao().insertSession(fresh) }
            sessions.add(fresh)
            sessionId = fresh.id
        } else {
            sessionId = loaded.first().id
        }
    }

    LaunchedEffect(sessionId) {
        val activeId = sessionId ?: return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) { database.chatDao().getMessages(activeId) }
        messages.clear()
        messages.addAll(loaded)
        streamingText = ""
    }

    LaunchedEffect(messages.size, streamingText) {
        val count = messages.size + if (streamingText.isNotEmpty()) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = {
                    if (!busy && !importing) scope.launch {
                        val fresh = ChatSessionEntity(UUID.randomUUID().toString(), "New chat", System.currentTimeMillis())
                        withContext(Dispatchers.IO) { database.chatDao().insertSession(fresh) }
                        sessions.add(0, fresh)
                        sessionId = fresh.id
                        status = "New chat started. Previous chats are saved in history."
                    }
                },
                enabled = !busy && !importing
            ) { Text("New chat") }
            OutlinedButton(onClick = { historyOpen = true }, enabled = !busy && !importing) { Text("History") }
            OutlinedButton(onClick = { modelPicker.launch(arrayOf("application/octet-stream", "*/*")) }, enabled = !busy && !importing) {
                Text(if (modelInstalled) "Replace model" else "Choose model")
            }
        }
        Text(
            if (modelInstalled) "Local model file available" else "No local model installed",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.material3.TextButton(
            onClick = {
                scope.launch {
                    val items = withContext(Dispatchers.IO) { database.savedItemDao().getAll() }
                    savedItems.clear()
                    savedItems.addAll(items)
                    savedPickerOpen = true
                }
            },
            enabled = !busy && !importing
        ) { Text("Insert saved document, draft or note") }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { message -> MessageCard(message) }
            if (streamingText.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(Modifier.padding(12.dp)) {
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
            enabled = !busy && !importing && sessionId != null,
            maxLines = 4
        )
        Button(
            onClick = {
                val prompt = input.trim()
                val activeId = sessionId
                if (prompt.isNotEmpty() && activeId != null) {
                    input = ""
                    scope.launch {
                        busy = true
                        streamingText = ""
                        try {
                            val userMessage = ChatMessageEntity(
                                role = "user", content = prompt,
                                createdAt = System.currentTimeMillis(), sessionId = activeId
                            )
                            val userId = withContext(Dispatchers.IO) { database.chatDao().insert(userMessage) }
                            messages.add(userMessage.copy(id = userId))
                            val activeSession = sessions.firstOrNull { it.id == activeId }
                            if (activeSession?.title == "New chat") {
                                val title = prompt.replace("\n", " ").take(36).ifBlank { "New chat" }
                                withContext(Dispatchers.IO) { database.chatDao().updateSessionTitle(activeId, title) }
                                val index = sessions.indexOfFirst { it.id == activeId }
                                if (index >= 0) sessions[index] = activeSession.copy(title = title)
                            }
                            val historyContext = messages.dropLast(1).takeLast(10).joinToString("\n") { message ->
                                val speaker = if (message.role == "user") "User" else "RIDER AI"
                                "$speaker: " + message.content.take(1_600)
                            }.takeLast(12_000)
                            val contextualPrompt = if (historyContext.isBlank()) prompt else
                                "Previous conversation in this chat:\n$historyContext\n\nCurrent user message:\n$prompt"
                            val answer = LocalAiEngine.generate(context, contextualPrompt) { chunk -> streamingText += chunk }
                            val assistant = ChatMessageEntity(
                                role = "assistant", content = answer,
                                createdAt = System.currentTimeMillis(), sessionId = activeId
                            )
                            val assistantId = withContext(Dispatchers.IO) { database.chatDao().insert(assistant) }
                            messages.add(assistant.copy(id = assistantId))
                            status = "On-device reply complete."
                        } catch (error: Exception) {
                            status = error.message ?: "The local AI engine could not respond."
                        } finally {
                            streamingText = ""
                            busy = false
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = input.isNotBlank() && !busy && !importing && sessionId != null
        ) { Text(if (busy) "Generating…" else "Send message") }
    }

    if (savedPickerOpen) {
        AlertDialog(
            onDismissRequest = { savedPickerOpen = false },
            title = { Text("Insert saved work into chat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (savedItems.isEmpty()) Text("No saved documents, drafts or notes yet.")
                    savedItems.forEach { item ->
                        androidx.compose.material3.TextButton(
                            onClick = {
                                val excerpt = item.content.take(12_000) + if (item.content.length > 12_000) "\n\n[Saved item excerpt truncated]" else ""
                                input = if (input.isBlank()) excerpt else input + "\n\n" + excerpt
                                savedPickerOpen = false
                            }
                        ) { Text(item.title, maxLines = 2) }
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { savedPickerOpen = false }) { Text("Close") }
            }
        )
    }

    if (historyOpen) {
        AlertDialog(
            onDismissRequest = { historyOpen = false },
            title = { Text("Chat history") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (sessions.isEmpty()) Text("No saved chats yet.")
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
                                        if (next != null) sessionId = next.id
                                        else {
                                            val fresh = ChatSessionEntity(UUID.randomUUID().toString(), "New chat", System.currentTimeMillis())
                                            withContext(Dispatchers.IO) { database.chatDao().insertSession(fresh) }
                                            sessions.add(fresh)
                                            sessionId = fresh.id
                                        }
                                    }
                                    if (sessions.isEmpty()) historyOpen = false
                                }
                            }) { Text("Delete") }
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
        Column(Modifier.padding(12.dp)) {
            Text(if (isUser) "YOU" else "RIDER AI", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(message.content, style = MaterialTheme.typography.bodyMedium)
            androidx.compose.material3.TextButton(onClick = { clipboard.setText(AnnotatedString(message.content)) }) { Text("Copy") }
        }
    }
}
