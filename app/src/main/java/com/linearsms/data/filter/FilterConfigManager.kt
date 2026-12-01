package com.linearsms.data.filter

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.linearsms.data.local.entity.CustomCategoryEntity
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.local.entity.SenderCategoryOverrideEntity
import com.linearsms.data.model.RuleType
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

data class ParsedBackupConfig(
    val rules: List<FilterRuleEntity>,
    val customCategories: List<CustomCategoryEntity>,
    val senderCategoryOverrides: List<SenderCategoryOverrideEntity>
)

object FilterConfigManager {

    private const val VERSION = 2
    private const val APP_IDENTIFIER = "TidySMS"

    fun exportToJson(
        rules: List<FilterRuleEntity>,
        customCategories: List<CustomCategoryEntity> = emptyList(),
        senderOverrides: List<SenderCategoryOverrideEntity> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("appName", APP_IDENTIFIER)
        root.put("version", VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val rulesArray = JSONArray()
        for (rule in rules) {
            val item = JSONObject()
            item.put("name", rule.name)
            item.put("ruleType", rule.ruleType.name)
            item.put("senderPattern", rule.senderPattern ?: JSONObject.NULL)
            item.put("keywordPattern", rule.keywordPattern ?: JSONObject.NULL)
            item.put("isEnabled", rule.isEnabled)
            rulesArray.put(item)
        }
        root.put("rules", rulesArray)

        val categoriesArray = JSONArray()
        for (cat in customCategories.filter { !it.isBuiltIn }) {
            val item = JSONObject()
            item.put("id", cat.id)
            item.put("name", cat.name)
            item.put("emoji", cat.emoji)
            item.put("createdAt", cat.createdAt)
            categoriesArray.put(item)
        }
        root.put("customCategories", categoriesArray)

        val overridesArray = JSONArray()
        for (ov in senderOverrides) {
            val item = JSONObject()
            item.put("senderAddress", ov.senderAddress)
            item.put("categoryId", ov.categoryId)
            item.put("updatedAt", ov.updatedAt)
            overridesArray.put(item)
        }
        root.put("senderCategoryOverrides", overridesArray)

        return root.toString(2)
    }

    fun parseJson(jsonString: String, existingRules: List<FilterRuleEntity>): List<FilterRuleEntity> {
        return parseBackupJson(jsonString, existingRules).rules
    }

    fun parseBackupJson(
        jsonString: String,
        existingRules: List<FilterRuleEntity>,
        existingCategories: List<CustomCategoryEntity> = emptyList(),
        existingOverrides: List<SenderCategoryOverrideEntity> = emptyList()
    ): ParsedBackupConfig {
        val cleanJson = jsonString.trim()
        val rootObj: JSONObject?
        val rulesArray: JSONArray

        if (cleanJson.startsWith("[")) {
            rootObj = null
            rulesArray = JSONArray(cleanJson)
        } else {
            rootObj = JSONObject(cleanJson)
            rulesArray = rootObj.optJSONArray("rules") ?: JSONArray()
        }

        val parsedRules = parseRulesArray(rulesArray, existingRules)
        val parsedCategories = parseCategoriesArray(
            rootObj?.optJSONArray("customCategories") ?: JSONArray(),
            existingCategories
        )
        val parsedOverrides = parseOverridesArray(
            rootObj?.optJSONArray("senderCategoryOverrides") ?: JSONArray(),
            existingOverrides
        )

        return ParsedBackupConfig(
            rules = parsedRules,
            customCategories = parsedCategories,
            senderCategoryOverrides = parsedOverrides
        )
    }

    private fun parseRulesArray(
        array: JSONArray,
        existingRules: List<FilterRuleEntity>
    ): List<FilterRuleEntity> {
        val parsedRules = mutableListOf<FilterRuleEntity>()
        var silentRuleCounter = existingRules.size + 1

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val ruleTypeName = item.optString("ruleType", "KEYWORD_ONLY")
            val ruleType = runCatching { RuleType.valueOf(ruleTypeName.uppercase()) }
                .getOrDefault(RuleType.KEYWORD_ONLY)

            val senderPattern = item.optNullableString("senderPattern")
            val keywordPattern = item.optNullableString("keywordPattern")
            if (senderPattern.isNullOrBlank() && keywordPattern.isNullOrBlank()) continue

            var name = item.optString("name", "").trim()
            if (name.isBlank()) {
                name = "Silent Rule $silentRuleCounter"
                silentRuleCounter++
            }
            val isEnabled = if (item.has("isEnabled")) item.optBoolean("isEnabled", true) else true

            val matchesExisting = existingRules.any {
                it.ruleType == ruleType &&
                    (it.senderPattern ?: "").equals(senderPattern ?: "", ignoreCase = true) &&
                    (it.keywordPattern ?: "").equals(keywordPattern ?: "", ignoreCase = true)
            }
            val matchesBatch = parsedRules.any {
                it.ruleType == ruleType &&
                    (it.senderPattern ?: "").equals(senderPattern ?: "", ignoreCase = true) &&
                    (it.keywordPattern ?: "").equals(keywordPattern ?: "", ignoreCase = true)
            }
            if (!matchesExisting && !matchesBatch) {
                parsedRules.add(
                    FilterRuleEntity(
                        name = name,
                        ruleType = ruleType,
                        senderPattern = senderPattern,
                        keywordPattern = keywordPattern,
                        isEnabled = isEnabled,
                        createdAt = System.currentTimeMillis() + i
                    )
                )
            }
        }
        return parsedRules
    }

