package com.example.zeekymessenger.im

import android.content.Context

object ZeekyUserManager {

    // A mock directory of users who have "Zeeky Messenger" installed.
    // In a real app, this would be a Firestore lookup or a cached local database.
    private val zeekyEnabledUsers = mutableSetOf<String>()

    fun isUserZeekyEnabled(phoneNumber: String): Boolean {
        // Clean the number for consistent lookup
        val cleanNumber = phoneNumber.replace(Regex("[^0-9+]"), "")
        return zeekyEnabledUsers.contains(cleanNumber)
    }

    fun registerZeekyUser(phoneNumber: String) {
        val cleanNumber = phoneNumber.replace(Regex("[^0-9+]"), "")
        zeekyEnabledUsers.add(cleanNumber)
    }
    
    // Seed some mock users for testing the Hybrid Router
    init {
        registerZeekyUser("+1234567890")
        registerZeekyUser("5555") // Emulator sender often shows as short codes
    }
}
