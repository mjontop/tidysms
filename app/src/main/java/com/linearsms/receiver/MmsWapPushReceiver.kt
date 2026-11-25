package com.linearsms.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/**
 * Required broadcast receiver to qualify as default SMS app on Android.
 * Handles incoming WAP PUSH / MMS broadcasts.
 */
class MmsWapPushReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) {
            // MMS delivery handling if needed
        }
    }
}
