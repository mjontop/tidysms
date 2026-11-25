package com.linearsms.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.linearsms.data.model.RuleType

@Entity(tableName = "filter_rules")
data class FilterRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val ruleType: RuleType = RuleType.KEYWORD_ONLY,
    val senderPattern: String? = null,
    val keywordPattern: String? = null,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
