package com.example

import com.example.data.RegexRuleEntity
import com.example.data.TavernVariableEntity
import com.example.data.VariableScope
import com.example.util.DialogueSegment
import com.example.util.FrontendBlockParser
import com.example.util.TavernRegexEngine
import com.example.util.TavernVariableMacroEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TavernHelperEnginesTest {

    @Test
    fun regexEngineSeparatesDisplayAndPromptPasses() {
        val displayRule = RegexRuleEntity(
            id = "r1",
            name = "DisplayOnly",
            characterId = null,
            findRegex = "/\\[HP:(\\d+)\\]/i",
            replaceString = "生命:$1",
            enabled = true,
            applyToUser = false,
            applyToAi = true,
            affectDisplay = true,
            affectPrompt = false,
            minDepth = 0,
            maxDepth = 10,
            orderIndex = 1
        )
        val promptRule = RegexRuleEntity(
            id = "r2",
            name = "PromptStripStatus",
            characterId = "char_a",
            findRegex = "/<status>[\\s\\S]*?<\\/status>/gi",
            replaceString = "",
            enabled = true,
            applyToUser = false,
            applyToAi = true,
            affectDisplay = false,
            affectPrompt = true,
            minDepth = 1,
            maxDepth = 999,
            orderIndex = 2
        )

        val raw = "她抬起头。[HP:88]\n<status>mood=happy</status>"

        val displayOut = TavernRegexEngine.applyForDisplay(
            text = raw,
            isUser = false,
            characterId = "char_a",
            rules = listOf(displayRule, promptRule),
            depthFromEnd = 2
        )
        assertTrue(displayOut.contains("生命:88"))
        assertTrue(displayOut.contains("<status>mood=happy</status>"))

        // Depth 0 should NOT trigger promptRule (minDepth = 1)
        val promptDepth0 = TavernRegexEngine.applyForPrompt(
            text = raw,
            isUser = false,
            characterId = "char_a",
            rules = listOf(displayRule, promptRule),
            depthFromEnd = 0
        )
        assertTrue(promptDepth0.contains("[HP:88]"))
        assertTrue(promptDepth0.contains("<status>mood=happy</status>"))

        // Depth 2 SHOULD trigger promptRule for char_a, and NOT trigger displayRule
        val promptDepth2 = TavernRegexEngine.applyForPrompt(
            text = raw,
            isUser = false,
            characterId = "char_a",
            rules = listOf(displayRule, promptRule),
            depthFromEnd = 2
        )
        assertTrue(promptDepth2.contains("[HP:88]"))
        assertFalse(promptDepth2.contains("<status>"))

        // Other character should NOT trigger char_a rule
        val promptOtherChar = TavernRegexEngine.applyForPrompt(
            text = raw,
            isUser = false,
            characterId = "char_b",
            rules = listOf(displayRule, promptRule),
            depthFromEnd = 2
        )
        assertTrue(promptOtherChar.contains("<status>mood=happy</status>"))
    }

    @Test
    fun regexEngineSupportsMatchMacroAndSillyTavernJsonRoundtrip() {
        val result = TavernRegexEngine.testSingleRule(
            sample = "hello world",
            findRegex = "/world/i",
            replaceString = "[{{match}}]"
        )
        assertTrue(result.isSuccess)
        assertEquals("hello [world]", result.getOrThrow())

        val stJson = """
            [
              {
                "id": "st_1",
                "scriptName": "隐藏状态栏给AI",
                "findRegex": "/```html[\\s\\S]*?```/g",
                "replaceString": "",
                "placement": [2],
                "disabled": false,
                "markdownOnly": false,
                "promptOnly": true,
                "minDepth": 1,
                "maxDepth": 50
              }
            ]
        """.trimIndent()

        val imported = TavernRegexEngine.importFromSillyTavernJson(stJson, bindCharacterId = "char_1")
        assertEquals(1, imported.size)
        val rule = imported.first()
        assertEquals("隐藏状态栏给AI", rule.name)
        assertEquals("char_1", rule.characterId)
        assertFalse(rule.affectDisplay)
        assertTrue(rule.affectPrompt)
        assertEquals(1, rule.minDepth)
        assertEquals(50, rule.maxDepth)

        val exportedJson = TavernRegexEngine.exportToSillyTavernJson(imported)
        val reimported = TavernRegexEngine.importFromSillyTavernJson(exportedJson)
        assertEquals(1, reimported.size)
        assertEquals(rule.findRegex, reimported.first().findRegex)
        assertTrue(reimported.first().affectPrompt)
        assertFalse(reimported.first().affectDisplay)
    }

    @Test
    fun variableEngineResolvesLayeredScopeAndStripsDollarMetaForPrompts() {
        val vars = listOf(
            TavernVariableEntity(
                id = "v1",
                scope = VariableScope.GLOBAL.name,
                scopeId = "",
                varKey = "地点",
                varValue = "初始大厅"
            ),
            TavernVariableEntity(
                id = "v2",
                scope = VariableScope.CHARACTER.name,
                scopeId = "char_1",
                varKey = "地点",
                varValue = "天文台"
            ),
            TavernVariableEntity(
                id = "v3",
                scope = VariableScope.SESSION.name,
                scopeId = "sess_1",
                varKey = "地点",
                varValue = "星穹站台"
            ),
            TavernVariableEntity(
                id = "v4",
                scope = VariableScope.SESSION.name,
                scopeId = "sess_1",
                varKey = "\$ui_theme",
                varValue = "dark_grid"
            ),
            TavernVariableEntity(
                id = "v5",
                scope = VariableScope.SESSION.name,
                scopeId = "sess_1",
                varKey = "状态",
                varValue = "{\"hp\":90,\"\$renderMode\":\"compact\",\"nested\":{\"$" + "secret\":1,\"rank\":\"A\"}}"
            )
        )

        // Prompt mode strips $ top-level keys and nested $ JSON keys
        val promptMap = TavernVariableMacroEngine.buildResolvedMap(
            allVariables = vars,
            characterId = "char_1",
            sessionId = "sess_1",
            stripHiddenMeta = true
        )
        assertEquals("星穹站台", promptMap["地点"])
        assertFalse(promptMap.containsKey("\$ui_theme"))
        val cleanStatus = promptMap["状态"].orEmpty()
        assertTrue(cleanStatus.contains("\"hp\":90"))
        assertTrue(cleanStatus.contains("\"rank\":\"A\""))
        assertFalse(cleanStatus.contains("\$renderMode"))
        assertFalse(cleanStatus.contains("\$secret"))

        // Frontend widget mode keeps $ metadata
        val widgetMap = TavernVariableMacroEngine.buildResolvedMap(
            allVariables = vars,
            characterId = "char_1",
            sessionId = "sess_1",
            stripHiddenMeta = false
        )
        assertEquals("dark_grid", widgetMap["\$ui_theme"])
        assertTrue(widgetMap["状态"].orEmpty().contains("\$renderMode"))

        // Macro resolution respects getvar vs getglobalvar and hides $ keys in prompt mode
        val resolvedPrompt = TavernVariableMacroEngine.resolveMacros(
            raw = "{{char}}在{{getvar::地点}}（全局：{{getglobalvar::地点}}，隐藏：{{getvar::\$ui_theme}}）",
            charName = "露娜",
            userName = "旅人",
            allVariables = vars,
            characterId = "char_1",
            sessionId = "sess_1",
            forPrompt = true
        )
        assertEquals("露娜在星穹站台（全局：初始大厅，隐藏：）", resolvedPrompt)
    }

    @Test
    fun variableEngineExtractsMutationsAndQuickExpressions() {
        val text = "好感提升！{{addvar::好感度::5}}{{setvar::心情::开心}}{{setglobalvar::章节::第二幕}}"
        val mutations = TavernVariableMacroEngine.extractMutations(text)
        assertEquals(3, mutations.size)
        assertEquals("好感度", mutations[0].key)
        assertTrue(mutations[0].isAdditive)
        assertEquals("5", mutations[0].value)
        assertEquals(VariableScope.SESSION, mutations[1].scope)
        assertEquals(VariableScope.GLOBAL, mutations[2].scope)

        val quick = TavernVariableMacroEngine.parseQuickVariableExpression("好感度+=10; 金币-=25\n地点=广场")
        assertEquals(3, quick.size)
        assertEquals("10", quick[0].value)
        assertTrue(quick[0].isAdditive)
        assertEquals("-25.0", quick[1].value)
        assertTrue(quick[1].isAdditive)
        assertEquals("广场", quick[2].value)
        assertFalse(quick[2].isAdditive)

        assertEquals("60", TavernVariableMacroEngine.applyAdditiveValue("50", "10"))
        assertEquals("25", TavernVariableMacroEngine.applyAdditiveValue("50", "-25.0"))
    }

    @Test
    fun frontendBlockParserExtractsWidgetsAndStripsForSummary() {
        val sample = """
            她轻轻推开了观测室的门。

            ```html
            <style>.card { color: #fff; }</style>
            <div class="card">HP: 95 / 100</div>
            ```

            窗外下起了细雨。
        """.trimIndent()

        assertTrue(FrontendBlockParser.containsHtmlWidget(sample))
        val segments = FrontendBlockParser.parse(sample)
        assertEquals(3, segments.size)
        assertTrue(segments[0] is DialogueSegment.PlainText)
        assertTrue(segments[1] is DialogueSegment.HtmlWidget)
        assertTrue(segments[2] is DialogueSegment.PlainText)
        assertTrue((segments[1] as DialogueSegment.HtmlWidget).html.contains("HP: 95 / 100"))

        val stripped = FrontendBlockParser.stripHtmlWidgets(sample)
        assertTrue(stripped.contains("她轻轻推开了观测室的门。"))
        assertTrue(stripped.contains("窗外下起了细雨。"))
        assertFalse(stripped.contains("HP: 95 / 100"))

        val inlineCard = "前文<style>.s{padding:4px}</style><div class='s'>状态栏</div>后文"
        val inlineSegments = FrontendBlockParser.parse(inlineCard)
        assertEquals(3, inlineSegments.size)
        assertTrue(inlineSegments[1] is DialogueSegment.HtmlWidget)
    }

    @Test
    fun presetImportRespectsPromptOrderAndAvoidsDuplicatePrompts() {
        val stPresetJson = """
            {
              "temperature": 0.85,
              "prompts": [
                {"identifier": "main", "name": "Main Prompt", "role": "system", "content": "You are {{char}}.", "marker": false},
                {"identifier": "charDescription", "name": "Char Description", "marker": true},
                {"identifier": "charPersonality", "name": "Char Personality", "marker": true},
                {"identifier": "scenario", "name": "Scenario", "marker": true},
                {"identifier": "chatHistory", "name": "Chat History", "marker": true},
                {"identifier": "disabled_extra", "name": "Disabled Extra", "role": "system", "content": "DO NOT INJECT", "marker": false},
                {"identifier": "main", "name": "Main Prompt", "role": "system", "content": "You are {{char}}.", "marker": false}
              ],
              "prompt_order": [
                {
                  "character_id": 100001,
                  "order": [
                    {"identifier": "main", "enabled": true},
                    {"identifier": "charDescription", "enabled": true},
                    {"identifier": "charPersonality", "enabled": true},
                    {"identifier": "scenario", "enabled": true},
                    {"identifier": "chatHistory", "enabled": true},
                    {"identifier": "disabled_extra", "enabled": false},
                    {"identifier": "main", "enabled": true}
                  ]
                }
              ]
            }
        """.trimIndent()

        val parsed = com.example.util.TavernCardCodec.parsePresetJson(stPresetJson, fallbackName = "Claude文风预设")
        assertEquals("Claude文风预设", parsed.name)

        val blocks = parsed.promptBlocks
        assertEquals(1, blocks.count { it.id == "main" })
        assertEquals(1, blocks.count { it.type == com.example.data.PromptBlockType.CHAR_DEFINITIONS })
        assertEquals(1, blocks.count { it.type == com.example.data.PromptBlockType.CHAT_HISTORY })
        val disabledExtra = blocks.find { it.id == "disabled_extra" }
        assertTrue(disabledExtra == null || !disabledExtra.enabled)

        // Exporting and re-importing produces identical normalized promptBlocksJson (no duplication)
        val reexported = com.example.util.TavernCardCodec.exportPresetJson(parsed)
        val reimported = com.example.util.TavernCardCodec.parsePresetJson(reexported)
        assertEquals(parsed.promptBlocksJson, reimported.promptBlocksJson)
    }

    @Test
    fun nestedInlineHtmlWidgetIsNotTruncatedAtInnerDiv() {
        val nested = "前文\n<style>.box{color:#fff}</style><div class=\"outer\"><div class=\"hp\">HP:100</div><div class=\"mp\">MP:80</div></div>\n后文"
        val segments = FrontendBlockParser.parse(nested)
        assertEquals(3, segments.size)
        val widget = segments[1] as DialogueSegment.HtmlWidget
        assertTrue(widget.html.contains("HP:100"))
        assertTrue(widget.html.contains("MP:80"))
        assertTrue(widget.html.endsWith("</div>"))
        assertEquals("后文", (segments[2] as DialogueSegment.PlainText).text)
    }

    @Test
    fun presetImportPreservesHighAndUnlimitedMaxResponseTokens() {
        val highJson = """{"name":"HighTok","openai_max_tokens":16384,"openai_max_context":131072}"""
        val highParsed = com.example.util.TavernCardCodec.parsePresetJson(highJson)
        assertEquals(16384, highParsed.maxResponseTokens)
        assertEquals(131072, highParsed.maxContextTokens)

        val unlimitedJson = """{"name":"UnlimitedTok","openai_max_tokens":0}"""
        val unlimitedParsed = com.example.util.TavernCardCodec.parsePresetJson(unlimitedJson)
        assertEquals(0, unlimitedParsed.maxResponseTokens)
    }
}
