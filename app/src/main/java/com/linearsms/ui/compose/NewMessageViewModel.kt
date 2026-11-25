package com.linearsms.ui.compose

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.linearsms.data.repository.SmsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NewMessageViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SmsRepository(application)

    private val _recipient = MutableStateFlow("")
    val recipient: StateFlow<String> = _recipient.asStateFlow()

    private val _message = MutableStateFlow("")
    val message: StateFlow<String> = _message.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    fun onRecipientChanged(value: String) {
        _recipient.value = value
    }

    fun onMessageChanged(value: String) {
        _message.value = value
    }

    fun sendSms(onSuccess: (Long, String) -> Unit) {
        val dest = _recipient.value.trim()
        val text = _message.value.trim()
        if (dest.isBlank() || text.isBlank() || _isSending.value) return

        viewModelScope.launch {
            _isSending.value = true
            val result = repository.sendMessage(dest, text)
            _isSending.value = false
            if (result.isSuccess) {
                val threadId = dest.hashCode().toLong()
                onSuccess(threadId, dest)
            }
        }
    }
}
