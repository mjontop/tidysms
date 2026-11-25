package com.linearsms.data.filter

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.linearsms.data.local.entity.FilterRuleEntity
import com.linearsms.data.model.RuleType
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader

object FilterConfigManager {

    private const val VERSION = 1
    private const val APP_IDENTIFIER = "LinearSMS"

    fun exportToJson(rules: List<FilterRuleEntity>): String {
        val root = JSONObject()
        root.put("appName", APP_IDENTIFIER)
        root.put("version", VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val array = JSONArray()
        for (rule in rules) {
            val item = JSONObject()
            item.put("name", rule.name)
            item.put("ruleType", rule.ruleType.name)
            if (rule.senderPattern != null) {
                item.put("senderPattern", rule.senderPattern)
            } else {
                item.put("senderPattern", JSONObject.NULL)
            }
            if (rule.keywordPattern != null) {
                item.put("keywordPattern", rule.keywordPattern)
            } else {
                item.put("keywordPattern", JSONObject.NULL)
            }
            item.put("isEnabled", rule.isEnabled)
            array.put(item)
        }
        root.put("rules", array)

        return root.toString(2)
    }

    fun parseJson(jsonString: String, existingRules: List<FilterRuleEntity>): List<FilterRuleEntity> {
        val cleanJson = jsonString.trim()
        val array: JSONArray = if (cleanJson.startsWith("[")) {
            JSONArray(cleanJson)
        } else {
            val root = JSONObject(cleanJson)
            root.optJSONArray("rules") ?: JSONArray()
        }

        val parsedRules = mutableListOf<FilterRuleEntity>()
        var silentRuleCounter = existingRules.size + 1

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue

            val ruleTypeName = item.optString("ruleType", "KEYWORD_ONLY")
            val ruleType = try {
                RuleType.valueOf(ruleTypeName.uppercase())
            } catch (e: Exception) {
                RuleType.KEYWORD_ONLY
            }

            val senderPattern = if (item.has("senderPattern") && !item.isNull("senderPattern")) {
                item.optString("senderPattern").trim().ifBlank { null }
            } else null

            val keywordPattern = if (item.has("keywordPattern") && !item.isNull("keywordPattern")) {
                item.optString("keywordPattern").trim().ifBlank { null }
            } else null

            // Require either sender or keyword
            if (senderPattern.isNullOrBlank() && keywordPattern.isNullOrBlank()) {
                continue
            }

            var name = item.optString("name", "").trim()
            if (name.isBlank()) {
                name = "Silent Rule $silentRuleCounter"
                silentRuleCounter++
            }

            val isEnabled = if (item.has("isEnabled")) item.optBoolean("isEnabled", true) else true

            // Avoid duplicate with existing or previously parsed rules
            val isDuplicateWithExisting = existingRules.any { existing ->
                existing.ruleType == ruleType &&
                (existing.senderPattern ?: "").equals(senderPattern ?: "", ignoreCase = true) &&
                (existing.keywordPattern ?: "").equals(keywordPattern ?: "", ignoreCase = true)
            }

            val isDuplicateInBatch = parsedRules.any { added ->
                added.ruleType == ruleType &&
                (added.senderPattern ?: "").equals(senderPattern ?: "", ignoreCase = true) &&
                (added.keywordPattern ?: "").equals(keywordPattern ?: "", ignoreCase = true)
            }

            if (!isDuplicateWithExisting && !isDuplicateInBatch) {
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
            putExtra(Intent.EXTRA_SUBJECT, "LinearSMS Filter Rules Backup")
            putExtra(Intent.EXTRA_TEXT, jsonString)
        }
    }
}
