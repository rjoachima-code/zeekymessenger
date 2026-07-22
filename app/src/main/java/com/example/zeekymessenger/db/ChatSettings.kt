package com.example.zeekymessenger.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_settings")
data class ChatSettings(
    @PrimaryKey val threadId: Long,
    val bubbleColorSent: Int? = null,
    val bubbleColorReceived: Int? = null,
    val fontFamily: String? = null,
    val backgroundUri: String? = null
)
