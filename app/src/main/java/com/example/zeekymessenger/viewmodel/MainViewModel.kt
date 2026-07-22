package com.example.zeekymessenger.viewmodel

import android.app.Application
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.zeekymessenger.ContactHelper
import com.example.zeekymessenger.SmsThread
import com.example.zeekymessenger.im.ZeekyUserManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val _threads = MutableStateFlow<List<SmsThread>>(emptyList())
    val threads: StateFlow<List<SmsThread>> = _threads

    private val _filteredThreads = MutableStateFlow<List<SmsThread>>(emptyList())
    val filteredThreads: StateFlow<List<SmsThread>> = _filteredThreads

    private var currentQuery: String? = null
    private var currentFilterChipId: Int = -1

    fun loadSmsThreads() {
        viewModelScope.launch {
            val loadedThreads = withContext(Dispatchers.IO) {
                querySmsThreads()
            }
            _threads.value = loadedThreads
            applyFilters(currentQuery, currentFilterChipId)
        }
    }

    private fun querySmsThreads(): List<SmsThread> {
        val threadsList = mutableListOf<SmsThread>()
        val uri: Uri = Telephony.Sms.CONTENT_URI
        val projection = arrayOf(
            Telephony.Sms.THREAD_ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.READ
        )

        try {
            val context = getApplication<Application>()
            val cursor: Cursor? = context.contentResolver.query(
                uri, projection, null, null, Telephony.Sms.DATE + " DESC"
            )

            cursor?.use {
                val threadIdIndex = it.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
                val addressIndex = it.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                val bodyIndex = it.getColumnIndexOrThrow(Telephony.Sms.BODY)
                val dateIndex = it.getColumnIndexOrThrow(Telephony.Sms.DATE)
                val readIndex = it.getColumnIndexOrThrow(Telephony.Sms.READ)

                val seenThreads = mutableSetOf<Long>()

                while (it.moveToNext()) {
                    val threadId = it.getLong(threadIdIndex)
                    if (!seenThreads.contains(threadId)) {
                        val address = it.getString(addressIndex) ?: "Unknown"
                        val body = it.getString(bodyIndex) ?: ""
                        val date = it.getLong(dateIndex)
                        val read = it.getInt(readIndex) == 1

                        val smsThread = SmsThread(threadId, address, body, date)
                        smsThread.isRead = read
                        
                        val contactInfo = ContactHelper.resolveContact(context, address)
                        smsThread.contactName = contactInfo.name
                        smsThread.photoUri = contactInfo.photoUri
                        
                        smsThread.isZeekyEnabled = ZeekyUserManager.isUserZeekyEnabled(address)

                        threadsList.add(smsThread)
                        seenThreads.add(threadId)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return threadsList
    }

    fun applyFilters(query: String?, chipId: Int) {
        currentQuery = query
        currentFilterChipId = chipId

        _filteredThreads.value = _threads.value.filter { thread ->
            val matchesSearch = query.isNullOrBlank() || 
                thread.address.contains(query, ignoreCase = true) || 
                (thread.contactName?.contains(query, ignoreCase = true) ?: false) ||
                thread.body.contains(query, ignoreCase = true)
            
            val matchesChip = true // Simplified for now
            
            matchesSearch && matchesChip
        }
    }
}
