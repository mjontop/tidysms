package com.linearsms.data.filter

import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.model.RuleType

data class FilterEvaluationResult(
    val isMatched: Boolean,
    val matchedRule: FilterRuleEntity? = null
)

object FilterEngine {

    fun evaluate(
        address: String,
        body: String,
        rules: List<FilterRuleEntity>
    ): FilterEvaluationResult {
        for (rule in rules) {
            if (!rule.isEnabled) continue

            val matchesSender = if (!rule.senderPattern.isNullOrBlank()) {
                address.contains(rule.senderPattern.trim(), ignoreCase = true)
            } else false

            val matchesKeyword = if (!rule.keywordPattern.isNullOrBlank()) {
                body.contains(rule.keywordPattern.trim(), ignoreCase = true)
            } else false

            val isRuleMatched = when (rule.ruleType) {
                RuleType.SENDER_ONLY -> matchesSender
                RuleType.KEYWORD_ONLY -> matchesKeyword
                RuleType.SENDER_AND_KEYWORD -> matchesSender && matchesKeyword
            }

            if (isRuleMatched) {
                return FilterEvaluationResult(isMatched = true, matchedRule = rule)
            }
        }

        return FilterEvaluationResult(isMatched = false, matchedRule = null)
    }
}
