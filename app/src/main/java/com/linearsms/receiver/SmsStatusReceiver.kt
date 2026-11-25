package com.linearsms.receiver

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.linearsms.data.local.LinearSmsDatabase
import com.linearsms.data.model.MessageStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsStatusReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val messageId = intent.getLongExtra(EXTRA_MESSAGE_ID, -1L)
        if (messageId == -1L) return

        val db = LinearSmsDatabase.getInstance(context)

        when (intent.action) {
            ACTION_SMS_SENT -> {
                val isSentOk = (resultCode == Activity.RESULT_OK)
                val status = if (isSentOk) MessageStatus.SENT else MessageStatus.FAILED
                if (!isSentOk) {
                    Log.e("LinearSMS", "SMS send failure: resultCode=$resultCode for messageId=$messageId")
                }
                CoroutineScope(Dispatchers.IO).launch {
                    db.smsDao().updateMessageStatus(messageId, status)
                }
            }

            ACTION_SMS_DELIVERED -> {
                val isDelivered = (resultCode == Activity.RESULT_OK)
                if (isDelivered) {
                    CoroutineScope(Dispatchers.IO).launch {
                        db.smsDao().updateMessageStatus(messageId, MessageStatus.DELIVERED)
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_SMS_SENT = "com.linearsms.ACTION_SMS_SENT"
        const val ACTION_SMS_DELIVERED = "com.linearsms.ACTION_SMS_DELIVERED"
        const val EXTRA_MESSAGE_ID = "extra_message_id"
    }
}
