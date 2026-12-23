package com.rider.aidesk.ui.saved

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.rider.aidesk.data.chat.ChatDatabase
import com.rider.aidesk.data.saved.SavedItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun SavedItemsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val database = remember { ChatDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val savedItems = remember { mutableStateListOf<SavedItemEntity>() }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    var status by remember { mutableStateOf("Your saved chat replies, OCR text, imported documents, document results, drafts, voice notes, translations and extracted tasks appear here.") }

    fun refresh() {
        scope.launch {
            val items = withContext(Dispatchers.IO) { database.savedItemDao().getAll() }
            savedItems.clear()
            savedItems.addAll(items)
        }
    }

    LaunchedEffect(Unit) { refresh() }

    Column(modifier = modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Saved Items", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (savedItems.isEmpty()) {
            Text("No saved items yet.", modifier = Modifier.padding(vertical = 20.dp), style = MaterialTheme.typography.bodyMedium)
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(savedItems, key = { it.id }) { item ->
                    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(item.type.replaceFirstChar { it.uppercase() } + " • " + DateFormat.getDateTimeInstance().format(Date(item.createdAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (selectedId == item.id) item.content else item.content.take(180) + if (item.content.length > 180) "…" else "", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.clickable { selectedId = if (selectedId == item.id) null else item.id })
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { selectedId = if (selectedId == item.id) null else item.id }) { Text(if (selectedId == item.id) "Show less" else "Open") }
                                TextButton(onClick = { clipboard.setText(AnnotatedString(item.content)); status = "Copied to clipboard." }) { Text("Copy") }
                                TextButton(onClick = {
                                    scope.launch {
                                        withContext(Dispatchers.IO) { database.savedItemDao().delete(item.id) }
                                        savedItems.remove(item)
                                        if (selectedId == item.id) selectedId = null
                                        status = "Item deleted."
                                    }
                                }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
            OutlinedButton(onClick = {
                scope.launch {
                    withContext(Dispatchers.IO) { database.savedItemDao().clear() }
                    savedItems.clear()
                    selectedId = null
                    status = "All saved items deleted."
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Delete all saved items") }
        }
    }
}
