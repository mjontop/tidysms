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

data class ImportBackupResult(
    val rulesCount: Int,
    val categoriesCount: Int,
    val overridesCount: Int
) {
    val totalCount: Int get() = rulesCount + categoriesCount + overridesCount

    fun summaryMessage(): String {
        val parts = mutableListOf<String>()
        if (rulesCount > 0) parts.add("$rulesCount rule${if (rulesCount == 1) "" else "s"}")
        if (categoriesCount > 0) parts.add("$categoriesCount categor${if (categoriesCount == 1) "y" else "ies"}")
        if (overridesCount > 0) parts.add("$overridesCount sender mapping${if (overridesCount == 1) "" else "s"}")
        return if (parts.isEmpty()) "No new items to import" else "Imported ${parts.joinToString(", ")}"
    }
}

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
        val customCategories = repository.getCustomCategoriesList()
        val senderOverrides = repository.getAllCategoryOverridesList()
        FilterConfigManager.exportToJson(currentRules, customCategories, senderOverrides)
    }

    suspend fun importRulesJson(jsonString: String): ImportBackupResult = withContext(Dispatchers.IO) {
        val existingRules = repository.getAllFilterRulesList()
        val existingCategories = repository.getCustomCategoriesList()
        val existingOverrides = repository.getAllCategoryOverridesList()

        val parsed = FilterConfigManager.parseBackupJson(
            jsonString = jsonString,
            existingRules = existingRules,
            existingCategories = existingCategories,
            existingOverrides = existingOverrides
        )

        if (parsed.rules.isNotEmpty()) {
            repository.addFilterRules(parsed.rules)
        }
        if (parsed.customCategories.isNotEmpty() || parsed.senderCategoryOverrides.isNotEmpty()) {
            repository.restoreCategoriesAndOverrides(
                parsed.customCategories,
                parsed.senderCategoryOverrides
            )
        }

        ImportBackupResult(
            rulesCount = parsed.rules.size,
            categoriesCount = parsed.customCategories.size,
            overridesCount = parsed.senderCategoryOverrides.size
        )
    }
}
