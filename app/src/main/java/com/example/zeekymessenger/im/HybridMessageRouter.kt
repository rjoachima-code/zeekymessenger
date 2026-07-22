package com.example.zeekymessenger.im

import android.content.Context
import android.telephony.SmsManager
import android.widget.Toast

class HybridMessageRouter(private val context: Context) {

    fun sendMessage(recipient: String, messageBody: String, onComplete: (Boolean, Boolean) -> Unit) {
        if (ZeekyUserManager.isUserZeekyEnabled(recipient)) {
            // ZEKY IM MODE
            val encryptedPayload = EncryptionEngine.encrypt(messageBody)
            
            // Simulation: In a real app, this would push to Firestore
            Toast.makeText(context, "Sent encrypted Zeeky IM!", Toast.LENGTH_SHORT).show()
            
            // onComplete parameters: (Success, IsIM)
            onComplete(true, true)
        } else {
            // STANDARD SMS MODE
            try {
                val smsManager = context.getSystemService(SmsManager::class.java)
                smsManager.sendTextMessage(recipient, null, messageBody, null, null)
                onComplete(true, false)
            } catch (e: Exception) {
                onComplete(false, false)
            }
        }
    }
}
