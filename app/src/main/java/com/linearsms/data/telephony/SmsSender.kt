package com.linearsms.data.telephony

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import com.linearsms.data.classification.CategoryClassifier
import com.linearsms.data.local.LinearSmsDatabase
import com.linearsms.data.local.entity.SmsMessageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmsSender(private val context: Context) {

    private val db = LinearSmsDatabase.getInstance(context)
    private val smsDao = db.smsDao()

    @Suppress("DEPRECATION")
    private fun getSmsManager(): SmsManager {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            SmsManager.getDefault()
        }
    }

    suspend fun sendSms(destinationAddress: String, text: String): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val smsManager = getSmsManager()
            val parts = smsManager.divideMessage(text)

            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(destinationAddress, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(destinationAddress, null, text, null, null)
            }

            val timestamp = System.currentTimeMillis()
            var threadId = 0L

            // Write to system telephony provider
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, destinationAddress)
                put(Telephony.Sms.BODY, text)
                put(Telephony.Sms.DATE, timestamp)
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
            }

            var telephonyId: Long? = null
            runCatching {
                val uri = context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
                uri?.lastPathSegment?.toLongOrNull()?.let { telephonyId = it }
                threadId = Telephony.Threads.getOrCreateThreadId(context, destinationAddress)
            }

            if (threadId == 0L) {
                threadId = destinationAddress.hashCode().toLong()
            }

            val category = CategoryClassifier.classify(context, destinationAddress)
            val contactName = ContactHelper.getContactName(context, destinationAddress)

            val entity = SmsMessageEntity(
                telephonyId = telephonyId,
                threadId = threadId,
                address = destinationAddress,
                contactName = contactName,
                body = text,
                date = timestamp,
                isRead = true,
                isSent = true,
                category = category,
                isArchived = false
            )

            smsDao.insertMessage(entity)
        }
    }
}
