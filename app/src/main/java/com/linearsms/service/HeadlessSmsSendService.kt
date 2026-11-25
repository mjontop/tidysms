package com.linearsms.service

import android.app.Service
import android.content.Intent
import android.net.Uri
import android.os.IBinder
import android.telephony.TelephonyManager
import com.linearsms.data.telephony.SmsSender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Service to handle quick replies from incoming calls (Respond via Message).
 * Required component to qualify as Android Default SMS Handler.
 */
class HeadlessSmsSendService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == TelephonyManager.ACTION_RESPOND_VIA_MESSAGE) {
            val extras = intent.extras
            val message = extras?.getString(Intent.EXTRA_TEXT)
            val uri: Uri? = intent.data
            val recipient = uri?.schemeSpecificPart

            if (!recipient.isNullOrBlank() && !message.isNullOrBlank()) {
                val smsSender = SmsSender(applicationContext)
                CoroutineScope(Dispatchers.IO).launch {
                    smsSender.sendSms(recipient, message)
                    stopSelf(startId)
                }
                return START_NOT_STICKY
            }
        }

        stopSelf(startId)
        return START_NOT_STICKY
    }
}
