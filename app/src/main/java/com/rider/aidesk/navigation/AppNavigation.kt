package com.rider.aidesk

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rider.aidesk.ui.chat.ChatWorkspaceScreen
import com.rider.aidesk.ui.document.DocumentAiScreen
import com.rider.aidesk.ui.models.LocalModelManagerScreen
import com.rider.aidesk.ui.writing.WritingStudioScreen
import com.rider.aidesk.ui.voice.VoiceNotesScreen
import com.rider.aidesk.ui.translator.TranslatorScreen
import com.rider.aidesk.ui.saved.SavedItemsScreen
import com.rider.aidesk.ui.tasks.TaskExtractionScreen

private data class DeskTool(val title: String, val subtitle: String, val symbol: String, val detail: String)

private val deskTools = listOf(
    DeskTool("AI Chat", "Ask, explore and think", "✦", "Chat privately with your on-device AI assistant."),
    DeskTool("Document AI", "Understand your files", "▤", "Import PDF or text documents, create summaries and ask questions about their content."),
    DeskTool("Writing Studio", "Write with more clarity", "✎", "Create and improve emails, messages, notes and other everyday writing."),
    DeskTool("Voice Notes", "Capture spoken ideas", "◉", "Turn speech into organized notes and concise summaries."),
    DeskTool("Translator", "Translate your text", "文", "Translate text between supported languages with local processing where available."),
    DeskTool("Local AI Models", "Manage on-device AI", "⬡", "Check device compatibility and manage supported local AI models."),
    DeskTool("Saved Items", "Your saved work in one place", "▣", "Open, copy and delete saved drafts, voice notes and translations."),
    DeskTool("Task Extractor", "Turn text into clear action items", "☑", "Extract tasks, owners and due dates from notes or pasted text using your local AI model.")
)

@Composable
fun AiDeskApp() {
    var selectedTool by rememberSaveable { mutableStateOf<String?>(null) }
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val tool = deskTools.firstOrNull { it.title == selectedTool }
        if (tool == null) Dashboard(onToolSelected = { selectedTool = it })
        else ToolWorkspace(tool = tool, onBack = { selectedTool = null })
    }
}

@Composable
private fun Dashboard(onToolSelected: (String) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize().testTag("dashboard_workspaces"), contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)) {
                Text("RIDER AI Desk", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(5.dp))
                Text("Your private AI productivity workspace", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(18.dp))
                Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(20.dp)).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("One desk. Many ways to create.", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.height(4.dp))
                        Text("Choose a workspace to get started.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text("✦", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(10.dp))
                Text("WORKSPACES", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(deskTools) { tool ->
            Card(modifier = Modifier.fillMaxWidth().testTag("workspace_card_${tool.title}").clickable { onToolSelected(tool.title) }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 17.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(46.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Text(tool.symbol, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(tool.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(3.dp))
                        Text(tool.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Text("Privacy-first by design • RIDER", modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ToolWorkspace(tool: DeskTool, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp)) { Text("‹  Back to Desk") }
        Spacer(Modifier.height(12.dp))
        Text(tool.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        if (tool.title == "Document AI") {
            DocumentAiScreen(modifier = Modifier.weight(1f).fillMaxWidth())
        } else if (tool.title == "AI Chat") {
            ChatWorkspaceScreen(modifier = Modifier.weight(1f).fillMaxWidth())
        } else if (tool.title == "Local AI Models") {
            LocalModelManagerScreen()
        } else if (tool.title == "Writing Studio") {
            WritingStudioScreen(modifier = Modifier.weight(1f).fillMaxWidth())
        } else if (tool.title == "Voice Notes") {
            VoiceNotesScreen(modifier = Modifier.weight(1f).fillMaxWidth())
        } else if (tool.title == "Translator") {
            TranslatorScreen(modifier = Modifier.weight(1f).fillMaxWidth())
        } else if (tool.title == "Saved Items") {
            SavedItemsScreen(modifier = Modifier.weight(1f).fillMaxWidth())
        } else if (tool.title == "Task Extractor") {
            TaskExtractionScreen(modifier = Modifier.weight(1f).fillMaxWidth())
        } else {
            Text(tool.detail, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(24.dp))
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Workspace foundation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("The screen and navigation are ready. The working tool and its local AI integration will be added in the next development phases.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
