package com.example.zeekymessenger.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsManager
import android.widget.Toast

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val phoneNumber = intent.getStringExtra("phone_number")
        val message = intent.getStringExtra("message")

        if (phoneNumber != null && message != null) {
            try {
                val smsManager = context.getSystemService(SmsManager::class.java)
                smsManager.sendTextMessage(phoneNumber, null, message, null, null)
                // In a real app, you would also insert this into the SMS provider
                // for history, but that requires being the default SMS app.
            } catch (e: Exception) {
                Toast.makeText(context, "Scheduled SMS failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
