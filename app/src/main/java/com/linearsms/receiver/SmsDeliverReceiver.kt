package com.linearsms.receiver

import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.linearsms.data.classification.CategoryClassifier
import com.linearsms.data.filter.FilterEngine
import com.linearsms.data.local.LinearSmsDatabase
import com.linearsms.data.local.entity.SmsMessageEntity
import com.linearsms.data.otp.OtpExtractor
import com.linearsms.data.telephony.ContactHelper
import com.linearsms.notification.SmsNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsDeliverReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val senderAddress = messages[0].displayOriginatingAddress ?: "Unknown"
                val messageBody = buildString {
                    for (sms in messages) {
                        append(sms.displayMessageBody)
                    }
                }
                val timestamp = messages[0].timestampMillis

                val db = LinearSmsDatabase.getInstance(context)
                val activeRules = db.filterRuleDao().getActiveRules()

                // 1. Evaluate filter rules
                val filterResult = FilterEngine.evaluate(senderAddress, messageBody, activeRules)
                val isArchived = filterResult.isMatched

                // 2. Classify category (with sender override support)
                val overrideCategory = db.categoryDao().getOverrideForAddress(senderAddress.trim())
                val category = overrideCategory ?: CategoryClassifier.classify(context, senderAddress)
                val contactName = ContactHelper.getContactName(context, senderAddress)
                val extractedOtp = OtpExtractor.extract(messageBody)

                // 3. Write incoming SMS into system Telephony provider
                var telephonyId: Long? = null
                var threadId: Long = 0L

                runCatching {
                    val values = ContentValues().apply {
                        put(Telephony.Sms.ADDRESS, senderAddress)
                        put(Telephony.Sms.BODY, messageBody)
                        put(Telephony.Sms.DATE, timestamp)
                        put(Telephony.Sms.READ, 0)
                        put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_INBOX)
                    }
                    val uri = context.contentResolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values)
                    uri?.lastPathSegment?.toLongOrNull()?.let { telephonyId = it }
                    threadId = Telephony.Threads.getOrCreateThreadId(context, senderAddress)
                }

                if (threadId <= 0L) {
                    val positiveHash = (senderAddress.hashCode().toLong() and 0x7FFFFFFF_FFFFFFFFL)
                    threadId = if (positiveHash <= 0L) 1L else positiveHash
                }

                // 4. Cache in Room DB (with duplicate check)
                val existing = db.smsDao().findExistingMessage(
                    address = senderAddress,
                    body = messageBody,
                    minDate = timestamp - 5000L,
                    maxDate = timestamp + 5000L
                )
                if (existing != null) {
                    if (telephonyId != null && existing.telephonyId != telephonyId) {
                        db.smsDao().updateTelephonyId(existing.id, telephonyId)
                    }
                } else {
                    val entity = SmsMessageEntity(
                        telephonyId = telephonyId,
                        threadId = threadId,
                        address = senderAddress,
                        contactName = contactName,
                        body = messageBody,
                        date = timestamp,
                        isRead = false,
                        isSent = false,
                        category = category,
                        isArchived = isArchived,
                        matchedRuleId = filterResult.matchedRule?.id,
                        extractedOtp = extractedOtp
                    )
                    db.smsDao().insertMessage(entity)
                }

                // 5. Pre-notification rule evaluation:
                // If isArchived == false, dispatch local notification; otherwise suppress silently.
                if (!isArchived) {
                    val notificationManager = SmsNotificationManager(context)
                    val notificationId = (timestamp % Int.MAX_VALUE).toInt()
                    val displayName = contactName ?: senderAddress
                    notificationManager.showSmsNotification(
                        notificationId = notificationId,
                        threadId = threadId,
                        senderAddress = senderAddress,
                        senderDisplayName = displayName,
                        body = messageBody,
                        otpCode = extractedOtp
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
