package com.linearsms.data.telephony

import android.content.Context
import android.provider.Telephony
import com.linearsms.data.classification.CategoryClassifier
import com.linearsms.data.filter.FilterEngine
import com.linearsms.data.local.LinearSmsDatabase
import com.linearsms.data.local.entity.SmsMessageEntity
import com.linearsms.data.otp.OtpExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

class TelephonySyncManager(private val context: Context) {

    private val db = LinearSmsDatabase.getInstance(context)
    private val smsDao = db.smsDao()
    private val filterRuleDao = db.filterRuleDao()

    suspend fun syncFromTelephony(): Int = withContext(Dispatchers.IO) {
        // Prevent concurrent sync jobs from colliding and locking SQLite
        if (!syncMutex.tryLock()) {
            return@withContext 0
        }

        try {
            val latestImportedDate = smsDao.getLatestImportedDate()
            val activeRules = filterRuleDao.getActiveRules()
            val categoryOverrides = db.categoryDao().getAllOverridesSync().associate { it.senderAddress to it.categoryId }

            val contentResolver = context.contentResolver
            val uri = Telephony.Sms.CONTENT_URI
            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.THREAD_ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.READ,
                Telephony.Sms.TYPE
            )

            val selection = if (latestImportedDate != null && latestImportedDate > 0) {
                "${Telephony.Sms.DATE} >= ?"
            } else {
                null
            }

            val selectionArgs = if (latestImportedDate != null && latestImportedDate > 0) {
                arrayOf((latestImportedDate - 10000L).coerceAtLeast(0L).toString())
            } else {
                null
            }

            val existingIds = smsDao.getAllImportedTelephonyIds().toHashSet()

            val newEntities = mutableListOf<SmsMessageEntity>()
            var insertedCount = 0

            runCatching {
                contentResolver.query(
                    uri,
                    projection,
                    selection,
                    selectionArgs,
                    "${Telephony.Sms.DATE} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
                    val threadIdCol = cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
                    val addressCol = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                    val bodyCol = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                    val dateCol = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                    val readCol = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)
                    val typeCol = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)

                    while (cursor.moveToNext()) {
                        val telephonyId = cursor.getLong(idCol)
                        if (existingIds.contains(telephonyId)) {
                            continue
                        }

                        val rawThreadId = cursor.getLong(threadIdCol)
                        val rawAddress = cursor.getString(addressCol) ?: "Unknown"
                        val body = cursor.getString(bodyCol) ?: ""
                        val date = cursor.getLong(dateCol)
                        val isRead = cursor.getInt(readCol) == 1
                        val isSent = cursor.getInt(typeCol) == Telephony.Sms.MESSAGE_TYPE_SENT

                        // Check if this message was already cached by receivers (e.g. without telephonyId)
                        val existing = smsDao.findExistingMessage(
                            address = rawAddress,
                            body = body,
                            minDate = date - 5000L,
                            maxDate = date + 5000L
                        )
                        if (existing != null) {
                            if (existing.telephonyId == null || existing.telephonyId != telephonyId) {
                                smsDao.updateTelephonyId(existing.id, telephonyId)
                                existingIds.add(telephonyId)
                            }
                            continue
                        }

                        // Ensure threadId is positive non-zero so group-by never bundles distinct senders
                        val threadId = if (rawThreadId > 0) rawThreadId else {
                            val positiveHash = (rawAddress.hashCode().toLong() and 0x7FFFFFFF_FFFFFFFFL)
                            if (positiveHash <= 0L) 1L else positiveHash
                        }

                        val category = categoryOverrides[rawAddress.trim()] ?: CategoryClassifier.classify(context, rawAddress)
                        val filterResult = FilterEngine.evaluate(rawAddress, body, activeRules)
                        val contactName = ContactHelper.getContactName(context, rawAddress)
                        val extractedOtp = OtpExtractor.extract(body)

                        val entity = SmsMessageEntity(
                            telephonyId = telephonyId,
                            threadId = threadId,
                            address = rawAddress,
                            contactName = contactName,
                            body = body,
                            date = date,
                            isRead = isRead,
                            isSent = isSent,
                            category = category,
                            isArchived = filterResult.isMatched,
                            matchedRuleId = filterResult.matchedRule?.id,
                            extractedOtp = extractedOtp
                        )

                        existingIds.add(telephonyId)
                        newEntities.add(entity)

                        if (newEntities.size >= 100) {
                            smsDao.insertMessages(newEntities)
                            insertedCount += newEntities.size
                            newEntities.clear()
                        }
                    }
                }
            }

            if (newEntities.isNotEmpty()) {
                smsDao.insertMessages(newEntities)
                insertedCount += newEntities.size
                newEntities.clear()
            }

            return@withContext insertedCount
        } finally {
            syncMutex.unlock()
        }
    }

    companion object {
        private val syncMutex = Mutex()
    }
}
