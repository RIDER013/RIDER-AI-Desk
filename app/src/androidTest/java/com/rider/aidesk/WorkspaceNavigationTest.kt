package com.rider.aidesk

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkspaceNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun openWorkspace(name: String) {
        composeRule.onNodeWithTag("dashboard_workspaces")
            .performScrollToNode(hasText(name))
        composeRule.onNodeWithText(name).assertIsDisplayed().performClick()
    }

    private fun assertWorkspaceText(text: String) {
        composeRule.onNodeWithText(text).performScrollTo().assertIsDisplayed()
    }

    private fun backToDashboard() {
        composeRule.onNodeWithText("‹  Back to Desk").performClick()
        composeRule.onNodeWithText("RIDER AI Desk").assertIsDisplayed()
    }

    @Test
    fun everyWorkspaceOpensAndReturnsToDashboard() {
        composeRule.onNodeWithText("RIDER AI Desk").assertIsDisplayed()

        val workspaces = listOf(
            "AI Chat" to "Send message",
            "Document AI" to "Import PDF / TXT",
            "Writing Studio" to "Output language",
            "Voice Notes" to "Start speech input",
            "Translator" to "Enter text to translate",
            "Local AI Models" to "Quick setup",
            "Saved Items" to "No saved items yet.",
            "Task Extractor" to "Source text"
        )

        workspaces.forEach { (workspace, marker) ->
            openWorkspace(workspace)
            assertWorkspaceText(marker)
            backToDashboard()
        }
    }

    @Test
    fun addedOcrAudioAndTaskFeaturesAreVisible() {
        openWorkspace("Document AI")
        assertWorkspaceText("Extract text from image (OCR)")
        assertWorkspaceText("Devanagari")
        backToDashboard()

        openWorkspace("Voice Notes")
        assertWorkspaceText("Import audio file to transcribe")
        assertWorkspaceText("Extract tasks from transcript")
        backToDashboard()

        openWorkspace("Task Extractor")
        assertWorkspaceText("Extract tasks")
        assertWorkspaceText("Source text")
        backToDashboard()
    }

    @Test
    fun plannedWorkspaceControlsAreVisible() {
        openWorkspace("Writing Studio")
        assertWorkspaceText("Draft a message")
        assertWorkspaceText("Output language")
        assertWorkspaceText("Marathi")
        backToDashboard()

        openWorkspace("Voice Notes")
        assertWorkspaceText("Start speech input")
        assertWorkspaceText("Summarize transcript")
        backToDashboard()

        openWorkspace("Translator")
        assertWorkspaceText("Auto-detect")
        assertWorkspaceText("Enter text to translate")
        backToDashboard()

        openWorkspace("Local AI Models")
        assertWorkspaceText("Download model")
        assertWorkspaceText("Import another .litertlm model")
        assertWorkspaceText("Test active model compatibility")
        backToDashboard()

        openWorkspace("AI Chat")
        assertWorkspaceText("New chat")
        composeRule.onNodeWithText("History").performScrollTo().performClick()
        assertWorkspaceText("Chat history")
        composeRule.onNodeWithText("Close").performClick()
        backToDashboard()
    }
}
