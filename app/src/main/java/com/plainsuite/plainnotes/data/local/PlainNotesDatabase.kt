package com.plainsuite.plainnotes.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.plainsuite.plainnotes.data.local.dao.FolderDao
import com.plainsuite.plainnotes.data.local.dao.NoteDao
import com.plainsuite.plainnotes.data.local.dao.ReminderDao
import com.plainsuite.plainnotes.data.local.dao.TaskDao
import com.plainsuite.plainnotes.data.local.entity.FolderEntity
import com.plainsuite.plainnotes.data.local.entity.NoteEntity
import com.plainsuite.plainnotes.data.local.entity.ReminderEntity
import com.plainsuite.plainnotes.data.local.entity.TaskEntity

@Database(
    entities = [
        TaskEntity::class,
        FolderEntity::class,
        NoteEntity::class,
        ReminderEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class PlainNotesDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun folderDao(): FolderDao
    abstract fun noteDao(): NoteDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        @Volatile
        private var INSTANCE: PlainNotesDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): PlainNotesDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlainNotesDatabase::class.java,
                    "plain_notes.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
