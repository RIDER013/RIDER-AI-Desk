package com.rider.aidesk

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkspaceNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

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
            if (workspace == "Task Extractor") composeRule.onNodeWithText(workspace).performScrollTo().performClick()
            else composeRule.onNodeWithText(workspace).performClick()
            if (workspace == "Local AI Models") {
                composeRule.onNodeWithText(marker).performScrollTo().assertIsDisplayed()
            } else {
                composeRule.onNodeWithText(marker).assertIsDisplayed()
            }
            composeRule.onNodeWithText("‹  Back to Desk").performClick()
            composeRule.onNodeWithText("RIDER AI Desk").assertIsDisplayed()
        }
    }
    @Test
    fun addedOcrAudioAndTaskFeaturesAreVisible() {
        composeRule.onNodeWithText("Document AI").performClick()
        composeRule.onNodeWithText("Extract text from image (OCR)").assertIsDisplayed()
        composeRule.onNodeWithText("Devanagari").assertIsDisplayed()
        composeRule.onNodeWithText("‹  Back to Desk").performClick()

        composeRule.onNodeWithText("Voice Notes").performClick()
        composeRule.onNodeWithText("Import audio file to transcribe").assertIsDisplayed()
        composeRule.onNodeWithText("Extract tasks from transcript").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("‹  Back to Desk").performClick()

        composeRule.onNodeWithText("Task Extractor").performScrollTo().performClick()
        composeRule.onNodeWithText("Extract tasks").assertIsDisplayed()
        composeRule.onNodeWithText("‹  Back to Desk").performClick()
    }

    @Test
    fun plannedWorkspaceControlsAreVisible() {
        composeRule.onNodeWithText("Writing Studio").performClick()
        composeRule.onNodeWithText("Draft a message").assertIsDisplayed()
        composeRule.onNodeWithText("Output language").assertIsDisplayed()
        composeRule.onNodeWithText("Marathi").assertIsDisplayed()
        composeRule.onNodeWithText("‹  Back to Desk").performClick()

        composeRule.onNodeWithText("Voice Notes").performClick()
        composeRule.onNodeWithText("Start speech input").assertIsDisplayed()
        composeRule.onNodeWithText("Summarize transcript").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("‹  Back to Desk").performClick()

        composeRule.onNodeWithText("Translator").performClick()
        composeRule.onNodeWithText("Auto-detect").assertIsDisplayed()
        composeRule.onNodeWithText("Enter text to translate").assertIsDisplayed()
        composeRule.onNodeWithText("‹  Back to Desk").performClick()

        composeRule.onNodeWithText("Local AI Models").performClick()
        composeRule.onNodeWithText("Download model").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Import another .litertlm model").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Test active model compatibility").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("‹  Back to Desk").performClick()

        composeRule.onNodeWithText("AI Chat").performClick()
        composeRule.onNodeWithText("New chat").assertIsDisplayed()
        composeRule.onNodeWithText("History").performClick()
        composeRule.onNodeWithText("Chat history").assertIsDisplayed()
        composeRule.onNodeWithText("Close").performClick()
        composeRule.onNodeWithText("‹  Back to Desk").performClick()
    }

}
