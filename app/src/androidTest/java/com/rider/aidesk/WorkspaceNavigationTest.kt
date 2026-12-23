package com.rider.aidesk

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
            "Saved Items" to "No saved items yet."
        )

        workspaces.forEach { (workspace, marker) ->
            composeRule.onNodeWithText(workspace).performClick()
            composeRule.onNodeWithText(marker).assertIsDisplayed()
            composeRule.onNodeWithText("‹  Back to Desk").performClick()
            composeRule.onNodeWithText("RIDER AI Desk").assertIsDisplayed()
        }
    }
}
