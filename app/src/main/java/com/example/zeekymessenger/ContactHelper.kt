package com.example.zeekymessenger

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

object ContactHelper {

    private val contactCache = mutableMapOf<String, ContactInfo>()

    data class ContactInfo(val name: String?, val photoUri: String?)

    fun resolveContact(context: Context, address: String): ContactInfo {
        if (contactCache.containsKey(address)) {
            return contactCache[address]!!
        }

        var name: String? = null
        var photoUri: String? = null

        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(address)
        )
        
        val projection = arrayOf(
            ContactsContract.PhoneLookup.DISPLAY_NAME,
            ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI
        )

        try {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    name = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.PhoneLookup.DISPLAY_NAME))
                    photoUri = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI))
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val info = ContactInfo(name, photoUri)
        contactCache[address] = info
        return info
    }
}
