package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

enum class WorldInfoPosition(val label: String, val desc: String) {
    BEFORE_CHAR("角色设定前 (↑Char)", "在角色核心描述之前注入，作为宏观世界观背景"),
    AFTER_CHAR("角色设定后 (↓Char)", "紧随角色性格与场景之后注入，强化细节设定"),
    AN_TOP("作者注释旁 (Author Note)", "靠近最新对话轮次注入，对当前回复影响极强"),
    DEPTH("指定对话深度 (@Depth)", "按距离最新消息的轮数深度精确插入上下文中")
}

enum class PromptBlockType(val code: String, val badge: String) {
    MAIN_SYSTEM("MAIN_SYSTEM", "SYS"),
    WORLD_INFO_BEFORE("WORLD_INFO_BEFORE", "WI↑"),
    CHAR_DEFINITIONS("CHAR_DEFINITIONS", "CHAR"),
    USER_PERSONA("USER_PERSONA", "USER"),
    WORLD_INFO_AFTER("WORLD_INFO_AFTER", "WI↓"),
    EXAMPLES_DIALOGUE("EXAMPLES_DIALOGUE", "MES"),
    AUTHORS_NOTE("AUTHORS_NOTE", "A/N"),
    CHAT_HISTORY("CHAT_HISTORY", "CHAT"),
    POST_HISTORY_JAILBREAK("POST_HISTORY_JAILBREAK", "PHI"),
    CUSTOM_PROMPT("CUSTOM_PROMPT", "CUSTOM")
}

