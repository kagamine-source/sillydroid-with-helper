package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AssembledPromptResult
import com.example.data.ChatMessageEntity
import com.example.ui.ActiveControlSheet
import com.example.ui.TavernViewModel
import com.example.ui.components.ApiAndPersonaBottomSheet
import com.example.ui.components.BacklogHistoryBottomSheet
import com.example.ui.components.CharacterDeckBottomSheet
import com.example.ui.components.EditMessageDialog
import com.example.ui.components.PromptInspectorBottomSheet
import com.example.ui.components.PromptStudioBottomSheet
import com.example.ui.components.QuickAuthorsNoteDialog
import com.example.ui.components.TavernHelperBottomSheet
import com.example.ui.components.VisualNovelStageScreen
import com.example.ui.components.WorldInfoBottomSheet
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                SillyDroidApp()
            }
        }
    }
}

@Composable
fun SillyDroidApp(
    viewModel: TavernViewModel = viewModel()
) {
    val context = LocalContext.current
    val characters by viewModel.characters.collectAsStateWithLifecycle()
    val activeCharacter by viewModel.activeCharacter.collectAsStateWithLifecycle()
    val sessions by viewModel.sessionsForActiveCharacter.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val worldInfoEntries by viewModel.worldInfoEntries.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val activePreset by viewModel.activePreset.collectAsStateWithLifecycle()
    val personas by viewModel.personas.collectAsStateWithLifecycle()
    val activePersona by viewModel.activePersona.collectAsStateWithLifecycle()
    val apiConfig by viewModel.apiConfig.collectAsStateWithLifecycle()
    val apiProfiles by viewModel.apiProfiles.collectAsStateWithLifecycle()
    val isFetchingModels by viewModel.isFetchingModels.collectAsStateWithLifecycle()
    val apiFetchError by viewModel.apiFetchError.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val stageViewMode by viewModel.stageViewMode.collectAsStateWithLifecycle()
    val stageBgHex by viewModel.stageBgHex.collectAsStateWithLifecycle()
    val stageCardHex by viewModel.stageCardHex.collectAsStateWithLifecycle()
    val dialogueFontSizeSp by viewModel.dialogueFontSizeSp.collectAsStateWithLifecycle()
    val isDockCollapsed by viewModel.isDockCollapsed.collectAsStateWithLifecycle()
    val runtimeCheckItems by viewModel.runtimeCheckItems.collectAsStateWithLifecycle()
    val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val statusToast by viewModel.statusToast.collectAsStateWithLifecycle()
    val regexRules by viewModel.regexRules.collectAsStateWithLifecycle()
    val variables by viewModel.variables.collectAsStateWithLifecycle()
    val quickActions by viewModel.quickActions.collectAsStateWithLifecycle()
    val enableHtmlStatusRender by viewModel.enableHtmlStatusRender.collectAsStateWithLifecycle()
    val autoInjectVariables by viewModel.autoInjectVariables.collectAsStateWithLifecycle()
    val autoSummaryConfig by viewModel.autoSummaryConfig.collectAsStateWithLifecycle()
    val isAutoSummarizing by viewModel.isAutoSummarizing.collectAsStateWithLifecycle()
    val lastSummaryStatus by viewModel.lastSummaryStatus.collectAsStateWithLifecycle()

    var editingMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var pendingExportIncludeKeys by remember { mutableStateOf(false) }
    var pendingImportReplaceAll by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusToast) {
        statusToast?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val importCharacterLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importCharacterFromUri(context, uri)
        }
    }

    val exportCharacterPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            viewModel.exportActiveCharacterPng(context, uri)
        }
    }

    val exportCharacterJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportActiveCharacterJson(context, uri)
        }
    }

    val importWorldInfoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importWorldInfoFromUri(context, uri)
        }
    }

    val exportWorldInfoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportWorldInfoToUri(context, uri)
        }
    }

    val importPresetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPresetFromUri(context, uri)
        }
    }

    val exportPresetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportActivePresetToUri(context, uri)
        }
    }

    val exportFullBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportFullBackupToUri(context, uri, includeApiKeys = pendingExportIncludeKeys)
        }
    }

    val importFullBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFullBackupFromUri(context, uri, replaceAll = pendingImportReplaceAll)
        }
    }

    val importRegexLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importRegexJsonFromUri(context, uri)
        }
    }

    val exportRegexLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportRegexJsonToUri(context, uri)
        }
    }

    BackHandler(enabled = activeSheet != null) {
        viewModel.openSheet(null)
    }

    val liveAssembled = remember(
        activeCharacter, activePersona, activePreset, worldInfoEntries, messages,
        activeSessionId, regexRules, variables, autoInjectVariables
    ) {
        viewModel.buildLiveAssembledPreview()
    }
    val triggeredWiIds = remember(liveAssembled) {
        liveAssembled?.triggeredWorldInfo?.map { it.id }?.toSet().orEmpty()
    }
    val activeWiCount = remember(worldInfoEntries, activeCharacter?.id) {
        worldInfoEntries.count {
            it.enabled && (it.characterId.isNullOrBlank() || it.characterId == activeCharacter?.id)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            VisualNovelStageScreen(
                character = activeCharacter,
                persona = activePersona,
                preset = activePreset,
                apiConfig = apiConfig,
                isFetchingModels = isFetchingModels,
                messages = messages,
                activeSessionTitle = activeSession?.title ?: "主线存档 #1",
                activeSessionId = activeSessionId,
                stageViewMode = stageViewMode,
                stageBgHex = stageBgHex,
                stageCardHex = stageCardHex,
                dialogueFontSizeSp = dialogueFontSizeSp,
                isDockCollapsed = isDockCollapsed,
                generationState = generationState,
                activeWorldInfoCount = activeWiCount,
                regexRules = regexRules,
                variables = variables,
                quickActions = quickActions,
                enableHtmlStatusRender = enableHtmlStatusRender,
                isAutoSummarizing = isAutoSummarizing,
                onUpdateStageColors = { bg, card -> viewModel.updateStageThemeColors(bg, card) },
                onAdjustFontSize = { delta -> viewModel.adjustDialogueFontSize(delta) },
                onToggleDockCollapsed = { viewModel.toggleDockCollapsed() },
                onToggleViewMode = { viewModel.setStageViewMode(it) },
                onOpenSheet = { viewModel.openSheet(it) },
                onSelectCustomModel = { viewModel.selectCustomModel(it) },
                onSelectReasoningEffort = { viewModel.setReasoningEffort(it) },
                onFetchCustomModels = { viewModel.fetchModelsFromCustomEndpoint() },
                onImportCharacterQuick = {
                    importCharacterLauncher.launch(arrayOf("image/png", "application/json", "*/*"))
                },
                onSendMessage = { viewModel.sendUserMessage(it) },
                onExecuteQuickAction = { action, insertCb ->
                    viewModel.executeQuickAction(action, insertCb)
                },
                onWidgetSetVariable = { scope, key, value ->
                    viewModel.setVariable(scope, key, value)
                },
                onSwipeMessage = { msg, delta -> viewModel.swipeMessage(msg, delta) },
                onRegenerate = { viewModel.regenerateLatestReply() },
                onContinue = { viewModel.continueLatestReply() },
                onImpersonate = { callback -> viewModel.impersonateUserDraft(callback) },
                onStopGeneration = { viewModel.stopGeneration() },
                onEditMessageRequest = { editingMessage = it },
                onCycleGreeting = { idx -> viewModel.resetChatAndSelectGreeting(idx) },
                onDismissError = { viewModel.clearError() }
            )

            when (activeSheet) {
                ActiveControlSheet.CHARACTER_DECK -> {
                    CharacterDeckBottomSheet(
                        characters = characters,
                        activeCharacterId = activeCharacter?.id.orEmpty(),
                        onSelectCharacter = { viewModel.selectCharacter(it) },
                        onSaveCharacter = { viewModel.saveCharacter(it) },
                        onDeleteCharacter = { viewModel.deleteCharacter(it) },
                        onResetGreeting = { idx -> viewModel.resetChatAndSelectGreeting(idx) },
                        onImportPngOrJson = {
                            importCharacterLauncher.launch(arrayOf("image/png", "application/json", "*/*"))
                        },
                        onExportPng = {
                            val exportName = activeCharacter?.name ?: "character"
                            exportCharacterPngLauncher.launch("${exportName}_card_v2.png")
                        },
                        onExportJson = {
                            val exportName = activeCharacter?.name ?: "character"
                            exportCharacterJsonLauncher.launch("${exportName}_card_v2.json")
                        },
                        onDismiss = { viewModel.openSheet(null) }
                    )
                }

                ActiveControlSheet.WORLD_INFO -> {
                    WorldInfoBottomSheet(
                        entries = worldInfoEntries,
                        activeCharacter = activeCharacter,
                        currentlyTriggeredIds = triggeredWiIds,
                        onToggleEnabled = { viewModel.toggleWorldInfoEnabled(it) },
                        onToggleConstant = { viewModel.toggleWorldInfoConstant(it) },
                        onSaveEntry = { viewModel.saveWorldInfoEntry(it) },
                        onDeleteEntry = { viewModel.deleteWorldInfoEntry(it) },
                        onImportWorldInfo = {
                            importWorldInfoLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onExportWorldInfo = {
                            exportWorldInfoLauncher.launch("sillydroid_worldbook.json")
                        },
                        onDismiss = { viewModel.openSheet(null) }
                    )
                }

                ActiveControlSheet.PROMPT_STUDIO -> {
                    PromptStudioBottomSheet(
                        presets = presets,
                        activePreset = activePreset,
                        onSelectPreset = { viewModel.selectPreset(it) },
                        onDeletePreset = { viewModel.deletePreset(it) },
                        onMoveBlock = { idx, delta -> viewModel.movePromptBlock(idx, delta) },
                        onToggleBlock = { viewModel.togglePromptBlock(it) },
                        onUpdateBlockContent = { id, title, content, role ->
                            viewModel.updatePromptBlockContent(id, title, content, role)
                        },
                        onDeleteBlock = { viewModel.deletePromptBlock(it) },
                        onAddCustomBlock = { title, content, role ->
                            viewModel.addCustomPromptBlock(title, content, role)
                        },
                        onUpdateSamplers = { temp, topP, topK, maxCtx, maxResp, repPen, wiDepth ->
                            viewModel.updateActivePresetSamplers(
                                temp, topP, topK, maxCtx, maxResp, repPen, wiDepth
                            )
                        },
                        onInspectPrompt = { viewModel.openSheet(ActiveControlSheet.PROMPT_INSPECTOR) },
                        onImportPreset = {
                            importPresetLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onExportPreset = {
                            exportPresetLauncher.launch("${activePreset.name}.json")
                        },
                        onDismiss = { viewModel.openSheet(null) }
                    )
                }

                ActiveControlSheet.API_AND_PERSONA, ActiveControlSheet.BACKGROUND_PICKER -> {
                    ApiAndPersonaBottomSheet(
                        apiConfig = apiConfig,
                        apiProfiles = apiProfiles,
                        isFetchingModels = isFetchingModels,
                        apiFetchError = apiFetchError,
                        personas = personas,
                        activePersonaId = activePersona.id,
                        stageBgHex = stageBgHex,
                        runtimeCheckItems = runtimeCheckItems,
                        onUpdateStageColors = { bg, card -> viewModel.updateStageThemeColors(bg, card) },
                        onRunRuntimeSelfCheck = { viewModel.runRuntimeEnvironmentCheck() },
                        onUpdateApiConfig = { viewModel.updateApiConfig(it) },
                        onSaveApiProfile = { name -> viewModel.saveCurrentAsApiProfile(name) },
                        onSelectApiProfile = { profile -> viewModel.selectApiProfile(profile) },
                        onDeleteApiProfile = { id -> viewModel.deleteApiProfile(id) },
                        onFetchCustomModels = { viewModel.fetchModelsFromCustomEndpoint() },
                        onDismissApiFetchError = { viewModel.clearApiFetchError() },
                        onSelectPersona = { viewModel.selectPersona(it) },
                        onSavePersona = { viewModel.savePersona(it) },
                        onDeletePersona = { viewModel.deletePersona(it) },
                        onExportFullBackup = { includeKeys ->
                            pendingExportIncludeKeys = includeKeys
                            exportFullBackupLauncher.launch("sillydroid_full_backup_${System.currentTimeMillis() / 1000}.json")
                        },
                        onImportFullBackup = { replaceAll ->
                            pendingImportReplaceAll = replaceAll
                            importFullBackupLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onDismiss = { viewModel.openSheet(null) }
                    )
                }

                ActiveControlSheet.BACKLOG_HISTORY -> {
                    BacklogHistoryBottomSheet(
                        sessions = sessions,
                        activeSessionId = activeSessionId,
                        messages = messages,
                        onSelectSession = { viewModel.selectSession(it) },
                        onCreateNewSession = { viewModel.createNewSession(it) },
                        onForkCurrentSession = { viewModel.forkCurrentSession(it) },
                        onRenameSession = { id, title -> viewModel.renameSession(id, title) },
                        onDeleteSession = { viewModel.deleteSession(it) },
                        onSwipeMessage = { msg, delta -> viewModel.swipeMessage(msg, delta) },
                        onEditMessage = { editingMessage = it },
                        onDeleteMessage = { viewModel.deleteMessage(it) },
                        onResetConversation = { viewModel.resetChatAndSelectGreeting(0) },
                        onDismiss = { viewModel.openSheet(null) }
                    )
                }

                ActiveControlSheet.PROMPT_INSPECTOR -> {
                    PromptInspectorBottomSheet(
                        assembled = liveAssembled ?: AssembledPromptResult(
                            turns = emptyList(),
                            triggeredWorldInfo = emptyList(),
                            estimatedTokens = 0,
                            fullPlainPrompt = "当前尚未选择角色卡，请先导入或新建一张角色卡后再检查 Prompt 组装明细。"
                        ),
                        preset = activePreset,
                        onDismiss = { viewModel.openSheet(null) }
                    )
                }

                ActiveControlSheet.AUTHOR_NOTE_QUICK -> {
                    QuickAuthorsNoteDialog(
                        preset = activePreset,
                        onSave = { note, depth -> viewModel.updateAuthorsNote(note, depth) },
                        onDismiss = { viewModel.openSheet(null) }
                    )
                }

                ActiveControlSheet.TAVERN_HELPER -> {
                    TavernHelperBottomSheet(
                        activeCharacter = activeCharacter,
                        activeSessionId = activeSessionId,
                        apiConfig = apiConfig,
                        regexRules = regexRules,
                        variables = variables,
                        quickActions = quickActions,
                        enableHtmlStatusRender = enableHtmlStatusRender,
                        autoInjectVariables = autoInjectVariables,
                        autoSummaryConfig = autoSummaryConfig,
                        isAutoSummarizing = isAutoSummarizing,
                        lastSummaryStatus = lastSummaryStatus,
                        onSaveRegexRule = { viewModel.saveRegexRule(it) },
                        onToggleRegexRule = { viewModel.toggleRegexRule(it) },
                        onDeleteRegexRule = { viewModel.deleteRegexRule(it) },
                        onImportRegexJson = {
                            importRegexLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onExportRegexJson = {
                            exportRegexLauncher.launch("sillydroid_regex_rules.json")
                        },
                        onSaveVariable = { scope, key, value ->
                            viewModel.setVariable(scope, key, value)
                        },
                        onDeleteVariable = { viewModel.deleteVariable(it) },
                        onToggleAutoInjectVariables = { viewModel.setAutoInjectVariables(it) },
                        onSaveQuickAction = { viewModel.saveQuickAction(it) },
                        onToggleQuickAction = { viewModel.toggleQuickAction(it) },
                        onDeleteQuickAction = { viewModel.deleteQuickAction(it) },
                        onExecuteQuickAction = { action ->
                            viewModel.openSheet(null)
                            viewModel.executeQuickAction(action) {}
                        },
                        onToggleHtmlRender = { viewModel.setEnableHtmlStatusRender(it) },
                        onUpdateAutoSummaryConfig = { viewModel.updateAutoSummaryConfig(it) },
                        onRunSummaryNow = { viewModel.runBackgroundAutoSummary(manualTrigger = true) },
                        onDismiss = { viewModel.openSheet(null) }
                    )
                }

                null -> Unit
            }

            if (editingMessage != null) {
                EditMessageDialog(
                    message = editingMessage!!,
                    onSave = { newText ->
                        viewModel.editMessageContent(editingMessage!!, newText)
                        editingMessage = null
                    },
                    onDismiss = { editingMessage = null }
                )
            }
        }
    }
}
