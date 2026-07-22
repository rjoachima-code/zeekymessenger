package com.example.zeekymessenger.scheduler

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.example.zeekymessenger.NotificationHelper

class SmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_DELIVER_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            for (sms in messages) {
                val sender = sms.displayOriginatingAddress ?: "Unknown"
                val body = sms.displayMessageBody ?: ""
                NotificationHelper.showNotification(context, sender, body)
            }
            
            // Notify active UI to refresh
            val localIntent = Intent(IncomingSmsReceiver.ACTION_SMS_RECEIVED)
            LocalBroadcastManager.getInstance(context).sendBroadcast(localIntent)
        }
    }
}
