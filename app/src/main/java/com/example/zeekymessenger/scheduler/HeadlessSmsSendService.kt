package com.example.zeekymessenger.scheduler

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Mandatory service for default SMS apps to handle "Respond via message" from Dialer.
 */
class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Logic for quick response could go here.
        return START_NOT_STICKY
    }
}
