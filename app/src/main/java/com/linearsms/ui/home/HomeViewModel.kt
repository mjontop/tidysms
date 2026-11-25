package com.linearsms.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.linearsms.data.model.ConversationSummary
import com.linearsms.data.model.SmsCategory
import com.linearsms.data.repository.SmsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SmsRepository(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val personalConversations: StateFlow<List<ConversationSummary>> =
        combine(repository.getConversationsByCategory(SmsCategory.PERSONAL), _searchQuery) { list, query ->
            filterConversations(list, query)
        }.onEach {
            _isLoading.value = false
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val businessConversations: StateFlow<List<ConversationSummary>> =
        combine(repository.getConversationsByCategory(SmsCategory.BUSINESS), _searchQuery) { list, query ->
            filterConversations(list, query)
        }.onEach {
            _isLoading.value = false
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        checkAndSync()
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
                // Run a quiet background sync with a small delay so SQLite is completely free for UI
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

    fun deleteThread(threadId: Long) {
        viewModelScope.launch {
            repository.deleteThread(threadId)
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
