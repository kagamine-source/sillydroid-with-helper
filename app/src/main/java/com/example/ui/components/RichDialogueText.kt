package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CharacterCardEntity
import com.example.data.RegexRuleEntity
import com.example.data.TavernVariableEntity
import com.example.data.VariableScope
import com.example.ui.theme.DialogueBorderGlow
import com.example.ui.theme.NarrationAmber
import com.example.ui.theme.StageDeepNight
import com.example.ui.theme.TextMutedSlate
import com.example.ui.theme.TextPrimarySnow
import com.example.ui.theme.TextSecondaryMist
import com.example.util.DialogueSegment
import com.example.util.FrontendBlockParser
import com.example.util.ReasoningTextParser
import com.example.util.TavernRegexEngine
import com.example.util.TavernVariableMacroEngine

data class SolidColorPreset(
    val name: String,
    val bgHex: String,
    val cardHex: String,
    val accentHex: String
)

val MinimalistSolidPresets = listOf(
    SolidColorPreset("曜石黑", "#0C0D10", "#16181E", "#D5DAE4"),
    SolidColorPreset("炭岩灰", "#141518", "#1E2026", "#C8CDD8"),
    SolidColorPreset("深空墨", "#0E1117", "#171C26", "#B8C4D9"),
    SolidColorPreset("石板蓝", "#11161F", "#1B2230", "#A6B7D4"),
    SolidColorPreset("松烟绿", "#0E1513", "#17221F", "#9FBFA9"),
    SolidColorPreset("暖褐灰", "#161412", "#221F1C", "#CBBFA8"),
    SolidColorPreset("胡桃木", "#1A1614", "#27211E", "#C9B8A3"),
    SolidColorPreset("极简灰", "#191B20", "#23262E", "#CED3DE"),
    SolidColorPreset("纯黑 OLED", "#000000", "#111216", "#E2E5EC")
)

val CharacterSolidColorOptions = listOf(
    "#C8CDD8" to "炭银",
    "#9DB4CC" to "雾蓝",
    "#C9B89E" to "暖砂",
    "#8FB39B" to "苔绿",
    "#ADA4C4" to "烟紫",
    "#B8A295" to "暮褐",
    "#A6ABB5" to "冷灰",
    "#C4949B" to "暗绯"
)

fun parseHexColor(hex: String, fallback: Color = StageDeepNight): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val longVal = when (clean.length) {
            6 -> ("FF$clean").toLong(16)
            8 -> clean.toLong(16)
            else -> return fallback
        }
        Color(longVal)
    } catch (_: Exception) {
        fallback
    }
}

/**
 * Renders reasoning model chain-of-thought (`<think>...</think>`) in a minimalist geometric
 * disclosure panel above the main dialogue text, applies Display Regex + Variable Macros,
 * and renders embedded HTML/CSS/JS status bar cards inside a strict WebView sandbox.
 */
