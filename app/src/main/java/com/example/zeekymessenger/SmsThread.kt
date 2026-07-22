package com.example.zeekymessenger

data class SmsThread(
    val threadId: Long,
    val address: String,      
    val body: String,         
    val date: Long,           
    var contactName: String? = null,
    var photoUri: String? = null,
    var isZeekyEnabled: Boolean = false,
    var isRead: Boolean = true
)
