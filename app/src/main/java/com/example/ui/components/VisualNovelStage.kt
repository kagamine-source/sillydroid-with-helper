package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiEngineMode
import com.example.data.ApiConnectionConfig
import com.example.data.CharacterCardEntity
import com.example.data.ChatMessageEntity
import com.example.data.PromptPresetEntity
import com.example.data.QuickActionEntity
import com.example.data.RegexRuleEntity
import com.example.data.TavernVariableEntity
import com.example.data.UserPersona
import com.example.data.VariableScope
import com.example.data.formatReasoningLevelLabel
import com.example.data.formatReasoningLevelShort
import com.example.ui.ActiveControlSheet
import com.example.ui.GenerationUiState
import com.example.ui.StageViewMode
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DialogueBorderGlow
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.StageDeepNight
import com.example.ui.theme.StageElevatedCard
import com.example.ui.theme.TextMutedSlate
import com.example.ui.theme.TextPrimarySnow
import com.example.ui.theme.TextSecondaryMist
import kotlin.math.roundToInt

@Composable
fun VisualNovelStageScreen(
    character: CharacterCardEntity?,
    persona: UserPersona,
    preset: PromptPresetEntity,
    apiConfig: ApiConnectionConfig,
    isFetchingModels: Boolean,
    messages: List<ChatMessageEntity>,
    activeSessionTitle: String,
    activeSessionId: String = "",
    stageViewMode: StageViewMode,
    stageBgHex: String,
    stageCardHex: String,
    dialogueFontSizeSp: Float,
    isDockCollapsed: Boolean,
    generationState: GenerationUiState,
    activeWorldInfoCount: Int,
    regexRules: List<RegexRuleEntity> = emptyList(),
    variables: List<TavernVariableEntity> = emptyList(),
    quickActions: List<QuickActionEntity> = emptyList(),
    enableHtmlStatusRender: Boolean = true,
    isAutoSummarizing: Boolean = false,
    onUpdateStageColors: (String, String) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onToggleDockCollapsed: () -> Unit,
    onToggleViewMode: (StageViewMode) -> Unit,
    onOpenSheet: (ActiveControlSheet) -> Unit,
    onSelectCustomModel: (String) -> Unit,
    onSelectReasoningEffort: (String) -> Unit,
    onFetchCustomModels: () -> Unit,
    onImportCharacterQuick: () -> Unit,
    onSendMessage: (String) -> Unit,
    onExecuteQuickAction: (QuickActionEntity, (String) -> Unit) -> Unit = { _, _ -> },
    onWidgetSetVariable: (VariableScope, String, String) -> Unit = { _, _, _ -> },
    onSwipeMessage: (ChatMessageEntity, Int) -> Unit,
    onRegenerate: () -> Unit,
    onContinue: () -> Unit,
    onImpersonate: ((String) -> Unit) -> Unit,
    onStopGeneration: () -> Unit,
    onEditMessageRequest: (ChatMessageEntity) -> Unit,
    onCycleGreeting: (Int) -> Unit,
    onDismissError: () -> Unit
) {
    var userInput by remember { mutableStateOf("") }
    var showColorPaletteBar by remember { mutableStateOf(false) }
    var showQuickModelThinkingPanel by remember { mutableStateOf(false) }

    val stageBgColor = remember(stageBgHex) { parseHexColor(stageBgHex, StageDeepNight) }
    val stageCardColor = remember(stageCardHex) { parseHexColor(stageCardHex, StageElevatedCard) }

    val dynamicRightPadding by animateDpAsState(
        targetValue = if (isDockCollapsed) 14.dp else 72.dp,
        animationSpec = GeometricMotion.standardTween(190),
        label = "dock_avoidance_padding"
    )

    val latestAiMsg = remember(messages) {
        messages.lastOrNull { !it.isUser } ?: messages.lastOrNull()
    }
    val latestUserMsg = remember(messages) {
        messages.lastOrNull { it.isUser }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(stageBgColor)
    ) {
        if (character == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = if (showColorPaletteBar) 132.dp else 80.dp,
                        bottom = 104.dp,
                        start = 16.dp,
                        end = dynamicRightPadding
                    ),
                contentAlignment = Alignment.Center
            ) {
                EmptyCharacterStageCard(
                    apiConfig = apiConfig,
                    cardColor = stageCardColor,
                    onImportCharacter = onImportCharacterQuick,
                    onOpenCharacterWorkshop = { onOpenSheet(ActiveControlSheet.CHARACTER_DECK) },
                    onOpenApiSettings = { onOpenSheet(ActiveControlSheet.API_AND_PERSONA) }
                )
            }
        } else if (stageViewMode == StageViewMode.VN_STAGE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = if (showColorPaletteBar) 128.dp else 74.dp,
                        bottom = 264.dp,
                        start = 14.dp,
                        end = dynamicRightPadding
                    ),
                contentAlignment = Alignment.TopCenter
            ) {
                MinimalistCharacterStageCard(
                    character = character,
                    persona = persona,
                    apiConfig = apiConfig,
                    activeSessionTitle = activeSessionTitle,
                    cardColor = stageCardColor,
                    activeWorldInfoCount = activeWorldInfoCount,
                    onEditCharacter = { onOpenSheet(ActiveControlSheet.CHARACTER_DECK) },
                    onOpenWorldInfo = { onOpenSheet(ActiveControlSheet.WORLD_INFO) },
                    onOpenSessions = { onOpenSheet(ActiveControlSheet.BACKLOG_HISTORY) }
                )
            }
        } else {
            TimelineChatList(
                character = character,
                persona = persona,
                activeSessionId = activeSessionId,
                messages = messages,
                cardColor = stageCardColor,
                fontSizeSp = dialogueFontSizeSp,
                generationState = generationState,
                regexRules = regexRules,
                variables = variables,
                enableHtmlStatusRender = enableHtmlStatusRender,
                onWidgetAction = onSendMessage,
                onWidgetSetVariable = onWidgetSetVariable,
                onSwipeMessage = onSwipeMessage,
                onEditMessage = onEditMessageRequest,
                onContinue = onContinue,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = if (showColorPaletteBar) 128.dp else 76.dp,
                        bottom = 112.dp,
                        start = 14.dp,
                        end = dynamicRightPadding
                    )
            )
        }

        // Top Architectural Header Bar + Optional Solid Theme Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .align(Alignment.TopCenter)
        ) {
            TopStageHudBar(
                character = character,
                preset = preset,
                cardColor = stageCardColor,
                activeWorldInfoCount = activeWorldInfoCount,
                stageViewMode = stageViewMode,
                showColorBar = showColorPaletteBar,
                onToggleColorBar = { showColorPaletteBar = !showColorPaletteBar },
                onCharacterClick = { onOpenSheet(ActiveControlSheet.CHARACTER_DECK) },
                onToggleMode = {
                    onToggleViewMode(
                        if (stageViewMode == StageViewMode.VN_STAGE) StageViewMode.CHAT_TIMELINE
                        else StageViewMode.VN_STAGE
                    )
                },
                onInspectPrompt = { onOpenSheet(ActiveControlSheet.PROMPT_INSPECTOR) }
            )

            AnimatedVisibility(
                visible = showColorPaletteBar,
                enter = GeometricMotion.dropDownEnter(),
                exit = GeometricMotion.dropDownExit()
            ) {
                SolidColorSelectorStrip(
                    selectedBgHex = stageBgHex,
                    cardColor = stageCardColor,
                    onSelectPreset = { presetItem ->
                        onUpdateStageColors(presetItem.bgHex, presetItem.cardHex)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }
        }

        // Right-Side Minimalist Geometric Tool Rail
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = if (isDockCollapsed) 0.dp else 8.dp, bottom = 112.dp)
        ) {
            FloatingTavernMenuDock(
                cardColor = stageCardColor,
                isCollapsed = isDockCollapsed,
                onToggleCollapsed = onToggleDockCollapsed,
                onOpenSheet = onOpenSheet
            )
        }

        // Bottom Dialogue Card + Model/Thinking Panel + Mainstream Geometric Composer
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val errorMsg = (generationState as? GenerationUiState.Error)?.message
            AnimatedVisibility(
                visible = errorMsg != null,
                enter = GeometricMotion.panelEnterFromBottom(),
                exit = GeometricMotion.panelExitToBottom()
            ) {
                GeometricSurface(
                    backgroundColor = Color(0xFF211417),
                    borderColor = CrimsonAlert.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                            color = Color(0xFFF5D0D4),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 110.dp)
                                .verticalScroll(rememberScrollState())
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onOpenSheet(ActiveControlSheet.API_AND_PERSONA) }) {
                                Text("检查接口", color = TextPrimarySnow, fontWeight = FontWeight.Medium)
                            }
                            TextButton(onClick = onRegenerate) {
                                Text("重试", color = TextPrimarySnow, fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(onClick = onDismissError) {
                                Text("关闭", color = TextSecondaryMist)
                            }
                        }
                    }
                }
            }

            if (character != null && stageViewMode == StageViewMode.VN_STAGE) {
                VnGalgameDialogueBox(
                    character = character,
                    persona = persona,
                    activeSessionId = activeSessionId,
                    cardColor = stageCardColor,
                    latestAiMsg = latestAiMsg,
                    latestUserMsg = latestUserMsg,
                    totalMessagesCount = messages.size,
                    generationState = generationState,
                    fontSizeSp = dialogueFontSizeSp,
                    regexRules = regexRules,
                    variables = variables,
                    enableHtmlStatusRender = enableHtmlStatusRender,
                    onWidgetAction = onSendMessage,
                    onWidgetSetVariable = onWidgetSetVariable,
                    onAdjustFontSize = onAdjustFontSize,
                    onSwipeMessage = onSwipeMessage,
                    onRegenerate = onRegenerate,
                    onContinue = onContinue,
                    onEditMessage = { latestAiMsg?.let(onEditMessageRequest) },
                    onImpersonate = {
                        onImpersonate { draft -> userInput = draft }
                    },
                    onCycleGreeting = onCycleGreeting,
                    onOpenWorldInfo = { onOpenSheet(ActiveControlSheet.WORLD_INFO) },
                    onOpenBacklog = { onOpenSheet(ActiveControlSheet.BACKLOG_HISTORY) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Quick Actions Strip + Optional Background Summary Status
            val visibleQuickActions = remember(quickActions, character?.id) {
                quickActions.filter {
                    it.enabled && (it.characterId.isNullOrBlank() || it.characterId == character?.id)
                }
            }
            if (character != null && (visibleQuickActions.isNotEmpty() || isAutoSummarizing)) {
                QuickActionStripBar(
                    actions = visibleQuickActions,
                    isAutoSummarizing = isAutoSummarizing,
                    isStreaming = generationState is GenerationUiState.Streaming,
                    cardColor = stageCardColor,
                    onExecute = { action ->
                        onExecuteQuickAction(action) { textToInsert ->
                            userInput = if (userInput.isBlank()) textToInsert else "$userInput $textToInsert"
                        }
                    },
                    onOpenHelper = { onOpenSheet(ActiveControlSheet.TAVERN_HELPER) },
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            AnimatedVisibility(
                visible = showQuickModelThinkingPanel,
                enter = GeometricMotion.panelEnterFromBottom(),
                exit = GeometricMotion.panelExitToBottom()
            ) {
                ChatInputModelAndThinkingPanel(
                    apiConfig = apiConfig,
                    isFetchingModels = isFetchingModels,
                    cardColor = stageCardColor,
                    onSelectModel = onSelectCustomModel,
                    onSelectReasoningEffort = onSelectReasoningEffort,
                    onFetchModels = onFetchCustomModels,
                    onOpenApiSettings = {
                        showQuickModelThinkingPanel = false
                        onOpenSheet(ActiveControlSheet.API_AND_PERSONA)
                    },
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            BottomMessageInputBar(
                userInput = userInput,
                onUserInputChange = { userInput = it },
                cardColor = stageCardColor,
                apiConfig = apiConfig,
                hasCharacter = character != null,
                isQuickPanelExpanded = showQuickModelThinkingPanel,
                onToggleQuickPanel = { showQuickModelThinkingPanel = !showQuickModelThinkingPanel },
                isStreaming = generationState is GenerationUiState.Streaming,
                personaName = persona.name,
                onInsertActionAsterisks = {
                    userInput = if (userInput.isBlank()) "**" else "$userInput **"
                },
                onSend = {
                    if (userInput.isNotBlank() && character != null) {
                        val toSend = userInput
                        userInput = ""
                        onSendMessage(toSend)
                    }
                },
                onStop = onStopGeneration,
                onImpersonate = {
                    if (character != null) {
                        onImpersonate { draft -> userInput = draft }
                    }
                }
            )
        }
    }
}

@Composable
private fun SolidColorSelectorStrip(
    selectedBgHex: String,
    cardColor: Color,
    onSelectPreset: (SolidColorPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    GeometricSurface(
        backgroundColor = cardColor,
        borderColor = DialogueBorderGlow,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "色调",
                style = MaterialTheme.typography.labelMedium,
                color = TextMutedSlate
            )
            MinimalistSolidPresets.forEach { preset ->
                val isSelected = selectedBgHex.equals(preset.bgHex, ignoreCase = true)
                val swatchColor = parseHexColor(preset.bgHex)
                GeometricChip(
                    backgroundColor = Color(0xFF12141A),
                    isSelected = isSelected,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                    onClick = { onSelectPreset(preset) },
                    modifier = Modifier.testTag("solid_bg_${preset.name}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(swatchColor)
                                .border(1.dp, TextSecondaryMist.copy(alpha = 0.45f), RoundedCornerShape(3.dp))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isSelected) TextPrimarySnow else TextSecondaryMist
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = TextPrimarySnow,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCharacterStageCard(
    apiConfig: ApiConnectionConfig,
    cardColor: Color,
    onImportCharacter: () -> Unit,
    onOpenCharacterWorkshop: () -> Unit,
    onOpenApiSettings: () -> Unit
) {
    GeometricSurface(
        backgroundColor = cardColor,
        borderColor = DialogueBorderGlow,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(22.dp),
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .testTag("empty_character_stage_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFF222630))
                        .border(1.dp, DialogueBorderGlow, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = null,
                        tint = TextPrimarySnow,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "尚未导入角色卡",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimarySnow
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "纯净工作台 · 仅加载您导入的角色卡与上游模型",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMist
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = DialogueBorderGlow)

            GeometricSurface(
                backgroundColor = Color(0xFF111319),
                borderColor = DialogueBorderGlow,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    val hasModel = apiConfig.engineMode != AiEngineMode.CUSTOM_OPENAI || apiConfig.customModel.isNotBlank()
                    val modelSummary = if (apiConfig.engineMode == AiEngineMode.CUSTOM_OPENAI) {
                        apiConfig.customModel.ifBlank { "未选择（请先配置接口并拉取模型）" }
                    } else {
                        "离线本地测试引擎"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(
                                    if (hasModel) EmeraldActive else TextMutedSlate,
                                    CircleShape
                                )
                        )
                        Text(
                            text = modelSummary,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimarySnow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "上游模型 ${apiConfig.availableCustomModels.size} 个 · 思考强度 ${formatReasoningLevelLabel(apiConfig.reasoningEffort)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMist
                    )
                }
            }

            // Primary high-contrast monochrome CTA (ChatGPT / Linear style)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(TextPrimarySnow)
                    .clickable(onClick = onImportCharacter)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("empty_stage_import_char_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = null,
                        tint = StageDeepNight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "导入 PNG / JSON 角色卡",
                        style = MaterialTheme.typography.labelLarge,
                        color = StageDeepNight,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GeometricSurface(
                    backgroundColor = Color(0xFF14171E),
                    borderColor = DialogueBorderGlow,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    onClick = onOpenCharacterWorkshop,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("empty_stage_create_char_btn")
                ) {
                    Text(
                        text = "新建角色卡",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimarySnow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                GeometricSurface(
                    backgroundColor = Color(0xFF14171E),
                    borderColor = DialogueBorderGlow,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    onClick = onOpenApiSettings,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("empty_stage_config_api_btn")
                ) {
                    Text(
                        text = "配置接口",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimarySnow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalistCharacterStageCard(
    character: CharacterCardEntity,
    persona: UserPersona,
    apiConfig: ApiConnectionConfig,
    activeSessionTitle: String,
    cardColor: Color,
    activeWorldInfoCount: Int,
    onEditCharacter: () -> Unit,
    onOpenWorldInfo: () -> Unit,
    onOpenSessions: () -> Unit
) {
    GeometricSurface(
        backgroundColor = cardColor,
        borderColor = DialogueBorderGlow,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(18.dp),
        modifier = Modifier
            .widthIn(max = 520.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CharacterPortraitImage(
                    character = character,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = character.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimarySnow
                    )
                    if (character.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = character.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryMist
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val hasModel = apiConfig.engineMode != AiEngineMode.CUSTOM_OPENAI || apiConfig.customModel.isNotBlank()
                GeometricChip(
                    backgroundColor = Color(0xFF111319),
                    shape = RoundedCornerShape(7.dp),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    val engineText = if (apiConfig.engineMode == AiEngineMode.CUSTOM_OPENAI) {
                        val modelPart = apiConfig.customModel.ifBlank { "未选模型" }.take(20)
                        val thinkPart = if (!apiConfig.reasoningEffort.equals("off", ignoreCase = true)) {
                            " · ${formatReasoningLevelShort(apiConfig.reasoningEffort)}"
                        } else ""
                        "$modelPart$thinkPart"
                    } else {
                        "${apiConfig.engineMode.badge} 运行中"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(if (hasModel) EmeraldActive else TextMutedSlate, CircleShape)
                        )
                        Text(
                            text = engineText,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimarySnow
                        )
                    }
                }
                GeometricChip(
                    backgroundColor = Color(0xFF111319),
                    shape = RoundedCornerShape(7.dp),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                    onClick = onOpenSessions
                ) {
                    Text(
                        text = "存档 · $activeSessionTitle",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryMist
                    )
                }
                GeometricChip(
                    backgroundColor = Color(0xFF111319),
                    shape = RoundedCornerShape(7.dp),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                    onClick = onOpenWorldInfo
                ) {
                    Text(
                        text = "世界书 $activeWorldInfoCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryMist
                    )
                }
                character.tags.forEach { tag ->
                    GeometricChip(
                        backgroundColor = Color(0xFF111319),
                        shape = RoundedCornerShape(7.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMutedSlate
                        )
                    }
                }
            }

            if (character.scenario.isNotBlank()) {
                GeometricSurface(
                    backgroundColor = Color(0xFF111319),
                    borderColor = DialogueBorderGlow,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(12.dp),
                    onClick = onEditCharacter,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "场景设定",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedSlate
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = character.scenario
                                .replace("{{user}}", persona.name)
                                .replace("{{char}}", character.name),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryMist,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (character.creatorNotes.isNotBlank()) {
                Text(
                    text = character.creatorNotes,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = TextMutedSlate
                )
            }
        }
    }
}

@Composable
private fun TopStageHudBar(
    character: CharacterCardEntity?,
    preset: PromptPresetEntity,
    cardColor: Color,
    activeWorldInfoCount: Int,
    stageViewMode: StageViewMode,
    showColorBar: Boolean,
    onToggleColorBar: () -> Unit,
    onCharacterClick: () -> Unit,
    onToggleMode: () -> Unit,
    onInspectPrompt: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        GeometricSurface(
            backgroundColor = cardColor,
            borderColor = DialogueBorderGlow,
            shape = RoundedCornerShape(11.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
            onClick = onCharacterClick,
            modifier = Modifier
                .weight(1f, fill = false)
                .testTag("top_character_selector")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (character != null) {
                    CharacterPortraitImage(
                        character = character,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF222630))
                            .border(1.dp, DialogueBorderGlow, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = "选择或导入角色",
                            tint = TextPrimarySnow,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = character?.name ?: "导入或新建角色",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimarySnow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${preset.name.take(10)} · WI $activeWorldInfoCount",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                        color = TextMutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GeometricChip(
                backgroundColor = cardColor,
                isSelected = showColorBar,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 9.dp),
                onClick = onToggleColorBar,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("toggle_color_picker_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = "切换背景色调",
                    tint = if (showColorBar) TextPrimarySnow else TextSecondaryMist,
                    modifier = Modifier.size(17.dp)
                )
            }

            GeometricChip(
                backgroundColor = cardColor,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 9.dp),
                onClick = onInspectPrompt,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("prompt_inspector_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = "Prompt检查器",
                    tint = TextSecondaryMist,
                    modifier = Modifier.size(17.dp)
                )
            }

            GeometricChip(
                backgroundColor = cardColor,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                onClick = onToggleMode,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("toggle_stage_mode_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (stageViewMode == StageViewMode.VN_STAGE) {
                            Icons.AutoMirrored.Filled.Chat
                        } else {
                            Icons.Default.AutoStories
                        },
                        contentDescription = "切换视图模式",
                        tint = TextPrimarySnow,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (stageViewMode == StageViewMode.VN_STAGE) "列表" else "卡片",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimarySnow
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingTavernMenuDock(
    cardColor: Color,
    isCollapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    onOpenSheet: (ActiveControlSheet) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AnimatedVisibility(
            visible = isCollapsed,
            enter = fadeIn(GeometricMotion.standardTween(150)),
            exit = fadeOut(GeometricMotion.standardTween(120))
        ) {
            GeometricSurface(
                backgroundColor = cardColor,
                borderColor = DialogueBorderGlow,
                shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp),
                contentPadding = PaddingValues(horizontal = 5.dp, vertical = 14.dp),
                onClick = onToggleCollapsed,
                modifier = Modifier.testTag("dock_expand_handle")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "展开右侧菜单",
                        tint = TextSecondaryMist,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "菜\n单",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = TextSecondaryMist
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = !isCollapsed,
            enter = GeometricMotion.railExpandEnter(),
            exit = GeometricMotion.railCollapseExit()
        ) {
            GeometricSurface(
                backgroundColor = cardColor,
                borderColor = DialogueBorderGlow,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 6.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .clickable(onClick = onToggleCollapsed)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("dock_collapse_handle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "收起",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = TextMutedSlate
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "收起右侧悬浮栏",
                                tint = TextMutedSlate,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.width(34.dp),
                        thickness = 1.dp,
                        color = DialogueBorderGlow
                    )

                    DockActionButton(
                        icon = Icons.Default.People,
                        label = "角色",
                        tag = "dock_characters_btn",
                        onClick = { onOpenSheet(ActiveControlSheet.CHARACTER_DECK) }
                    )
                    DockActionButton(
                        icon = Icons.Default.AutoStories,
                        label = "世界书",
                        tag = "dock_worldinfo_btn",
                        onClick = { onOpenSheet(ActiveControlSheet.WORLD_INFO) }
                    )
                    DockActionButton(
                        icon = Icons.Default.Tune,
                        label = "预设",
                        tag = "dock_presets_btn",
                        onClick = { onOpenSheet(ActiveControlSheet.PROMPT_STUDIO) }
                    )
                    DockActionButton(
                        icon = Icons.Default.SettingsInputComponent,
                        label = "接口",
                        tag = "dock_api_btn",
                        onClick = { onOpenSheet(ActiveControlSheet.API_AND_PERSONA) }
                    )
                    DockActionButton(
                        icon = Icons.Default.Widgets,
                        label = "助手",
                        tag = "dock_helper_btn",
                        onClick = { onOpenSheet(ActiveControlSheet.TAVERN_HELPER) }
                    )
                    DockActionButton(
                        icon = Icons.Default.EditNote,
                        label = "注释",
                        tag = "dock_an_btn",
                        onClick = { onOpenSheet(ActiveControlSheet.AUTHOR_NOTE_QUICK) }
                    )
                    DockActionButton(
                        icon = Icons.Default.History,
                        label = "存档",
                        tag = "dock_backlog_btn",
                        onClick = { onOpenSheet(ActiveControlSheet.BACKLOG_HISTORY) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 5.dp)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = TextPrimarySnow,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Normal
            ),
            color = TextSecondaryMist
        )
    }
}

@Composable
private fun VnGalgameDialogueBox(
    character: CharacterCardEntity,
    persona: UserPersona,
    activeSessionId: String,
    cardColor: Color,
    latestAiMsg: ChatMessageEntity?,
    latestUserMsg: ChatMessageEntity?,
    totalMessagesCount: Int,
    generationState: GenerationUiState,
    fontSizeSp: Float,
    regexRules: List<RegexRuleEntity>,
    variables: List<TavernVariableEntity>,
    enableHtmlStatusRender: Boolean,
    onWidgetAction: (String) -> Unit,
    onWidgetSetVariable: (VariableScope, String, String) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onSwipeMessage: (ChatMessageEntity, Int) -> Unit,
    onRegenerate: () -> Unit,
    onContinue: () -> Unit,
    onEditMessage: () -> Unit,
    onImpersonate: () -> Unit,
    onCycleGreeting: (Int) -> Unit,
    onOpenWorldInfo: () -> Unit,
    onOpenBacklog: () -> Unit
) {
    val isStreaming = generationState is GenerationUiState.Streaming
    val streamingData = generationState as? GenerationUiState.Streaming

    val displayedSpeaker = streamingData?.speakerName
        ?: latestAiMsg?.speakerName
        ?: character.name

    val displayedText = streamingData?.partialText
        ?: latestAiMsg?.currentText
        ?: character.firstMessage

    val triggeredWiTitles = streamingData?.triggeredWorldInfo
        ?: latestAiMsg?.triggeredWorldInfoTitles
        ?: emptyList()

    val scrollState = rememberScrollState()
    LaunchedEffect(displayedText) {
        if (isStreaming) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (latestUserMsg != null || triggeredWiTitles.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (latestUserMsg != null) {
                    GeometricChip(
                        backgroundColor = cardColor,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        onClick = onOpenBacklog,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = "${persona.name}: ${latestUserMsg.currentText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryMist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (triggeredWiTitles.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    GeometricChip(
                        backgroundColor = cardColor,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                        onClick = onOpenWorldInfo
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "触发世界书",
                                tint = TextPrimarySnow,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "世界书 ${triggeredWiTitles.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimarySnow
                            )
                        }
                    }
                }
            }
        }

        GeometricSurface(
            backgroundColor = cardColor,
            borderColor = DialogueBorderGlow,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayedSpeaker,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimarySnow
                        )
                        if (isStreaming) {
                            Spacer(modifier = Modifier.width(8.dp))
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.8.dp,
                                color = TextSecondaryMist
                            )
                        }
                    }

                    if (latestAiMsg != null && !isStreaming) {
                        val swipesCount = latestAiMsg.swipes.size
                        val currentIdx = latestAiMsg.activeSwipeIndex.coerceIn(0, (swipesCount - 1).coerceAtLeast(0))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF111319))
                                .border(1.dp, DialogueBorderGlow, RoundedCornerShape(8.dp))
                                .padding(horizontal = 3.dp, vertical = 1.dp)
                        ) {
                            IconButton(
                                onClick = { onSwipeMessage(latestAiMsg, -1) },
                                enabled = currentIdx > 0,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "上一分支",
                                    tint = if (currentIdx > 0) TextPrimarySnow else TextMutedSlate,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = if (totalMessagesCount <= 1 && swipesCount > 1) {
                                    "开场白 ${currentIdx + 1}/$swipesCount"
                                } else {
                                    "${currentIdx + 1}/$swipesCount"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondaryMist,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = { onSwipeMessage(latestAiMsg, 1) },
                                modifier = Modifier
                                    .size(26.dp)
                                    .testTag("swipe_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "下一分支或新生成",
                                    tint = TextPrimarySnow,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp, max = 340.dp)
                        .verticalScroll(scrollState)
                ) {
                    CollapsibleReasoningDialogue(
                        rawText = displayedText,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.54f).sp,
                        isUser = false,
                        characterId = character.id,
                        sessionId = activeSessionId,
                        messageId = latestAiMsg?.id,
                        charName = character.name,
                        userName = persona.name,
                        depthFromEnd = 0,
                        regexRules = regexRules,
                        variables = variables,
                        enableHtmlRender = enableHtmlStatusRender && !isStreaming,
                        onWidgetAction = onWidgetAction,
                        onWidgetSetVariable = onWidgetSetVariable
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 1.dp, color = DialogueBorderGlow)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SmallQuickPill(
                        icon = Icons.Default.FastForward,
                        text = "续写",
                        enabled = !isStreaming,
                        tag = "continue_reply_button",
                        onClick = onContinue
                    )
                    SmallQuickPill(
                        icon = Icons.Default.Refresh,
                        text = "重生成",
                        enabled = !isStreaming,
                        tag = "regenerate_reply_button",
                        onClick = onRegenerate
                    )
                    SmallQuickPill(
                        icon = Icons.Default.Edit,
                        text = "编辑",
                        enabled = !isStreaming && latestAiMsg != null,
                        onClick = onEditMessage
                    )
                    SmallQuickPill(
                        icon = Icons.Default.AutoAwesome,
                        text = "代写",
                        enabled = !isStreaming,
                        onClick = onImpersonate
                    )
                    SmallQuickPill(
                        icon = Icons.Default.History,
                        text = "共 $totalMessagesCount 句",
                        enabled = true,
                        onClick = onOpenBacklog
                    )
                    if (character.allGreetings.size > 1) {
                        SmallQuickPill(
                            icon = Icons.Default.AutoStories,
                            text = "换开场白",
                            enabled = !isStreaming,
                            onClick = {
                                val nextIdx = ((latestAiMsg?.activeSwipeIndex ?: 0) + 1) % character.allGreetings.size
                                onCycleGreeting(nextIdx)
                            }
                        )
                    }
                    SmallQuickPill(
                        icon = null,
                        text = "A+",
                        enabled = true,
                        onClick = { onAdjustFontSize(1f) }
                    )
                    SmallQuickPill(
                        icon = null,
                        text = "A-",
                        enabled = true,
                        onClick = { onAdjustFontSize(-1f) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallQuickPill(
    icon: ImageVector?,
    text: String,
    enabled: Boolean,
    tag: String? = null,
    onClick: () -> Unit
) {
    GeometricChip(
        backgroundColor = Color(0xFF12141A),
        shape = RoundedCornerShape(8.dp),
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
        onClick = onClick,
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.45f)
            .let { if (tag != null) it.testTag(tag) else it }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    tint = if (enabled) TextSecondaryMist else TextMutedSlate,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = if (enabled) TextPrimarySnow else TextMutedSlate
            )
        }
    }
}

@Composable
private fun ChatInputModelAndThinkingPanel(
    apiConfig: ApiConnectionConfig,
    isFetchingModels: Boolean,
    cardColor: Color,
    onSelectModel: (String) -> Unit,
    onSelectReasoningEffort: (String) -> Unit,
    onFetchModels: () -> Unit,
    onOpenApiSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val levels = apiConfig.reasoningLevels
    val currentLevelIndex = levels.indexOfFirst {
        it.equals(apiConfig.reasoningEffort, ignoreCase = true)
    }.let { if (it >= 0) it else 0 }
    val activeLevel = levels.getOrElse(currentLevelIndex) { "off" }

    GeometricSurface(
        backgroundColor = cardColor,
        borderColor = DialogueBorderGlow,
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_model_thinking_panel")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Section 1: Imported Custom API Model Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "当前模型",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMutedSlate
                    )
                    Text(
                        text = if (apiConfig.engineMode == AiEngineMode.CUSTOM_OPENAI) {
                            apiConfig.customModel.ifBlank { "未选择模型" }
                        } else {
                            "离线本地测试引擎"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimarySnow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GeometricChip(
                        backgroundColor = Color(0xFF12141A),
                        enabled = !isFetchingModels,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = onFetchModels,
                        modifier = Modifier.testTag("quick_panel_fetch_models_btn")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isFetchingModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.6.dp,
                                    color = TextPrimarySnow
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.CloudDownload,
                                    contentDescription = "拉取上游模型",
                                    tint = TextPrimarySnow,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "拉取",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimarySnow
                            )
                        }
                    }

                    GeometricChip(
                        backgroundColor = Color(0xFF12141A),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = onOpenApiSettings,
                        modifier = Modifier.testTag("quick_panel_open_api_btn")
                    ) {
                        Text(
                            text = "接口配置",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryMist
                        )
                    }
                }
            }

            if (apiConfig.availableCustomModels.isEmpty()) {
                GeometricSurface(
                    backgroundColor = Color(0xFF111319),
                    borderColor = DialogueBorderGlow,
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "尚未导入上游模型：请先在「接口配置」中填写 Base URL 与 API Key，再点击「拉取」。",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = TextSecondaryMist
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    apiConfig.availableCustomModels.forEach { modelId ->
                        val selected = apiConfig.customModel == modelId && apiConfig.engineMode == AiEngineMode.CUSTOM_OPENAI
                        GeometricChip(
                            backgroundColor = Color(0xFF12141A),
                            isSelected = selected,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            onClick = { onSelectModel(modelId) },
                            modifier = Modifier.testTag("quick_model_chip_$modelId")
                        ) {
                            Text(
                                text = modelId,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (selected) TextPrimarySnow else TextSecondaryMist
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = DialogueBorderGlow)

            // Section 2: Upstream-Configured Thinking Intensity Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = "思考强度",
                            tint = TextSecondaryMist,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "思考强度 · ${apiConfig.reasoningFormat.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondaryMist
                        )
                    }
                    Text(
                        text = formatReasoningLevelLabel(activeLevel),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimarySnow,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (levels.size > 1) {
                    Slider(
                        value = currentLevelIndex.toFloat(),
                        onValueChange = { rawValue ->
                            val idx = rawValue.roundToInt().coerceIn(0, levels.lastIndex)
                            onSelectReasoningEffort(levels[idx])
                        },
                        valueRange = 0f..levels.lastIndex.toFloat(),
                        steps = (levels.size - 2).coerceAtLeast(0),
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimarySnow,
                            activeTrackColor = TextPrimarySnow,
                            inactiveTrackColor = DialogueBorderGlow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_input_reasoning_slider")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    levels.forEachIndexed { idx, lvl ->
                        val isSelected = idx == currentLevelIndex
                        GeometricChip(
                            backgroundColor = Color(0xFF12141A),
                            isSelected = isSelected,
                            shape = RoundedCornerShape(7.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            onClick = { onSelectReasoningEffort(lvl) }
                        ) {
                            Text(
                                text = formatReasoningLevelShort(lvl),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                color = if (isSelected) TextPrimarySnow else TextMutedSlate,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomMessageInputBar(
    userInput: String,
    onUserInputChange: (String) -> Unit,
    cardColor: Color,
    apiConfig: ApiConnectionConfig,
    hasCharacter: Boolean,
    isQuickPanelExpanded: Boolean,
    onToggleQuickPanel: () -> Unit,
    isStreaming: Boolean,
    personaName: String,
    onInsertActionAsterisks: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onImpersonate: () -> Unit
) {
    val thinkingActive = !apiConfig.reasoningEffort.equals("off", ignoreCase = true)

    GeometricSurface(
        backgroundColor = cardColor,
        borderColor = DialogueBorderGlow,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GeometricChip(
                backgroundColor = Color(0xFF12141A),
                enabled = hasCharacter,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 10.dp),
                onClick = onInsertActionAsterisks,
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .testTag("insert_action_button")
            ) {
                Text(
                    text = "*动作*",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                    color = if (hasCharacter) TextSecondaryMist else TextMutedSlate,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            OutlinedTextField(
                value = userInput,
                onValueChange = onUserInputChange,
                enabled = hasCharacter,
                placeholder = {
                    Text(
                        text = if (hasCharacter) "以 $personaName 的身份发言…" else "请先导入或新建角色卡…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp, max = 110.dp)
                    .testTag("chat_input_field"),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimarySnow),
                maxLines = 3,
                shape = RoundedCornerShape(11.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    disabledBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.width(6.dp))

            // Right-side Quick Model & Thinking Intensity Selector Tile
            GeometricChip(
                backgroundColor = Color(0xFF12141A),
                isSelected = isQuickPanelExpanded || thinkingActive,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                onClick = onToggleQuickPanel,
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .widthIn(min = 48.dp, max = 92.dp)
                    .testTag("chat_model_thinking_toggle")
            ) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = "切换模型与思考强度",
                            tint = if (isQuickPanelExpanded || thinkingActive) TextPrimarySnow else TextSecondaryMist,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = formatReasoningLevelShort(apiConfig.reasoningEffort),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (thinkingActive) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (thinkingActive) TextPrimarySnow else TextSecondaryMist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (apiConfig.engineMode == AiEngineMode.CUSTOM_OPENAI) {
                            apiConfig.customModel.substringAfterLast("/").ifBlank { "选模型" }
                        } else {
                            "离线"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = TextMutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            if (isStreaming) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(CrimsonAlert)
                        .clickable(onClick = onStop)
                        .testTag("stop_generation_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = "停止生成",
                        tint = StageDeepNight,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (hasCharacter) TextPrimarySnow else Color(0xFF232630))
                        .clickable(
                            enabled = hasCharacter,
                            onClick = if (userInput.isBlank()) onImpersonate else onSend
                        )
                        .testTag("send_message_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (userInput.isBlank()) Icons.Default.AutoAwesome else Icons.AutoMirrored.Filled.Send,
                        contentDescription = if (userInput.isBlank()) "代写" else "发送",
                        tint = if (hasCharacter) StageDeepNight else TextMutedSlate,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionStripBar(
    actions: List<QuickActionEntity>,
    isAutoSummarizing: Boolean,
    isStreaming: Boolean,
    cardColor: Color,
    onExecute: (QuickActionEntity) -> Unit,
    onOpenHelper: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isAutoSummarizing) {
            GeometricChip(
                backgroundColor = cardColor,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp),
                onClick = onOpenHelper
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(11.dp),
                        strokeWidth = 1.6.dp,
                        color = TextPrimarySnow
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "后台总结中…",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryMist
                    )
                }
            }
        }

        actions.forEach { action ->
            GeometricChip(
                backgroundColor = cardColor,
                enabled = !isStreaming,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                onClick = { onExecute(action) },
                modifier = Modifier
                    .alpha(if (isStreaming) 0.5f else 1f)
                    .testTag("quick_action_chip_${action.id}")
            ) {
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                    color = TextPrimarySnow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        GeometricChip(
            backgroundColor = Color(0xFF12141A),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
            onClick = onOpenHelper,
            modifier = Modifier.testTag("quick_action_manage_btn")
        ) {
            Icon(
                imageVector = Icons.Default.Widgets,
                contentDescription = "管理快捷按钮与增强工具",
                tint = TextMutedSlate,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun TimelineChatList(
    character: CharacterCardEntity,
    persona: UserPersona,
    activeSessionId: String,
    messages: List<ChatMessageEntity>,
    cardColor: Color,
    fontSizeSp: Float,
    generationState: GenerationUiState,
    regexRules: List<RegexRuleEntity>,
    variables: List<TavernVariableEntity>,
    enableHtmlStatusRender: Boolean,
    onWidgetAction: (String) -> Unit,
    onWidgetSetVariable: (VariableScope, String, String) -> Unit,
    onSwipeMessage: (ChatMessageEntity, Int) -> Unit,
    onEditMessage: (ChatMessageEntity) -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, generationState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(messages, key = { it.id }) { msg ->
            val msgIdx = messages.indexOf(msg).coerceAtLeast(0)
            val depthFromEnd = (messages.size - 1 - msgIdx).coerceAtLeast(0)
            val isUser = msg.isUser
            val isLatestAi = !isUser && messages.lastOrNull()?.id == msg.id
            GeometricSurface(
                backgroundColor = if (isUser) Color(0xFF1E222B) else cardColor,
                borderColor = DialogueBorderGlow,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isUser) {
                                CharacterPortraitImage(
                                    character = character,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isUser) persona.name else character.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isUser) TextSecondaryMist else TextPrimarySnow
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isLatestAi && generationState !is GenerationUiState.Streaming) {
                                SmallQuickPill(
                                    icon = Icons.Default.FastForward,
                                    text = "续写",
                                    enabled = true,
                                    onClick = onContinue
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            if (msg.swipes.size > 1 || !isUser) {
                                TextButton(
                                    onClick = { onSwipeMessage(msg, -1) },
                                    enabled = msg.activeSwipeIndex > 0,
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("‹", color = TextSecondaryMist, fontSize = 18.sp)
                                }
                                Text(
                                    text = "${msg.activeSwipeIndex + 1}/${msg.swipes.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondaryMist
                                )
                                TextButton(
                                    onClick = { onSwipeMessage(msg, 1) },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text("›", color = TextPrimarySnow, fontSize = 18.sp)
                                }
                            }
                            IconButton(
                                onClick = { onEditMessage(msg) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "编辑",
                                    tint = TextSecondaryMist,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    CollapsibleReasoningDialogue(
                        rawText = msg.currentText,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.52f).sp,
                        isUser = isUser,
                        characterId = character.id,
                        sessionId = activeSessionId,
                        messageId = msg.id,
                        charName = character.name,
                        userName = persona.name,
                        depthFromEnd = depthFromEnd,
                        regexRules = regexRules,
                        variables = variables,
                        enableHtmlRender = enableHtmlStatusRender && !isUser,
                        onWidgetAction = onWidgetAction,
                        onWidgetSetVariable = onWidgetSetVariable
                    )
                }
            }
        }

        if (generationState is GenerationUiState.Streaming) {
            item(key = "streaming_preview") {
                GeometricSurface(
                    backgroundColor = cardColor,
                    borderColor = TextSecondaryMist.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${generationState.speakerName} · 正在输入…",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondaryMist
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CollapsibleReasoningDialogue(
                            rawText = generationState.partialText,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.52f).sp,
                            isUser = false,
                            characterId = character.id,
                            sessionId = activeSessionId,
                            charName = character.name,
                            userName = persona.name,
                            regexRules = regexRules,
                            variables = variables,
                            enableHtmlRender = false
                        )
                    }
                }
            }
        }
    }
}
