package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ProjectDraftEntity::class], version = 1, exportSchema = false)
abstract class CutFlowDatabase : RoomDatabase() {
    abstract fun projectDraftDao(): ProjectDraftDao

    companion object {
        @Volatile
        private var instance: CutFlowDatabase? = null

        fun getInstance(context: Context): CutFlowDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CutFlowDatabase::class.java,
                    "cutflow_drafts.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
