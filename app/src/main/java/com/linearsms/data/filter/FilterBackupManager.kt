package com.linearsms.data.filter

import android.content.Context
import android.util.Log
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.repository.SmsRepository
import java.io.File
import java.io.FileOutputStream

object FilterBackupManager {

    private const val TAG = "FilterBackupManager"
    private const val BACKUP_FILE_NAME = "filter_rules_backup.json"
    private const val PREFS_NAME = "linearsms_filter_backup_prefs"
    private const val KEY_BACKUP_JSON = "key_filter_rules_json_backup"

    /**
     * Persists an atomic backup of all current filter rules to both internal storage
     * and SharedPreferences so they survive any database migration, corruption, or update.
     */
    @Synchronized
    fun backupRules(context: Context, rules: List<FilterRuleEntity>) {
        if (rules.isEmpty()) return
        try {
            val jsonString = FilterConfigManager.exportToJson(rules)

            // 1. Write to internal filesDir atomically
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

            // 2. Secondary fallback backup to SharedPreferences
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(KEY_BACKUP_JSON, jsonString).apply()

            Log.d(TAG, "Successfully backed up ${rules.size} filter rules to persistent storage.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to back up filter rules", e)
        }
    }

    /**
     * Reads saved filter rules from internal storage or SharedPreferences.
     */
    fun loadBackupRules(context: Context, existingRules: List<FilterRuleEntity> = emptyList()): List<FilterRuleEntity> {
        // 1. Try file first
        val backupFile = File(context.filesDir, BACKUP_FILE_NAME)
        if (backupFile.exists() && backupFile.length() > 0) {
            try {
                val json = backupFile.readText(Charsets.UTF_8)
                val parsed = FilterConfigManager.parseJson(json, existingRules)
                if (parsed.isNotEmpty()) {
                    return parsed
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read backup from file", e)
            }
        }

        // 2. Try SharedPreferences fallback
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val json = prefs.getString(KEY_BACKUP_JSON, null)
            if (!json.isNullOrBlank()) {
                val parsed = FilterConfigManager.parseJson(json, existingRules)
                if (parsed.isNotEmpty()) {
                    return parsed
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read backup from SharedPreferences", e)
        }

        return emptyList()
    }

    /**
     * Checks if the filter_rules table is empty, and if so, automatically restores all
     * rules from the persistent backup snapshot. If rules already exist, ensures the
     * backup snapshot is fresh.
     */
    suspend fun autoRestoreOrRefresh(context: Context, repository: SmsRepository) {
        try {
            val currentRules = repository.getAllFilterRulesList()
            if (currentRules.isEmpty()) {
                // Table is empty: check if we have a backup to restore
                val backup = loadBackupRules(context)
                if (backup.isNotEmpty()) {
                    Log.i(TAG, "Restoring ${backup.size} filter rules from backup snapshot after update/reset.")
                    repository.addFilterRules(backup)
                }
            } else {
                // Table has rules: make sure our persistent backup snapshot is up to date
                backupRules(context, currentRules)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during autoRestoreOrRefresh", e)
        }
    }
}
