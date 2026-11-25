package com.linearsms.data.otp

import android.content.Context
import android.provider.Telephony
import com.linearsms.data.local.LinearSmsDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OtpAutoDeleteManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("otp_delete_prefs", Context.MODE_PRIVATE)
    private val db = LinearSmsDatabase.getInstance(context)
    private val smsDao = db.smsDao()

    companion object {
        private const val KEY_ENABLED = "auto_delete_otp_enabled"
        private const val KEY_HOURS = "auto_delete_otp_hours"
        const val DEFAULT_HOURS = 5
        const val MAX_HOURS = 1000
        const val MIN_HOURS = 1
    }

    fun isAutoDeleteEnabled(): Boolean {
        return prefs.getBoolean(KEY_ENABLED, true)
    }

    fun setAutoDeleteEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getAutoDeleteHours(): Int {
        val hours = prefs.getInt(KEY_HOURS, DEFAULT_HOURS)
        return hours.coerceIn(MIN_HOURS, MAX_HOURS)
    }

    fun setAutoDeleteHours(hours: Int) {
        val safeHours = hours.coerceIn(MIN_HOURS, MAX_HOURS)
        prefs.edit().putInt(KEY_HOURS, safeHours).apply()
    }

    suspend fun cleanupExpiredOtps(): Int = withContext(Dispatchers.IO) {
        if (!isAutoDeleteEnabled()) return@withContext 0

        val hours = getAutoDeleteHours()
        val cutoffTimestamp = System.currentTimeMillis() - (hours * 3600 * 1000L)

        runCatching {
            // 1. Fetch expired messages from Room DB to get their telephonyIds
            val expired = smsDao.getExpiredOtpMessages(cutoffTimestamp)
            if (expired.isEmpty()) return@withContext 0

            // 2. Delete from Android Telephony Provider (if permission allows)
            val resolver = context.contentResolver
            for (msg in expired) {
                msg.telephonyId?.let { telId ->
                    runCatching {
                        resolver.delete(
                            Telephony.Sms.CONTENT_URI,
                            "${Telephony.Sms._ID} = ?",
                            arrayOf(telId.toString())
                        )
                    }
                }
            }

            // 3. Delete from Room DB
            val deletedCount = smsDao.deleteExpiredOtpMessages(cutoffTimestamp)
            deletedCount
        }.getOrDefault(0)
    }
}
