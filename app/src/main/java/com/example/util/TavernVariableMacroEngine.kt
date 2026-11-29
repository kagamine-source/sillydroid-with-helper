package com.example.util

import com.example.data.TavernVariableEntity
import com.example.data.VariableScope
import org.json.JSONArray
import org.json.JSONObject

data class VariableMutation(
    val scope: VariableScope,
    val key: String,
    val value: String,
    val isAdditive: Boolean = false
)

/**
 * Layered Variable & Extended Macro Engine modeled after Tavern Helper (JS-Slash-Runner).
 *
 * Resolution hierarchy (highest priority first):
 *   MESSAGE -> SESSION -> CHARACTER -> GLOBAL
 *
 * Metadata Protection (`$` prefix):
 *   Keys starting with `$` (including nested JSON keys starting with `$`) are automatically
 *   stripped when formatting variables for AI prompts so frontend metadata never consumes
 *   prompt tokens or pollutes roleplay context.
 */
object TavernVariableMacroEngine {

    private val GET_VAR_REGEX = Regex(
        """\{\{\s*(getvar|get_variable|getglobalvar|get_message_variable|format_variable|format_message_variable|format_message_variable_quoted)::([^}]+?)\s*\}\}""",
        RegexOption.IGNORE_CASE
    )
    private val FORMAT_ALL_VARS_REGEX = Regex(
        """\{\{\s*(format_variables|vars)\s*\}\}""",
        RegexOption.IGNORE_CASE
    )
    private val MUTATION_MACRO_REGEX = Regex(
        """\{\{\s*(setvar|set_variable|addvar|setglobalvar)::([^:}]+?)::([^}]*?)\s*\}\}""",
        RegexOption.IGNORE_CASE
    )

    fun buildResolvedMap(
        allVariables: List<TavernVariableEntity>,
        characterId: String?,
        sessionId: String?,
        messageId: String? = null,
        stripHiddenMeta: Boolean = false
    ): Map<String, String> {
        val merged = LinkedHashMap<String, String>()

        fun applyScope(scope: VariableScope, expectedScopeId: String?) {
            allVariables.filter { v ->
                if (v.scopeEnum != scope) return@filter false
                when (scope) {
                    VariableScope.GLOBAL -> true
                    else -> !expectedScopeId.isNullOrBlank() && v.scopeId == expectedScopeId
                }
            }.forEach { v ->
                val cleanKey = v.varKey.trim()
                if (cleanKey.isEmpty()) return@forEach
                if (stripHiddenMeta && cleanKey.startsWith("$")) return@forEach
                val finalVal = if (stripHiddenMeta) stripDollarMetaFromJson(v.varValue) else v.varValue
                merged[cleanKey] = finalVal
            }
        }

        applyScope(VariableScope.GLOBAL, "")
        applyScope(VariableScope.CHARACTER, characterId)
        applyScope(VariableScope.SESSION, sessionId)
        applyScope(VariableScope.MESSAGE, messageId)
        return merged
    }

    fun resolveMacros(
        raw: String,
        charName: String,
        userName: String,
        allVariables: List<TavernVariableEntity>,
        characterId: String?,
        sessionId: String?,
        messageId: String? = null,
        forPrompt: Boolean = true
    ): String {
        if (raw.isEmpty()) return raw

        var text = raw
            .replace("{{char}}", charName, ignoreCase = true)
            .replace("<BOT>", charName, ignoreCase = true)
            .replace("{{user}}", userName, ignoreCase = true)
            .replace("<USER>", userName, ignoreCase = true)

        if (!text.contains("{{")) return text

        val scopedMap = buildResolvedMap(
            allVariables = allVariables,
            characterId = characterId,
            sessionId = sessionId,
            messageId = messageId,
            stripHiddenMeta = forPrompt
        )
        val globalMap = buildResolvedMap(
            allVariables = allVariables,
            characterId = null,
            sessionId = null,
            messageId = null,
            stripHiddenMeta = forPrompt
        )

        text = FORMAT_ALL_VARS_REGEX.replace(text) {
            formatVisibleVariablesSummary(scopedMap)
        }

        text = GET_VAR_REGEX.replace(text) { match ->
            val fn = match.groupValues[1].lowercase()
            val key = match.groupValues[2].trim()
            if (forPrompt && key.startsWith("$")) return@replace ""

            val rawVal = when (fn) {
                "getglobalvar" -> globalMap[key].orEmpty()
                else -> scopedMap[key].orEmpty()
            }
            val cleaned = if (forPrompt) stripDollarMetaFromJson(rawVal) else rawVal
            when (fn) {
                "format_message_variable_quoted" -> "\"$cleaned\""
                else -> cleaned
            }
        }

        // Remove inline mutation tags from prompt/display text after extraction
        text = MUTATION_MACRO_REGEX.replace(text, "")
        return text
    }

