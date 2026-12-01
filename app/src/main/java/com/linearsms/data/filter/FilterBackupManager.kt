package com.linearsms.data.filter

import android.content.Context
import android.util.Log
import com.linearsms.data.local.entity.CustomCategoryEntity
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.local.entity.SenderCategoryOverrideEntity
import com.linearsms.data.repository.SmsRepository
import java.io.File
import java.io.FileOutputStream

object FilterBackupManager {

    private const val TAG = "FilterBackupManager"
    private const val BACKUP_FILE_NAME = "tidysms_backup.json"
    private const val LEGACY_BACKUP_FILE_NAME = "filter_rules_backup.json"
    private const val PREFS_NAME = "tidysms_backup_prefs"
    private const val LEGACY_PREFS_NAME = "linearsms_filter_backup_prefs"
    private const val KEY_BACKUP_JSON = "key_tidysms_json_backup"
    private const val LEGACY_KEY_BACKUP_JSON = "key_filter_rules_json_backup"

    @Synchronized
    fun backupConfig(
        context: Context,
        rules: List<FilterRuleEntity>,
        customCategories: List<CustomCategoryEntity>,
        senderOverrides: List<SenderCategoryOverrideEntity>
    ) {
        if (rules.isEmpty() && customCategories.isEmpty() && senderOverrides.isEmpty()) return
        try {
            val jsonString = FilterConfigManager.exportToJson(rules, customCategories, senderOverrides)

            val backupFile = File(context.filesDir, BACKUP_FILE_NAME)
            val tempFile = File(context.filesDir, "$BACKUP_FILE_NAME.tmp")
            FileOutputStream(tempFile).use { fos ->
                fos.write(jsonString.toByteArray(Charsets.UTF_8))
                fos.flush()
            }
            if (tempFile.exists()) {
                if (backupFile.exists()) {
                    backupFile.delete()
                }
                tempFile.renameTo(backupFile)
            }

            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_BACKUP_JSON, jsonString).apply()

            Log.d(
                TAG,
                "Backed up ${rules.size} rules, ${customCategories.size} custom categories, ${senderOverrides.size} overrides."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to back up Tidy SMS config", e)
        }
    }

    fun loadBackupConfig(
        context: Context,
        existingRules: List<FilterRuleEntity> = emptyList(),
        existingCategories: List<CustomCategoryEntity> = emptyList(),
        existingOverrides: List<SenderCategoryOverrideEntity> = emptyList()
    ): ParsedBackupConfig {
        val candidateFiles = listOf(
            File(context.filesDir, BACKUP_FILE_NAME),
            File(context.filesDir, LEGACY_BACKUP_FILE_NAME)
        )
        for (file in candidateFiles) {
            if (file.exists() && file.length() > 0) {
                runCatching {
                    val json = file.readText(Charsets.UTF_8)
                    val parsed = FilterConfigManager.parseBackupJson(
                        json,
                        existingRules,
                        existingCategories,
                        existingOverrides
                    )
                    if (parsed.rules.isNotEmpty() ||
                        parsed.customCategories.isNotEmpty() ||
                        parsed.senderCategoryOverrides.isNotEmpty()
                    ) {
                        return parsed
                    }
                }.onFailure { e ->
                    Log.e(TAG, "Failed to read backup from ${file.name}", e)
                }
            }
        }

        val candidatePrefs = listOf(
            PREFS_NAME to KEY_BACKUP_JSON,
            LEGACY_PREFS_NAME to LEGACY_KEY_BACKUP_JSON
        )
        for ((prefsName, key) in candidatePrefs) {
            runCatching {
                val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                val json = prefs.getString(key, null)
                if (!json.isNullOrBlank()) {
                    val parsed = FilterConfigManager.parseBackupJson(
                        json,
                        existingRules,
                        existingCategories,
                        existingOverrides
                    )
                    if (parsed.rules.isNotEmpty() ||
                        parsed.customCategories.isNotEmpty() ||
                        parsed.senderCategoryOverrides.isNotEmpty()
                    ) {
                        return parsed
                    }
                }
            }.onFailure { e ->
                Log.e(TAG, "Failed to read backup from SharedPreferences ($prefsName)", e)
            }
        }

        return ParsedBackupConfig(emptyList(), emptyList(), emptyList())
    }

    suspend fun autoRestoreOrRefresh(context: Context, repository: SmsRepository) {
        try {
            val currentRules = repository.getAllFilterRulesList()
            val currentCategories = repository.getCustomCategoriesList()
            val currentOverrides = repository.getAllCategoryOverridesList()

            if (currentRules.isEmpty() && currentCategories.isEmpty() && currentOverrides.isEmpty()) {
                val backup = loadBackupConfig(context)
                if (backup.rules.isNotEmpty()) {
                    repository.addFilterRules(backup.rules)
                }
                if (backup.customCategories.isNotEmpty() || backup.senderCategoryOverrides.isNotEmpty()) {
                    repository.restoreCategoriesAndOverrides(
                        backup.customCategories,
                        backup.senderCategoryOverrides
                    )
                }
            } else {
                backupConfig(context, currentRules, currentCategories, currentOverrides)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during autoRestoreOrRefresh", e)
        }
    }
}
