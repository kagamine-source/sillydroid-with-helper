package com.example.util

import com.example.data.ApiProfileEntity
import com.example.data.CharacterCardEntity
import com.example.data.ChatMessageEntity
import com.example.data.ChatSessionEntity
import com.example.data.PromptPresetEntity
import com.example.data.QuickActionEntity
import com.example.data.RegexRuleEntity
import com.example.data.TavernVariableEntity
import com.example.data.UserPersona
import com.example.data.WorldInfoEntryEntity
import org.json.JSONArray
import org.json.JSONObject

data class FullBackupSnapshot(
    val characters: List<CharacterCardEntity>,
    val worldInfoEntries: List<WorldInfoEntryEntity>,
    val presets: List<PromptPresetEntity>,
    val personas: List<UserPersona>,
    val sessions: List<ChatSessionEntity>,
    val messages: List<ChatMessageEntity>,
    val apiProfiles: List<ApiProfileEntity>,
    val regexRules: List<RegexRuleEntity> = emptyList(),
    val variables: List<TavernVariableEntity> = emptyList(),
    val quickActions: List<QuickActionEntity> = emptyList()
)

object FullBackupCodec {

    private const val BACKUP_FORMAT_MAGIC = "sillydroid_full_backup_v1"

    fun exportToJson(
        snapshot: FullBackupSnapshot,
        includeApiKeys: Boolean = false
    ): String {
        val root = JSONObject().apply {
            put("format", BACKUP_FORMAT_MAGIC)
            put("schema_version", 1)
            put("exported_at", System.currentTimeMillis())
            put("api_keys_included", includeApiKeys)

            put("characters", JSONArray().apply {
                snapshot.characters.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("subtitle", c.subtitle)
                        put("avatarResName", c.avatarResName)
                        put("customAvatarPath", c.customAvatarPath ?: "")
                        put("description", c.description)
                        put("personality", c.personality)
                        put("scenario", c.scenario)
                        put("firstMessage", c.firstMessage)
                        put("alternateGreetingsJson", c.alternateGreetingsJson)
                        put("mesExample", c.mesExample)
                        put("systemPromptOverride", c.systemPromptOverride)
                        put("postHistoryInstructions", c.postHistoryInstructions)
                        put("creatorNotes", c.creatorNotes)
                        put("tagsCsv", c.tagsCsv)
                        put("accentColorHex", c.accentColorHex)
                        put("createdAt", c.createdAt)
                    })
                }
            })

            put("world_info_entries", JSONArray().apply {
                snapshot.worldInfoEntries.forEach { w ->
                    put(JSONObject().apply {
                        put("id", w.id)
                        put("characterId", w.characterId ?: "")
                        put("title", w.title)
                        put("keysCsv", w.keysCsv)
                        put("secondaryKeysCsv", w.secondaryKeysCsv)
                        put("content", w.content)
                        put("enabled", w.enabled)
                        put("constant", w.constant)
                        put("position", w.position)
                        put("depth", w.depth)
                        put("insertionOrder", w.insertionOrder)
                    })
                }
            })

            put("prompt_presets", JSONArray().apply {
                snapshot.presets.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("description", p.description)
                        put("isActive", p.isActive)
                        put("temperature", p.temperature.toDouble())
                        put("topP", p.topP.toDouble())
                        put("topK", p.topK)
                        put("maxContextTokens", p.maxContextTokens)
                        put("maxResponseTokens", p.maxResponseTokens)
                        put("repetitionPenalty", p.repetitionPenalty.toDouble())
                        put("wiScanDepth", p.wiScanDepth)
                        put("authorsNote", p.authorsNote)
                        put("authorsNoteDepth", p.authorsNoteDepth)
                        put("promptBlocksJson", p.promptBlocksJson)
                    })
                }
            })

            put("user_personas", JSONArray().apply {
                snapshot.personas.forEach { u ->
                    put(JSONObject().apply {
                        put("id", u.id)
                        put("name", u.name)
                        put("title", u.title)
                        put("description", u.description)
                        put("createdAt", u.createdAt)
                    })
                }
            })

            put("chat_sessions", JSONArray().apply {
                snapshot.sessions.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("characterId", s.characterId)
                        put("title", s.title)
                        put("updatedAt", s.updatedAt)
                    })
                }
            })

            put("chat_messages", JSONArray().apply {
                snapshot.messages.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("characterId", m.characterId)
                        put("sessionId", m.sessionId)
                        put("isUser", m.isUser)
                        put("speakerName", m.speakerName)
                        put("swipesJson", m.swipesJson)
                        put("activeSwipeIndex", m.activeSwipeIndex)
                        put("triggeredWorldInfoCsv", m.triggeredWorldInfoCsv)
                        put("timestamp", m.timestamp)
                    })
                }
            })

            put("api_profiles", JSONArray().apply {
                snapshot.apiProfiles.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("name", a.name)
                        put("engineMode", a.engineMode)
                        put("baseUrl", a.baseUrl)
                        put("apiKey", if (includeApiKeys) a.apiKey else "")
                        put("model", a.model)
                        put("availableModelsJson", a.availableModelsJson)
                        put("streamEnabled", a.streamEnabled)
                        put("reasoningEffort", a.reasoningEffort)
                        put("reasoningFormat", a.reasoningFormat)
                        put("reasoningLevelsCsv", a.reasoningLevelsCsv)
                        put("updatedAt", a.updatedAt)
                    })
                }
            })

            put("regex_rules", JSONArray().apply {
                snapshot.regexRules.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("name", r.name)
                        put("characterId", r.characterId ?: "")
                        put("findRegex", r.findRegex)
                        put("replaceString", r.replaceString)
                        put("enabled", r.enabled)
                        put("applyToUser", r.applyToUser)
                        put("applyToAi", r.applyToAi)
                        put("affectDisplay", r.affectDisplay)
                        put("affectPrompt", r.affectPrompt)
                        put("minDepth", r.minDepth)
                        put("maxDepth", r.maxDepth)
                        put("orderIndex", r.orderIndex)
                    })
                }
            })

            put("tavern_variables", JSONArray().apply {
                snapshot.variables.forEach { v ->
                    put(JSONObject().apply {
                        put("id", v.id)
                        put("scope", v.scope)
                        put("scopeId", v.scopeId)
                        put("varKey", v.varKey)
                        put("varValue", v.varValue)
                        put("updatedAt", v.updatedAt)
                    })
                }
            })

            put("quick_actions", JSONArray().apply {
                snapshot.quickActions.forEach { q ->
                    put(JSONObject().apply {
                        put("id", q.id)
                        put("label", q.label)
                        put("characterId", q.characterId ?: "")
                        put("actionType", q.actionType)
                        put("payload", q.payload)
                        put("enabled", q.enabled)
                        put("orderIndex", q.orderIndex)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun parseFromJson(jsonString: String): FullBackupSnapshot {
        val root = try {
            JSONObject(jsonString)
        } catch (e: Exception) {
            throw IllegalArgumentException("备份文件不是合法的 JSON 格式：${e.localizedMessage}")
        }

        val format = root.optString("format", "")
        if (format != BACKUP_FORMAT_MAGIC && !root.has("characters") && !root.has("chat_messages")) {
            throw IllegalArgumentException("未识别的备份格式，请选择 SillyDroid 导出的整库备份 JSON 文件")
        }

        val characters = parseArray(root.optJSONArray("characters")) { obj ->
            CharacterCardEntity(
                id = obj.optString("id").ifBlank { "char_${System.nanoTime()}" },
                name = obj.optString("name", "未命名角色"),
                subtitle = obj.optString("subtitle", ""),
                avatarResName = obj.optString("avatarResName", ""),
                customAvatarPath = obj.optString("customAvatarPath", "").ifBlank { null },
                description = obj.optString("description", ""),
                personality = obj.optString("personality", ""),
                scenario = obj.optString("scenario", ""),
                firstMessage = obj.optString("firstMessage", "你好，{{user}}！"),
                alternateGreetingsJson = obj.optString("alternateGreetingsJson", "[]"),
                mesExample = obj.optString("mesExample", ""),
                systemPromptOverride = obj.optString("systemPromptOverride", ""),
                postHistoryInstructions = obj.optString("postHistoryInstructions", ""),
                creatorNotes = obj.optString("creatorNotes", ""),
                tagsCsv = obj.optString("tagsCsv", ""),
                accentColorHex = obj.optString("accentColorHex", "#9B8CFF"),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val worldInfo = parseArray(root.optJSONArray("world_info_entries")) { obj ->
            WorldInfoEntryEntity(
                id = obj.optString("id").ifBlank { "wi_${System.nanoTime()}" },
                characterId = obj.optString("characterId", "").ifBlank { null },
                title = obj.optString("title", "词条"),
                keysCsv = obj.optString("keysCsv", ""),
                secondaryKeysCsv = obj.optString("secondaryKeysCsv", ""),
                content = obj.optString("content", ""),
                enabled = obj.optBoolean("enabled", true),
                constant = obj.optBoolean("constant", false),
                position = obj.optString("position", "BEFORE_CHAR"),
                depth = obj.optInt("depth", 4),
                insertionOrder = obj.optInt("insertionOrder", 100)
            )
        }

        val presets = parseArray(root.optJSONArray("prompt_presets")) { obj ->
            PromptPresetEntity(
                id = obj.optString("id").ifBlank { "preset_${System.nanoTime()}" },
                name = obj.optString("name", "预设方案"),
                description = obj.optString("description", ""),
                isActive = obj.optBoolean("isActive", false),
                temperature = obj.optDouble("temperature", 0.92).toFloat(),
                topP = obj.optDouble("topP", 0.95).toFloat(),
                topK = obj.optInt("topK", 40),
                maxContextTokens = obj.optInt("maxContextTokens", 16384),
                maxResponseTokens = obj.optInt("maxResponseTokens", 4096),
                repetitionPenalty = obj.optDouble("repetitionPenalty", 1.08).toFloat(),
                wiScanDepth = obj.optInt("wiScanDepth", 5),
                authorsNote = obj.optString("authorsNote", ""),
                authorsNoteDepth = obj.optInt("authorsNoteDepth", 2),
                promptBlocksJson = obj.optString("promptBlocksJson", "[]")
            )
        }

        val personas = parseArray(root.optJSONArray("user_personas")) { obj ->
            UserPersona(
                id = obj.optString("id").ifBlank { "persona_${System.nanoTime()}" },
                name = obj.optString("name", "星海旅人"),
                title = obj.optString("title", ""),
                description = obj.optString("description", ""),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val sessions = parseArray(root.optJSONArray("chat_sessions")) { obj ->
            ChatSessionEntity(
                id = obj.optString("id").ifBlank { "session_${System.nanoTime()}" },
                characterId = obj.optString("characterId", ""),
                title = obj.optString("title", "恢复存档"),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val messages = parseArray(root.optJSONArray("chat_messages")) { obj ->
            val charId = obj.optString("characterId", "")
            val rawSessionId = obj.optString("sessionId", "")
            ChatMessageEntity(
                id = obj.optString("id").ifBlank { "msg_${System.nanoTime()}" },
                characterId = charId,
                sessionId = rawSessionId.ifBlank { "session_default_$charId" },
                isUser = obj.optBoolean("isUser", false),
                speakerName = obj.optString("speakerName", ""),
                swipesJson = obj.optString("swipesJson", "[\"\"]"),
                activeSwipeIndex = obj.optInt("activeSwipeIndex", 0),
                triggeredWorldInfoCsv = obj.optString("triggeredWorldInfoCsv", ""),
                timestamp = obj.optLong("timestamp", System.currentTimeMillis())
            )
        }

        val apiProfiles = parseArray(root.optJSONArray("api_profiles")) { obj ->
            ApiProfileEntity(
                id = obj.optString("id").ifBlank { "profile_${System.nanoTime()}" },
                name = obj.optString("name", "自定义接口"),
                engineMode = obj.optString("engineMode", "CUSTOM_OPENAI"),
                baseUrl = obj.optString("baseUrl", ""),
                apiKey = obj.optString("apiKey", ""),
                model = obj.optString("model", ""),
                availableModelsJson = obj.optString("availableModelsJson", "[]"),
                streamEnabled = obj.optBoolean("streamEnabled", true),
                reasoningEffort = obj.optString("reasoningEffort", "off"),
                reasoningFormat = obj.optString("reasoningFormat", "AUTO_UPSTREAM"),
                reasoningLevelsCsv = obj.optString(
                    "reasoningLevelsCsv",
                    com.example.data.DEFAULT_UPSTREAM_REASONING_LEVELS
                ),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val regexRules = parseArray(root.optJSONArray("regex_rules")) { obj ->
            RegexRuleEntity(
                id = obj.optString("id").ifBlank { "regex_${System.nanoTime()}" },
                name = obj.optString("name", "正则规则"),
                characterId = obj.optString("characterId", "").ifBlank { null },
                findRegex = obj.optString("findRegex", ""),
                replaceString = obj.optString("replaceString", ""),
                enabled = obj.optBoolean("enabled", true),
                applyToUser = obj.optBoolean("applyToUser", false),
                applyToAi = obj.optBoolean("applyToAi", true),
                affectDisplay = obj.optBoolean("affectDisplay", true),
                affectPrompt = obj.optBoolean("affectPrompt", false),
                minDepth = obj.optInt("minDepth", 0),
                maxDepth = obj.optInt("maxDepth", 999),
                orderIndex = obj.optInt("orderIndex", 100)
            )
        }

        val variables = parseArray(root.optJSONArray("tavern_variables")) { obj ->
            TavernVariableEntity(
                id = obj.optString("id").ifBlank { "var_${System.nanoTime()}" },
                scope = obj.optString("scope", "SESSION"),
                scopeId = obj.optString("scopeId", ""),
                varKey = obj.optString("varKey", ""),
                varValue = obj.optString("varValue", ""),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val quickActions = parseArray(root.optJSONArray("quick_actions")) { obj ->
            QuickActionEntity(
                id = obj.optString("id").ifBlank { "qa_${System.nanoTime()}" },
                label = obj.optString("label", "快捷指令"),
                characterId = obj.optString("characterId", "").ifBlank { null },
                actionType = obj.optString("actionType", "SEND_MESSAGE"),
                payload = obj.optString("payload", ""),
                enabled = obj.optBoolean("enabled", true),
                orderIndex = obj.optInt("orderIndex", 100)
            )
        }

        return FullBackupSnapshot(
            characters = characters,
            worldInfoEntries = worldInfo,
            presets = presets,
            personas = personas,
            sessions = sessions,
            messages = messages,
            apiProfiles = apiProfiles,
            regexRules = regexRules,
            variables = variables,
            quickActions = quickActions
        )
    }

    private inline fun <T> parseArray(arr: JSONArray?, transform: (JSONObject) -> T): List<T> {
        if (arr == null) return emptyList()
        val list = ArrayList<T>(arr.length())
        for (i in 0 until arr.length()) {
            arr.optJSONObject(i)?.let { list.add(transform(it)) }
        }
        return list
    }
}
