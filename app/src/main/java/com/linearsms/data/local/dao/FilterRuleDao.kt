package com.linearsms.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.linearsms.data.local.entity.FilterRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FilterRuleDao {

    @Query("SELECT * FROM filter_rules ORDER BY createdAt DESC")
    fun getAllRules(): Flow<List<FilterRuleEntity>>

    @Query("SELECT * FROM filter_rules ORDER BY createdAt DESC")
    suspend fun getAllRulesList(): List<FilterRuleEntity>

    @Query("SELECT * FROM filter_rules WHERE isEnabled = 1")
    suspend fun getActiveRules(): List<FilterRuleEntity>

    @Query("SELECT * FROM filter_rules WHERE id = :ruleId LIMIT 1")
    suspend fun getRuleById(ruleId: Long): FilterRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: FilterRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRules(rules: List<FilterRuleEntity>): List<Long>

    @Update
    suspend fun updateRule(rule: FilterRuleEntity)

    @Delete
    suspend fun deleteRule(rule: FilterRuleEntity)

    @Query("DELETE FROM filter_rules WHERE id = :ruleId")
    suspend fun deleteRuleById(ruleId: Long)

    @Query("UPDATE filter_rules SET isEnabled = :isEnabled WHERE id = :ruleId")
    suspend fun toggleRule(ruleId: Long, isEnabled: Boolean)

    @Query("UPDATE filter_rules SET name = :newName WHERE id = :ruleId")
    suspend fun renameRule(ruleId: Long, newName: String)
}
