package com.linearsms.ui.filter

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.linearsms.data.filter.FilterConfigManager
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.model.RuleType
import com.linearsms.data.repository.SmsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FilterRulesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SmsRepository(application)

    val rules: StateFlow<List<FilterRuleEntity>> =
        repository.getAllFilterRules()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    suspend fun getNextRuleName(): String {
        return repository.generateNextRuleName()
    }

    fun addRule(
        name: String,
        senderPattern: String?,
        keywordPattern: String?,
        ruleType: RuleType
    ) {
        viewModelScope.launch {
            val finalName = if (name.isBlank()) repository.generateNextRuleName() else name.trim()
            val rule = FilterRuleEntity(
                name = finalName,
                senderPattern = senderPattern?.trim()?.ifBlank { null },
                keywordPattern = keywordPattern?.trim()?.ifBlank { null },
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

    fun renameRule(ruleId: Long, newName: String) {
        viewModelScope.launch {
            repository.renameFilterRule(ruleId, newName)
        }
    }

    suspend fun exportRulesJson(): String = withContext(Dispatchers.IO) {
        val currentRules = repository.getAllFilterRulesList()
        FilterConfigManager.exportToJson(currentRules)
    }

    suspend fun importRulesJson(jsonString: String): Int = withContext(Dispatchers.IO) {
        val existing = repository.getAllFilterRulesList()
        val parsed = FilterConfigManager.parseJson(jsonString, existing)
        if (parsed.isNotEmpty()) {
            repository.addFilterRules(parsed)
        }
        parsed.size
    }
}