data class PromptBlock(
    val id: String,
    val title: String,
    val type: PromptBlockType,
    val role: String = "system", // "system", "user", "assistant"
    val enabled: Boolean = true,
    val content: String = "",
    val isMarker: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("type", type.name)
        put("role", role)
        put("enabled", enabled)
        put("content", content)
        put("isMarker", isMarker)
    }

    companion object {
        private val SINGLETON_MARKER_TYPES = setOf(
            PromptBlockType.WORLD_INFO_BEFORE,
            PromptBlockType.CHAR_DEFINITIONS,
            PromptBlockType.USER_PERSONA,
            PromptBlockType.WORLD_INFO_AFTER,
            PromptBlockType.EXAMPLES_DIALOGUE,
            PromptBlockType.AUTHORS_NOTE,
            PromptBlockType.CHAT_HISTORY
        )

        fun mapSillyTavernIdentifierToType(identifier: String, isMarker: Boolean): PromptBlockType? {
            return when (identifier.trim().lowercase()) {
                "main", "main_system" -> PromptBlockType.MAIN_SYSTEM
                "worldinfobefore", "world_info_before" -> PromptBlockType.WORLD_INFO_BEFORE
                "chardescription", "char_definitions" -> PromptBlockType.CHAR_DEFINITIONS
                // SillyDroid's CHAR_DEFINITIONS already combines description + personality + scenario
                "charpersonality", "scenario" -> null
                "personadescription", "user_persona" -> PromptBlockType.USER_PERSONA
                "worldinfoafter", "world_info_after" -> PromptBlockType.WORLD_INFO_AFTER
                "dialogueexamples", "examples_dialogue" -> PromptBlockType.EXAMPLES_DIALOGUE
                "authorsnote", "authornote", "authors_note" -> PromptBlockType.AUTHORS_NOTE
                "chathistory", "chat_history" -> PromptBlockType.CHAT_HISTORY
                "jailbreak", "post_history_jailbreak" -> PromptBlockType.POST_HISTORY_JAILBREAK
                else -> if (isMarker) null else PromptBlockType.CUSTOM_PROMPT
            }
        }

        fun fromJson(obj: JSONObject, fallbackIndex: Int = 0): PromptBlock {
            val rawId = obj.optString("id", "").ifBlank {
                obj.optString("identifier", "")
            }.ifBlank { "block_$fallbackIndex" }

            val rawMarker = if (obj.has("isMarker")) {
                obj.optBoolean("isMarker", false)
            } else {
                obj.optBoolean("marker", false)
            }

            val typeStr = obj.optString("type", "")
            val parsedType = if (typeStr.isNotBlank()) {
                try {
                    PromptBlockType.valueOf(typeStr)
                } catch (_: Exception) {
                    mapSillyTavernIdentifierToType(rawId, rawMarker) ?: PromptBlockType.CUSTOM_PROMPT
                }
            } else {
                mapSillyTavernIdentifierToType(rawId, rawMarker) ?: PromptBlockType.CUSTOM_PROMPT
            }

            val rawTitle = obj.optString("title", "").ifBlank {
                obj.optString("name", "")
            }.ifBlank {
                when (parsedType) {
                    PromptBlockType.MAIN_SYSTEM -> "主系统指令 (Main Prompt)"
                    PromptBlockType.WORLD_INFO_BEFORE -> "世界书 · 角色设定前"
                    PromptBlockType.CHAR_DEFINITIONS -> "角色核心设定"
                    PromptBlockType.USER_PERSONA -> "玩家人设"
                    PromptBlockType.WORLD_INFO_AFTER -> "世界书 · 角色设定后"
                    PromptBlockType.EXAMPLES_DIALOGUE -> "对话示例"
                    PromptBlockType.AUTHORS_NOTE -> "作者注释"
                    PromptBlockType.CHAT_HISTORY -> "对话历史"
                    PromptBlockType.POST_HISTORY_JAILBREAK -> "后置指令 (PHI / Jailbreak)"
                    PromptBlockType.CUSTOM_PROMPT -> "提示词模块 #${fallbackIndex + 1}"
                }
            }

            val resolvedIsMarker = rawMarker || parsedType in SINGLETON_MARKER_TYPES
            val role = obj.optString("role", "system").ifBlank { "system" }

            return PromptBlock(
                id = rawId,
                title = rawTitle,
                type = parsedType,
                role = role,
                enabled = obj.optBoolean("enabled", true),
                content = obj.optString("content", ""),
                isMarker = resolvedIsMarker
            )
        }

        fun deduplicate(blocks: List<PromptBlock>): List<PromptBlock> {
            val seenIds = HashSet<String>()
            val seenSingletons = HashSet<PromptBlockType>()
            val result = ArrayList<PromptBlock>(blocks.size)
            for (block in blocks) {
                val normalizedId = block.id.trim().lowercase()
                if (normalizedId.isNotEmpty() && !seenIds.add(normalizedId)) continue
                if (block.type in SINGLETON_MARKER_TYPES && !seenSingletons.add(block.type)) continue
                result.add(block)
            }
            return result
        }

        fun listToJson(blocks: List<PromptBlock>): String {
            val arr = JSONArray()
            deduplicate(blocks).forEach { arr.put(it.toJson()) }
            return arr.toString()
        }

        fun listFromJson(json: String): List<PromptBlock> {
            if (json.isBlank()) return emptyList()
            return try {
                val arr = JSONArray(json)
                val parsed = (0 until arr.length()).mapNotNull { idx ->
                    val item = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val rawId = item.optString("id", "").ifBlank { item.optString("identifier", "") }
                    val isMarker = if (item.has("isMarker")) item.optBoolean("isMarker", false) else item.optBoolean("marker", false)
                    // Skip redundant ST charPersonality/scenario markers when reading legacy raw JSON
                    if (item.optString("type", "").isBlank() &&
                        rawId.lowercase() in setOf("charpersonality", "scenario") &&
                        isMarker
                    ) {
                        return@mapNotNull null
                    }
                    fromJson(item, fallbackIndex = idx)
                }
                deduplicate(parsed)
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

@Entity(tableName = "characters")
data class CharacterCardEntity(
    @PrimaryKey val id: String,
    val name: String,
    val subtitle: String,
    val avatarResName: String,
    val customAvatarPath: String? = null,
    val description: String,
    val personality: String,
    val scenario: String,
    val firstMessage: String,
    val alternateGreetingsJson: String = "[]",
    val mesExample: String = "",
    val systemPromptOverride: String = "",
    val postHistoryInstructions: String = "",
    val creatorNotes: String = "",
    val tagsCsv: String = "",
    val accentColorHex: String = "#9B8CFF",
    val createdAt: Long = System.currentTimeMillis()
) {
    val allGreetings: List<String>
        get() {
            val extras = try {
                val arr = JSONArray(alternateGreetingsJson)
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
            } catch (_: Exception) {
                emptyList()
            }
            return listOf(firstMessage) + extras
        }

    val tags: List<String>
        get() = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Entity(tableName = "world_info_entries")
data class WorldInfoEntryEntity(
    @PrimaryKey val id: String,
    val characterId: String? = null, // null or empty = Global World Book
    val title: String,
    val keysCsv: String,
    val secondaryKeysCsv: String = "",
    val content: String,
    val enabled: Boolean = true,
    val constant: Boolean = false,
    val position: String = WorldInfoPosition.BEFORE_CHAR.name,
    val depth: Int = 4,
    val insertionOrder: Int = 100
) {
    val primaryKeys: List<String>
        get() = keysCsv.split(",", "，").map { it.trim() }.filter { it.isNotEmpty() }

    val secondaryKeys: List<String>
        get() = secondaryKeysCsv.split(",", "，").map { it.trim() }.filter { it.isNotEmpty() }

    val positionEnum: WorldInfoPosition
        get() = try {
            WorldInfoPosition.valueOf(position)
        } catch (_: Exception) {
            WorldInfoPosition.BEFORE_CHAR
        }
}

@Entity(tableName = "prompt_presets")
data class PromptPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val isActive: Boolean = false,
    val temperature: Float = 0.92f,
    val topP: Float = 0.95f,
    val topK: Int = 40,
    val maxContextTokens: Int = 16384,
    val maxResponseTokens: Int = 4096,
    val repetitionPenalty: Float = 1.08f,
    val wiScanDepth: Int = 5,
    val authorsNote: String = "",
    val authorsNoteDepth: Int = 2,
    val promptBlocksJson: String
) {
    val promptBlocks: List<PromptBlock>
        get() = PromptBlock.listFromJson(promptBlocksJson)
}

@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val characterId: String,
    val title: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val characterId: String,
    val sessionId: String = "",
    val isUser: Boolean,
    val speakerName: String,
    val swipesJson: String, // JSONArray of string variants
    val activeSwipeIndex: Int = 0,
    val triggeredWorldInfoCsv: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    val swipes: List<String>
        get() = try {
            val arr = JSONArray(swipesJson)
            val list = (0 until arr.length()).map { arr.optString(it, "") }
            if (list.isEmpty()) listOf("") else list
        } catch (_: Exception) {
            listOf(swipesJson)
        }

    val currentText: String
        get() {
            val list = swipes
            val idx = activeSwipeIndex.coerceIn(0, (list.size - 1).coerceAtLeast(0))
            return list.getOrElse(idx) { "" }
        }

    val triggeredWorldInfoTitles: List<String>
        get() = triggeredWorldInfoCsv.split("|").map { it.trim() }.filter { it.isNotEmpty() }

    companion object {
        fun encodeSwipes(list: List<String>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it) }
            return arr.toString()
        }
    }
}