@Composable
fun CollapsibleReasoningDialogue(
    rawText: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp,
    lineHeight: TextUnit = 25.sp,
    isUser: Boolean = false,
    characterId: String? = null,
    sessionId: String? = null,
    messageId: String? = null,
    charName: String = "",
    userName: String = "",
    depthFromEnd: Int = 0,
    regexRules: List<RegexRuleEntity> = emptyList(),
    variables: List<TavernVariableEntity> = emptyList(),
    enableHtmlRender: Boolean = true,
    onWidgetAction: (String) -> Unit = {},
    onWidgetSetVariable: (VariableScope, String, String) -> Unit = { _, _, _ -> }
) {
    val parsed = remember(rawText) { ReasoningTextParser.parse(rawText) }
    var isExpanded by remember { mutableStateOf(false) }

    val transformedDialogue = remember(
        parsed.visibleDialogue,
        rawText,
        parsed.hasThinking,
        isUser,
        characterId,
        sessionId,
        messageId,
        charName,
        userName,
        depthFromEnd,
        regexRules,
        variables
    ) {
        val baseText = when {
            parsed.visibleDialogue.isNotBlank() -> parsed.visibleDialogue
            !parsed.hasThinking -> rawText
            else -> ""
        }
        if (baseText.isBlank()) {
            ""
        } else {
            val macroResolved = TavernVariableMacroEngine.resolveMacros(
                raw = baseText,
                charName = charName,
                userName = userName,
                allVariables = variables,
                characterId = characterId,
                sessionId = sessionId,
                messageId = messageId,
                forPrompt = false
            )
            TavernRegexEngine.applyForDisplay(
                text = macroResolved,
                isUser = isUser,
                characterId = characterId,
                rules = regexRules,
                depthFromEnd = depthFromEnd
            )
        }
    }

    val segments = remember(transformedDialogue, enableHtmlRender) {
        if (transformedDialogue.isBlank()) {
            emptyList()
        } else if (enableHtmlRender) {
            FrontendBlockParser.parse(transformedDialogue)
        } else {
            listOf(DialogueSegment.PlainText(transformedDialogue))
        }
    }

    val widgetVarsJson = remember(variables, characterId, sessionId, messageId) {
        val map = TavernVariableMacroEngine.buildResolvedMap(
            allVariables = variables,
            characterId = characterId,
            sessionId = sessionId,
            messageId = messageId,
            stripHiddenMeta = false
        )
        TavernVariableMacroEngine.buildJsonSnapshotForWidget(map)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (parsed.hasThinking) {
            val chevronRotation by animateFloatAsState(
                targetValue = if (isExpanded) 180f else 0f,
                animationSpec = GeometricMotion.standardTween(180),
                label = "cot_chevron_rotation"
            )
            GeometricSurface(
                backgroundColor = Color(0xFF12141A),
                borderColor = DialogueBorderGlow,
                selectedBorderColor = TextSecondaryMist.copy(alpha = 0.5f),
                shape = RoundedCornerShape(10.dp),
                isSelected = isExpanded || parsed.isThinkingInProgress,
                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp),
                onClick = { isExpanded = !isExpanded },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reasoning_accordion_toggle")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (parsed.isThinkingInProgress) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 1.6.dp,
                                    color = TextPrimarySnow
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = "深度思考过程",
                                    tint = TextSecondaryMist,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (parsed.isThinkingInProgress) {
                                    "正在思考 (${parsed.thinkingText.length} 字)"
                                } else {
                                    "思考过程 (${parsed.thinkingText.length} 字 · ${if (isExpanded) "收起" else "展开"})"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = TextSecondaryMist
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isExpanded) "收起思考过程" else "展开思考过程",
                            tint = TextMutedSlate,
                            modifier = Modifier
                                .size(17.dp)
                                .graphicsLayer { rotationZ = chevronRotation }
                        )
                    }

                    AnimatedVisibility(
                        visible = isExpanded && parsed.thinkingText.isNotBlank(),
                        enter = GeometricMotion.accordionEnter(),
                        exit = GeometricMotion.accordionExit()
                    ) {
                        Text(
                            text = parsed.thinkingText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp
                            ),
                            color = TextSecondaryMist.copy(alpha = 0.82f),
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
            if (segments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(9.dp))
            }
        }

        segments.forEachIndexed { idx, segment ->
            if (idx > 0) {
                Spacer(modifier = Modifier.height(8.dp))
            }
            when (segment) {
                is DialogueSegment.PlainText -> {
                    RichDialogueText(
                        rawText = segment.text,
                        fontSize = fontSize,
                        lineHeight = lineHeight
                    )
                }
                is DialogueSegment.HtmlWidget -> {
                    SandboxedHtmlStatusBar(
                        htmlContent = segment.html,
                        variablesJsonSnapshot = widgetVarsJson,
                        charName = charName,
                        userName = userName,
                        onSendAction = onWidgetAction,
                        onSetVariable = onWidgetSetVariable
                    )
                }
            }
        }
    }
}

@Composable
fun RichDialogueText(
    rawText: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp,
    lineHeight: TextUnit = 25.sp
) {
    val annotated = remember(rawText) {
        parseVisualNovelMarkup(rawText)
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = fontSize,
            lineHeight = lineHeight,
            color = TextPrimarySnow
        )
    )
}

fun parseVisualNovelMarkup(text: String): AnnotatedString {
    return buildAnnotatedString {
        val tokenRegex = Regex("""(\*[^*]+\*)|(“[^”]+”|"[^"]+")|(『[^』]+』)""")
        var lastIndex = 0
        for (match in tokenRegex.findAll(text)) {
            if (match.range.first > lastIndex) {
                append(text.substring(lastIndex, match.range.first))
            }
            val token = match.value
            when {
                token.startsWith("*") && token.endsWith("*") && token.length >= 2 -> {
                    val inner = token.substring(1, token.length - 1)
                    withStyle(
                        SpanStyle(
                            color = NarrationAmber,
                            fontStyle = FontStyle.Italic
                        )
                    ) {
                        append(inner)
                    }
                }
                (token.startsWith("“") && token.endsWith("”")) ||
                    (token.startsWith("\"") && token.endsWith("\"")) -> {
                    withStyle(
                        SpanStyle(
                            color = TextPrimarySnow,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append(token)
                    }
                }
                token.startsWith("『") && token.endsWith("』") -> {
                    withStyle(
                        SpanStyle(
                            color = TextPrimarySnow,
                            fontWeight = FontWeight.SemiBold
                        )
                    ) {
                        append(token)
                    }
                }
                else -> append(token)
            }
            lastIndex = match.range.last + 1
        }
        if (lastIndex < text.length) {
            append(text.substring(lastIndex))
        }
    }
}

/**
 * Renders a refined geometric character monogram tile with restrained neutral border.
 */
@Composable
fun CharacterPortraitImage(
    character: CharacterCardEntity,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val accentColor = remember(character.accentColorHex) {
        parseHexColor(character.accentColorHex, Color(0xFFC8CDD8))
    }
    val initialChar = remember(character.name) {
        character.name.trim().firstOrNull()?.toString() ?: "S"
    }
    Box(
        modifier = modifier
            .background(Color(0xFF1F222B))
            .border(1.dp, DialogueBorderGlow),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initialChar,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )
        )
    }
}