    /**
     * Extracts inline `{{setvar::k::v}}`, `{{addvar::k::delta}}`, `{{setglobalvar::k::v}}`
     * mutations from user commands or AI replies.
     */
    fun extractMutations(text: String): List<VariableMutation> {
        if (!text.contains("{{")) return emptyList()
        return MUTATION_MACRO_REGEX.findAll(text).mapNotNull { match ->
            val fn = match.groupValues[1].lowercase()
            val key = match.groupValues[2].trim()
            val value = match.groupValues[3].trim()
            if (key.isEmpty()) return@mapNotNull null
            when (fn) {
                "setglobalvar" -> VariableMutation(VariableScope.GLOBAL, key, value, isAdditive = false)
                "addvar" -> VariableMutation(VariableScope.SESSION, key, value, isAdditive = true)
                else -> VariableMutation(VariableScope.SESSION, key, value, isAdditive = false)
            }
        }.toList()
    }

    /**
     * Parses Quick Action `SET_VARIABLE` payload syntax:
     * Supports multiple lines separated by newline or `;`, e.g.:
     *   好感度+=5
     *   地点=星穹站台
     *   金币-=10
     */
    fun parseQuickVariableExpression(payload: String): List<VariableMutation> {
        return payload.split("\n", ";", "；")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                when {
                    line.contains("+=") -> {
                        val (k, v) = line.split("+=", limit = 2)
                        if (k.isBlank()) null
                        else VariableMutation(VariableScope.SESSION, k.trim(), v.trim(), isAdditive = true)
                    }
                    line.contains("-=") -> {
                        val (k, v) = line.split("-=", limit = 2)
                        val delta = v.trim().toDoubleOrNull()?.let { (-it).toString() } ?: "-${v.trim()}"
                        if (k.isBlank()) null
                        else VariableMutation(VariableScope.SESSION, k.trim(), delta, isAdditive = true)
                    }
                    line.contains("=") -> {
                        val (k, v) = line.split("=", limit = 2)
                        if (k.isBlank()) null
                        else VariableMutation(VariableScope.SESSION, k.trim(), v.trim(), isAdditive = false)
                    }
                    else -> null
                }
            }
    }

    fun applyAdditiveValue(currentRaw: String?, deltaRaw: String): String {
        val currentNum = currentRaw?.trim()?.toDoubleOrNull()
        val deltaNum = deltaRaw.trim().toDoubleOrNull()
        if (currentNum != null && deltaNum != null) {
            val sum = currentNum + deltaNum
            return if (sum == sum.toLong().toDouble()) sum.toLong().toString() else "%.2f".format(sum)
        }
        return if (currentRaw.isNullOrBlank()) deltaRaw else "$currentRaw$deltaRaw"
    }

    fun formatVisibleVariablesSummary(resolvedVisibleMap: Map<String, String>): String {
        val visible = resolvedVisibleMap.filterKeys { !it.startsWith("$") }
        if (visible.isEmpty()) return ""
        return visible.entries.joinToString("\n") { (k, v) -> "- $k: $v" }
    }

    fun buildJsonSnapshotForWidget(resolvedMap: Map<String, String>): String {
        val obj = JSONObject()
        resolvedMap.forEach { (k, v) ->
            obj.put(k, v)
        }
        return obj.toString()
    }

    /**
     * Recursively strips any key starting with `$` if the value is a JSON object or JSON array,
     * preserving regular plain text values untouched.
     */
    fun stripDollarMetaFromJson(value: String): String {
        val trimmed = value.trim()
        if (!(trimmed.startsWith("{") && trimmed.endsWith("}")) &&
            !(trimmed.startsWith("[") && trimmed.endsWith("]"))
        ) {
            return value
        }
        return try {
            if (trimmed.startsWith("{")) {
                stripDollarKeys(JSONObject(trimmed)).toString()
            } else {
                stripDollarKeysFromArray(JSONArray(trimmed)).toString()
            }
        } catch (_: Exception) {
            value
        }
    }

    private fun stripDollarKeys(source: JSONObject): JSONObject {
        val clean = JSONObject()
        val keys = source.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            if (k.startsWith("$")) continue
            val v = source.opt(k)
            when (v) {
                is JSONObject -> clean.put(k, stripDollarKeys(v))
                is JSONArray -> clean.put(k, stripDollarKeysFromArray(v))
                else -> clean.put(k, v)
            }
        }
        return clean
    }

    private fun stripDollarKeysFromArray(source: JSONArray): JSONArray {
        val clean = JSONArray()
        for (i in 0 until source.length()) {
            val v = source.opt(i)
            when (v) {
                is JSONObject -> clean.put(stripDollarKeys(v))
                is JSONArray -> clean.put(stripDollarKeysFromArray(v))
                else -> clean.put(v)
            }
        }
        return clean
    }
}
