package com.linearsms.ui.compose

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.linearsms.data.repository.SmsRepository
import com.linearsms.data.telephony.SimCardInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NewMessageViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SmsRepository(application)

    private val _recipient = MutableStateFlow("")
    val recipient: StateFlow<String> = _recipient.asStateFlow()

    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _availableSims = MutableStateFlow<List<SimCardInfo>>(emptyList())
    val availableSims: StateFlow<List<SimCardInfo>> = _availableSims.asStateFlow()

    private val _selectedSim = MutableStateFlow<SimCardInfo?>(null)
    val selectedSim: StateFlow<SimCardInfo?> = _selectedSim.asStateFlow()

    init {
        loadSimInfo()
    }

    private fun loadSimInfo() {
        viewModelScope.launch {
            val sims = withContext(Dispatchers.IO) {
                repository.getAvailableSims()
            }
            _availableSims.value = sims
            val globalSubId = withContext(Dispatchers.IO) {
                repository.getGlobalDefaultSimSubId()
            }
            val active = sims.find { it.subscriptionId == globalSubId } ?: sims.firstOrNull()
            _selectedSim.value = active
        }
    }

    fun onRecipientChanged(value: String) {
        _recipient.value = value
        if (value.isNotBlank()) {
            viewModelScope.launch {
                val preferredSubId = withContext(Dispatchers.IO) {
                    repository.getPreferredSimForAddress(value)
                }
                if (preferredSubId != null) {
                    _availableSims.value.find { it.subscriptionId == preferredSubId }?.let { matched ->
                        _selectedSim.value = matched
                    }
                }
            }
        }
    }

    fun onSimSelected(sim: SimCardInfo, remember: Boolean) {
        _selectedSim.value = sim
        val dest = _recipient.value.trim()
        if (remember && dest.isNotBlank()) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.setPreferredSimForAddress(dest, sim.subscriptionId)
            }
        }
    }

    fun onMessageChanged(value: String) {
        _message.value = value
    }

    fun sendSms(onSuccess: (Long, String) -> Unit) {
        val dest = _recipient.value.trim()
        val text = _message.value.trim()
        if (dest.isBlank() || text.isBlank() || _isSending.value) return

        val subId = _selectedSim.value?.subscriptionId
        viewModelScope.launch {
            _isSending.value = true
            val result = repository.sendMessage(dest, text, subId)
            _isSending.value = false
            if (result.isSuccess) {
                val threadId = dest.hashCode().toLong()
                onSuccess(threadId, dest)
            }
        }
    }
}