    private fun parseCategoriesArray(
        array: JSONArray,
        existingCategories: List<CustomCategoryEntity>
    ): List<CustomCategoryEntity> {
        val existingIds = existingCategories.map { it.id }.toMutableSet()
        val builtInIds = setOf("PERSONAL", "BANKING", "BUSINESS")
        val result = mutableListOf<CustomCategoryEntity>()

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val id = item.optString("id", "").trim()
            val name = item.optString("name", "").trim()
            val emoji = item.optString("emoji", "🏷️").trim().ifEmpty { "🏷️" }
            val createdAt = item.optLong("createdAt", System.currentTimeMillis())

            if (id.isBlank() || name.isBlank() || id in builtInIds || !existingIds.add(id)) {
                continue
            }
            result.add(
                CustomCategoryEntity(
                    id = id,
                    name = name,
                    emoji = emoji,
                    isBuiltIn = false,
                    createdAt = createdAt
                )
            )
        }
        return result
    }

    private fun parseOverridesArray(
        array: JSONArray,
        existingOverrides: List<SenderCategoryOverrideEntity>
    ): List<SenderCategoryOverrideEntity> {
        val existingMap = existingOverrides.associateBy { it.senderAddress.trim() }
        val resultMap = linkedMapOf<String, SenderCategoryOverrideEntity>()

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val address = item.optString("senderAddress", "").trim()
            val categoryId = item.optString("categoryId", "").trim()
            val updatedAt = item.optLong("updatedAt", System.currentTimeMillis())

            if (address.isBlank() || categoryId.isBlank()) continue
            val current = existingMap[address]
            if (current != null && current.categoryId == categoryId) continue

            resultMap[address] = SenderCategoryOverrideEntity(
                senderAddress = address,
                categoryId = categoryId,
                updatedAt = updatedAt
            )
        }
        return resultMap.values.toList()
    }

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).trim().ifBlank { null }
    }

    fun readJsonFromUri(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    reader.readText()
                }
            }
        }.getOrNull()
    }

    fun writeJsonToUri(context: Context, uri: Uri, jsonString: String): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(jsonString.toByteArray(Charsets.UTF_8))
                outputStream.flush()
            }
            true
        }.getOrDefault(false)
    }

    fun createShareIntent(jsonString: String): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Tidy SMS Backup")
            putExtra(Intent.EXTRA_TEXT, jsonString)
        }
    }
}
