package com.linearsms.data.repository

import android.content.Context
import com.linearsms.data.classification.CategoryClassifier
import com.linearsms.data.filter.FilterEngine
import com.linearsms.data.local.LinearSmsDatabase
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.local.entity.SmsMessageEntity
import com.linearsms.data.model.ConversationSummary
import com.linearsms.data.model.SmsCategory
import com.linearsms.data.otp.OtpExtractor
import com.linearsms.data.telephony.ContactHelper
import com.linearsms.data.telephony.SmsSender
import com.linearsms.data.telephony.TelephonySyncManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SmsRepository(private val context: Context) {

    private val db = LinearSmsDatabase.getInstance(context)
    private val smsDao = db.smsDao()
    private val filterRuleDao = db.filterRuleDao()
    private val syncManager = TelephonySyncManager(context)
    private val smsSender = SmsSender(context)

    suspend fun syncMessages() = syncManager.syncFromTelephony()

    suspend fun getMessageCount(): Int = db.smsDao().getMessageCount()

    fun getConversationsByCategory(category: SmsCategory): Flow<List<ConversationSummary>> {
        return smsDao.getActiveConversationsByCategory(category).map { entities ->
            entities.map { entity ->
                val contactName = entity.contactName ?: ContactHelper.getCachedContactName(entity.address) ?: entity.address
                ConversationSummary(
                    threadId = entity.threadId,
                    senderAddress = entity.address,
                    senderDisplayName = contactName,
                    snippet = entity.body,
                    timestamp = entity.date,
                    unreadCount = if (entity.isRead) 0 else 1,
                    category = entity.category,
                    isArchived = entity.isArchived,
                    containsOtp = !entity.extractedOtp.isNullOrBlank(),
                    extractedOtp = entity.extractedOtp
                )
            }
        }
    }

    fun getArchivedConversations(): Flow<List<ConversationSummary>> {
        return smsDao.getArchivedConversations().map { entities ->
            entities.map { entity ->
                val contactName = entity.contactName ?: ContactHelper.getCachedContactName(entity.address) ?: entity.address
                ConversationSummary(
                    threadId = entity.threadId,
                    senderAddress = entity.address,
                    senderDisplayName = contactName,
                    snippet = entity.body,
                    timestamp = entity.date,
                    unreadCount = if (entity.isRead) 0 else 1,
                    category = entity.category,
                    isArchived = true,
                    containsOtp = !entity.extractedOtp.isNullOrBlank(),
                    extractedOtp = entity.extractedOtp
                )
            }
        }
    }

    fun getMessagesByThread(threadId: Long): Flow<List<SmsMessageEntity>> {
        return smsDao.getMessagesByThread(threadId)
    }

    suspend fun markThreadAsRead(threadId: Long) {
        smsDao.markThreadAsRead(threadId)
    }

    suspend fun setThreadArchived(threadId: Long, isArchived: Boolean) {
        smsDao.setThreadArchived(threadId, isArchived)
    }

    suspend fun deleteThread(threadId: Long) {
        smsDao.deleteThread(threadId)
    }

    suspend fun sendMessage(address: String, body: String): Result<Long> {
        return smsSender.sendSms(address, body)
    }

    // Rules
    fun getAllFilterRules(): Flow<List<FilterRuleEntity>> = filterRuleDao.getAllRules()

    suspend fun addFilterRule(rule: FilterRuleEntity): Long = filterRuleDao.insertRule(rule)

    suspend fun deleteFilterRule(ruleId: Long) = filterRuleDao.deleteRuleById(ruleId)

    suspend fun toggleFilterRule(ruleId: Long, isEnabled: Boolean) = filterRuleDao.toggleRule(ruleId, isEnabled)
}
