package com.linearsms.data.telephony

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import java.util.concurrent.ConcurrentHashMap

data class ContactDetails(
    val name: String?,
    val photoUri: String?
)

object ContactHelper {

    // Fast in-memory cache to prevent blocking IPC binder calls during UI rendering
    private val contactCache = ConcurrentHashMap<String, ContactDetails>()

    fun getCachedContactName(phoneNumber: String?): String? {
        if (phoneNumber.isNullOrBlank()) return null
        return contactCache[phoneNumber]?.name
    }

    fun getContactDetails(context: Context, phoneNumber: String?): ContactDetails {
        if (phoneNumber.isNullOrBlank()) return ContactDetails(null, null)

        val trimmed = phoneNumber.trim()

        // Fast path: check memory cache
        contactCache[trimmed]?.let { return it }

        // If sender contains letters (TRAI header e.g. "VM-HDFCBK") or shortcode, skip Contacts query
        if (trimmed.any { it.isLetter() } || (trimmed.length in 3..6 && trimmed.all { it.isDigit() })) {
            val empty = ContactDetails(null, null)
            contactCache[trimmed] = empty
            return empty
        }

        val details = runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(trimmed)
            )
            val projection = arrayOf(
                ContactsContract.PhoneLookup.DISPLAY_NAME,
                ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI
            )

            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                    val photoIndex = cursor.getColumnIndex(ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI)
                    val name = if (nameIndex != -1) cursor.getString(nameIndex) else null
                    val photo = if (photoIndex != -1) cursor.getString(photoIndex) else null
                    ContactDetails(name, photo)
                } else null
            }
        }.getOrNull() ?: ContactDetails(null, null)

        contactCache[trimmed] = details
        return details
    }

    fun getContactName(context: Context, phoneNumber: String?): String? {
        return getContactDetails(context, phoneNumber).name
    }

    fun getContactPhotoUri(context: Context, phoneNumber: String?): String? {
        return getContactDetails(context, phoneNumber).photoUri
    }

    fun isSavedContact(context: Context, phoneNumber: String?): Boolean {
        return !getContactName(context, phoneNumber).isNullOrBlank()
    }
}
