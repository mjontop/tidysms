package com.linearsms.receiver

import android.content.BroadcastReceiver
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

/**
 * Fallback receiver for SMS_RECEIVED broadcasts when LinearSMS is not yet the default SMS app.
 * Allows the user to still receive messages and see them in the app on Android 10/11+.
 */
class SmsReceivedFallbackReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        // If LinearSMS is default, SmsDeliverReceiver handles this message with high priority
        val isDefaultSms = Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
        if (isDefaultSms) return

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

                val filterResult = FilterEngine.evaluate(senderAddress, messageBody, activeRules)
                val isArchived = filterResult.isMatched

                val overrideCategory = db.categoryDao().getOverrideForAddress(senderAddress.trim())
                val category = overrideCategory ?: CategoryClassifier.classify(context, senderAddress)
                val contactName = ContactHelper.getContactName(context, senderAddress)
                val extractedOtp = OtpExtractor.extract(messageBody)

                val threadId = senderAddress.hashCode().toLong()

                val entity = SmsMessageEntity(
                    telephonyId = null,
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

                if (!isArchived) {
                    val notificationManager = SmsNotificationManager(context)
                    val notificationId = (timestamp % Int.MAX_VALUE).toInt()
                    val displayName = contactName ?: senderAddress
                    notificationManager.showSmsNotification(
                        notificationId = notificationId,
                        threadId = threadId,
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
