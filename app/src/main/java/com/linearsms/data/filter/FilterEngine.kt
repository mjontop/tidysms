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
                val pattern = rule.senderPattern.trim()
                val addr = address.trim()
                // Exact match for sender ID (case-insensitive) or normalized phone number match
                addr.equals(pattern, ignoreCase = true) ||
                (isPhoneNumber(pattern) && isPhoneNumber(addr) &&
                 normalizePhoneNumber(addr) == normalizePhoneNumber(pattern))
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

    private fun isPhoneNumber(value: String): Boolean {
        return value.any { it.isDigit() } && value.all { it.isDigit() || it == '+' || it == '-' || it == ' ' || it == '(' || it == ')' }
    }

    private fun normalizePhoneNumber(value: String): String {
        val digits = value.filter { it.isDigit() }
        return if (digits.length >= 10) digits.takeLast(10) else digits
    }
}
