package com.rider.aidesk

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rider.aidesk.ai.LocalModelStore
import com.rider.aidesk.ai.TaskExtractionRepository
import com.rider.aidesk.data.chat.ChatDatabase
import com.rider.aidesk.data.saved.SavedItemEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CoreWorkflowTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun savedItemsSupportInsertFilterAndDelete() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(
            context,
            ChatDatabase::class.java
        ).build()

        try {
            val dao = database.savedItemDao()
            val id = dao.insert(
                SavedItemEntity(
                    type = "draft",
                    title = "Test draft",
                    content = "Locally saved content",
                    createdAt = 100L
                )
            )

            assertTrue(id > 0L)
            val savedDraft = dao.getByType("draft").single()
            assertEquals("Test draft", savedDraft.title)
            assertEquals("Locally saved content", savedDraft.content)
            assertTrue(dao.getByType("translation").isEmpty())

            dao.delete(id)
            assertTrue(dao.getAll().isEmpty())
        } finally {
            database.close()
        }
    }

    @Test
    fun taskExtractionRejectsBlankInputBeforeLoadingModel() = runBlocking {
        val error = runCatching {
            TaskExtractionRepository.extract(context, "  \n  ") { }
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
        assertEquals(
            "Add or import some text before extracting tasks.",
            error?.message
        )
    }

    @Test
    fun modelSelectionRejectsPathTraversalAndMissingFiles() {
        assertFalse(LocalModelStore.select(context, "../outside.litertlm"))
        assertFalse(LocalModelStore.select(context, "missing-test-model.litertlm"))
    }
}