@Entity(tableName = "user_personas")
data class UserPersona(
    @PrimaryKey val id: String,
    val name: String,
    val title: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis()
)

enum class AiEngineMode(val label: String, val badge: String) {
    CUSTOM_OPENAI("自定义 OpenAI 兼容接口 (以拉取模型为准)", "自定义 API"),
    LOCAL_VN_DIRECTOR("离线本地测试引擎 (仅无网演示用)", "离线测试")
}

enum class ReasoningParamFormat(val label: String, val desc: String) {
    AUTO_UPSTREAM("自动匹配上游", "按 Base URL 自动匹配 OpenAI / Gemini / DeepSeek / OpenRouter 官方思考字段"),
    OPENAI_REASONING_EFFORT("reasoning_effort", "顶层发送 reasoning_effort（适配 OpenAI、Gemini OpenAI 兼容层及通用中转）"),
    DEEPSEEK_THINKING_AND_EFFORT("DeepSeek thinking", "发送 thinking:{type} 与 reasoning_effort（对齐 DeepSeek 官方接口规范）"),
    OPENROUTER_REASONING_OBJECT("OpenRouter reasoning", "发送 reasoning:{effort} / reasoning:{enabled:false}（对齐 OpenRouter 官方规范）"),
    DISABLED("禁用不传参", "请求中完全省略思考参数，交由上游默认控制")
}

const val DEFAULT_UPSTREAM_REASONING_LEVELS = "off,none,minimal,low,medium,high,xhigh,max"

fun parseReasoningLevelsCsv(csv: String): List<String> {
    val parsed = csv.split(",", "，", "\n", " ")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
    return if (parsed.isEmpty()) listOf("off") else parsed
}

fun formatReasoningLevelLabel(level: String): String {
    return when (level.trim().lowercase()) {
        "off", "default" -> "跟随上游默认"
        "none", "disabled" -> "none (关闭思考)"
        "minimal" -> "minimal (极低)"
        "low" -> "low (轻度)"
        "medium" -> "medium (中等)"
        "high" -> "high (深度)"
        "xhigh" -> "xhigh (超深)"
        "max" -> "max (最大)"
        else -> level.trim()
    }
}

fun formatReasoningLevelShort(level: String): String {
    return when (level.trim().lowercase()) {
        "off", "default" -> "默认"
        "none", "disabled" -> "关"
        else -> level.trim()
    }
}

@Entity(tableName = "api_profiles")
data class ApiProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val engineMode: String = AiEngineMode.CUSTOM_OPENAI.name,
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val availableModelsJson: String = "[]",
    val streamEnabled: Boolean = true,
    val reasoningEffort: String = "off",
    val reasoningFormat: String = ReasoningParamFormat.AUTO_UPSTREAM.name,
    val reasoningLevelsCsv: String = DEFAULT_UPSTREAM_REASONING_LEVELS,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val engineModeEnum: AiEngineMode
        get() = try {
            AiEngineMode.valueOf(engineMode)
        } catch (_: Exception) {
            AiEngineMode.CUSTOM_OPENAI
        }

    val reasoningFormatEnum: ReasoningParamFormat
        get() = try {
            ReasoningParamFormat.valueOf(reasoningFormat)
        } catch (_: Exception) {
            ReasoningParamFormat.AUTO_UPSTREAM
        }

    val availableModels: List<String>
        get() = try {
            val arr = JSONArray(availableModelsJson)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        } catch (_: Exception) {
            emptyList()
        }

    companion object {
        fun encodeModels(models: List<String>): String {
            val arr = JSONArray()
            models.distinct().forEach { arr.put(it) }
            return arr.toString()
        }
    }
}

