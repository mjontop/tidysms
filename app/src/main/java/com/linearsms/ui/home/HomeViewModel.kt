package com.linearsms.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.model.ConversationSummary
import com.linearsms.data.model.SmsCategory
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
    object Business : SelectedFolder()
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

    private val _selectedFolder = MutableStateFlow<SelectedFolder>(SelectedFolder.Personal)
    val selectedFolder: StateFlow<SelectedFolder> = _selectedFolder.asStateFlow()

    // Active & all filter rules
    val filterRules: StateFlow<List<FilterRuleEntity>> = repository.getAllFilterRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Raw folder streams for count badges
    val rawPersonalConversations: StateFlow<List<ConversationSummary>> =
        repository.getConversationsByCategory(SmsCategory.PERSONAL)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawBusinessConversations: StateFlow<List<ConversationSummary>> =
        repository.getConversationsByCategory(SmsCategory.BUSINESS)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val rawAllInboxConversations: StateFlow<List<ConversationSummary>> =
        repository.getAllConversations()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Currently active conversations based on selected folder & search query
    @OptIn(ExperimentalCoroutinesApi::class)
    val currentConversations: StateFlow<List<ConversationSummary>> =
        combine(
            _selectedFolder.flatMapLatest { folder ->
                when (folder) {
                    SelectedFolder.Personal -> repository.getConversationsByCategory(SmsCategory.PERSONAL)
                    SelectedFolder.Business -> repository.getConversationsByCategory(SmsCategory.BUSINESS)
                    SelectedFolder.AllInbox -> repository.getAllConversations()
                    is SelectedFolder.Rule -> repository.getConversationsByRule(folder.ruleId)
                }
            },
            _searchQuery
        ) { list, query ->
            filterConversations(list, query)
        }.onEach {
            _isLoading.value = false
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        checkAndSync()
    }

    fun selectFolder(folder: SelectedFolder) {
        _selectedFolder.value = folder
    }

    private fun checkAndSync() {
        viewModelScope.launch {
            val messageCount = repository.getMessageCount()
            if (messageCount == 0) {
                // First launch: no messages yet, run full initial sync
                _isSyncing.value = true
                repository.syncMessages()
                _isSyncing.value = false
            } else {
                // Messages already exist in Room: UI loads them immediately from disk!
                _isLoading.value = false
                delay(1200)
                repository.syncMessages()
            }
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
        query: String
    ): List<ConversationSummary> {
        if (query.isBlank()) return list
        val trimmed = query.trim()
        return list.filter { item ->
            item.senderDisplayName?.contains(trimmed, ignoreCase = true) == true ||
            item.senderAddress.contains(trimmed, ignoreCase = true) ||
            item.snippet.contains(trimmed, ignoreCase = true) ||
            item.extractedOtp?.contains(trimmed, ignoreCase = true) == true
        }
    }
}
