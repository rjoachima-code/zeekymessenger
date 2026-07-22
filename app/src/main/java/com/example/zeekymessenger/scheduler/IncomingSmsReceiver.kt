package com.example.zeekymessenger.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.example.zeekymessenger.NotificationHelper

class IncomingSmsReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_SMS_RECEIVED = "com.example.zeekymessenger.ACTION_SMS_RECEIVED"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            for (sms in messages) {
                val sender = sms.displayOriginatingAddress ?: "Unknown"
                val body = sms.displayMessageBody ?: ""
                NotificationHelper.showNotification(context, sender, body)
            }
            
            val localIntent = Intent(ACTION_SMS_RECEIVED)
            LocalBroadcastManager.getInstance(context).sendBroadcast(localIntent)
        }
    }
}
