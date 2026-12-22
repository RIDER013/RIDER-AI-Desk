package com.rider.aidesk.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ChatMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AiDeskDatabase : RoomDatabase() {
    abstract fun chatMessageDao(): ChatMessageDao
}
