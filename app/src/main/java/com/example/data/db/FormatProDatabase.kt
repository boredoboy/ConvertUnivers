package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ConversionHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FormatProDatabase : RoomDatabase() {
    abstract fun historyDao(): ConversionHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: FormatProDatabase? = null

        fun getInstance(context: Context): FormatProDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FormatProDatabase::class.java,
                    "formatpro_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
