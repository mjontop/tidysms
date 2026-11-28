package com.linearsms.data.telephony

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import java.util.concurrent.ConcurrentHashMap

data class ContactDetails(
    val name: String?,
    val photoUri: String?
)

data class DeviceContact(
    val id: String,
    val name: String,
    val number: String,
    val photoUri: String? = null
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

    fun getAllContacts(context: Context): List<DeviceContact> {
        val contacts = mutableListOf<DeviceContact>()
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI
        )
        val sortOrder = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC"

        runCatching {
            context.contentResolver.query(uri, projection, null, null, sortOrder)?.use { cursor ->
                val idIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)

                val seen = mutableSetOf<String>()
                while (cursor.moveToNext()) {
                    val id = if (idIndex != -1) cursor.getString(idIndex) ?: "" else ""
                    val rawName = if (nameIndex != -1) cursor.getString(nameIndex) else null
                    val rawNumber = if (numberIndex != -1) cursor.getString(numberIndex) else null
                    val photo = if (photoIndex != -1) cursor.getString(photoIndex) else null

                    if (!rawNumber.isNullOrBlank()) {
                        val trimmedNumber = rawNumber.trim()
                        val normalizedNumber = trimmedNumber.replace(Regex("[^0-9+]"), "")
                        val displayName = rawName?.trim()?.ifBlank { null } ?: trimmedNumber
                        val dedupeKey = "$displayName|$normalizedNumber"

                        if (seen.add(dedupeKey)) {
                            // Seed cache
                            contactCache[trimmedNumber] = ContactDetails(displayName, photo)
                            if (normalizedNumber.isNotBlank()) {
                                contactCache[normalizedNumber] = ContactDetails(displayName, photo)
                            }

                            contacts.add(
                                DeviceContact(
                                    id = id,
                                    name = displayName,
                                    number = trimmedNumber,
                                    photoUri = photo
                                )
                            )
                        }
                    }
                }
            }
        }
        return contacts
    }
}
