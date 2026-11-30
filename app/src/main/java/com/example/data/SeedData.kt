package com.example.data

import org.json.JSONArray

object SeedData {

    fun defaultPromptBlocks(styleHint: String = "细腻的二次元视觉小说与轻小说文风"): List<PromptBlock> = listOf(
        PromptBlock(
            id = "blk_main_sys",
            title = "主系统提示词 (Main System Prompt)",
            type = PromptBlockType.MAIN_SYSTEM,
            role = "system",
            enabled = true,
            content = "Write {{char}}'s next reply in a fictional interactive visual novel roleplay with {{user}}. " +
                "Adopt a vivid $styleHint. Enclose spoken dialogue in quotation marks (\"...\") and describe physical actions, facial expressions, sensory atmosphere, and inner thoughts inside asterisks (*...*). " +
                "Stay strictly in character as {{char}}, never speak or act on behalf of {{user}}, and drive the plot forward naturally."
        ),
        PromptBlock(
            id = "blk_wi_before",
            title = "世界书设定·角色前 (World Info ↑Char)",
            type = PromptBlockType.WORLD_INFO_BEFORE,
            role = "system",
            enabled = true,
            isMarker = true
        ),
        PromptBlock(
            id = "blk_char_defs",
            title = "角色设定与场景 (Character & Scenario)",
            type = PromptBlockType.CHAR_DEFINITIONS,
            role = "system",
            enabled = true,
            isMarker = true
        ),
        PromptBlock(
            id = "blk_wi_after",
            title = "世界书设定·角色后 (World Info ↓Char)",
            type = PromptBlockType.WORLD_INFO_AFTER,
            role = "system",
            enabled = true,
            isMarker = true
        ),
        PromptBlock(
            id = "blk_user_persona",
            title = "玩家人设 (User Persona)",
            type = PromptBlockType.USER_PERSONA,
            role = "system",
            enabled = true,
            isMarker = true
        ),
        PromptBlock(
            id = "blk_mes_example",
            title = "角色对话范例 (Dialogue Examples)",
            type = PromptBlockType.EXAMPLES_DIALOGUE,
            role = "system",
            enabled = true,
            isMarker = true
        ),
        PromptBlock(
            id = "blk_chat_history",
            title = "多轮对话历史 (Chat History)",
            type = PromptBlockType.CHAT_HISTORY,
            role = "system",
            enabled = true,
            isMarker = true
        ),
        PromptBlock(
            id = "blk_authors_note",
            title = "作者注释与记忆摘要 (Author's Note)",
            type = PromptBlockType.AUTHORS_NOTE,
            role = "system",
            enabled = true,
            isMarker = true
        ),
        PromptBlock(
            id = "blk_post_history",
            title = "后置指令与风格强化 (Post-History Instructions)",
            type = PromptBlockType.POST_HISTORY_JAILBREAK,
            role = "system",
            enabled = true,
            content = "[System Note: Maintain immersive visual novel pacing. Balance expressive *action/expression narration* with natural \"spoken lines\" suited to {{char}}'s personality. Keep responses engaging and mobile-readable (1-3 paragraphs).]"
        )
    )

    // No built-in default character cards; users import PNG/JSON cards or create their own.
    val starterCharacters: List<CharacterCardEntity> = emptyList()

    // No built-in character-specific lorebook entries by default.
    val starterWorldInfo: List<WorldInfoEntryEntity> = emptyList()

    val starterPresets: List<PromptPresetEntity> = listOf(
        PromptPresetEntity(
            id = "preset_vn_immersive",
            name = "标准酒馆叙事模板",
            description = "平衡动作神态描写与角色台词的标准 Prompt 积木结构，可自由增删排序",
            isActive = true,
            temperature = 0.92f,
            topP = 0.95f,
            topK = 40,
            maxContextTokens = 16384,
            maxResponseTokens = 4096,
            repetitionPenalty = 1.08f,
            wiScanDepth = 5,
            authorsNote = "",
            authorsNoteDepth = 2,
            promptBlocksJson = PromptBlock.listToJson(defaultPromptBlocks("细腻自然的交互式叙事与角色扮演文风"))
        )
    )

    val starterPersonas: List<UserPersona> = listOf(
        UserPersona(
            id = "persona_default",
            name = "旅人",
            title = "默认玩家身份",
            description = "",
            createdAt = 1000L
        )
    )

    // No hardcoded preset API profiles or default models; strictly rely on custom API imported models.
    val starterApiProfiles: List<ApiProfileEntity> = emptyList()
}
