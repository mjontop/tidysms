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
    private fun getSmsManager(subscriptionId: Int?): SmsManager {
        val targetSubId = if (subscriptionId != null && subscriptionId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            subscriptionId
        } else {
            runCatching {
                SubscriptionManager.getDefaultSmsSubscriptionId()
            }.getOrDefault(SubscriptionManager.INVALID_SUBSCRIPTION_ID)
        }

        return runCatching {
            if (targetSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java).createForSubscriptionId(targetSubId)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    SmsManager.getSmsManagerForSubscriptionId(targetSubId)
                } else {
                    SmsManager.getDefault()
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(SmsManager::class.java)
                } else {
                    SmsManager.getDefault()
                }
            }
        }.getOrElse {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                SmsManager.getDefault()
            }
        }
    }

    suspend fun sendSms(
        destinationAddress: String,
        text: String,
        subscriptionId: Int? = null
    ): Result<Long> = withContext(Dispatchers.IO) {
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
                val positiveHash = (cleanedAddress.hashCode().toLong() and 0x7FFFFFFF_FFFFFFFFL)
                threadId = if (positiveHash <= 0L) 1L else positiveHash
            }

            val overrideCategory = db.categoryDao().getOverrideForAddress(cleanedAddress)
            val category = overrideCategory ?: CategoryClassifier.classify(context, cleanedAddress)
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
            // Note: FLAG_MUTABLE was introduced in API 31 (Android 12). On Android 10/11, PendingIntents
            // are mutable by default and passing FLAG_MUTABLE can throw IllegalArgumentException.
            val mutableFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }

            val sentIntent = Intent(context, SmsStatusReceiver::class.java).apply {
                action = SmsStatusReceiver.ACTION_SMS_SENT
                putExtra(SmsStatusReceiver.EXTRA_MESSAGE_ID, messageId)
            }
            val sentPendingIntent = PendingIntent.getBroadcast(
                context,
                messageId.toInt(),
                sentIntent,
                mutableFlags
            )

            val deliveryIntent = Intent(context, SmsStatusReceiver::class.java).apply {
                action = SmsStatusReceiver.ACTION_SMS_DELIVERED
                putExtra(SmsStatusReceiver.EXTRA_MESSAGE_ID, messageId)
            }
            val deliveryPendingIntent = PendingIntent.getBroadcast(
                context,
                (messageId + 500000).toInt(),
                deliveryIntent,
                mutableFlags
            )

            // 4. Dispatch through cellular modem via target SIM SmsManager
            val smsManager = getSmsManager(subscriptionId)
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

            Log.i("LinearSMS", "Dispatched SMS to $cleanedAddress via subId=$subscriptionId (messageId=$messageId, parts=${parts.size})")
            messageId
        }
    }
}
