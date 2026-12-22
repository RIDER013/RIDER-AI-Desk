package com.rider.aidesk.data.saved

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface SavedItemDao {
    @Insert
    suspend fun insert(item: SavedItemEntity): Long

    @Query("SELECT * FROM saved_items ORDER BY createdAt DESC")
    suspend fun getAll(): List<SavedItemEntity>

    @Query("SELECT * FROM saved_items WHERE type = :type ORDER BY createdAt DESC")
    suspend fun getByType(type: String): List<SavedItemEntity>

    @Query("DELETE FROM saved_items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM saved_items WHERE type = :type")
    suspend fun deleteByType(type: String)

    @Query("DELETE FROM saved_items")
    suspend fun clear()
}
