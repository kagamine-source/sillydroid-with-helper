package com.example.util

import com.example.data.RegexRuleEntity
import org.json.JSONArray
import org.json.JSONObject

/**
 * SillyTavern-compatible Regex Pipeline Engine.
 * Supports separate display-only and prompt-only transformation passes,
 * global vs. character-scoped rules, message depth filtering, and standard
 * `/pattern/flags` (i, m, s, g) syntax as well as SillyTavern Regex JSON import/export.
 */
object TavernRegexEngine {

    fun applyForDisplay(
        text: String,
        isUser: Boolean,
        characterId: String?,
        rules: List<RegexRuleEntity>,
        depthFromEnd: Int = 0
    ): String {
        if (text.isEmpty() || rules.isEmpty()) return text
        return applyPipeline(
            text = text,
            isUser = isUser,
            characterId = characterId,
            rules = rules,
            depthFromEnd = depthFromEnd,
            isDisplayPass = true
        )
    }

    fun applyForPrompt(
        text: String,
        isUser: Boolean,
        characterId: String?,
        rules: List<RegexRuleEntity>,
        depthFromEnd: Int = 0
    ): String {
        if (text.isEmpty() || rules.isEmpty()) return text
        return applyPipeline(
            text = text,
            isUser = isUser,
            characterId = characterId,
            rules = rules,
            depthFromEnd = depthFromEnd,
            isDisplayPass = false
        )
    }

    fun testSingleRule(sample: String, findRegex: String, replaceString: String): Result<String> {
        return try {
            val compiled = compilePattern(findRegex)
                ?: return Result.failure(IllegalArgumentException("正则表达式不能为空"))
            val normalizedReplace = normalizeReplacement(replaceString)
            Result.success(compiled.replace(sample, normalizedReplace))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun applyPipeline(
        text: String,
        isUser: Boolean,
        characterId: String?,
        rules: List<RegexRuleEntity>,
        depthFromEnd: Int,
        isDisplayPass: Boolean
    ): String {
        var current = text
        val applicable = rules
            .filter { rule ->
                if (!rule.enabled || rule.findRegex.isBlank()) return@filter false
                val scopeOk = rule.characterId.isNullOrBlank() || rule.characterId == characterId
                if (!scopeOk) return@filter false
                val roleOk = if (isUser) rule.applyToUser else rule.applyToAi
                if (!roleOk) return@filter false
                val passOk = if (isDisplayPass) rule.affectDisplay else rule.affectPrompt
                if (!passOk) return@filter false
                val minD = rule.minDepth.coerceAtLeast(0)
                val maxD = rule.maxDepth.coerceAtLeast(minD)
                depthFromEnd in minD..maxD
            }
            .sortedBy { it.orderIndex }

        for (rule in applicable) {
            val compiled = compilePattern(rule.findRegex) ?: continue
            val replacement = normalizeReplacement(rule.replaceString)
            current = try {
                compiled.replace(current, replacement)
            } catch (_: Exception) {
                current
            }
        }
        return current
    }

    private fun compilePattern(raw: String): Regex? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return try {
            // Support JS / SillyTavern slash syntax: /pattern/flags
            if (trimmed.startsWith("/") && trimmed.length >= 2) {
                val lastSlash = trimmed.lastIndexOf('/')
                if (lastSlash > 0) {
                    val body = trimmed.substring(1, lastSlash)
                    val flags = trimmed.substring(lastSlash + 1)
                    val options = mutableSetOf<RegexOption>()
                    if ('i' in flags) options.add(RegexOption.IGNORE_CASE)
                    if ('m' in flags) options.add(RegexOption.MULTILINE)
                    if ('s' in flags) options.add(RegexOption.DOT_MATCHES_ALL)
                    return Regex(body, options)
                }
            }
            Regex(trimmed, setOf(RegexOption.MULTILINE))
        } catch (_: Exception) {
            null
        }
    }

    private fun normalizeReplacement(raw: String): String {
        // SillyTavern uses {{match}} for full matched string ($0 in JVM Regex)
        return raw.replace("{{match}}", "$0")
    }

    /**
     * Imports standard SillyTavern Regex JSON (either a single rule object or an array of rules).
     */
    fun importFromSillyTavernJson(
        jsonString: String,
        bindCharacterId: String? = null
    ): List<RegexRuleEntity> {
        val trimmed = jsonString.trim()
        val objects = mutableListOf<JSONObject>()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { objects.add(it) }
            }
        } else {
            val obj = JSONObject(trimmed)
            val nested = obj.optJSONArray("regex_scripts") ?: obj.optJSONArray("scripts")
            if (nested != null) {
                for (i in 0 until nested.length()) {
                    nested.optJSONObject(i)?.let { objects.add(it) }
                }
            } else {
                objects.add(obj)
            }
        }

