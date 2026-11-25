package com.linearsms.data.telephony

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import java.util.concurrent.ConcurrentHashMap

object ContactHelper {

    // Fast in-memory cache to prevent blocking IPC binder calls during UI rendering
    private val contactCache = ConcurrentHashMap<String, String>()

    fun getCachedContactName(phoneNumber: String?): String? {
        if (phoneNumber.isNullOrBlank()) return null
        return contactCache[phoneNumber]
    }

    fun getContactName(context: Context, phoneNumber: String?): String? {
        if (phoneNumber.isNullOrBlank()) return null

        val trimmed = phoneNumber.trim()

        // Fast path: check memory cache
        contactCache[trimmed]?.let { return if (it.isEmpty()) null else it }

        // If sender contains letters (TRAI header e.g. "VM-HDFCBK") or shortcode, skip Contacts query
        if (trimmed.any { it.isLetter() } || (trimmed.length in 3..6 && trimmed.all { it.isDigit() })) {
            contactCache[trimmed] = ""
            return null
        }

        val name = runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(trimmed)
            )
            val projection = arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME)

            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                    if (nameIndex != -1) cursor.getString(nameIndex) else null
                } else null
            }
        }.getOrNull()

        // Cache result (store empty string if null to mark as checked)
        contactCache[trimmed] = name ?: ""
        return name
    }

    fun isSavedContact(context: Context, phoneNumber: String?): Boolean {
        return !getContactName(context, phoneNumber).isNullOrBlank()
    }
}
