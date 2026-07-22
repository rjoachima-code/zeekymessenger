package com.example.zeekymessenger.viewmodel

import android.app.Application
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.zeekymessenger.SmsMessage
import com.example.zeekymessenger.db.ChatSettings
import com.example.zeekymessenger.db.ZeekyDatabase
import com.example.zeekymessenger.im.EncryptionEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChatViewModel(application: Application) : AndroidViewModel(application) {

    private val _messages = MutableStateFlow<List<SmsMessage>>(emptyList())
    val messages: StateFlow<List<SmsMessage>> = _messages

    private val _chatSettings = MutableStateFlow<ChatSettings?>(null)
    val chatSettings: StateFlow<ChatSettings?> = _chatSettings

    private var threadId: Long = -1
    private var isZeekyMode: Boolean = false
    private var messageOffset = 0
    private val PAGE_SIZE = 50
    private var isLoading = false

    fun init(threadId: Long, isZeeky: Boolean) {
        this.threadId = threadId
        this.isZeekyMode = isZeeky
        loadChatSettings()
        loadMessages()
    }

    private fun loadChatSettings() {
        if (threadId == -1L) return
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) {
                ZeekyDatabase.getDatabase(getApplication()).chatSettingsDao().getSettings(threadId)
            }
            _chatSettings.value = settings
        }
    }

    fun loadMessages() {
        if (threadId == -1L || isLoading) return
        messageOffset = 0
        viewModelScope.launch {
            isLoading = true
            val newMessages = withContext(Dispatchers.IO) {
                fetchMessagesBatch(0)
            }
            _messages.value = newMessages.reversed()
            isLoading = false
            markAsRead()
        }
    }

    fun loadMoreMessages() {
        if (threadId == -1L || isLoading) return
        viewModelScope.launch {
            isLoading = true
            messageOffset += PAGE_SIZE
            val olderMessages = withContext(Dispatchers.IO) {
                fetchMessagesBatch(messageOffset)
            }
            if (olderMessages.isNotEmpty()) {
                _messages.value = olderMessages.reversed() + _messages.value
            }
            isLoading = false
        }
    }

    private fun fetchMessagesBatch(offset: Int): List<SmsMessage> {
        val uri: Uri = Telephony.Sms.CONTENT_URI
        val selection = "${Telephony.Sms.THREAD_ID} = ?"
        val selectionArgs = arrayOf(threadId.toString())
        val sortOrder = "${Telephony.Sms.DATE} DESC LIMIT $PAGE_SIZE OFFSET $offset"

        val batch = mutableListOf<SmsMessage>()
        try {
            val cursor: Cursor? = getApplication<Application>().contentResolver.query(
                uri, null, selection, selectionArgs, sortOrder
            )

            cursor?.use {
                val idIndex = it.getColumnIndexOrThrow(Telephony.Sms._ID)
                val bodyIndex = it.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIndex = it.getColumnIndexOrThrow(Telephony.Sms.DATE)
                val typeIndex = it.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                val readIndex = it.getColumnIndexOrThrow(Telephony.Sms.READ)

                while (it.moveToNext()) {
                    val id = it.getLong(idIndex)
                    var body = it.getString(bodyIndex) ?: ""
                    val date = it.getLong(dateIndex)
                    val type = it.getInt(typeIndex)
                    val read = it.getInt(readIndex)
                    
                    val isSent = type == Telephony.Sms.MESSAGE_TYPE_SENT
                    
                    if (isZeekyMode && body.length > 20 && !body.contains(" ")) {
                        body = EncryptionEngine.decrypt(body)
                    }

                    batch.add(SmsMessage(id, body, date, isSent, isRead = read == 1, isIM = isZeekyMode))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return batch
    }

    private fun markAsRead() {
        if (threadId == -1L) return
        viewModelScope.launch(Dispatchers.IO) {
            val values = ContentValues().apply {
                put(Telephony.Sms.READ, 1)
            }
            val selection = "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.READ} = 0"
            val selectionArgs = arrayOf(threadId.toString())
            getApplication<Application>().contentResolver.update(
                Telephony.Sms.Inbox.CONTENT_URI, values, selection, selectionArgs
            )
        }
    }

    fun saveChatSettings(color: Int) {
        if (threadId == -1L) return
        viewModelScope.launch {
            val settings = ChatSettings(
                threadId = threadId,
                bubbleColorSent = color,
                bubbleColorReceived = 0xFFE5E7EB.toInt(),
                fontFamily = "modern"
            )
            withContext(Dispatchers.IO) {
                ZeekyDatabase.getDatabase(getApplication()).chatSettingsDao().saveSettings(settings)
            }
            _chatSettings.value = settings
        }
    }

    fun deleteMessage(msgId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val uri = Uri.withAppendedPath(Telephony.Sms.CONTENT_URI, msgId.toString())
            getApplication<Application>().contentResolver.delete(uri, null, null)
            withContext(Dispatchers.Main) {
                _messages.value = _messages.value.filter { it.id != msgId }
            }
        }
    }
}
