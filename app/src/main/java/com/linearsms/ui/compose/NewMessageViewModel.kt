package com.linearsms.ui.compose

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.linearsms.data.repository.SmsRepository
import com.linearsms.data.telephony.ContactHelper
import com.linearsms.data.telephony.DeviceContact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SelectContactTab {
    CONTACTS,
    DIALER
}

class NewMessageViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SmsRepository(application)

    private val _selectedTab = MutableStateFlow(SelectContactTab.CONTACTS)
    val selectedTab: StateFlow<SelectContactTab> = _selectedTab.asStateFlow()

    private val _contacts = MutableStateFlow<List<DeviceContact>>(emptyList())
    val contacts: StateFlow<List<DeviceContact>> = _contacts.asStateFlow()

    private val _isLoadingContacts = MutableStateFlow(false)
    val isLoadingContacts: StateFlow<Boolean> = _isLoadingContacts.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    private val _selectedContacts = MutableStateFlow<Set<DeviceContact>>(emptySet())
    val selectedContacts: StateFlow<Set<DeviceContact>> = _selectedContacts.asStateFlow()

    private val _isMultiSelectMode = MutableStateFlow(false)
    val isMultiSelectMode: StateFlow<Boolean> = _isMultiSelectMode.asStateFlow()

    private val _dialerNumber = MutableStateFlow("")
    val dialerNumber: StateFlow<String> = _dialerNumber.asStateFlow()

    val filteredContacts: StateFlow<List<DeviceContact>> =
        combine(_contacts, _searchQuery) { contactList, query ->
            val trimmedQuery = query.trim()
            if (trimmedQuery.isEmpty()) {
                contactList
            } else {
                contactList.filter { contact ->
                    contact.name.contains(trimmedQuery, ignoreCase = true) ||
                        contact.number.contains(trimmedQuery, ignoreCase = true)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        loadContacts()
    }

    fun loadContacts() {
        viewModelScope.launch {
            _isLoadingContacts.value = true
            val fetched = withContext(Dispatchers.IO) {
                ContactHelper.getAllContacts(getApplication())
            }
            _contacts.value = fetched
            _isLoadingContacts.value = false
        }
    }

    fun onTabSelected(tab: SelectContactTab) {
        _selectedTab.value = tab
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) {
            _searchQuery.value = ""
        }
    }

    fun onDialerNumberChanged(number: String) {
        _dialerNumber.value = number
    }

    fun enterMultiSelectMode(initialContact: DeviceContact? = null) {
        _isMultiSelectMode.value = true
        _selectedTab.value = SelectContactTab.CONTACTS
        if (initialContact != null) {
            _selectedContacts.value = setOf(initialContact)
        }
    }

    fun exitMultiSelectMode() {
        _isMultiSelectMode.value = false
        _selectedContacts.value = emptySet()
    }

    fun toggleContactSelection(contact: DeviceContact) {
        val current = _selectedContacts.value.toMutableSet()
        val existing = current.find { it.number == contact.number }
        if (existing != null) {
            current.remove(existing)
        } else {
            current.add(contact)
        }
        _selectedContacts.value = current
        if (!_isMultiSelectMode.value && current.isNotEmpty()) {
            _isMultiSelectMode.value = true
        }
    }

    fun resolveOrCreateThreadId(address: String): Long {
        return repository.getOrCreateThreadId(address)
    }
}
