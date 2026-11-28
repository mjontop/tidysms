package com.linearsms.ui.broadcast

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.linearsms.data.repository.SmsRepository
import com.linearsms.data.telephony.ContactHelper
import com.linearsms.data.telephony.SimCardInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BroadcastRecipientItem(
    val address: String,
    val displayName: String
)

class BroadcastViewModel(
    application: Application,
    initialRecipients: List<String>
) : AndroidViewModel(application) {

    private val repository = SmsRepository(application)

    private val _recipients = MutableStateFlow<List<BroadcastRecipientItem>>(emptyList())
    val recipients: StateFlow<List<BroadcastRecipientItem>> = _recipients.asStateFlow()

    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _availableSims = MutableStateFlow<List<SimCardInfo>>(emptyList())
    val availableSims: StateFlow<List<SimCardInfo>> = _availableSims.asStateFlow()

    private val _selectedSim = MutableStateFlow<SimCardInfo?>(null)
    val selectedSim: StateFlow<SimCardInfo?> = _selectedSim.asStateFlow()

    init {
        resolveRecipients(initialRecipients)
        loadSimInfo()
    }

    private fun resolveRecipients(addresses: List<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            val items = addresses.distinct().filter { it.isNotBlank() }.map { address ->
                val name = ContactHelper.getContactName(getApplication(), address) ?: address
                BroadcastRecipientItem(address, name)
            }
            _recipients.value = items
        }
    }

    private fun loadSimInfo() {
        viewModelScope.launch {
            val sims = withContext(Dispatchers.IO) {
                repository.getAvailableSims()
            }
            _availableSims.value = sims
            val defaultSubId = withContext(Dispatchers.IO) {
                repository.getGlobalDefaultSimSubId()
            }
            val active = sims.find { it.subscriptionId == defaultSubId } ?: sims.firstOrNull()
            _selectedSim.value = active
        }
    }

    fun removeRecipient(address: String) {
        _recipients.value = _recipients.value.filter { it.address != address }
    }

    fun onMessageChange(text: String) {
        _message.value = text
    }

    fun onSimSelected(sim: SimCardInfo) {
        _selectedSim.value = sim
    }

    fun sendBroadcast(onCompleted: (sentCount: Int) -> Unit) {
        val currentRecipients = _recipients.value.map { it.address }
        val currentText = _message.value.trim()
        if (currentRecipients.isEmpty() || currentText.isEmpty() || _isSending.value) return

        val subId = _selectedSim.value?.subscriptionId
        viewModelScope.launch {
            _isSending.value = true
            val results = withContext(Dispatchers.IO) {
                repository.sendBroadcastMessage(currentRecipients, currentText, subId)
            }
            _isSending.value = false
            val successCount = results.count { it.value.isSuccess }
            onCompleted(successCount)
        }
    }
}