        val baseTime = System.currentTimeMillis()
        return objects.mapIndexedNotNull { idx, obj ->
            val find = obj.optString("findRegex", "").ifBlank { obj.optString("find_regex", "") }
            if (find.isBlank()) return@mapIndexedNotNull null

            val name = obj.optString("scriptName", "")
                .ifBlank { obj.optString("name", "导入正则 #${idx + 1}") }
            val replace = obj.optString("replaceString", "")
                .ifEmpty { obj.optString("replace_string", "") }
            val disabled = obj.optBoolean("disabled", false)
            val markdownOnly = obj.optBoolean("markdownOnly", false)
            val promptOnly = obj.optBoolean("promptOnly", false)

            // SillyTavern placement codes: 1 = User Input, 2 = AI Output, 3 = Slash Command, 5 = World Info
            val placementArr = obj.optJSONArray("placement")
            var applyUser = false
            var applyAi = true
            if (placementArr != null && placementArr.length() > 0) {
                val codes = (0 until placementArr.length()).map { placementArr.optInt(it, -1) }
                applyUser = 1 in codes
                applyAi = (2 in codes) || (!applyUser)
            } else {
                applyUser = obj.optBoolean("applyToUser", false)
                applyAi = obj.optBoolean("applyToAi", true)
            }

            val affectDisplay = when {
                promptOnly -> false
                markdownOnly -> true
                obj.has("affectDisplay") -> obj.optBoolean("affectDisplay", true)
                else -> true
            }
            val affectPrompt = when {
                markdownOnly -> false
                promptOnly -> true
                obj.has("affectPrompt") -> obj.optBoolean("affectPrompt", false)
                else -> false
            }

            val minDepth = if (obj.isNull("minDepth")) 0 else obj.optInt("minDepth", 0).coerceAtLeast(0)
            val maxDepth = if (obj.isNull("maxDepth")) 999 else obj.optInt("maxDepth", 999).coerceAtLeast(minDepth)

            RegexRuleEntity(
                id = obj.optString("id").ifBlank { "regex_${baseTime}_$idx" },
                name = name,
                characterId = bindCharacterId?.ifBlank { null },
                findRegex = find,
                replaceString = replace,
                enabled = !disabled,
                applyToUser = applyUser,
                applyToAi = applyAi,
                affectDisplay = affectDisplay,
                affectPrompt = affectPrompt,
                minDepth = minDepth,
                maxDepth = maxDepth,
                orderIndex = obj.optInt("orderIndex", 100 + idx)
            )
        }
    }

    fun exportToSillyTavernJson(rules: List<RegexRuleEntity>): String {
        val arr = JSONArray()
        rules.forEach { r ->
            val placement = JSONArray().apply {
                if (r.applyToUser) put(1)
                if (r.applyToAi) put(2)
            }
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("scriptName", r.name)
                    put("findRegex", r.findRegex)
                    put("replaceString", r.replaceString)
                    put("trimStrings", JSONArray())
                    put("placement", placement)
                    put("disabled", !r.enabled)
                    put("markdownOnly", r.affectDisplay && !r.affectPrompt)
                    put("promptOnly", !r.affectDisplay && r.affectPrompt)
                    put("runOnEdit", true)
                    put("minDepth", r.minDepth)
                    put("maxDepth", r.maxDepth)
                }
            )
        }
        return arr.toString(2)
    }
}
