package com.linearsms.data.repository

import android.content.Context
import com.linearsms.data.classification.CategoryClassifier
import com.linearsms.data.filter.FilterEngine
import com.linearsms.data.local.LinearSmsDatabase
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.local.entity.SmsMessageEntity
import com.linearsms.data.model.ConversationSummary
import com.linearsms.data.model.SmsCategory
import com.linearsms.data.otp.OtpAutoDeleteManager
import com.linearsms.data.otp.OtpExtractor
import com.linearsms.data.telephony.ContactHelper
import com.linearsms.data.telephony.SimCardInfo
import com.linearsms.data.telephony.SimManager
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
    private val simManager = SimManager(context)
    private val otpAutoDeleteManager = OtpAutoDeleteManager(context)

    suspend fun syncMessages(): Int {
        val count = syncManager.syncFromTelephony()
        runCatching {
            val activeRules = filterRuleDao.getActiveRules()
            for (rule in activeRules) {
                applyRuleRetroactively(rule)
            }
        }
        return count
    }

    suspend fun getMessageCount(): Int = db.smsDao().getMessageCount()

    fun getConversationsByCategory(category: SmsCategory): Flow<List<ConversationSummary>> {
        return smsDao.getActiveConversationsByCategory(category).map { entities ->
            mapToSummaries(entities)
        }
    }

    fun getAllConversations(): Flow<List<ConversationSummary>> {
        return smsDao.getAllConversations().map { entities ->
            mapToSummaries(entities)
        }
    }

    fun getConversationsByRule(ruleId: Long): Flow<List<ConversationSummary>> {
        return smsDao.getConversationsByMatchedRule(ruleId).map { entities ->
            mapToSummaries(entities)
        }
    }

    private fun mapToSummaries(entities: List<SmsMessageEntity>): List<ConversationSummary> {
        return entities.map { entity ->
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

    suspend fun sendMessage(address: String, body: String, subscriptionId: Int? = null): Result<Long> {
        return smsSender.sendSms(address, body, subscriptionId)
    }

    // SIM management
    fun getAvailableSims(): List<SimCardInfo> = simManager.getAvailableSims()
    fun getPreferredSimForAddress(address: String): Int? = simManager.getPreferredSimForAddress(address)
    fun setPreferredSimForAddress(address: String, subscriptionId: Int) = simManager.setPreferredSimForAddress(address, subscriptionId)
    fun getGlobalDefaultSimSubId(): Int? = simManager.getGlobalDefaultSimSubId()
    fun setGlobalDefaultSimSubId(subId: Int?) = simManager.setGlobalDefaultSimSubId(subId)

    // Rules
    fun getAllFilterRules(): Flow<List<FilterRuleEntity>> = filterRuleDao.getAllRules()

    suspend fun getAllFilterRulesList(): List<FilterRuleEntity> = filterRuleDao.getAllRulesList()

    suspend fun getActiveFilterRules(): List<FilterRuleEntity> = filterRuleDao.getActiveRules()

    suspend fun generateNextRuleName(): String {
        val rules = filterRuleDao.getAllRulesList()
        val regex = Regex("^Silent Rule (\\d+)$", RegexOption.IGNORE_CASE)
        var maxNum = 0
        for (r in rules) {
            val match = regex.find(r.name.trim())
            if (match != null) {
                val num = match.groupValues[1].toIntOrNull() ?: 0
                if (num > maxNum) maxNum = num
            }
        }
        return "Silent Rule ${maxNum + 1}"
    }

    suspend fun addFilterRule(rule: FilterRuleEntity): Long {
        val ruleId = filterRuleDao.insertRule(rule)
        applyRuleRetroactively(rule.copy(id = ruleId))
        return ruleId
    }

    suspend fun addFilterRules(rules: List<FilterRuleEntity>): List<Long> {
        val ruleIds = filterRuleDao.insertRules(rules)
        for ((index, id) in ruleIds.withIndex()) {
            if (index < rules.size) {
                applyRuleRetroactively(rules[index].copy(id = id))
            }
        }
        return ruleIds
    }

    suspend fun applyRuleRetroactively(rule: FilterRuleEntity) {
        val sender = rule.senderPattern?.trim()
        val keyword = rule.keywordPattern?.trim()
        when (rule.ruleType) {
            com.linearsms.data.model.RuleType.KEYWORD_ONLY -> if (!keyword.isNullOrBlank()) {
                smsDao.tagAndArchiveByKeyword(rule.id, keyword)
            }
            com.linearsms.data.model.RuleType.SENDER_ONLY -> if (!sender.isNullOrBlank()) {
                smsDao.tagAndArchiveBySender(rule.id, sender)
            }
            com.linearsms.data.model.RuleType.SENDER_AND_KEYWORD -> if (!sender.isNullOrBlank() && !keyword.isNullOrBlank()) {
                smsDao.tagAndArchiveBySenderAndKeyword(rule.id, sender, keyword)
            }
        }
    }

    suspend fun deleteFilterRule(ruleId: Long) = filterRuleDao.deleteRuleById(ruleId)

    suspend fun toggleFilterRule(ruleId: Long, isEnabled: Boolean) = filterRuleDao.toggleRule(ruleId, isEnabled)

    // OTP Auto-Delete
    fun isOtpAutoDeleteEnabled(): Boolean = otpAutoDeleteManager.isAutoDeleteEnabled()
    fun setOtpAutoDeleteEnabled(enabled: Boolean) = otpAutoDeleteManager.setAutoDeleteEnabled(enabled)
    fun getOtpAutoDeleteHours(): Int = otpAutoDeleteManager.getAutoDeleteHours()
    fun setOtpAutoDeleteHours(hours: Int) = otpAutoDeleteManager.setAutoDeleteHours(hours)
    suspend fun cleanupExpiredOtps(): Int = otpAutoDeleteManager.cleanupExpiredOtps()
}
