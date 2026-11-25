package com.linearsms.receiver

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.linearsms.data.local.LinearSmsDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)

        when (intent.action) {
            ACTION_COPY_OTP -> {
                val otp = intent.getStringExtra(EXTRA_OTP)
                if (!otp.isNullOrBlank()) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("SMS OTP", otp)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "OTP $otp copied to clipboard", Toast.LENGTH_SHORT).show()
                }
                if (notificationId != -1) {
                    notificationManager.cancel(notificationId)
                }
            }

            ACTION_MARK_AS_READ -> {
                val threadId = intent.getLongExtra(EXTRA_THREAD_ID, -1L)
                if (threadId != -1L) {
                    CoroutineScope(Dispatchers.IO).launch {
                        val db = LinearSmsDatabase.getInstance(context)
                        db.smsDao().markThreadAsRead(threadId)
                    }
                }
                if (notificationId != -1) {
                    notificationManager.cancel(notificationId)
                }
            }
        }
    }

    companion object {
        const val ACTION_COPY_OTP = "com.linearsms.ACTION_COPY_OTP"
        const val ACTION_MARK_AS_READ = "com.linearsms.ACTION_MARK_AS_READ"
        const val EXTRA_OTP = "extra_otp"
        const val EXTRA_THREAD_ID = "extra_thread_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
