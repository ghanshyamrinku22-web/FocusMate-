package com.focusmate.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.focusmate.app.data.local.dao.BlockedAppDao
import com.focusmate.app.data.local.dao.FocusSessionDao
import com.focusmate.app.data.local.dao.StudyTaskDao
import com.focusmate.app.data.local.entity.BlockedAppEntity
import com.focusmate.app.data.local.entity.FocusSessionEntity
import com.focusmate.app.data.local.entity.StudyTaskEntity

@Database(
    entities = [
        StudyTaskEntity::class,
        FocusSessionEntity::class,
        BlockedAppEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FocusMateDatabase : RoomDatabase() {
    abstract fun studyTaskDao(): StudyTaskDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun blockedAppDao(): BlockedAppDao

    companion object {
        @Volatile
        private var INSTANCE: FocusMateDatabase? = null

        fun getInstance(context: Context): FocusMateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FocusMateDatabase::class.java,
                    "focusmate_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
