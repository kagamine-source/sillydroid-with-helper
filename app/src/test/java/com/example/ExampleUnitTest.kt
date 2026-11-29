package com.example

import com.example.ai.PromptAssembler
import com.example.data.ApiConnectionConfig
import com.example.data.CharacterCardEntity
import com.example.data.ChatMessageEntity
import com.example.data.SeedData
import com.example.data.WorldInfoEntryEntity
import com.example.data.WorldInfoPosition
import com.example.data.parseReasoningLevelsCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleUnitTest {
    @Test
    fun starterDefaults_haveNoBuiltinCharactersOrPresetModels() {
        assertTrue(SeedData.starterCharacters.isEmpty())
        assertTrue(SeedData.starterApiProfiles.isEmpty())
        val defaultApi = ApiConnectionConfig()
        assertEquals("", defaultApi.customModel)
        assertTrue(defaultApi.availableCustomModels.isEmpty())
        assertEquals(listOf("off", "low", "high"), parseReasoningLevelsCsv("off, low, high, low"))
    }

    @Test
    fun promptAssembler_triggersWorldInfoAndReplacesMacros() {
        val character = CharacterCardEntity(
            id = "test_char_1",
            name = "测试角色",
            subtitle = "单元测试专用",
            avatarResName = "",
            description = "{{char}}正在与{{user}}进行对话测试。",
            personality = "理性、友善",
            scenario = "书房",
            firstMessage = "你好，{{user}}！"
        )
        val persona = SeedData.starterPersonas.first()
        val preset = SeedData.starterPresets.first()
        val worldInfo = listOf(
            WorldInfoEntryEntity(
                id = "wi_test_1",
                characterId = character.id,
                title = "古代秘典",
                keysCsv = "秘典, 卷轴",
                content = "【世界书】记载着失落纪元历史的古代秘典。",
                enabled = true,
                constant = false,
                position = WorldInfoPosition.AFTER_CHAR.name,
                depth = 4,
                insertionOrder = 10
            )
        )

        val chatHistory = listOf(
            ChatMessageEntity(
                id = "m1",
                characterId = character.id,
                isUser = true,
                speakerName = persona.name,
                swipesJson = "[\"我想了解一下关于秘典的内容\"]",
                activeSwipeIndex = 0
            )
        )

        val assembled = PromptAssembler.assemble(
            character = character,
            persona = persona,
            preset = preset,
            allWorldInfo = worldInfo,
            chatHistory = chatHistory
        )

        val triggeredTitles = assembled.triggeredWorldInfo.map { it.title }
        assertTrue(triggeredTitles.any { it.contains("古代秘典") })
        assertTrue(assembled.fullPlainPrompt.contains(character.name))
        assertTrue(assembled.fullPlainPrompt.contains(persona.name))
    }
}
