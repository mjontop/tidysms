package com.linearsms.ui.conversation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.linearsms.data.local.entity.CustomCategoryEntity
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.local.entity.SmsMessageEntity
import com.linearsms.data.model.RuleType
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
    val rawAddress: String
) : AndroidViewModel(application) {

    private val repository = SmsRepository(application)

    val address: String
        get() {
            if (rawAddress.isNotBlank() && !rawAddress.equals("unknown", ignoreCase = true)) {
                return rawAddress
            }
            val match = messages.value.firstOrNull { msg ->
                msg.address.isNotBlank() && !msg.address.equals("unknown", ignoreCase = true)
            }
            return match?.address ?: rawAddress
        }

    val messages: StateFlow<List<SmsMessageEntity>> =
        repository.getMessagesForConversation(threadId, rawAddress)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _availableSims = MutableStateFlow<List<SimCardInfo>>(emptyList())
    val availableSims: StateFlow<List<SimCardInfo>> = _availableSims.asStateFlow()

    private val _selectedSim = MutableStateFlow<SimCardInfo?>(null)
    val selectedSim: StateFlow<SimCardInfo?> = _selectedSim.asStateFlow()

    private val _isSenderSilenced = MutableStateFlow(false)
    val isSenderSilenced: StateFlow<Boolean> = _isSenderSilenced.asStateFlow()

    val allCategories: StateFlow<List<CustomCategoryEntity>> =
        repository.getAllCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val senderCategoryOverride: StateFlow<String?> =
        repository.getSenderCategory(address)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        markAsRead()
        loadSimInfo()
        checkSenderSilenceStatus()
    }

    private fun checkSenderSilenceStatus() {
        viewModelScope.launch {
            repository.getAllFilterRules().collect { rules ->
                _isSenderSilenced.value = rules.any {
                    it.isEnabled && it.ruleType == RuleType.SENDER_ONLY &&
                    (it.senderPattern ?: "").equals(address, ignoreCase = true)
                }
            }
        }
    }

    fun toggleSilenceSender(onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val rules = repository.getAllFilterRulesList()
            val existing = rules.find {
                it.ruleType == RuleType.SENDER_ONLY &&
                (it.senderPattern ?: "").equals(address, ignoreCase = true)
            }
            if (existing != null) {
                repository.deleteFilterRule(existing.id)
                _isSenderSilenced.value = false
                onResult(false)
            } else {
                val nextName = repository.generateNextRuleName()
                val rule = FilterRuleEntity(
                    name = nextName,
                    senderPattern = address,
                    keywordPattern = null,
                    ruleType = RuleType.SENDER_ONLY,
                    isEnabled = true
                )
                repository.addFilterRule(rule)
                _isSenderSilenced.value = true
                onResult(true)
            }
        }
    }

    fun addSilentPhrase(phrase: String, customName: String? = null, onResult: () -> Unit) {
        viewModelScope.launch {
            val trimmedPhrase = phrase.trim()
            if (trimmedPhrase.isBlank()) return@launch

            val ruleName = if (!customName.isNullOrBlank()) customName.trim() else repository.generateNextRuleName()
            val rule = FilterRuleEntity(
                name = ruleName,
                senderPattern = null,
                keywordPattern = trimmedPhrase,
                ruleType = RuleType.KEYWORD_ONLY,
                isEnabled = true
            )
            repository.addFilterRule(rule)
            onResult()
        }
    }

    suspend fun getNextRuleName(): String {
        return repository.generateNextRuleName()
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

    fun onSimSelected(sim: SimCardInfo, remember: Boolean = true) {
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
        val dest = address
        if (text.isEmpty() || _isSending.value || dest.isBlank() || dest.equals("unknown", ignoreCase = true)) return

        val subId = _selectedSim.value?.subscriptionId
        viewModelScope.launch {
            _isSending.value = true
            repository.sendMessage(dest, text, subId)
            _inputText.value = ""
            _isSending.value = false
        }
    }

    fun retryMessage(message: SmsMessageEntity) {
        val subId = _selectedSim.value?.subscriptionId
        viewModelScope.launch {
            repository.retryMessage(message, subId)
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

    fun setCategory(categoryId: String) {
        viewModelScope.launch {
            repository.setSenderCategory(address, categoryId)
        }
    }

    fun createCategory(name: String, emoji: String, onCreated: ((CustomCategoryEntity) -> Unit)? = null) {
        viewModelScope.launch {
            val cat = repository.createCustomCategory(name, emoji)
            repository.setSenderCategory(address, cat.id)
            onCreated?.invoke(cat)
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            repository.deleteCustomCategory(categoryId)
        }
    }
}
