package com.linearsms.ui.conversation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.linearsms.data.local.entity.SmsMessageEntity
import com.linearsms.data.repository.SmsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ConversationViewModel(
    application: Application,
    private val threadId: Long,
    private val address: String
) : AndroidViewModel(application) {

    private val repository = SmsRepository(application)

    val messages: StateFlow<List<SmsMessageEntity>> =
        repository.getMessagesByThread(threadId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    init {
        markAsRead()
    }

    fun onInputTextChanged(text: String) {
        _inputText.value = text
    }

    fun markAsRead() {
        viewModelScope.launch {
            repository.markThreadAsRead(threadId)
        }
    }

    fun sendMessage() {
        val text = _inputText.value.trim()
        if (text.isEmpty() || _isSending.value) return

        viewModelScope.launch {
            _isSending.value = true
            repository.sendMessage(address, text)
            _inputText.value = ""
            _isSending.value = false
        }
    }

    fun archiveThread() {
        viewModelScope.launch {
            repository.setThreadArchived(threadId, true)
        }
    }

    fun unarchiveThread() {
        viewModelScope.launch {
            repository.setThreadArchived(threadId, false)
        }
    }

    fun deleteThread() {
        viewModelScope.launch {
            repository.deleteThread(threadId)
        }
    }
}
