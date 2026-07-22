package com.example.zeekymessenger.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ChatSettings::class], version = 1)
abstract class ZeekyDatabase : RoomDatabase() {
    abstract fun chatSettingsDao(): ChatSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: ZeekyDatabase? = null

        fun getDatabase(context: Context): ZeekyDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ZeekyDatabase::class.java,
                    "zeeky_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
