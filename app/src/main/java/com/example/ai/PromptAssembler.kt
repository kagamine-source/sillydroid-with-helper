package com.example.ai

import com.example.data.CharacterCardEntity
import com.example.data.ChatMessageEntity
import com.example.data.PromptBlockType
import com.example.data.PromptPresetEntity
import com.example.data.RegexRuleEntity
import com.example.data.TavernVariableEntity
import com.example.data.UserPersona
import com.example.data.WorldInfoEntryEntity
import com.example.data.WorldInfoPosition
import com.example.util.ReasoningTextParser
import com.example.util.TavernRegexEngine
import com.example.util.TavernVariableMacroEngine

data class AssembledChatTurn(
    val role: String, // "system", "user", "assistant"
    val label: String,
    val content: String
)

data class AssembledPromptResult(
    val turns: List<AssembledChatTurn>,
    val triggeredWorldInfo: List<WorldInfoEntryEntity>,
    val estimatedTokens: Int,
    val fullPlainPrompt: String
)

object PromptAssembler {

    /**
     * Scans recent messages and builds the complete ordered SillyTavern prompt context,
     * integrating layered Variables (`$`-meta stripped), Extended Macros, and Prompt-side Regex rules.
     */
    fun assemble(
        character: CharacterCardEntity,
        persona: UserPersona,
        preset: PromptPresetEntity,
        allWorldInfo: List<WorldInfoEntryEntity>,
        chatHistory: List<ChatMessageEntity>,
        extraInstruction: String? = null,
        sessionId: String? = null,
        regexRules: List<RegexRuleEntity> = emptyList(),
        variables: List<TavernVariableEntity> = emptyList(),
        autoInjectVariables: Boolean = true
    ): AssembledPromptResult {
        val charName = character.name
        val userName = persona.name

        fun replaceMacros(raw: String, messageId: String? = null): String {
            return TavernVariableMacroEngine.resolveMacros(
                raw = raw,
                charName = charName,
                userName = userName,
                allVariables = variables,
                characterId = character.id,
                sessionId = sessionId,
                messageId = messageId,
                forPrompt = true
            )
        }

        // 1. Scan recent chat messages for World Info keyword triggers (ignoring hidden CoT reasoning)
        val scanWindowCount = preset.wiScanDepth.coerceAtLeast(1)
        val scanTexts = chatHistory.takeLast(scanWindowCount).joinToString("\n") {
            ReasoningTextParser.stripThinkingBlocks(it.currentText)
        }
        val applicableEntries = allWorldInfo.filter { entry ->
            entry.enabled && (entry.characterId.isNullOrBlank() || entry.characterId == character.id)
        }

        val triggeredEntries = applicableEntries.filter { entry ->
            if (entry.constant) {
                true
            } else {
                val primaryHit = entry.primaryKeys.any { key ->
                    matchesKey(scanTexts, key)
                }
                val secondaryHit = if (entry.secondaryKeys.isEmpty()) {
                    true
                } else {
                    entry.secondaryKeys.any { secKey -> matchesKey(scanTexts, secKey) }
                }
                primaryHit && secondaryHit
            }
        }.sortedBy { it.insertionOrder }

        val wiBefore = triggeredEntries.filter { it.positionEnum == WorldInfoPosition.BEFORE_CHAR }
        val wiAfter = triggeredEntries.filter { it.positionEnum == WorldInfoPosition.AFTER_CHAR }
        val wiAnTop = triggeredEntries.filter { it.positionEnum == WorldInfoPosition.AN_TOP }
        val wiDepth = triggeredEntries.filter { it.positionEnum == WorldInfoPosition.DEPTH }

        // Check whether any visible (non-`$`) scoped variables exist for auto-injection
        val visibleVarsMap = TavernVariableMacroEngine.buildResolvedMap(
            allVariables = variables,
            characterId = character.id,
            sessionId = sessionId,
            stripHiddenMeta = true
        )
        val visibleVarsText = TavernVariableMacroEngine.formatVisibleVariablesSummary(visibleVarsMap)
        val presetAlreadyReferencesVars = preset.promptBlocks.any {
            it.enabled && (
                it.content.contains("{{format_variables}}", ignoreCase = true) ||
                    it.content.contains("{{vars}}", ignoreCase = true)
                )
        } || preset.authorsNote.contains("{{format_variables}}", ignoreCase = true)

        // 2. Assemble blocks in the exact order defined by the user's active PromptPreset
        val turns = mutableListOf<AssembledChatTurn>()
        val emittedSingletons = HashSet<PromptBlockType>()
        var charSysOverrideApplied = false
        var charPhiApplied = false

        for (block in preset.promptBlocks) {
            if (!block.enabled) continue

            when (block.type) {
                PromptBlockType.MAIN_SYSTEM -> {
                    val sysText = if (!charSysOverrideApplied && character.systemPromptOverride.isNotBlank()) {
                        charSysOverrideApplied = true
                        character.systemPromptOverride
                    } else {
                        block.content
                    }
                    if (sysText.isNotBlank()) {
                        turns.add(
                            AssembledChatTurn(
                                role = "system",
                                label = block.title,
                                content = replaceMacros(sysText)
                            )
                        )
                    }
                }
                PromptBlockType.WORLD_INFO_BEFORE -> {
                    if (!emittedSingletons.add(PromptBlockType.WORLD_INFO_BEFORE)) continue
                    if (wiBefore.isNotEmpty()) {
                        val combined = wiBefore.joinToString("\n\n") { replaceMacros(it.content) }
                        turns.add(
                            AssembledChatTurn(
                                role = "system",
                                label = "世界书 (角色设定前): ${wiBefore.joinToString { it.title }}",
                                content = combined
                            )
                        )
                    }
                }
                PromptBlockType.CHAR_DEFINITIONS -> {
                    if (!emittedSingletons.add(PromptBlockType.CHAR_DEFINITIONS)) continue
                    val sb = StringBuilder()
                    sb.appendLine("[Character Profile: $charName]")
                    if (character.description.isNotBlank()) {
                        sb.appendLine("Description: ${replaceMacros(character.description)}")
                    }
                    if (character.personality.isNotBlank()) {
                        sb.appendLine("Personality: ${replaceMacros(character.personality)}")
                    }
                    if (character.scenario.isNotBlank()) {
                        sb.appendLine("Scenario: ${replaceMacros(character.scenario)}")
                    }
                    turns.add(
                        AssembledChatTurn(
                            role = "system",
                            label = "角色核心设定 ($charName)",
                            content = sb.toString().trim()
                        )
                    )
                }
                PromptBlockType.WORLD_INFO_AFTER -> {
                    if (!emittedSingletons.add(PromptBlockType.WORLD_INFO_AFTER)) continue
                    if (wiAfter.isNotEmpty()) {
                        val combined = wiAfter.joinToString("\n\n") { replaceMacros(it.content) }
                        turns.add(
                            AssembledChatTurn(
                                role = "system",
                                label = "世界书 (角色设定后): ${wiAfter.joinToString { it.title }}",
                                content = combined
                            )
                        )
                    }
                }
                PromptBlockType.USER_PERSONA -> {
                    if (!emittedSingletons.add(PromptBlockType.USER_PERSONA)) continue
                    if (persona.description.isNotBlank()) {
                        turns.add(
                            AssembledChatTurn(
                                role = "system",
                                label = "玩家人设 ($userName)",
                                content = "[User Persona - $userName (${persona.title})]: ${replaceMacros(persona.description)}"
                            )
                        )
                    }
                }
                PromptBlockType.EXAMPLES_DIALOGUE -> {
                    if (!emittedSingletons.add(PromptBlockType.EXAMPLES_DIALOGUE)) continue
                    if (character.mesExample.isNotBlank()) {
                        turns.add(
                            AssembledChatTurn(
                                role = "system",
                                label = "对话示例 (Example Dialogue)",
                                content = "[Example Dialogue — Tone & Formatting Reference]\n${replaceMacros(character.mesExample)}"
                            )
                        )
                    }
                }
                PromptBlockType.AUTHORS_NOTE -> {
                    if (!emittedSingletons.add(PromptBlockType.AUTHORS_NOTE)) continue
                    val anText = buildString {
                        if (wiAnTop.isNotEmpty()) {
                            appendLine(wiAnTop.joinToString("\n") { replaceMacros(it.content) })
                        }
                        if (preset.authorsNote.isNotBlank()) {
                            append("[Author's Note: ${replaceMacros(preset.authorsNote)}]")
                        }
                    }.trim()
                    if (anText.isNotBlank() && preset.authorsNoteDepth == 0) {
                        turns.add(
                            AssembledChatTurn(
                                role = "system",
                                label = "作者注释与世界书置顶 (Author's Note)",
                                content = anText
                            )
                        )
                    }
                }
                PromptBlockType.CHAT_HISTORY -> {
                    if (!emittedSingletons.add(PromptBlockType.CHAT_HISTORY)) continue
                    // Auto-inject visible non-$ variables right before chat history if enabled
                    if (autoInjectVariables && visibleVarsText.isNotBlank() && !presetAlreadyReferencesVars) {
                        turns.add(
                            AssembledChatTurn(
                                role = "system",
                                label = "当前状态变量 (${visibleVarsMap.size} 项)",
                                content = "[Current Session Variables]\n$visibleVarsText"
                            )
                        )
                    }

                    val recentHistory = chatHistory.takeLast(24)
                    val totalRecent = recentHistory.size
                    val historyList = recentHistory.mapIndexed { idx, msg ->
                        val depthFromEnd = (totalRecent - 1 - idx).coerceAtLeast(0)
                        val stripped = ReasoningTextParser.stripThinkingBlocks(msg.currentText)
                        val macroExpanded = replaceMacros(stripped, messageId = msg.id)
                        val regexCleaned = TavernRegexEngine.applyForPrompt(
                            text = macroExpanded,
                            isUser = msg.isUser,
                            characterId = character.id,
                            rules = regexRules,
                            depthFromEnd = depthFromEnd
                        )
                        AssembledChatTurn(
                            role = if (msg.isUser) "user" else "assistant",
                            label = if (msg.isUser) userName else charName,
                            content = regexCleaned
                        )
                    }.toMutableList()

                    // Inject Depth-based World Info entries
                    wiDepth.forEach { entry ->
                        val targetIdx = (historyList.size - entry.depth).coerceIn(0, historyList.size)
                        historyList.add(
                            targetIdx,
                            AssembledChatTurn(
                                role = "system",
                                label = "世界书 @Depth ${entry.depth}: ${entry.title}",
                                content = replaceMacros(entry.content)
                            )
                        )
                    }

                    // Inject Author's Note at depth > 0 if enabled in preset
                    val anBlockEnabled = preset.promptBlocks.any {
                        it.type == PromptBlockType.AUTHORS_NOTE && it.enabled
                    }
                    if (anBlockEnabled && preset.authorsNoteDepth > 0) {
                        val anCombined = buildString {
                            if (wiAnTop.isNotEmpty()) {
                                appendLine(wiAnTop.joinToString("\n") { replaceMacros(it.content) })
                            }
                            if (preset.authorsNote.isNotBlank()) {
                                append("[Author's Note: ${replaceMacros(preset.authorsNote)}]")
                            }
                        }.trim()
                        if (anCombined.isNotBlank()) {
                            val insertIdx = (historyList.size - preset.authorsNoteDepth)
                                .coerceIn(0, historyList.size)
                            historyList.add(
                                insertIdx,
                                AssembledChatTurn(
                                    role = "system",
                                    label = "作者注释 (@Depth ${preset.authorsNoteDepth})",
                                    content = anCombined
                                )
                            )
                        }
                    }

                    turns.addAll(historyList)
                }
                PromptBlockType.POST_HISTORY_JAILBREAK -> {
                    val combinedPhi = buildString {
                        if (block.content.isNotBlank()) {
                            appendLine(replaceMacros(block.content))
                        }
                        if (!charPhiApplied && character.postHistoryInstructions.isNotBlank()) {
                            charPhiApplied = true
                            append("[Character Style Note: ${replaceMacros(character.postHistoryInstructions)}]")
                        }
                    }.trim()
                    if (combinedPhi.isNotBlank()) {
                        turns.add(
                            AssembledChatTurn(
                                role = "system",
                                label = "后置指令 (Post-History Instructions)",
                                content = combinedPhi
                            )
                        )
                    }
                }
                PromptBlockType.CUSTOM_PROMPT -> {
                    if (block.content.isNotBlank()) {
                        turns.add(
                            AssembledChatTurn(
                                role = block.role,
                                label = block.title,
                                content = replaceMacros(block.content)
                            )
                        )
                    }
                }
            }
        }

        if (!extraInstruction.isNullOrBlank()) {
            turns.add(
                AssembledChatTurn(
                    role = "system",
                    label = "即时导演指令",
                    content = replaceMacros(extraInstruction)
                )
            )
        }

        val fullPlain = turns.joinToString("\n\n") { turn ->
            when (turn.role) {
                "user" -> "$userName: ${turn.content}"
                "assistant" -> "$charName: ${turn.content}"
                else -> turn.content
            }
        } + "\n\n$charName:"

        val estimatedTokens = (fullPlain.length * 0.65).toInt().coerceAtLeast(1)

        return AssembledPromptResult(
            turns = turns,
            triggeredWorldInfo = triggeredEntries,
            estimatedTokens = estimatedTokens,
            fullPlainPrompt = fullPlain
        )
    }

    private fun matchesKey(haystack: String, rawKey: String): Boolean {
        val key = rawKey.trim()
        if (key.isEmpty()) return false
        return if (key.startsWith("/") && key.endsWith("/") && key.length > 2) {
            try {
                val pattern = Regex(key.substring(1, key.length - 1), RegexOption.IGNORE_CASE)
                pattern.containsMatchIn(haystack)
            } catch (_: Exception) {
                haystack.contains(key, ignoreCase = true)
            }
        } else {
            haystack.contains(key, ignoreCase = true)
        }
    }
}
