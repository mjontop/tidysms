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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class SmsRepository(private val context: Context) {

    private val db = LinearSmsDatabase.getInstance(context)
    private val smsDao = db.smsDao()
    private val filterRuleDao = db.filterRuleDao()
    private val syncManager = TelephonySyncManager(context)
    private val smsSender = SmsSender(context)
    private val simManager = SimManager(context)
    private val otpAutoDeleteManager = OtpAutoDeleteManager(context)

    private val pinnedPrefs = context.getSharedPreferences("pinned_threads_prefs", Context.MODE_PRIVATE)
    private val _pinnedThreadIds = MutableStateFlow(loadPinnedThreadIds())
    val pinnedThreadIds: StateFlow<Set<Long>> = _pinnedThreadIds.asStateFlow()

    private fun loadPinnedThreadIds(): Set<Long> {
        val raw = pinnedPrefs.getStringSet("pinned_thread_ids", emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun getPinnedThreadIds(): Set<Long> = _pinnedThreadIds.value

    fun setPinnedThreads(threadIds: Collection<Long>, pin: Boolean) {
        val current = _pinnedThreadIds.value.toMutableSet()
        if (pin) {
            current.addAll(threadIds)
        } else {
            current.removeAll(threadIds.toSet())
        }
        pinnedPrefs.edit().putStringSet("pinned_thread_ids", current.map { it.toString() }.toSet()).apply()
        _pinnedThreadIds.value = current
    }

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
        return combine(smsDao.getActiveConversationsByCategory(category), _pinnedThreadIds) { entities, pinned ->
            mapToSummaries(entities, pinned)
        }
    }

    fun getAllConversations(): Flow<List<ConversationSummary>> {
        return combine(smsDao.getAllConversations(), _pinnedThreadIds) { entities, pinned ->
            mapToSummaries(entities, pinned)
        }
    }

    fun getConversationsByRule(ruleId: Long): Flow<List<ConversationSummary>> {
        return combine(smsDao.getConversationsByMatchedRule(ruleId), _pinnedThreadIds) { entities, pinned ->
            mapToSummaries(entities, pinned)
        }
    }

    private fun mapToSummaries(
        entities: List<SmsMessageEntity>,
        pinnedSet: Set<Long> = getPinnedThreadIds(),
        defaultIsArchived: Boolean? = null
    ): List<ConversationSummary> {
        return entities.map { entity ->
            val contactDetails = ContactHelper.getContactDetails(context, entity.address)
            val contactName = entity.contactName ?: contactDetails.name ?: entity.address
            val isPinned = pinnedSet.contains(entity.threadId)
            ConversationSummary(
                threadId = entity.threadId,
                senderAddress = entity.address,
                senderDisplayName = contactName,
                snippet = entity.body,
                timestamp = entity.date,
                unreadCount = if (entity.isRead) 0 else 1,
                category = entity.category,
                isArchived = defaultIsArchived ?: entity.isArchived,
                containsOtp = !entity.extractedOtp.isNullOrBlank(),
                extractedOtp = entity.extractedOtp,
                photoUri = contactDetails.photoUri,
                isPinned = isPinned
            )
        }.sortedWith(compareByDescending<ConversationSummary> { it.isPinned }.thenByDescending { it.timestamp })
    }

    fun getArchivedConversations(): Flow<List<ConversationSummary>> {
        return combine(smsDao.getArchivedConversations(), _pinnedThreadIds) { entities, pinned ->
            mapToSummaries(entities, pinned, defaultIsArchived = true)
        }
    }

    fun getMessagesByThread(threadId: Long): Flow<List<SmsMessageEntity>> {
        return smsDao.getMessagesByThread(threadId)
    }

    suspend fun markThreadAsRead(threadId: Long) {
        smsDao.markThreadAsRead(threadId)
    }

    suspend fun markThreadsAsRead(threadIds: List<Long>) {
        if (threadIds.isNotEmpty()) {
            smsDao.markThreadsAsRead(threadIds)
        }
    }

    suspend fun setThreadArchived(threadId: Long, isArchived: Boolean) {
        smsDao.setThreadArchived(threadId, isArchived)
    }

    suspend fun archiveThreads(threadIds: List<Long>, isArchived: Boolean) {
        if (threadIds.isNotEmpty()) {
            smsDao.setThreadsArchived(threadIds, isArchived)
        }
    }

    suspend fun deleteThread(threadId: Long) {
        smsDao.deleteThread(threadId)
        setPinnedThreads(listOf(threadId), false)
    }

    suspend fun deleteThreads(threadIds: List<Long>) {
        if (threadIds.isNotEmpty()) {
            smsDao.deleteThreads(threadIds)
            setPinnedThreads(threadIds, false)
        }
    }

    suspend fun silenceSenders(senders: List<String>) {
        for (sender in senders.distinct()) {
            val rule = FilterRuleEntity(
                name = "Silence ${sender.take(12)}",
                senderPattern = sender,
                ruleType = com.linearsms.data.model.RuleType.SENDER_ONLY,
                isEnabled = true
            )
            addFilterRule(rule)
        }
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
