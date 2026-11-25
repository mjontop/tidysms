package com.linearsms

import android.app.Application
import com.linearsms.data.local.LinearSmsDatabase
import com.linearsms.notification.SmsNotificationManager

class LinearSmsApplication : Application() {

    lateinit var database: LinearSmsDatabase
        private set

    lateinit var notificationManager: SmsNotificationManager
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = LinearSmsDatabase.getInstance(this)
        notificationManager = SmsNotificationManager(this)
    }

    companion object {
        lateinit var instance: LinearSmsApplication
            private set
    }
}
