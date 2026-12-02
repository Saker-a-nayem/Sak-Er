package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        UserProfileEntity::class,
        TaskEntity::class,
        ReminderEntity::class,
        CalendarEventEntity::class,
        NoteEntity::class,
        ProjectEntity::class,
        ResearchReportEntity::class,
        AutomationWorkflowEntity::class,
        AutomationRunEntity::class,
        MemoryEntity::class,
        ActivityLogEntity::class,
        ChatMessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(JarvisTypeConverters::class)
abstract class JarvisDatabase : RoomDatabase() {
    abstract fun jarvisDao(): JarvisDao

    companion object {
        @Volatile
        private var INSTANCE: JarvisDatabase? = null

        fun getInstance(context: Context): JarvisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    JarvisDatabase::class.java,
                    "jarvis_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
