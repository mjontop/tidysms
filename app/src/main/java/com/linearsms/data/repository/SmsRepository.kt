package com.linearsms.data.repository

import android.content.Context
import com.linearsms.data.classification.CategoryClassifier
import com.linearsms.data.filter.FilterBackupManager
import com.linearsms.data.filter.FilterEngine
import com.linearsms.data.local.LinearSmsDatabase
import com.linearsms.data.local.entity.CustomCategoryEntity
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.local.entity.SenderCategoryOverrideEntity
import com.linearsms.data.local.entity.SmsMessageEntity
import com.linearsms.data.model.ConversationSummary
import com.linearsms.data.otp.OtpAutoDeleteManager
import com.linearsms.data.otp.OtpExtractor
import com.linearsms.data.telephony.ContactHelper
import com.linearsms.data.telephony.SimCardInfo
import com.linearsms.data.telephony.SimManager
import com.linearsms.data.telephony.SmsSender
import com.linearsms.data.telephony.TelephonySyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class SmsRepository(private val context: Context) {

    private val db = LinearSmsDatabase.getInstance(context)
    private val smsDao = db.smsDao()
    private val filterRuleDao = db.filterRuleDao()
    private val categoryDao = db.categoryDao()
    private val syncManager = TelephonySyncManager(context)
    private val smsSender = SmsSender(context)
    private val simManager = SimManager(context)
    private val otpAutoDeleteManager = OtpAutoDeleteManager(context)

    private val pinnedPrefs = context.getSharedPreferences("pinned_threads_prefs", Context.MODE_PRIVATE)
    private val _pinnedThreadIds = MutableStateFlow(loadPinnedThreadIds())
    val pinnedThreadIds: StateFlow<Set<Long>> = _pinnedThreadIds.asStateFlow()

    init {
        CoroutineScope(Dispatchers.IO).launch {
            FilterBackupManager.autoRestoreOrRefresh(context, this@SmsRepository)
        }
    }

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
        ensureDefaultCategories()
        FilterBackupManager.autoRestoreOrRefresh(context, this)
        val count = syncManager.syncFromTelephony()
        runCatching {
            cleanupDuplicateMessages()
            val activeRules = filterRuleDao.getActiveRules()
            for (rule in activeRules) {
                applyRuleRetroactively(rule)
            }
            reclassifyExistingMessages()
        }
        return count
    }

    suspend fun ensureDefaultCategories() {
        categoryDao.insertCategories(
            listOf(
                CustomCategoryEntity("PERSONAL", "Personal", "👤", isBuiltIn = true, createdAt = 1),
                CustomCategoryEntity("BANKING", "Banking", "🏦", isBuiltIn = true, createdAt = 2),
                CustomCategoryEntity("BUSINESS", "Business", "💼", isBuiltIn = true, createdAt = 3)
            )
        )
    }

    suspend fun getMessageCount(): Int = db.smsDao().getMessageCount()

    fun getConversationsByCategory(category: String): Flow<List<ConversationSummary>> {
        return combine(smsDao.getActiveConversationsByCategory(category), _pinnedThreadIds) { entities, pinned ->
            mapToSummaries(entities, pinned)
        }
    }

    fun getConversationsByCategories(categories: List<String>): Flow<List<ConversationSummary>> {
        if (categories.isEmpty()) {
            return kotlinx.coroutines.flow.flowOf(emptyList())
        }
        return combine(smsDao.getActiveConversationsByCategories(categories), _pinnedThreadIds) { entities, pinned ->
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
            mapToSummaries(entities, pinned, defaultIsArchived = true)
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
                isPinned = isPinned,
                isLastMessageSent = entity.isSent,
                lastMessageStatus = entity.status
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

    fun getMessagesForConversation(threadId: Long, address: String): Flow<List<SmsMessageEntity>> {
        return if (threadId != 0L && address.isNotBlank() && !address.equals("unknown", ignoreCase = true)) {
            smsDao.getMessagesByThreadOrAddress(threadId, address)
        } else if (threadId != 0L) {
            smsDao.getMessagesByThread(threadId)
        } else {
            smsDao.getMessagesByAddress(address)
        }
    }

    suspend fun getAddressForThread(threadId: Long): String? = smsDao.getAddressForThreadId(threadId)

    fun getAddressForThreadSync(threadId: Long): String? = smsDao.getAddressForThreadIdSync(threadId)

    suspend fun cleanupDuplicateMessages(): Int {
        smsDao.backfillTelephonyIdsFromDuplicates()
        return smsDao.deleteDuplicateMessages()
    }

    fun getOrCreateThreadId(address: String): Long {
        val cleaned = address.trim().replace(Regex("[^0-9+]"), "")
        var threadId = 0L
        runCatching {
            threadId = android.provider.Telephony.Threads.getOrCreateThreadId(
                context,
                cleaned.ifBlank { address }
            )
        }
        if (threadId <= 0L) {
            val positiveHash = ((cleaned.ifBlank { address }).hashCode().toLong() and 0x7FFFFFFF_FFFFFFFFL)
            threadId = if (positiveHash <= 0L) 1L else positiveHash
        }
        return threadId
    }

    suspend fun sendBroadcastMessage(
        recipients: List<String>,
        body: String,
        subscriptionId: Int? = null
    ): Map<String, Result<Long>> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val results = mutableMapOf<String, Result<Long>>()
        for (recipient in recipients.distinct()) {
            val res = smsSender.sendSms(recipient, body, subscriptionId)
            results[recipient] = res
        }
        results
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

    suspend fun retryMessage(message: SmsMessageEntity, subscriptionId: Int? = null): Result<Long> {
        smsDao.deleteMessage(message.id)
        return smsSender.sendSms(message.address, message.body, subscriptionId)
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
        backupAllConfig()
        return ruleId
    }

    suspend fun addFilterRules(rules: List<FilterRuleEntity>): List<Long> {
        val ruleIds = filterRuleDao.insertRules(rules)
        for ((index, id) in ruleIds.withIndex()) {
            if (index < rules.size) {
                applyRuleRetroactively(rules[index].copy(id = id))
            }
        }
        backupAllConfig()
        return ruleIds
    }

    suspend fun applyRuleByIdRetroactively(ruleId: Long) {
        val rule = filterRuleDao.getRuleById(ruleId) ?: return
        applyRuleRetroactively(rule)
    }

    suspend fun applyRuleRetroactively(rule: FilterRuleEntity) {
        if (!rule.isEnabled) return
        val sender = rule.senderPattern?.trim()
        val keyword = rule.keywordPattern?.trim()

        // 1. Fast SQL pass with smart case-insensitivity and phone suffix matching
        when (rule.ruleType) {
            com.linearsms.data.model.RuleType.KEYWORD_ONLY -> if (!keyword.isNullOrBlank()) {
                smsDao.tagAndArchiveByKeyword(rule.id, keyword)
            }
            com.linearsms.data.model.RuleType.SENDER_ONLY -> if (!sender.isNullOrBlank()) {
                val digits = sender.filter { it.isDigit() }
                val phoneSuffix = if (digits.length >= 10) digits.takeLast(10) else if (digits.length >= 7) digits else null
                smsDao.tagAndArchiveBySenderSmart(rule.id, sender, phoneSuffix)
            }
            com.linearsms.data.model.RuleType.SENDER_AND_KEYWORD -> if (!sender.isNullOrBlank() && !keyword.isNullOrBlank()) {
                val digits = sender.filter { it.isDigit() }
                val phoneSuffix = if (digits.length >= 10) digits.takeLast(10) else if (digits.length >= 7) digits else null
                smsDao.tagAndArchiveBySenderAndKeywordSmart(rule.id, sender, phoneSuffix, keyword)
            }
        }

        // 2. Secondary FilterEngine pass for complex/normalized sender matches
        val untagged = smsDao.getUntaggedMessages()
        val singleRuleList = listOf(rule)
        val matchedIds = mutableListOf<Long>()
        for (msg in untagged) {
            val eval = FilterEngine.evaluate(msg.address, msg.body, singleRuleList)
            if (eval.isMatched) {
                matchedIds.add(msg.id)
            }
        }
        if (matchedIds.isNotEmpty()) {
            smsDao.tagAndArchiveMessageIds(rule.id, matchedIds)
        }
    }

    suspend fun deleteFilterRule(ruleId: Long) {
        smsDao.clearRuleMatch(ruleId)
        filterRuleDao.deleteRuleById(ruleId)
        val activeRules = filterRuleDao.getActiveRules()
        for (r in activeRules) {
            applyRuleRetroactively(r)
        }
        backupAllConfig()
    }

    suspend fun toggleFilterRule(ruleId: Long, isEnabled: Boolean) {
        filterRuleDao.toggleRule(ruleId, isEnabled)
        if (isEnabled) {
            applyRuleByIdRetroactively(ruleId)
        } else {
            smsDao.clearRuleMatch(ruleId)
            val activeRules = filterRuleDao.getActiveRules()
            for (r in activeRules) {
                applyRuleRetroactively(r)
            }
        }
        backupAllConfig()
    }

    suspend fun renameFilterRule(ruleId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotBlank()) {
            filterRuleDao.renameRule(ruleId, trimmed)
            backupAllConfig()
        }
    }

    suspend fun reclassifyExistingMessages() {
        ensureDefaultCategories()
        val overrides = categoryDao.getAllOverridesSync().associate { it.senderAddress to it.categoryId }
        val addresses = smsDao.getAllDistinctAddresses()
        for (addr in addresses) {
            val finalCat = overrides[addr.trim()] ?: CategoryClassifier.classify(context, addr)
            smsDao.updateCategoryForAddress(addr, finalCat)
        }
    }

    // Custom Categories & Sender Overrides
    fun getAllCategories(): Flow<List<CustomCategoryEntity>> = categoryDao.getAllCategories()

    suspend fun getCustomCategoriesList(): List<CustomCategoryEntity> =
        categoryDao.getAllCategoriesSync().filter { !it.isBuiltIn }

    suspend fun getAllCategoryOverridesList(): List<SenderCategoryOverrideEntity> =
        categoryDao.getAllOverridesSync()

    suspend fun restoreCategoriesAndOverrides(
        categories: List<CustomCategoryEntity>,
        overrides: List<SenderCategoryOverrideEntity>
    ): Int {
        if (categories.isNotEmpty()) {
            categoryDao.insertCategories(categories)
        }
        if (overrides.isNotEmpty()) {
            categoryDao.insertOverrides(overrides)
        }
        if (categories.isNotEmpty() || overrides.isNotEmpty()) {
            reclassifyExistingMessages()
            backupAllConfig()
        }
        return categories.size + overrides.size
    }

    suspend fun backupAllConfig() {
        FilterBackupManager.backupConfig(
            context = context,
            rules = getAllFilterRulesList(),
            customCategories = getCustomCategoriesList(),
            senderOverrides = getAllCategoryOverridesList()
        )
    }

    suspend fun createCustomCategory(name: String, emoji: String): CustomCategoryEntity {
        val id = "cat_" + java.util.UUID.randomUUID().toString().replace("-", "").take(8)
        val entity = CustomCategoryEntity(
            id = id,
            name = name.trim(),
            emoji = emoji.trim().ifEmpty { "🏷️" },
            isBuiltIn = false
        )
        categoryDao.insertCategory(entity)
        backupAllConfig()
        return entity
    }

    suspend fun deleteCustomCategory(categoryId: String) {
        val addresses = categoryDao.getAddressesForCategory(categoryId)
        categoryDao.deleteCategoryById(categoryId)
        categoryDao.removeOverridesForCategory(categoryId)
        for (addr in addresses) {
            val defaultCat = CategoryClassifier.classify(context, addr)
            smsDao.updateCategoryForAddress(addr, defaultCat)
        }
        backupAllConfig()
    }

    suspend fun setSenderCategory(address: String, categoryId: String) {
        val cleaned = address.trim()
        categoryDao.insertOverride(SenderCategoryOverrideEntity(senderAddress = cleaned, categoryId = categoryId))
        smsDao.updateCategoryForAddress(cleaned, categoryId)
        backupAllConfig()
    }

    suspend fun setSendersCategory(addresses: List<String>, categoryId: String) {
        val cleaned = addresses.map { it.trim() }.distinct()
        val overrides = cleaned.map { SenderCategoryOverrideEntity(senderAddress = it, categoryId = categoryId) }
        categoryDao.insertOverrides(overrides)
        smsDao.updateCategoryForAddresses(cleaned, categoryId)
        backupAllConfig()
    }

    fun getSenderCategory(address: String): Flow<String?> = categoryDao.getOverrideForAddressFlow(address.trim())

    // OTP Auto-Delete
    fun isOtpAutoDeleteEnabled(): Boolean = otpAutoDeleteManager.isAutoDeleteEnabled()
    fun setOtpAutoDeleteEnabled(enabled: Boolean) = otpAutoDeleteManager.setAutoDeleteEnabled(enabled)
    fun getOtpAutoDeleteHours(): Int = otpAutoDeleteManager.getAutoDeleteHours()
    fun setOtpAutoDeleteHours(hours: Int) = otpAutoDeleteManager.setAutoDeleteHours(hours)
    suspend fun cleanupExpiredOtps(): Int = otpAutoDeleteManager.cleanupExpiredOtps()
}
