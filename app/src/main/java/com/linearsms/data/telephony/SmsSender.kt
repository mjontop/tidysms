package com.linearsms.data.telephony

import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import android.util.Log
import com.linearsms.data.classification.CategoryClassifier
import com.linearsms.data.local.LinearSmsDatabase
import com.linearsms.data.local.entity.SmsMessageEntity
import com.linearsms.data.model.MessageStatus
import com.linearsms.receiver.SmsStatusReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmsSender(private val context: Context) {

    private val db = LinearSmsDatabase.getInstance(context)
    private val smsDao = db.smsDao()

    @Suppress("DEPRECATION")
    private fun getSmsManager(): SmsManager {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val subId = SubscriptionManager.getDefaultSmsSubscriptionId()
                if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                    context.getSystemService(SmsManager::class.java).createForSubscriptionId(subId)
                } else {
                    context.getSystemService(SmsManager::class.java)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                val subId = SmsManager.getDefaultSmsSubscriptionId()
                if (subId != SmsManager.getDefaultSmsSubscriptionId()) {
                    SmsManager.getSmsManagerForSubscriptionId(subId)
                } else {
                    SmsManager.getDefault()
                }
            } else {
                SmsManager.getDefault()
            }
        }.getOrElse {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                SmsManager.getDefault()
            }
        }
    }

    suspend fun sendSms(destinationAddress: String, text: String): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanedAddress = destinationAddress.trim().replace(Regex("[^0-9+]"), "")
            if (cleanedAddress.isBlank()) {
                throw IllegalArgumentException("Invalid destination address: '$destinationAddress'")
            }

            val timestamp = System.currentTimeMillis()
            var threadId = 0L

            // 1. Write to system telephony provider
            val values = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, cleanedAddress)
                put(Telephony.Sms.BODY, text)
                put(Telephony.Sms.DATE, timestamp)
                put(Telephony.Sms.READ, 1)
                put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_SENT)
            }

            var telephonyId: Long? = null
            runCatching {
                val uri = context.contentResolver.insert(Telephony.Sms.Sent.CONTENT_URI, values)
                uri?.lastPathSegment?.toLongOrNull()?.let { telephonyId = it }
                threadId = Telephony.Threads.getOrCreateThreadId(context, cleanedAddress)
            }

            if (threadId <= 0L) {
                threadId = cleanedAddress.hashCode().toLong()
            }

            val category = CategoryClassifier.classify(context, cleanedAddress)
            val contactName = ContactHelper.getContactName(context, cleanedAddress)

            // 2. Insert into Room DB with PENDING status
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
                isArchived = false,
                status = MessageStatus.PENDING
            )
            val messageId = smsDao.insertMessage(entity)

            // 3. Create Sent and Delivery PendingIntents
            val sentIntent = Intent(context, SmsStatusReceiver::class.java).apply {
                action = SmsStatusReceiver.ACTION_SMS_SENT
                putExtra(SmsStatusReceiver.EXTRA_MESSAGE_ID, messageId)
            }
            val sentPendingIntent = PendingIntent.getBroadcast(
                context,
                messageId.toInt(),
                sentIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )

            val deliveryIntent = Intent(context, SmsStatusReceiver::class.java).apply {
                action = SmsStatusReceiver.ACTION_SMS_DELIVERED
                putExtra(SmsStatusReceiver.EXTRA_MESSAGE_ID, messageId)
            }
            val deliveryPendingIntent = PendingIntent.getBroadcast(
                context,
                (messageId + 500000).toInt(),
                deliveryIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )

            // 4. Dispatch through cellular modem via SmsManager
            val smsManager = getSmsManager()
            val parts = smsManager.divideMessage(text)

            if (parts.size > 1) {
                val sentIntents = ArrayList<PendingIntent>()
                val deliveryIntents = ArrayList<PendingIntent>()
                for (i in parts.indices) {
                    sentIntents.add(sentPendingIntent)
                    deliveryIntents.add(deliveryPendingIntent)
                }
                smsManager.sendMultipartTextMessage(cleanedAddress, null, parts, sentIntents, deliveryIntents)
            } else {
                smsManager.sendTextMessage(cleanedAddress, null, text, sentPendingIntent, deliveryPendingIntent)
            }

            Log.i("LinearSMS", "Dispatched SMS to $cleanedAddress (messageId=$messageId, parts=${parts.size})")
            messageId
        }
    }
}
