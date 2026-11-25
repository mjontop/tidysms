package com.linearsms.ui.filter

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.model.RuleType
import com.linearsms.data.repository.SmsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FilterRulesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SmsRepository(application)

    val rules: StateFlow<List<FilterRuleEntity>> =
        repository.getAllFilterRules()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addRule(
        name: String,
        senderPattern: String?,
        keywordPattern: String?,
        ruleType: RuleType
    ) {
        viewModelScope.launch {
            val rule = FilterRuleEntity(
                name = name,
                senderPattern = senderPattern?.ifBlank { null },
                keywordPattern = keywordPattern?.ifBlank { null },
                ruleType = ruleType,
                isEnabled = true
            )
            repository.addFilterRule(rule)
        }
    }

    fun toggleRule(ruleId: Long, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.toggleFilterRule(ruleId, isEnabled)
        }
    }

    fun deleteRule(ruleId: Long) {
        viewModelScope.launch {
            repository.deleteFilterRule(ruleId)
        }
    }
}
