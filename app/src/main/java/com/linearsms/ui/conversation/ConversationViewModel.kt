package com.linearsms.ui.conversation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.linearsms.data.local.entity.SmsMessageEntity
import com.linearsms.data.repository.SmsRepository
import com.linearsms.data.telephony.SimCardInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    private val _availableSims = MutableStateFlow<List<SimCardInfo>>(emptyList())
    val availableSims: StateFlow<List<SimCardInfo>> = _availableSims.asStateFlow()

    private val _selectedSim = MutableStateFlow<SimCardInfo?>(null)
    val selectedSim: StateFlow<SimCardInfo?> = _selectedSim.asStateFlow()

    init {
        markAsRead()
        loadSimInfo()
    }

    private fun loadSimInfo() {
        viewModelScope.launch {
            val sims = withContext(Dispatchers.IO) {
                repository.getAvailableSims()
            }
            _availableSims.value = sims

            val preferredSubId = withContext(Dispatchers.IO) {
                repository.getPreferredSimForAddress(address)
            }
            val active = sims.find { it.subscriptionId == preferredSubId } ?: sims.firstOrNull()
            _selectedSim.value = active
        }
    }

    fun onSimSelected(sim: SimCardInfo, remember: Boolean) {
        _selectedSim.value = sim
        if (remember) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.setPreferredSimForAddress(address, sim.subscriptionId)
            }
        }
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

        val subId = _selectedSim.value?.subscriptionId
        viewModelScope.launch {
            _isSending.value = true
            repository.sendMessage(address, text, subId)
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
