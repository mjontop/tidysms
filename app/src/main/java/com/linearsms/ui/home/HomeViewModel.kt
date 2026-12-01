package com.linearsms.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.linearsms.data.local.entity.CustomCategoryEntity
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.model.ConversationSummary
import com.linearsms.data.repository.SmsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class SelectedFolder {
    object Personal : SelectedFolder()
    object Banking : SelectedFolder()
    object Business : SelectedFolder()
    data class Custom(val categoryId: String, val categoryName: String, val emoji: String) : SelectedFolder()
    object AllInbox : SelectedFolder()
    data class Rule(val ruleId: Long, val ruleName: String) : SelectedFolder()
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SmsRepository(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSplashVisible = MutableStateFlow(true)
    val isSplashVisible: StateFlow<Boolean> = _isSplashVisible.asStateFlow()

    private val _selectedCategoryIds = MutableStateFlow(setOf("PERSONAL", "BANKING"))
    val selectedCategoryIds: StateFlow<Set<String>> = _selectedCategoryIds.asStateFlow()

    private val _selectedRule = MutableStateFlow<SelectedFolder.Rule?>(null)
    val selectedRule: StateFlow<SelectedFolder.Rule?> = _selectedRule.asStateFlow()

    private val _showUnreadOnly = MutableStateFlow(false)
    val showUnreadOnly: StateFlow<Boolean> = _showUnreadOnly.asStateFlow()

    // Active & all filter rules
    val filterRules: StateFlow<List<FilterRuleEntity>> = repository.getAllFilterRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // All categories (built-in + custom)
    val categories: StateFlow<List<CustomCategoryEntity>> = repository.getAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Raw folder streams for count badges
    val rawPersonalConversations: StateFlow<List<ConversationSummary>> =
        repository.getConversationsByCategory("PERSONAL")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawBankingConversations: StateFlow<List<ConversationSummary>> =
        repository.getConversationsByCategory("BANKING")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawBusinessConversations: StateFlow<List<ConversationSummary>> =
        repository.getConversationsByCategory("BUSINESS")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawAllInboxConversations: StateFlow<List<ConversationSummary>> =
        repository.getAllConversations()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Currently active conversations based on selected categories/rule, search query & unread filter
    @OptIn(ExperimentalCoroutinesApi::class)
    val currentConversations: StateFlow<List<ConversationSummary>> =
        combine(
            combine(_selectedCategoryIds, _selectedRule) { categoryIds, rule ->
                categoryIds to rule
            }.flatMapLatest { (categoryIds, rule) ->
                if (rule != null) {
                    repository.getConversationsByRule(rule.ruleId)
                } else {
                    repository.getConversationsByCategories(categoryIds.toList())
                }
            },
            _searchQuery,
            _showUnreadOnly
        ) { list, query, unreadOnly ->
            filterConversations(list, query, unreadOnly)
        }.onEach {
            _isLoading.value = false
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        checkAndSync()
    }

    fun allSelectableCategoryIds(): Set<String> {
        val customIds = categories.value.filter { !it.isBuiltIn }.map { it.id }
        return setOf("PERSONAL", "BANKING", "BUSINESS") + customIds
    }

    fun toggleCategorySelection(categoryId: String) {
        _selectedRule.value = null
        val updated = _selectedCategoryIds.value.toMutableSet()
        if (!updated.add(categoryId)) {
            updated.remove(categoryId)
            if (updated.isEmpty()) {
                updated.add("PERSONAL")
            }
        }
        _selectedCategoryIds.value = updated
    }

    fun toggleAllInbox() {
        _selectedRule.value = null
        val allIds = allSelectableCategoryIds()
        _selectedCategoryIds.value = if (_selectedCategoryIds.value.containsAll(allIds)) {
            setOf("PERSONAL")
        } else {
            allIds
        }
    }

    fun selectRule(ruleId: Long, ruleName: String) {
        _selectedRule.value = SelectedFolder.Rule(ruleId, ruleName)
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.applyRuleByIdRetroactively(ruleId)
        }
    }

    fun clearSelectedRule() {
        _selectedRule.value = null
    }

    fun toggleShowUnreadOnly() {
        _showUnreadOnly.value = !_showUnreadOnly.value
    }

    fun setSendersCategoryByThreadIds(threadIds: List<Long>, categoryId: String) {
        viewModelScope.launch {
            val addresses = currentConversations.value
                .filter { it.threadId in threadIds }
                .map { it.senderAddress }
                .distinct()
            if (addresses.isNotEmpty()) {
                repository.setSendersCategory(addresses, categoryId)
            }
        }
    }

    fun createCustomCategory(name: String, emoji: String, onCreated: ((CustomCategoryEntity) -> Unit)? = null) {
        viewModelScope.launch {
            val cat = repository.createCustomCategory(name, emoji)
            onCreated?.invoke(cat)
        }
    }

    fun deleteCustomCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCustomCategory(categoryId)
            val current = _selectedCategoryIds.value.toMutableSet()
            if (current.remove(categoryId)) {
                if (current.isEmpty()) current.add("PERSONAL")
                _selectedCategoryIds.value = current
            }
        }
    }

    fun renameFilterRule(ruleId: Long, newName: String) {
        viewModelScope.launch {
            val trimmed = newName.trim()
            if (trimmed.isNotBlank()) {
                repository.renameFilterRule(ruleId, trimmed)
                val current = _selectedRule.value
                if (current != null && current.ruleId == ruleId) {
                    _selectedRule.value = SelectedFolder.Rule(ruleId, trimmed)
                }
            }
        }
    }

    private fun checkAndSync() {
        viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            val messageCount = repository.getMessageCount()
            if (messageCount == 0) {
                // First launch: no messages yet, run full initial sync
                _isSyncing.value = true
                repository.syncMessages()
                _isSyncing.value = false
            } else {
                // Messages already exist in Room: schedule background sync
                launch {
                    delay(1200)
                    repository.syncMessages()
                }
            }
            // Ensure professional minimum splash display duration so shimmer runs smoothly and data is populated
            val elapsed = System.currentTimeMillis() - startTime
            val minSplashMs = 900L
            if (elapsed < minSplashMs) {
                delay(minSplashMs - elapsed)
            }
            _isLoading.value = false
            _isSplashVisible.value = false
        }
    }

    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun syncFromTelephony() {
        viewModelScope.launch {
            _isSyncing.value = true
            runCatching {
                repository.syncMessages()
            }
            _isSyncing.value = false
        }
    }

    fun archiveThread(threadId: Long) {
        viewModelScope.launch {
            repository.setThreadArchived(threadId, true)
        }
    }

    fun archiveThreads(threadIds: List<Long>, isArchived: Boolean) {
        viewModelScope.launch {
            repository.archiveThreads(threadIds, isArchived)
        }
    }

    fun deleteThread(threadId: Long) {
        viewModelScope.launch {
            repository.deleteThread(threadId)
        }
    }

    fun deleteThreads(threadIds: List<Long>) {
        viewModelScope.launch {
            repository.deleteThreads(threadIds)
        }
    }

    fun markThreadsAsRead(threadIds: List<Long>) {
        viewModelScope.launch {
            repository.markThreadsAsRead(threadIds)
        }
    }

    fun setPinned(threadIds: List<Long>, pin: Boolean) {
        repository.setPinnedThreads(threadIds, pin)
    }

    fun silenceSenders(senders: List<String>) {
        viewModelScope.launch {
            repository.silenceSenders(senders)
        }
    }

    private fun filterConversations(
        list: List<ConversationSummary>,
        query: String,
        unreadOnly: Boolean
    ): List<ConversationSummary> {
        val base = if (unreadOnly) list.filter { it.unreadCount > 0 } else list
        if (query.isBlank()) return base
        val trimmed = query.trim()
        return base.filter { item ->
            item.senderDisplayName?.contains(trimmed, ignoreCase = true) == true ||
                item.senderAddress.contains(trimmed, ignoreCase = true) ||
                item.snippet.contains(trimmed, ignoreCase = true) ||
                item.extractedOtp?.contains(trimmed, ignoreCase = true) == true
        }
    }
}
