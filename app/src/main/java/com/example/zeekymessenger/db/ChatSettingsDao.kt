package com.example.zeekymessenger.db

import androidx.room.*

@Dao
interface ChatSettingsDao {
    @Query("SELECT * FROM chat_settings WHERE threadId = :threadId")
    suspend fun getSettings(threadId: Long): ChatSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: ChatSettings)
}