data class ApiConnectionConfig(
    val engineMode: AiEngineMode = AiEngineMode.CUSTOM_OPENAI,
    val customBaseUrl: String = "",
    val customApiKey: String = "",
    val customModel: String = "",
    val availableCustomModels: List<String> = emptyList(),
    val streamEnabled: Boolean = true,
    val reasoningEffort: String = "off",
    val reasoningFormat: ReasoningParamFormat = ReasoningParamFormat.AUTO_UPSTREAM,
    val reasoningLevelsCsv: String = DEFAULT_UPSTREAM_REASONING_LEVELS,
    val activeProfileId: String? = null
) {
    val reasoningLevels: List<String>
        get() = parseReasoningLevelsCsv(reasoningLevelsCsv)
}

@Entity(tableName = "regex_rules")
data class RegexRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val characterId: String? = null, // null or empty = Global
    val findRegex: String,
    val replaceString: String = "",
    val enabled: Boolean = true,
    val applyToUser: Boolean = false,
    val applyToAi: Boolean = true,
    val affectDisplay: Boolean = true,
    val affectPrompt: Boolean = false,
    val minDepth: Int = 0,
    val maxDepth: Int = 999,
    val orderIndex: Int = 100
)

enum class VariableScope(val label: String, val badge: String) {
    SESSION("当前存档", "存档"),
    CHARACTER("当前角色", "角色"),
    GLOBAL("全局共享", "全局"),
    MESSAGE("单条楼层", "楼层")
}

@Entity(tableName = "tavern_variables")
data class TavernVariableEntity(
    @PrimaryKey val id: String,
    val scope: String = VariableScope.SESSION.name,
    val scopeId: String = "", // "" for GLOBAL, characterId, sessionId, or messageId
    val varKey: String,
    val varValue: String,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val scopeEnum: VariableScope
        get() = try {
            VariableScope.valueOf(scope)
        } catch (_: Exception) {
            VariableScope.SESSION
        }

    val isHiddenMeta: Boolean
        get() = varKey.trim().startsWith("$")
}

enum class QuickActionType(val label: String, val desc: String) {
    SEND_MESSAGE("直接发送指令", "点击后立即解析宏并作为玩家发言发送给 AI"),
    INSERT_INPUT("填入输入框", "点击后将模板文本追加到输入框，方便二次编辑"),
    SET_VARIABLE("修改存档变量", "格式为「变量名=值」或「变量名+=数值」，一键更新变量"),
    RUN_SUMMARY("触发后台总结", "在后台静默总结当前剧情并写入记忆")
}

@Entity(tableName = "quick_actions")
data class QuickActionEntity(
    @PrimaryKey val id: String,
    val label: String,
    val characterId: String? = null, // null or empty = Global
    val actionType: String = QuickActionType.SEND_MESSAGE.name,
    val payload: String = "",
    val enabled: Boolean = true,
    val orderIndex: Int = 100
) {
    val actionTypeEnum: QuickActionType
        get() = try {
            QuickActionType.valueOf(actionType)
        } catch (_: Exception) {
            QuickActionType.SEND_MESSAGE
        }
}

enum class SummaryWriteTarget(val label: String, val desc: String) {
    WORLD_INFO("写入专属世界书词条", "自动创建/更新当前存档的常驻世界书词条，角色设定后自动注入"),
    AUTHORS_NOTE("写入预设作者注释", "自动同步到当前预设的 Author's Note，紧贴最新对话生效")
}

const val DEFAULT_AUTO_SUMMARY_PROMPT =
    "请将以上对话剧情提炼为简明、客观的中文记忆摘要（控制在 220 字以内）：\n" +
    "1. 保留关键事件进展、时间地点变化、角色关系与承诺；\n" +
    "2. 忽略寒暄与状态栏代码，直接输出纯文本摘要，不要加前缀解释。"

data class AutoSummaryConfig(
    val enabled: Boolean = false,
    val everyNTurns: Int = 6,
    val summaryModel: String = "", // blank = follow current active model
    val writeTarget: SummaryWriteTarget = SummaryWriteTarget.WORLD_INFO,
    val summaryPrompt: String = DEFAULT_AUTO_SUMMARY_PROMPT
)

