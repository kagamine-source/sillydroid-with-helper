package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiInferenceService
import com.example.ai.AssembledChatTurn
import com.example.ai.AssembledPromptResult
import com.example.ai.PromptAssembler
import com.example.ai.UpstreamErrorTranslator
import com.example.data.AiEngineMode
import com.example.data.ApiConnectionConfig
import com.example.data.ApiProfileEntity
import com.example.data.AutoSummaryConfig
import com.example.data.CharacterCardEntity
import com.example.data.ChatMessageEntity
import com.example.data.ChatSessionEntity
import com.example.data.DEFAULT_AUTO_SUMMARY_PROMPT
import com.example.data.DEFAULT_UPSTREAM_REASONING_LEVELS
import com.example.data.PromptBlock
import com.example.data.PromptBlockType
import com.example.data.PromptPresetEntity
import com.example.data.QuickActionEntity
import com.example.data.QuickActionType
import com.example.data.ReasoningParamFormat
import com.example.data.RegexRuleEntity
import com.example.data.SeedData
import com.example.data.SummaryWriteTarget
import com.example.data.TavernDatabase
import com.example.data.TavernRepository
import com.example.data.TavernVariableEntity
import com.example.data.UserPersona
import com.example.data.VariableScope
import com.example.data.WorldInfoEntryEntity
import com.example.data.WorldInfoPosition
import org.json.JSONArray
import com.example.util.FrontendBlockParser
import com.example.util.FullBackupCodec
import com.example.util.ReasoningTextParser
import com.example.util.TavernCardCodec
import com.example.util.TavernRegexEngine
import com.example.util.TavernVariableMacroEngine
import com.example.util.VariableMutation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

private const val TAG = "TavernViewModel"
private const val PREFS_NAME = "sillydroid_settings"

enum class StageViewMode {
    VN_STAGE,
    CHAT_TIMELINE
}

enum class ActiveControlSheet {
    CHARACTER_DECK,
    WORLD_INFO,
    PROMPT_STUDIO,
    API_AND_PERSONA,
    BACKLOG_HISTORY,
    PROMPT_INSPECTOR,
    AUTHOR_NOTE_QUICK,
    BACKGROUND_PICKER,
    TAVERN_HELPER
}

data class RuntimeCheckItem(
    val name: String,
    val detail: String,
    val passed: Boolean
)

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data class Streaming(
        val partialText: String,
        val speakerName: String,
        val triggeredWorldInfo: List<String>,
        val isContinuing: Boolean = false
    ) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class TavernViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TavernRepository
    private val aiService = AiInferenceService()
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val characters: StateFlow<List<CharacterCardEntity>>
    val worldInfoEntries: StateFlow<List<WorldInfoEntryEntity>>
    val presets: StateFlow<List<PromptPresetEntity>>
    val personas: StateFlow<List<UserPersona>>
    val apiProfiles: StateFlow<List<ApiProfileEntity>>
    val regexRules: StateFlow<List<RegexRuleEntity>>
    val variables: StateFlow<List<TavernVariableEntity>>
    val quickActions: StateFlow<List<QuickActionEntity>>

    private val _activeCharacterId = MutableStateFlow(
        prefs.getString("active_char_id", "") ?: ""
    )
    val activeCharacterId: StateFlow<String> = _activeCharacterId.asStateFlow()

    val sessionsForActiveCharacter: StateFlow<List<ChatSessionEntity>>

    private val _activeSessionId = MutableStateFlow(
        if (_activeCharacterId.value.isNotBlank()) {
            prefs.getString("active_session_${_activeCharacterId.value}", null)
                ?: TavernRepository.defaultSessionId(_activeCharacterId.value)
        } else ""
    )
    val activeSessionId: StateFlow<String> = _activeSessionId.asStateFlow()

    val messages: StateFlow<List<ChatMessageEntity>>

    private val _activePersonaId = MutableStateFlow(
        prefs.getString("active_persona_id", "persona_default") ?: "persona_default"
    )
    val activePersonaId: StateFlow<String> = _activePersonaId.asStateFlow()

    private val _apiConfig = MutableStateFlow(loadApiConfig())
    val apiConfig: StateFlow<ApiConnectionConfig> = _apiConfig.asStateFlow()

    private val _apiFetchError = MutableStateFlow<String?>(null)
    val apiFetchError: StateFlow<String?> = _apiFetchError.asStateFlow()

    private val _stageBgHex = MutableStateFlow(
        prefs.getString("stage_bg_hex", "#0C0D10") ?: "#0C0D10"
    )
    val stageBgHex: StateFlow<String> = _stageBgHex.asStateFlow()

    private val _stageCardHex = MutableStateFlow(
        prefs.getString("stage_card_hex", "#16181E") ?: "#16181E"
    )
    val stageCardHex: StateFlow<String> = _stageCardHex.asStateFlow()

    private val _dialogueFontSizeSp = MutableStateFlow(
        prefs.getFloat("dialogue_font_size_sp", 15.5f).coerceIn(13f, 20f)
    )
    val dialogueFontSizeSp: StateFlow<Float> = _dialogueFontSizeSp.asStateFlow()

    private val _isDockCollapsed = MutableStateFlow(
        prefs.getBoolean("dock_collapsed", false)
    )
    val isDockCollapsed: StateFlow<Boolean> = _isDockCollapsed.asStateFlow()

    private val _stageViewMode = MutableStateFlow(StageViewMode.VN_STAGE)
    val stageViewMode: StateFlow<StageViewMode> = _stageViewMode.asStateFlow()

    private val _activeSheet = MutableStateFlow<ActiveControlSheet?>(null)
    val activeSheet: StateFlow<ActiveControlSheet?> = _activeSheet.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _statusToast = MutableStateFlow<String?>(null)
    val statusToast: StateFlow<String?> = _statusToast.asStateFlow()

    private val _isFetchingModels = MutableStateFlow(false)
    val isFetchingModels: StateFlow<Boolean> = _isFetchingModels.asStateFlow()

    private val _runtimeCheckItems = MutableStateFlow<List<RuntimeCheckItem>>(emptyList())
    val runtimeCheckItems: StateFlow<List<RuntimeCheckItem>> = _runtimeCheckItems.asStateFlow()

    private val _enableHtmlStatusRender = MutableStateFlow(
        prefs.getBoolean("enable_html_status_render", true)
    )
    val enableHtmlStatusRender: StateFlow<Boolean> = _enableHtmlStatusRender.asStateFlow()

    private val _autoInjectVariables = MutableStateFlow(
        prefs.getBoolean("auto_inject_variables", true)
    )
    val autoInjectVariables: StateFlow<Boolean> = _autoInjectVariables.asStateFlow()

    private val _autoSummaryConfig = MutableStateFlow(loadAutoSummaryConfig())
    val autoSummaryConfig: StateFlow<AutoSummaryConfig> = _autoSummaryConfig.asStateFlow()

    private val _isAutoSummarizing = MutableStateFlow(false)
    val isAutoSummarizing: StateFlow<Boolean> = _isAutoSummarizing.asStateFlow()

    private val _lastSummaryStatus = MutableStateFlow<String?>(null)
    val lastSummaryStatus: StateFlow<String?> = _lastSummaryStatus.asStateFlow()

    private var activeGenerationJob: Job? = null
    private var activeSummaryJob: Job? = null
    private val lastSummarizedCountBySession = mutableMapOf<String, Int>()

    init {
        val db = TavernDatabase.getInstance(application)
        repository = TavernRepository(db.tavernDao())

        characters = repository.characters.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        worldInfoEntries = repository.worldInfoEntries.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        presets = repository.presets.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SeedData.starterPresets
        )

        personas = repository.personas.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SeedData.starterPersonas
        )

        apiProfiles = repository.apiProfiles.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        regexRules = repository.regexRules.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        variables = repository.variables.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        quickActions = repository.quickActions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        sessionsForActiveCharacter = _activeCharacterId.flatMapLatest { charId ->
            repository.observeSessions(charId)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        messages = _activeSessionId.flatMapLatest { sessionId ->
            repository.observeMessagesForSession(sessionId)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        viewModelScope.launch {
            repository.ensureSeedDataLoaded()
            upgradeLegacyTinyTokenDefaultsIfNeeded()
            syncActiveCharacterAndSession()
            runRuntimeEnvironmentCheck()
        }
    }

    val activeCharacter: StateFlow<CharacterCardEntity?> by lazy {
        combine(characters, _activeCharacterId) { list, id ->
            if (list.isEmpty()) null else (list.find { it.id == id } ?: list.first())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    }

    val activeSession: StateFlow<ChatSessionEntity?> by lazy {
        combine(sessionsForActiveCharacter, _activeSessionId) { list, id ->
            list.find { it.id == id } ?: list.firstOrNull()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    }

    val activePreset: StateFlow<PromptPresetEntity> by lazy {
        presets.combine(_activeCharacterId) { list, _ ->
            list.find { it.isActive } ?: list.firstOrNull() ?: SeedData.starterPresets.first()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SeedData.starterPresets.first()
        )
    }

    val activePersona: StateFlow<UserPersona> by lazy {
        combine(personas, _activePersonaId) { list, id ->
            list.find { it.id == id } ?: list.firstOrNull() ?: SeedData.starterPersonas.first()
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SeedData.starterPersonas.first()
        )
    }

    private suspend fun syncActiveCharacterAndSession() {
        val allChars = characters.value
        val targetChar = allChars.find { it.id == _activeCharacterId.value } ?: allChars.firstOrNull()
        if (targetChar == null) {
            _activeCharacterId.value = ""
            _activeSessionId.value = ""
            return
        }
        if (_activeCharacterId.value != targetChar.id) {
            _activeCharacterId.value = targetChar.id
            prefs.edit().putString("active_char_id", targetChar.id).apply()
        }
        syncActiveSessionForCharacter(targetChar)
    }

    /**
     * One-time upgrade for existing installations where the built-in starter preset
     * still has the legacy tiny 650/600 token response limit that truncated long/thinking replies.
     */
    private suspend fun upgradeLegacyTinyTokenDefaultsIfNeeded() {
        if (prefs.getBoolean("migrated_max_tokens_v2", false)) return
        val all = repository.getAllPresetsOnce()
        val starter = all.find { it.id == "preset_vn_immersive" }
        if (starter != null && (starter.maxResponseTokens == 650 || starter.maxResponseTokens == 600)) {
            repository.upsertPreset(
                starter.copy(
                    maxResponseTokens = 4096,
                    maxContextTokens = starter.maxContextTokens.coerceAtLeast(16384)
                )
            )
        }
        prefs.edit().putBoolean("migrated_max_tokens_v2", true).apply()
    }

    private suspend fun syncActiveSessionForCharacter(character: CharacterCardEntity) {
        val sessions = repository.getSessionsOnce(character.id)
        val savedSessionId = prefs.getString("active_session_${character.id}", null)
        val resolved = sessions.find { it.id == savedSessionId }
            ?: sessions.firstOrNull()
            ?: repository.ensureSessionForCharacter(
                character = character,
                userName = activePersona.value.name
            )
        _activeSessionId.value = resolved.id
        prefs.edit().putString("active_session_${character.id}", resolved.id).apply()
    }

    fun updateStageThemeColors(bgHex: String, cardHex: String) {
        _stageBgHex.value = bgHex
        _stageCardHex.value = cardHex
        prefs.edit()
            .putString("stage_bg_hex", bgHex)
            .putString("stage_card_hex", cardHex)
            .apply()
    }

    fun adjustDialogueFontSize(delta: Float) {
        val updated = (_dialogueFontSizeSp.value + delta).coerceIn(13f, 20f)
        _dialogueFontSizeSp.value = updated
        prefs.edit().putFloat("dialogue_font_size_sp", updated).apply()
    }

    fun toggleDockCollapsed() {
        val next = !_isDockCollapsed.value
        _isDockCollapsed.value = next
        prefs.edit().putBoolean("dock_collapsed", next).apply()
    }

    /**
     * Verifies that all built-in SillyTavern runtime subsystems (Room DB v2, PNG V2 tEXt Codec,
     * World Info Keyword Engine, CoT Parser, and HTTP/Local Inference Runtime) are healthy.
     */
    fun runRuntimeEnvironmentCheck() {
        viewModelScope.launch {
            val results = mutableListOf<RuntimeCheckItem>()
            try {
                val charCount = characters.value.size
                val wiCount = worldInfoEntries.value.size
                val presetCount = presets.value.size
                val personaCount = personas.value.size
                val profileCount = apiProfiles.value.size
                val regexCount = regexRules.value.size
                val varCount = variables.value.size
                val quickCount = quickActions.value.size
                results.add(
                    RuntimeCheckItem(
                        name = "SQLite Room v4 本地持久化内核",
                        detail = "运行正常 · $charCount 角色 / $wiCount 世界书 / $presetCount 预设 / $regexCount 正则 / $varCount 变量 / $quickCount 快捷 / $profileCount API方案",
                        passed = presetCount > 0 && personaCount > 0
                    )
                )

                val probeChar = activeCharacter.value ?: CharacterCardEntity(
                    id = "selftest_probe",
                    name = "CodecProbe",
                    subtitle = "",
                    avatarResName = "",
                    description = "probe",
                    personality = "",
                    scenario = "",
                    firstMessage = "hi"
                )
                val samplePng = generateSolidColorCardPng(probeChar)
                val encodedPng = TavernCardCodec.embedCharacterIntoPng(samplePng, probeChar, emptyList())
                val decoded = TavernCardCodec.parsePngCharacterCard(encodedPng, null)
                val codecOk = decoded.character.name == probeChar.name
                results.add(
                    RuntimeCheckItem(
                        name = "Tavern V2 PNG 编解码器 & 整库 JSON 备份",
                        detail = if (codecOk) "自检通过 · 支持无损读写 PNG 角色卡与整库快照导入导出" else "编解码校验异常",
                        passed = codecOk
                    )
                )

                val assembled = buildLiveAssembledPreview()
                val cotTest = ReasoningTextParser.parse("<think>test</think>hello")
                val cotOk = cotTest.thinkingText == "test" && cotTest.visibleDialogue == "hello"
                results.add(
                    RuntimeCheckItem(
                        name = "World Info 扫描、宏替换 & CoT 思考链解析器",
                        detail = if (assembled != null) {
                            "运行正常 · 当前组装 ${assembled.turns.size} 积木 (~${assembled.estimatedTokens} Tokens) · 思考链折叠 ${if (cotOk) "就绪" else "异常"}"
                        } else {
                            "引擎就绪 · 尚未导入角色卡 · 思考链折叠 ${if (cotOk) "就绪" else "异常"}"
                        },
                        passed = cotOk
                    )
                )

                val cfg = _apiConfig.value
                results.add(
                    RuntimeCheckItem(
                        name = "AI 接口网关 (${cfg.engineMode.badge})",
                        detail = if (cfg.engineMode == AiEngineMode.LOCAL_VN_DIRECTOR) {
                            "离线本地测试模式已启用（无网演示用）"
                        } else {
                            val modelStatus = if (cfg.customModel.isBlank()) "未选择模型" else cfg.customModel
                            "已导入 ${cfg.availableCustomModels.size} 个上游模型 · 当前：$modelStatus · 思考协议：${cfg.reasoningFormat.label}"
                        },
                        passed = true
                    )
                )
            } catch (e: Exception) {
                results.add(
                    RuntimeCheckItem(
                        name = "运行时自检异常",
                        detail = e.localizedMessage ?: "未知错误",
                        passed = false
                    )
                )
            }
            _runtimeCheckItems.value = results
        }
    }

    fun showToast(message: String) {
        _statusToast.value = message
    }

    fun clearToast() {
        _statusToast.value = null
    }

    fun clearApiFetchError() {
        _apiFetchError.value = null
    }

    fun clearError() {
        if (_generationState.value is GenerationUiState.Error) {
            _generationState.value = GenerationUiState.Idle
        }
    }

    fun setStageViewMode(mode: StageViewMode) {
        _stageViewMode.value = mode
    }

    fun openSheet(sheet: ActiveControlSheet?) {
        _activeSheet.value = sheet
    }

    fun selectCharacter(characterId: String) {
        activeGenerationJob?.cancel()
        _generationState.value = GenerationUiState.Idle
        _activeCharacterId.value = characterId
        prefs.edit().putString("active_char_id", characterId).apply()
        viewModelScope.launch {
            val char = characters.value.find { it.id == characterId }
            if (char != null) {
                syncActiveSessionForCharacter(char)
            } else {
                _activeSessionId.value = ""
            }
        }
    }

    // Multi-Session Save Management
    fun selectSession(sessionId: String) {
        activeGenerationJob?.cancel()
        _generationState.value = GenerationUiState.Idle
        _activeSessionId.value = sessionId
        prefs.edit().putString("active_session_${_activeCharacterId.value}", sessionId).apply()
        showToast("已切换至该存档分支")
    }

    fun createNewSession(title: String = "") {
        val char = activeCharacter.value ?: run {
            showToast("请先导入或新建角色卡")
            return
        }
        activeGenerationJob?.cancel()
        _generationState.value = GenerationUiState.Idle
        viewModelScope.launch {
            val existingCount = sessionsForActiveCharacter.value.size
            val finalTitle = title.ifBlank { "剧情存档 #${existingCount + 1}" }
            val created = repository.createNewSession(char, activePersona.value.name, finalTitle, 0)
            _activeSessionId.value = created.id
            prefs.edit().putString("active_session_${char.id}", created.id).apply()
            showToast("已新建存档：${created.title}")
        }
    }

    fun forkCurrentSession(customTitle: String = "") {
        val char = activeCharacter.value ?: run {
            showToast("请先导入或新建角色卡")
            return
        }
        activeGenerationJob?.cancel()
        _generationState.value = GenerationUiState.Idle
        viewModelScope.launch {
            val currentSessionId = _activeSessionId.value
            val currentTitle = activeSession.value?.title ?: "主线"
            val forkTitle = customTitle.ifBlank { "${currentTitle}·分叉" }
            val forked = repository.forkSession(currentSessionId, char, forkTitle)
            _activeSessionId.value = forked.id
            prefs.edit().putString("active_session_${char.id}", forked.id).apply()
            showToast("已从当前节点分叉存档：${forked.title}")
        }
    }

    fun renameSession(sessionId: String, newTitle: String) {
        viewModelScope.launch {
            repository.renameSession(sessionId, newTitle)
            showToast("已重命名存档")
        }
    }

    fun deleteSession(sessionId: String) {
        val currentList = sessionsForActiveCharacter.value
        if (currentList.size <= 1) {
            showToast("每个角色至少需要保留一个存档")
            return
        }
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            val fallback = currentList.firstOrNull { it.id != sessionId }
            if (fallback != null && _activeSessionId.value == sessionId) {
                _activeSessionId.value = fallback.id
                prefs.edit().putString("active_session_${_activeCharacterId.value}", fallback.id).apply()
            }
            showToast("已删除该存档")
        }
    }

    // Persona Management (Persisted in Room)
    fun selectPersona(personaId: String) {
        _activePersonaId.value = personaId
        prefs.edit().putString("active_persona_id", personaId).apply()
        showToast("已切换玩家人设")
    }

    fun savePersona(persona: UserPersona) {
        viewModelScope.launch {
            repository.upsertPersona(persona)
            selectPersona(persona.id)
            showToast("已永久保存玩家人设：${persona.name}")
        }
    }

    fun deletePersona(personaId: String) {
        if (personas.value.size <= 1) {
            showToast("至少需要保留一个玩家人设")
            return
        }
        viewModelScope.launch {
            repository.deletePersona(personaId)
            if (_activePersonaId.value == personaId) {
                personas.value.firstOrNull { it.id != personaId }?.let { selectPersona(it.id) }
            }
            showToast("已删除玩家人设")
        }
    }

    // Multi-API Profiles Management (Persisted in Room)
    fun saveCurrentAsApiProfile(profileName: String, overwriteId: String? = null) {
        val cfg = _apiConfig.value
        val cleanName = profileName.trim().ifBlank {
            cfg.customModel.take(18).ifBlank { "自定义 API 方案" }
        }
        val profileId = overwriteId ?: "profile_${System.currentTimeMillis()}"
        viewModelScope.launch {
            val entity = ApiProfileEntity(
                id = profileId,
                name = cleanName,
                engineMode = cfg.engineMode.name,
                baseUrl = cfg.customBaseUrl.trim(),
                apiKey = cfg.customApiKey.trim(),
                model = cfg.customModel.trim(),
                availableModelsJson = ApiProfileEntity.encodeModels(cfg.availableCustomModels),
                streamEnabled = cfg.streamEnabled,
                reasoningEffort = cfg.reasoningEffort,
                reasoningFormat = cfg.reasoningFormat.name,
                reasoningLevelsCsv = cfg.reasoningLevelsCsv,
                updatedAt = System.currentTimeMillis()
            )
            repository.upsertApiProfile(entity)
            updateApiConfig(cfg.copy(activeProfileId = profileId))
            showToast("已保存 API 方案：$cleanName")
        }
    }

    fun selectApiProfile(profile: ApiProfileEntity) {
        val mergedModels = (profile.availableModels + listOf(profile.model))
            .filter { it.isNotBlank() }
            .distinct()
        updateApiConfig(
            ApiConnectionConfig(
                engineMode = profile.engineModeEnum,
                customBaseUrl = profile.baseUrl,
                customApiKey = profile.apiKey,
                customModel = profile.model,
                availableCustomModels = mergedModels,
                streamEnabled = profile.streamEnabled,
                reasoningEffort = profile.reasoningEffort,
                reasoningFormat = profile.reasoningFormatEnum,
                reasoningLevelsCsv = profile.reasoningLevelsCsv,
                activeProfileId = profile.id
            )
        )
        _apiFetchError.value = null
        showToast("已切换 API 方案：${profile.name}")
    }

    fun deleteApiProfile(profileId: String) {
        viewModelScope.launch {
            repository.deleteApiProfile(profileId)
            if (_apiConfig.value.activeProfileId == profileId) {
                updateApiConfig(_apiConfig.value.copy(activeProfileId = null))
            }
            showToast("已删除 API 方案")
        }
    }

    fun selectCustomModel(modelId: String) {
        val clean = modelId.trim()
        if (clean.isEmpty()) return
        val cfg = _apiConfig.value
        updateApiConfig(
            cfg.copy(
                engineMode = AiEngineMode.CUSTOM_OPENAI,
                customModel = clean
            )
        )
    }

    fun setReasoningEffort(effort: String) {
        val clean = effort.trim().ifBlank { "off" }
        updateApiConfig(_apiConfig.value.copy(reasoningEffort = clean))
    }

    fun buildLiveAssembledPreview(): AssembledPromptResult? {
        val char = activeCharacter.value ?: return null
        return PromptAssembler.assemble(
            character = char,
            persona = activePersona.value,
            preset = activePreset.value,
            allWorldInfo = worldInfoEntries.value,
            chatHistory = messages.value,
            sessionId = _activeSessionId.value,
            regexRules = regexRules.value,
            variables = variables.value,
            autoInjectVariables = _autoInjectVariables.value
        )
    }

    fun stopGeneration() {
        activeGenerationJob?.cancel()
        _generationState.value = GenerationUiState.Idle
    }

    fun sendUserMessage(rawInput: String) {
        val text = rawInput.trim()
        if (text.isEmpty()) return
        val char = activeCharacter.value ?: run {
            showToast("请先导入或新建一张角色卡后再发送消息")
            return
        }
        val persona = activePersona.value
        val sessionId = _activeSessionId.value.ifBlank { TavernRepository.defaultSessionId(char.id) }

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            if (_activeSessionId.value.isBlank()) {
                syncActiveSessionForCharacter(char)
            }
            val effectiveSessionId = _activeSessionId.value.ifBlank { sessionId }
            val userMutations = TavernVariableMacroEngine.extractMutations(text)
            if (userMutations.isNotEmpty()) {
                applyVariableMutationsInternal(userMutations, char.id, effectiveSessionId)
            }
            val userMsg = ChatMessageEntity(
                id = "msg_u_${System.currentTimeMillis()}",
                characterId = char.id,
                sessionId = effectiveSessionId,
                isUser = true,
                speakerName = persona.name,
                swipesJson = ChatMessageEntity.encodeSwipes(listOf(text)),
                activeSwipeIndex = 0,
                timestamp = System.currentTimeMillis()
            )
            repository.upsertMessage(userMsg)
            generateAiReplyInternal(appendAsSwipeToMessage = null)
        }
    }

    fun swipeMessage(message: ChatMessageEntity, delta: Int) {
        val currentSwipes = message.swipes
        val targetIndex = message.activeSwipeIndex + delta
        if (targetIndex in currentSwipes.indices) {
            viewModelScope.launch {
                repository.upsertMessage(message.copy(activeSwipeIndex = targetIndex))
            }
        } else if (delta > 0 && !message.isUser) {
            activeGenerationJob?.cancel()
            activeGenerationJob = viewModelScope.launch {
                generateAiReplyInternal(appendAsSwipeToMessage = message)
            }
        }
    }

    fun regenerateLatestReply() {
        val history = messages.value
        val lastMsg = history.lastOrNull()
        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            if (lastMsg != null && !lastMsg.isUser) {
                generateAiReplyInternal(appendAsSwipeToMessage = lastMsg)
            } else {
                generateAiReplyInternal(appendAsSwipeToMessage = null)
            }
        }
    }

    /**
     * AI Continue (续写): seamlessly continues the latest assistant message (appending onto its active swipe)
     * or starts a continuation reply if the latest turn is from the user.
     */
    fun continueLatestReply() {
        val char = activeCharacter.value ?: run {
            showToast("请先导入或新建角色卡")
            return
        }
        val persona = activePersona.value
        val preset = activePreset.value
        val sessionId = _activeSessionId.value

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            val fullHistory = repository.getMessagesForSessionOnce(sessionId)
            val targetMsg = fullHistory.lastOrNull()

            if (targetMsg == null || targetMsg.isUser) {
                generateAiReplyInternal(appendAsSwipeToMessage = null)
                return@launch
            }

            val existingRaw = targetMsg.currentText
            val existingClean = ReasoningTextParser.stripThinkingBlocks(existingRaw)
            val assembled = PromptAssembler.assemble(
                character = char,
                persona = persona,
                preset = preset,
                allWorldInfo = worldInfoEntries.value,
                chatHistory = fullHistory,
                extraInstruction = "Continue seamlessly right from the end of ${char.name}'s last message without repeating previous sentences. Output ONLY the new continuation text (combining *actions* and \"dialogue\").",
                sessionId = sessionId,
                regexRules = regexRules.value,
                variables = variables.value,
                autoInjectVariables = _autoInjectVariables.value
            )
            val triggeredTitles = assembled.triggeredWorldInfo.map { it.title }

            _generationState.value = GenerationUiState.Streaming(
                partialText = "$existingRaw\n\n…正在续写…",
                speakerName = "${char.name} (续写中)",
                triggeredWorldInfo = triggeredTitles,
                isContinuing = true
            )

            var appendedChunk = ""
            var finishReasonNotice: String? = null
            try {
                aiService.streamCompletion(
                    assembled = assembled,
                    character = char,
                    persona = persona,
                    preset = preset,
                    apiConfig = _apiConfig.value,
                    isImpersonate = false,
                    isContinue = true,
                    onFinishReason = { reason -> finishReasonNotice = reason }
                ).collect { accumulated ->
                    appendedChunk = accumulated
                    val cleanChunk = ReasoningTextParser.stripThinkingBlocks(accumulated)
                    val previewText = if (cleanChunk.isNotBlank()) {
                        mergeContinuationText(existingRaw, cleanChunk)
                    } else {
                        // Still thinking during continue
                        "$existingRaw\n\n$accumulated"
                    }
                    _generationState.value = GenerationUiState.Streaming(
                        partialText = previewText,
                        speakerName = "${char.name} (续写中)",
                        triggeredWorldInfo = triggeredTitles,
                        isContinuing = true
                    )
                }

                val cleanNewPart = ReasoningTextParser.stripThinkingBlocks(appendedChunk).trim()
                if (cleanNewPart.isNotEmpty()) {
                    val merged = mergeContinuationText(existingRaw, cleanNewPart)
                    val mutableSwipes = targetMsg.swipes.toMutableList()
                    val idx = targetMsg.activeSwipeIndex.coerceIn(0, (mutableSwipes.size - 1).coerceAtLeast(0))
                    if (mutableSwipes.isEmpty()) mutableSwipes.add(merged) else mutableSwipes[idx] = merged
                    repository.upsertMessage(
                        targetMsg.copy(
                            swipesJson = ChatMessageEntity.encodeSwipes(mutableSwipes),
                            triggeredWorldInfoCsv = (targetMsg.triggeredWorldInfoTitles + triggeredTitles)
                                .distinct()
                                .joinToString("|")
                        )
                    )
                    _generationState.value = GenerationUiState.Idle
                    showToast(buildFinishToastMessage("续写完成，已接续至当前台词", finishReasonNotice) ?: "续写完成，已接续至当前台词")
                } else {
                    _generationState.value = GenerationUiState.Error("【续写结果为空】模型未返回新的续写内容，请点击重试。")
                }
            } catch (e: CancellationException) {
                val partialClean = ReasoningTextParser.stripThinkingBlocks(appendedChunk).trim()
                if (partialClean.isNotEmpty()) {
                    withContext(NonCancellable) {
                        val merged = mergeContinuationText(existingRaw, partialClean)
                        val mutableSwipes = targetMsg.swipes.toMutableList()
                        val idx = targetMsg.activeSwipeIndex.coerceIn(0, (mutableSwipes.size - 1).coerceAtLeast(0))
                        if (mutableSwipes.isEmpty()) mutableSwipes.add(merged) else mutableSwipes[idx] = merged
                        repository.upsertMessage(
                            targetMsg.copy(swipesJson = ChatMessageEntity.encodeSwipes(mutableSwipes))
                        )
                    }
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Continue failed", e)
                _generationState.value = GenerationUiState.Error(
                    UpstreamErrorTranslator.formatException(e, "AI 续写")
                )
            }
        }
    }

    private fun mergeContinuationText(baseText: String, addition: String): String {
        val cleanBase = baseText.trimEnd()
        val cleanAdd = addition.trimStart()
        if (cleanBase.isEmpty()) return cleanAdd
        if (cleanAdd.isEmpty()) return cleanBase
        val lastChar = cleanBase.last()
        val needsParagraph = lastChar in listOf('。', '！', '？', '”', '"', '*', '.', '!', '?')
        return if (needsParagraph) "$cleanBase\n\n$cleanAdd" else "$cleanBase$cleanAdd"
    }

    fun impersonateUserDraft(onDraftGenerated: (String) -> Unit) {
        val char = activeCharacter.value ?: run {
            showToast("请先导入或新建角色卡")
            return
        }
        val persona = activePersona.value
        val preset = activePreset.value
        val history = messages.value

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            _generationState.value = GenerationUiState.Streaming(
                partialText = "正在为 ${persona.name} 构思台词与行动…",
                speakerName = persona.name,
                triggeredWorldInfo = emptyList()
            )
            try {
                val assembled = PromptAssembler.assemble(
                    character = char,
                    persona = persona,
                    preset = preset,
                    allWorldInfo = worldInfoEntries.value,
                    chatHistory = history,
                    extraInstruction = "Now write ONLY ${persona.name}'s next short, natural response (1-2 sentences, combining *action* and \"spoken dialogue\") to ${char.name}. Do NOT speak as ${char.name}.",
                    sessionId = _activeSessionId.value,
                    regexRules = regexRules.value,
                    variables = variables.value,
                    autoInjectVariables = _autoInjectVariables.value
                )
                var latestDraft = ""
                aiService.streamCompletion(
                    assembled = assembled,
                    character = char,
                    persona = persona,
                    preset = preset,
                    apiConfig = _apiConfig.value,
                    isImpersonate = true
                ).collect { partial ->
                    latestDraft = partial
                    _generationState.value = GenerationUiState.Streaming(
                        partialText = partial,
                        speakerName = "${persona.name} (代写预览)",
                        triggeredWorldInfo = assembled.triggeredWorldInfo.map { it.title }
                    )
                }
                _generationState.value = GenerationUiState.Idle
                val cleanDraft = ReasoningTextParser.stripThinkingBlocks(latestDraft).trim()
                if (cleanDraft.isNotBlank()) {
                    onDraftGenerated(cleanDraft)
                    showToast("已生成玩家代写台词，可直接发送或修改")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Impersonate failed", e)
                _generationState.value = GenerationUiState.Error(
                    UpstreamErrorTranslator.formatException(e, "玩家代写")
                )
            }
        }
    }

    private suspend fun generateAiReplyInternal(appendAsSwipeToMessage: ChatMessageEntity?) {
        val char = activeCharacter.value ?: return
        val persona = activePersona.value
        val preset = activePreset.value
        val sessionId = _activeSessionId.value
        val fullHistory = repository.getMessagesForSessionOnce(sessionId)

        val contextHistory = if (appendAsSwipeToMessage != null) {
            val idx = fullHistory.indexOfFirst { it.id == appendAsSwipeToMessage.id }
            if (idx >= 0) fullHistory.subList(0, idx) else fullHistory
        } else {
            fullHistory
        }

        val assembled = PromptAssembler.assemble(
            character = char,
            persona = persona,
            preset = preset,
            allWorldInfo = worldInfoEntries.value,
            chatHistory = contextHistory,
            sessionId = sessionId,
            regexRules = regexRules.value,
            variables = variables.value,
            autoInjectVariables = _autoInjectVariables.value
        )
        val triggeredTitles = assembled.triggeredWorldInfo.map { it.title }

        _generationState.value = GenerationUiState.Streaming(
            partialText = "…",
            speakerName = char.name,
            triggeredWorldInfo = triggeredTitles
        )

        var finalReply = ""
        var finishReasonNotice: String? = null
        try {
            aiService.streamCompletion(
                assembled = assembled,
                character = char,
                persona = persona,
                preset = preset,
                apiConfig = _apiConfig.value,
                isImpersonate = false,
                onFinishReason = { reason -> finishReasonNotice = reason }
            ).collect { accumulated ->
                finalReply = accumulated
                _generationState.value = GenerationUiState.Streaming(
                    partialText = accumulated,
                    speakerName = char.name,
                    triggeredWorldInfo = triggeredTitles
                )
            }

            val cleanedReply = finalReply.trim()
            if (cleanedReply.isNotEmpty()) {
                persistGeneratedReply(
                    cleanedReply = cleanedReply,
                    appendAsSwipeToMessage = appendAsSwipeToMessage,
                    char = char,
                    sessionId = sessionId,
                    triggeredTitles = triggeredTitles
                )
                // Parse and persist any inline variable updates emitted by the reply
                val replyMutations = TavernVariableMacroEngine.extractMutations(
                    ReasoningTextParser.stripThinkingBlocks(cleanedReply)
                )
                if (replyMutations.isNotEmpty()) {
                    applyVariableMutationsInternal(replyMutations, char.id, sessionId)
                }
                _generationState.value = GenerationUiState.Idle
                val toastMsg = buildFinishToastMessage(defaultMsg = null, finishReason = finishReasonNotice)
                if (toastMsg != null) {
                    showToast(toastMsg)
                }
                maybeTriggerAutoSummary(char, sessionId)
            } else {
                _generationState.value = GenerationUiState.Error("【空响应】模型返回了空白内容，请点击重试或检查上游模型状态。")
            }
        } catch (e: CancellationException) {
            val partial = finalReply.trim()
            if (partial.isNotEmpty() && partial != "…") {
                withContext(NonCancellable) {
                    persistGeneratedReply(
                        cleanedReply = partial,
                        appendAsSwipeToMessage = appendAsSwipeToMessage,
                        char = char,
                        sessionId = sessionId,
                        triggeredTitles = triggeredTitles
                    )
                }
                showToast("已停止生成并保留当前已输出内容")
            }
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI generation failed", e)
            _generationState.value = GenerationUiState.Error(
                UpstreamErrorTranslator.formatException(e, "对话生成")
            )
        }
    }

    private suspend fun persistGeneratedReply(
        cleanedReply: String,
        appendAsSwipeToMessage: ChatMessageEntity?,
        char: CharacterCardEntity,
        sessionId: String,
        triggeredTitles: List<String>
    ) {
        if (appendAsSwipeToMessage != null) {
            val updatedSwipes = appendAsSwipeToMessage.swipes + cleanedReply
            repository.upsertMessage(
                appendAsSwipeToMessage.copy(
                    swipesJson = ChatMessageEntity.encodeSwipes(updatedSwipes),
                    activeSwipeIndex = updatedSwipes.size - 1,
                    triggeredWorldInfoCsv = triggeredTitles.joinToString("|")
                )
            )
        } else {
            repository.upsertMessage(
                ChatMessageEntity(
                    id = "msg_ai_${System.currentTimeMillis()}",
                    characterId = char.id,
                    sessionId = sessionId,
                    isUser = false,
                    speakerName = char.name,
                    swipesJson = ChatMessageEntity.encodeSwipes(listOf(cleanedReply)),
                    activeSwipeIndex = 0,
                    triggeredWorldInfoCsv = triggeredTitles.joinToString("|"),
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    private fun buildFinishToastMessage(defaultMsg: String?, finishReason: String?): String? {
        return when (finishReason?.trim()?.lowercase()) {
            "length", "max_tokens" -> "输出已达单次 Token 上限，可点「续写」继续或在「预设」中调高/设为不限制"
            "stream_interrupted" -> "流式连接中途断开，已保留已生成内容，可点击「续写」补全"
            "content_filter", "safety" -> "上游安全策略提前中止了输出，已保留当前已生成内容"
            else -> defaultMsg
        }
    }

    fun editMessageContent(message: ChatMessageEntity, newText: String) {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val mutableSwipes = message.swipes.toMutableList()
            val idx = message.activeSwipeIndex.coerceIn(0, (mutableSwipes.size - 1).coerceAtLeast(0))
            if (mutableSwipes.isEmpty()) {
                mutableSwipes.add(trimmed)
            } else {
                mutableSwipes[idx] = trimmed
            }
            repository.upsertMessage(
                message.copy(swipesJson = ChatMessageEntity.encodeSwipes(mutableSwipes))
            )
            showToast("已保存台词修改")
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(messageId)
            showToast("已删除该条消息")
        }
    }

    fun resetChatAndSelectGreeting(greetingIndex: Int = 0) {
        val char = activeCharacter.value ?: return
        viewModelScope.launch {
            repository.resetSessionWithGreeting(
                sessionId = _activeSessionId.value,
                character = char,
                userName = activePersona.value.name,
                greetingIndex = greetingIndex
            )
            showToast("已重置当前存档开场白")
        }
    }

    fun saveCharacter(character: CharacterCardEntity) {
        viewModelScope.launch {
            val session = repository.upsertCharacter(character, activePersona.value.name)
            _activeCharacterId.value = character.id
            _activeSessionId.value = session.id
            prefs.edit()
                .putString("active_char_id", character.id)
                .putString("active_session_${character.id}", session.id)
                .apply()
            showToast("已保存角色卡：${character.name}")
        }
    }

    fun deleteCharacter(characterId: String) {
        viewModelScope.launch {
            repository.deleteCharacter(characterId)
            val remaining = characters.value.filter { it.id != characterId }
            val next = remaining.firstOrNull()
            if (next != null) {
                selectCharacter(next.id)
            } else {
                _activeCharacterId.value = ""
                _activeSessionId.value = ""
                prefs.edit().remove("active_char_id").apply()
            }
            showToast("已删除角色卡")
        }
    }

    fun importCharacterFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalArgumentException("无法读取所选文件")

                val isPng = bytes.size > 8 &&
                    bytes[0] == 0x89.toByte() &&
                    bytes[1] == 0x50.toByte() &&
                    bytes[2] == 0x4E.toByte() &&
                    bytes[3] == 0x47.toByte()

                val result = if (isPng) {
                    val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
                    val destFile = File(avatarsDir, "avatar_${System.currentTimeMillis()}.png")
                    destFile.writeBytes(bytes)
                    TavernCardCodec.parsePngCharacterCard(bytes, destFile.absolutePath)
                } else {
                    val jsonStr = String(bytes, Charsets.UTF_8)
                    TavernCardCodec.parseCharacterCardJson(jsonStr, null)
                }

                repository.upsertCharacter(result.character, activePersona.value.name)
                if (result.embeddedWorldInfo.isNotEmpty()) {
                    repository.upsertWorldInfoList(result.embeddedWorldInfo)
                }
                selectCharacter(result.character.id)
                val wiNotice = if (result.embeddedWorldInfo.isNotEmpty()) {
                    "（含 ${result.embeddedWorldInfo.size} 条专属世界书）"
                } else ""
                showToast("成功导入角色卡：${result.character.name}$wiNotice")
            } catch (e: Exception) {
                Log.e(TAG, "Import character failed", e)
                showToast("导入失败：${e.localizedMessage ?: "文件格式不兼容"}")
            }
        }
    }

    fun exportActiveCharacterPng(context: Context, destUri: Uri) {
        val char = activeCharacter.value ?: run {
            showToast("当前没有可导出的角色卡")
            return
        }
        viewModelScope.launch {
            try {
                val charWi = worldInfoEntries.value.filter {
                    it.characterId == char.id || it.characterId.isNullOrBlank()
                }
                val basePngBytes = generateSolidColorCardPng(char)
                val tavernPngBytes = TavernCardCodec.embedCharacterIntoPng(basePngBytes, char, charWi)
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(tavernPngBytes)
                }
                showToast("已导出纯色 PNG 角色卡（内嵌 V2 设定与世界书）")
            } catch (e: Exception) {
                Log.e(TAG, "Export PNG failed", e)
                showToast("导出 PNG 失败：${e.localizedMessage}")
            }
        }
    }

    fun exportActiveCharacterJson(context: Context, destUri: Uri) {
        val char = activeCharacter.value ?: run {
            showToast("当前没有可导出的角色卡")
            return
        }
        viewModelScope.launch {
            try {
                val charWi = worldInfoEntries.value.filter {
                    it.characterId == char.id || it.characterId.isNullOrBlank()
                }
                val json = TavernCardCodec.exportCharacterCardV2Json(char, charWi)
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                showToast("已导出 V2 角色卡 JSON")
            } catch (e: Exception) {
                Log.e(TAG, "Export JSON failed", e)
                showToast("导出 JSON 失败：${e.localizedMessage}")
            }
        }
    }

    // Full-Database Single-File Backup & Restore
    fun exportFullBackupToUri(context: Context, destUri: Uri, includeApiKeys: Boolean) {
        viewModelScope.launch {
            try {
                val snapshot = repository.exportFullBackupSnapshot()
                val json = FullBackupCodec.exportToJson(snapshot, includeApiKeys = includeApiKeys)
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                val keyNote = if (includeApiKeys) "含 API Key" else "已自动脱敏剔除 API Key"
                showToast("整库备份导出成功（${snapshot.characters.size}角色 / ${snapshot.sessions.size}存档 / $keyNote）")
            } catch (e: Exception) {
                Log.e(TAG, "Export full backup failed", e)
                showToast("导出整库备份失败：${e.localizedMessage}")
            }
        }
    }

    fun importFullBackupFromUri(context: Context, srcUri: Uri, replaceAll: Boolean) {
        viewModelScope.launch {
            try {
                val jsonStr = context.contentResolver.openInputStream(srcUri)?.use {
                    String(it.readBytes(), Charsets.UTF_8)
                } ?: throw IllegalArgumentException("无法读取所选备份文件")
                val snapshot = FullBackupCodec.parseFromJson(jsonStr)
                repository.restoreFullBackupSnapshot(snapshot, replaceAll = replaceAll)
                val firstChar = snapshot.characters.firstOrNull()
                if (firstChar != null) {
                    selectCharacter(firstChar.id)
                } else {
                    syncActiveCharacterAndSession()
                }
                runRuntimeEnvironmentCheck()
                val modeStr = if (replaceAll) "覆盖还原" else "智能合并"
                showToast("整库${modeStr}成功：${snapshot.characters.size}角色、${snapshot.worldInfoEntries.size}世界书、${snapshot.sessions.size}存档")
            } catch (e: Exception) {
                Log.e(TAG, "Import full backup failed", e)
                showToast("恢复备份失败：${e.localizedMessage ?: "备份文件格式异常"}")
            }
        }
    }

    private fun generateSolidColorCardPng(char: CharacterCardEntity): ByteArray {
        val width = 400
        val height = 600
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = try {
            AndroidColor.parseColor(_stageBgHex.value)
        } catch (_: Exception) {
            AndroidColor.rgb(14, 16, 21)
        }
        val accentColor = try {
            AndroidColor.parseColor(char.accentColorHex)
        } catch (_: Exception) {
            AndroidColor.rgb(155, 140, 255)
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 8f
        }
        canvas.drawRect(20f, 20f, (width - 20).toFloat(), (height - 20).toFloat(), borderPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 42f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(char.name.take(12), width / 2f, height / 2f, textPaint)

        val bos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, bos)
        return bos.toByteArray()
    }

    // World Info Management
    fun saveWorldInfoEntry(entry: WorldInfoEntryEntity) {
        viewModelScope.launch {
            repository.upsertWorldInfo(entry)
            showToast("已保存世界书词条：${entry.title}")
        }
    }

    fun toggleWorldInfoEnabled(entry: WorldInfoEntryEntity) {
        viewModelScope.launch {
            repository.upsertWorldInfo(entry.copy(enabled = !entry.enabled))
        }
    }

    fun toggleWorldInfoConstant(entry: WorldInfoEntryEntity) {
        viewModelScope.launch {
            repository.upsertWorldInfo(entry.copy(constant = !entry.constant))
        }
    }

    fun deleteWorldInfoEntry(id: String) {
        viewModelScope.launch {
            repository.deleteWorldInfo(id)
            showToast("已删除世界书词条")
        }
    }

    fun importWorldInfoFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val jsonStr = context.contentResolver.openInputStream(uri)?.use {
                    String(it.readBytes(), Charsets.UTF_8)
                } ?: throw IllegalArgumentException("无法读取文件")
                val imported = TavernCardCodec.parseWorldInfoJson(jsonStr)
                if (imported.isEmpty()) {
                    showToast("未在 JSON 中找到有效的世界书 entries")
                } else {
                    repository.upsertWorldInfoList(imported)
                    showToast("成功导入 ${imported.size} 条世界书设定")
                }
            } catch (e: Exception) {
                showToast("世界书导入失败：${e.localizedMessage}")
            }
        }
    }

    fun exportWorldInfoToUri(context: Context, destUri: Uri) {
        viewModelScope.launch {
            try {
                val json = TavernCardCodec.exportWorldInfoJson(worldInfoEntries.value)
                context.contentResolver.openOutputStream(destUri)?.use {
                    it.write(json.toByteArray(Charsets.UTF_8))
                }
                showToast("已导出世界书 JSON 备份")
            } catch (e: Exception) {
                showToast("导出世界书失败：${e.localizedMessage}")
            }
        }
    }

    // Prompt Presets & Block Ordering
    fun selectPreset(presetId: String) {
        viewModelScope.launch {
            repository.setActivePreset(presetId)
            showToast("已切换预设方案")
        }
    }

    fun updateActivePresetSamplers(
        temperature: Float,
        topP: Float,
        topK: Int,
        maxContextTokens: Int,
        maxResponseTokens: Int,
        repetitionPenalty: Float,
        wiScanDepth: Int
    ) {
        val current = activePreset.value
        viewModelScope.launch {
            repository.upsertPreset(
                current.copy(
                    temperature = temperature,
                    topP = topP,
                    topK = topK,
                    maxContextTokens = maxContextTokens,
                    maxResponseTokens = maxResponseTokens,
                    repetitionPenalty = repetitionPenalty,
                    wiScanDepth = wiScanDepth
                )
            )
        }
    }

    fun updateAuthorsNote(note: String, depth: Int) {
        val current = activePreset.value
        viewModelScope.launch {
            repository.upsertPreset(
                current.copy(
                    authorsNote = note,
                    authorsNoteDepth = depth.coerceIn(0, 12)
                )
            )
            showToast("已更新作者注释与插入深度")
        }
    }

    fun movePromptBlock(index: Int, delta: Int) {
        val current = activePreset.value
        val blocks = current.promptBlocks.toMutableList()
        val target = index + delta
        if (index in blocks.indices && target in blocks.indices) {
            val item = blocks.removeAt(index)
            blocks.add(target, item)
            viewModelScope.launch {
                repository.upsertPreset(
                    current.copy(promptBlocksJson = PromptBlock.listToJson(blocks))
                )
            }
        }
    }

    fun togglePromptBlock(blockId: String) {
        val current = activePreset.value
        val updated = current.promptBlocks.map {
            if (it.id == blockId) it.copy(enabled = !it.enabled) else it
        }
        viewModelScope.launch {
            repository.upsertPreset(
                current.copy(promptBlocksJson = PromptBlock.listToJson(updated))
            )
        }
    }

    fun updatePromptBlockContent(blockId: String, title: String, content: String, role: String) {
        val current = activePreset.value
        val updated = current.promptBlocks.map {
            if (it.id == blockId) it.copy(title = title, content = content, role = role) else it
        }
        viewModelScope.launch {
            repository.upsertPreset(
                current.copy(promptBlocksJson = PromptBlock.listToJson(updated))
            )
            showToast("已更新提示词模块")
        }
    }

    fun addCustomPromptBlock(title: String, content: String, role: String) {
        val current = activePreset.value
        val blocks = current.promptBlocks.toMutableList()
        blocks.add(
            PromptBlock(
                id = "custom_${System.currentTimeMillis()}",
                title = title.ifBlank { "自定义提示词块" },
                type = PromptBlockType.CUSTOM_PROMPT,
                role = role,
                enabled = true,
                content = content,
                isMarker = false
            )
        )
        viewModelScope.launch {
            repository.upsertPreset(
                current.copy(promptBlocksJson = PromptBlock.listToJson(blocks))
            )
            showToast("已添加自定义提示词积木")
        }
    }

    fun deletePromptBlock(blockId: String) {
        val current = activePreset.value
        val updated = current.promptBlocks.filterNot { it.id == blockId }
        if (updated.size == current.promptBlocks.size) return
        viewModelScope.launch {
            repository.upsertPreset(
                current.copy(promptBlocksJson = PromptBlock.listToJson(updated))
            )
            showToast("已删除该提示词积木")
        }
    }

    fun deletePreset(presetId: String) {
        viewModelScope.launch {
            val all = repository.getAllPresetsOnce()
            if (all.size <= 1) {
                showToast("至少需要保留一个预设方案")
                return@launch
            }
            val target = all.find { it.id == presetId } ?: return@launch
            repository.deletePreset(presetId)
            if (target.isActive) {
                val fallback = all.firstOrNull { it.id != presetId }
                if (fallback != null) {
                    repository.setActivePreset(fallback.id)
                }
            }
            showToast("已删除预设：${target.name}")
        }
    }

    fun importPresetFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val jsonStr = context.contentResolver.openInputStream(uri)?.use {
                    String(it.readBytes(), Charsets.UTF_8)
                } ?: throw IllegalArgumentException("无法读取预设文件")

                val fileDisplayName = resolvePresetFileName(context, uri)
                val imported = TavernCardCodec.parsePresetJson(jsonStr, fallbackName = fileDisplayName)

                // Deduplicate against existing presets (same name or identical normalized blocks)
                // so importing the same preset multiple times updates in-place instead of duplicating
                val existingList = repository.getAllPresetsOnce()
                val normalizedName = imported.name.trim().lowercase()
                val duplicates = existingList.filter { existing ->
                    existing.name.trim().lowercase() == normalizedName ||
                        existing.promptBlocksJson == imported.promptBlocksJson
                }

                if (duplicates.isNotEmpty()) {
                    val primary = duplicates.first()
                    val merged = imported.copy(id = primary.id, isActive = true)
                    repository.upsertPreset(merged)
                    // Clean up any redundant duplicate rows previously imported
                    duplicates.drop(1).forEach { extra ->
                        repository.deletePreset(extra.id)
                    }
                    repository.setActivePreset(merged.id)
                    val cleanedExtraCount = duplicates.size - 1
                    val suffix = if (cleanedExtraCount > 0) "（已自动清理 $cleanedExtraCount 个重复项）" else ""
                    showToast("已更新并激活预设：${merged.name}$suffix")
                } else {
                    repository.upsertPreset(imported)
                    repository.setActivePreset(imported.id)
                    showToast("已导入并激活预设：${imported.name}")
                }
            } catch (e: Exception) {
                showToast("预设导入失败：${e.localizedMessage}")
            }
        }
    }

    private fun resolvePresetFileName(context: Context, uri: Uri): String? {
        val rawName = try {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        } ?: uri.lastPathSegment?.substringAfterLast('/')

        return rawName
            ?.trim()
            ?.removeSuffix(".json")
            ?.removeSuffix(".JSON")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
    }

    fun exportActivePresetToUri(context: Context, destUri: Uri) {
        viewModelScope.launch {
            try {
                val json = TavernCardCodec.exportPresetJson(activePreset.value)
                context.contentResolver.openOutputStream(destUri)?.use {
                    it.write(json.toByteArray(Charsets.UTF_8))
                }
                showToast("已导出当前预设 JSON")
            } catch (e: Exception) {
                showToast("导出预设失败：${e.localizedMessage}")
            }
        }
    }

    fun updateApiConfig(newConfig: ApiConnectionConfig) {
        _apiConfig.value = newConfig
        prefs.edit()
            .putString("engine_mode", newConfig.engineMode.name)
            .putString("custom_base_url", newConfig.customBaseUrl)
            .putString("custom_api_key", newConfig.customApiKey)
            .putString("custom_model", newConfig.customModel)
            .putString("available_custom_models_json", ApiProfileEntity.encodeModels(newConfig.availableCustomModels))
            .putBoolean("stream_enabled", newConfig.streamEnabled)
            .putString("reasoning_effort", newConfig.reasoningEffort)
            .putString("reasoning_format", newConfig.reasoningFormat.name)
            .putString("reasoning_levels_csv", newConfig.reasoningLevelsCsv)
            .putString("active_api_profile_id", newConfig.activeProfileId)
            .apply()
        runRuntimeEnvironmentCheck()
    }

    fun fetchModelsFromCustomEndpoint() {
        val cfg = _apiConfig.value
        _isFetchingModels.value = true
        _apiFetchError.value = null
        viewModelScope.launch {
            val res = aiService.fetchCustomModels(cfg.customBaseUrl, cfg.customApiKey)
            _isFetchingModels.value = false
            res.onSuccess { fetched ->
                val models = fetched.models
                val nextLevelsCsv = if (
                    cfg.reasoningFormat == ReasoningParamFormat.AUTO_UPSTREAM &&
                    !fetched.detectedReasoningLevelsCsv.isNullOrBlank()
                ) {
                    fetched.detectedReasoningLevelsCsv
                } else {
                    cfg.reasoningLevelsCsv
                }
                val validLevels = com.example.data.parseReasoningLevelsCsv(nextLevelsCsv)
                val nextEffort = if (validLevels.any { it.equals(cfg.reasoningEffort, ignoreCase = true) }) {
                    cfg.reasoningEffort
                } else {
                    validLevels.first()
                }
                val updated = cfg.copy(
                    engineMode = AiEngineMode.CUSTOM_OPENAI,
                    availableCustomModels = models,
                    customModel = if (cfg.customModel in models) cfg.customModel else models.first(),
                    reasoningLevelsCsv = nextLevelsCsv,
                    reasoningEffort = nextEffort
                )
                updateApiConfig(updated)
                showToast("拉取成功！导入 ${models.size} 个上游可用模型")
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "拉取模型失败"
                _apiFetchError.value = msg
                showToast(msg.lineSequence().firstOrNull() ?: "模型拉取失败")
            }
        }
    }

    private fun loadApiConfig(): ApiConnectionConfig {
        val modeName = prefs.getString("engine_mode", AiEngineMode.CUSTOM_OPENAI.name)
        val mode = try {
            AiEngineMode.valueOf(modeName ?: AiEngineMode.CUSTOM_OPENAI.name)
        } catch (_: Exception) {
            AiEngineMode.CUSTOM_OPENAI
        }
        val formatName = prefs.getString("reasoning_format", ReasoningParamFormat.AUTO_UPSTREAM.name)
        val format = try {
            ReasoningParamFormat.valueOf(formatName ?: ReasoningParamFormat.AUTO_UPSTREAM.name)
        } catch (_: Exception) {
            ReasoningParamFormat.AUTO_UPSTREAM
        }
        val storedModelsJson = prefs.getString("available_custom_models_json", "[]") ?: "[]"
        val storedModels = try {
            val arr = JSONArray(storedModelsJson)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        } catch (_: Exception) {
            emptyList()
        }
        return ApiConnectionConfig(
            engineMode = mode,
            customBaseUrl = prefs.getString("custom_base_url", "") ?: "",
            customApiKey = prefs.getString("custom_api_key", "") ?: "",
            customModel = prefs.getString("custom_model", "") ?: "",
            availableCustomModels = storedModels,
            streamEnabled = prefs.getBoolean("stream_enabled", true),
            reasoningEffort = prefs.getString("reasoning_effort", "off") ?: "off",
            reasoningFormat = format,
            reasoningLevelsCsv = prefs.getString("reasoning_levels_csv", DEFAULT_UPSTREAM_REASONING_LEVELS)
                ?: DEFAULT_UPSTREAM_REASONING_LEVELS,
            activeProfileId = prefs.getString("active_api_profile_id", null)
        )
    }

    // ==================== Tavern Helper Modules (Regex / Variables / Quick Actions / HTML / Auto-Summary) ====================

    fun saveRegexRule(rule: RegexRuleEntity) {
        viewModelScope.launch {
            repository.upsertRegexRule(rule)
            showToast("已保存正则规则：${rule.name}")
        }
    }

    fun toggleRegexRule(rule: RegexRuleEntity) {
        viewModelScope.launch {
            repository.upsertRegexRule(rule.copy(enabled = !rule.enabled))
        }
    }

    fun deleteRegexRule(id: String) {
        viewModelScope.launch {
            repository.deleteRegexRule(id)
            showToast("已删除正则规则")
        }
    }

    fun importRegexJsonFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val jsonStr = context.contentResolver.openInputStream(uri)?.use {
                    String(it.readBytes(), Charsets.UTF_8)
                } ?: throw IllegalArgumentException("无法读取正则 JSON 文件")
                val imported = TavernRegexEngine.importFromSillyTavernJson(
                    jsonString = jsonStr,
                    bindCharacterId = null
                )
                if (imported.isEmpty()) {
                    showToast("未在文件中解析到有效的正则规则")
                } else {
                    repository.upsertRegexRules(imported)
                    showToast("成功导入 ${imported.size} 条酒馆正则规则")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Import regex JSON failed", e)
                showToast("导入正则失败：${e.localizedMessage ?: "JSON 格式错误"}")
            }
        }
    }

    fun exportRegexJsonToUri(context: Context, destUri: Uri) {
        viewModelScope.launch {
            try {
                val json = TavernRegexEngine.exportToSillyTavernJson(regexRules.value)
                context.contentResolver.openOutputStream(destUri)?.use {
                    it.write(json.toByteArray(Charsets.UTF_8))
                }
                showToast("已导出酒馆正则 JSON")
            } catch (e: Exception) {
                showToast("导出正则失败：${e.localizedMessage}")
            }
        }
    }

    fun setVariable(scope: VariableScope, key: String, value: String) {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty()) return
        val resolvedScopeId = when (scope) {
            VariableScope.GLOBAL -> ""
            VariableScope.CHARACTER -> activeCharacter.value?.id.orEmpty()
            VariableScope.SESSION -> _activeSessionId.value
            VariableScope.MESSAGE -> messages.value.lastOrNull()?.id.orEmpty()
        }
        val entity = TavernVariableEntity(
            id = TavernRepository.variableId(scope, resolvedScopeId, cleanKey),
            scope = scope.name,
            scopeId = resolvedScopeId,
            varKey = cleanKey,
            varValue = value,
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.upsertVariable(entity)
            showToast("已保存变量：$cleanKey")
        }
    }

    fun deleteVariable(id: String) {
        viewModelScope.launch {
            repository.deleteVariable(id)
            showToast("已删除变量")
        }
    }

    fun setAutoInjectVariables(enabled: Boolean) {
        _autoInjectVariables.value = enabled
        prefs.edit().putBoolean("auto_inject_variables", enabled).apply()
    }

    private suspend fun applyVariableMutationsInternal(
        mutations: List<VariableMutation>,
        characterId: String,
        sessionId: String
    ) {
        if (mutations.isEmpty()) return
        val existingMap = TavernVariableMacroEngine.buildResolvedMap(
            allVariables = variables.value,
            characterId = characterId,
            sessionId = sessionId,
            stripHiddenMeta = false
        ).toMutableMap()

        val updates = mutableListOf<TavernVariableEntity>()
        val now = System.currentTimeMillis()
        for (m in mutations) {
            val scopeId = when (m.scope) {
                VariableScope.GLOBAL -> ""
                VariableScope.CHARACTER -> characterId
                VariableScope.SESSION -> sessionId
                VariableScope.MESSAGE -> ""
            }
            val nextVal = if (m.isAdditive) {
                TavernVariableMacroEngine.applyAdditiveValue(existingMap[m.key], m.value)
            } else {
                m.value
            }
            existingMap[m.key] = nextVal
            updates.add(
                TavernVariableEntity(
                    id = TavernRepository.variableId(m.scope, scopeId, m.key),
                    scope = m.scope.name,
                    scopeId = scopeId,
                    varKey = m.key,
                    varValue = nextVal,
                    updatedAt = now
                )
            )
        }
        if (updates.isNotEmpty()) {
            repository.upsertVariables(updates)
        }
    }

    fun saveQuickAction(action: QuickActionEntity) {
        viewModelScope.launch {
            repository.upsertQuickAction(action)
            showToast("已保存快捷按钮：${action.label}")
        }
    }

    fun toggleQuickAction(action: QuickActionEntity) {
        viewModelScope.launch {
            repository.upsertQuickAction(action.copy(enabled = !action.enabled))
        }
    }

    fun deleteQuickAction(id: String) {
        viewModelScope.launch {
            repository.deleteQuickAction(id)
            showToast("已删除快捷按钮")
        }
    }

    fun executeQuickAction(action: QuickActionEntity, onInsertToInput: (String) -> Unit) {
        val char = activeCharacter.value
        val persona = activePersona.value
        val resolvedPayload = TavernVariableMacroEngine.resolveMacros(
            raw = action.payload,
            charName = char?.name.orEmpty(),
            userName = persona.name,
            allVariables = variables.value,
            characterId = char?.id,
            sessionId = _activeSessionId.value,
            forPrompt = false
        )

        when (action.actionTypeEnum) {
            QuickActionType.SEND_MESSAGE -> {
                if (resolvedPayload.isNotBlank()) {
                    sendUserMessage(resolvedPayload)
                }
            }
            QuickActionType.INSERT_INPUT -> {
                if (resolvedPayload.isNotBlank()) {
                    onInsertToInput(resolvedPayload)
                }
            }
            QuickActionType.SET_VARIABLE -> {
                val mutations = TavernVariableMacroEngine.parseQuickVariableExpression(resolvedPayload)
                if (mutations.isEmpty()) {
                    showToast("变量表达式格式无效，请使用「变量名=值」或「变量名+=数值」")
                } else {
                    viewModelScope.launch {
                        applyVariableMutationsInternal(
                            mutations = mutations,
                            characterId = char?.id.orEmpty(),
                            sessionId = _activeSessionId.value
                        )
                        showToast("已更新 ${mutations.size} 项变量")
                    }
                }
            }
            QuickActionType.RUN_SUMMARY -> {
                runBackgroundAutoSummary(manualTrigger = true)
            }
        }
    }

    fun setEnableHtmlStatusRender(enabled: Boolean) {
        _enableHtmlStatusRender.value = enabled
        prefs.edit().putBoolean("enable_html_status_render", enabled).apply()
    }

    fun updateAutoSummaryConfig(config: AutoSummaryConfig) {
        _autoSummaryConfig.value = config
        prefs.edit()
            .putBoolean("auto_summary_enabled", config.enabled)
            .putInt("auto_summary_every_n", config.everyNTurns)
            .putString("auto_summary_model", config.summaryModel)
            .putString("auto_summary_target", config.writeTarget.name)
            .putString("auto_summary_prompt", config.summaryPrompt)
            .apply()
    }

    private fun loadAutoSummaryConfig(): AutoSummaryConfig {
        val targetName = prefs.getString("auto_summary_target", SummaryWriteTarget.WORLD_INFO.name)
        val target = try {
            SummaryWriteTarget.valueOf(targetName ?: SummaryWriteTarget.WORLD_INFO.name)
        } catch (_: Exception) {
            SummaryWriteTarget.WORLD_INFO
        }
        return AutoSummaryConfig(
            enabled = prefs.getBoolean("auto_summary_enabled", false),
            everyNTurns = prefs.getInt("auto_summary_every_n", 6).coerceIn(4, 24),
            summaryModel = prefs.getString("auto_summary_model", "") ?: "",
            writeTarget = target,
            summaryPrompt = prefs.getString("auto_summary_prompt", DEFAULT_AUTO_SUMMARY_PROMPT)
                ?.takeIf { it.isNotBlank() } ?: DEFAULT_AUTO_SUMMARY_PROMPT
        )
    }

    private fun maybeTriggerAutoSummary(char: CharacterCardEntity, sessionId: String) {
        val cfg = _autoSummaryConfig.value
        if (!cfg.enabled || _isAutoSummarizing.value) return
        viewModelScope.launch {
            val allMsgs = repository.getMessagesForSessionOnce(sessionId)
            val count = allMsgs.size
            val interval = cfg.everyNTurns.coerceAtLeast(4)
            val lastCount = lastSummarizedCountBySession[sessionId] ?: 0
            if (count >= interval && count - lastCount >= interval) {
                lastSummarizedCountBySession[sessionId] = count
                runBackgroundAutoSummary(manualTrigger = false)
            }
        }
    }

    fun runBackgroundAutoSummary(manualTrigger: Boolean) {
        val char = activeCharacter.value ?: run {
            if (manualTrigger) showToast("请先选择或导入角色卡")
            return
        }
        val sessionId = _activeSessionId.value
        if (sessionId.isBlank()) {
            if (manualTrigger) showToast("当前没有可总结的存档对话")
            return
        }
        if (_isAutoSummarizing.value) {
            if (manualTrigger) showToast("后台剧情总结正在进行中…")
            return
        }

        val summaryCfg = _autoSummaryConfig.value
        val persona = activePersona.value
        val preset = activePreset.value
        val baseApiCfg = _apiConfig.value
        val effectiveApiCfg = if (summaryCfg.summaryModel.isNotBlank() &&
            baseApiCfg.engineMode == AiEngineMode.CUSTOM_OPENAI
        ) {
            baseApiCfg.copy(
                customModel = summaryCfg.summaryModel,
                streamEnabled = false,
                reasoningEffort = "off"
            )
        } else {
            baseApiCfg.copy(streamEnabled = false)
        }

        activeSummaryJob?.cancel()
        activeSummaryJob = viewModelScope.launch {
            _isAutoSummarizing.value = true
            try {
                val history = repository.getMessagesForSessionOnce(sessionId)
                if (history.size < 2) {
                    if (manualTrigger) showToast("当前对话轮次过少，暂无需总结")
                    return@launch
                }

                val transcript = history.takeLast(20).joinToString("\n\n") { msg ->
                    val speaker = if (msg.isUser) persona.name else char.name
                    val noThink = ReasoningTextParser.stripThinkingBlocks(msg.currentText)
                    val noHtml = FrontendBlockParser.stripHtmlWidgets(noThink)
                    "$speaker: ${noHtml.take(600)}"
                }

                val summaryTurns = listOf(
                    AssembledChatTurn(
                        role = "system",
                        label = "后台剧情总结指令",
                        content = summaryCfg.summaryPrompt.ifBlank { DEFAULT_AUTO_SUMMARY_PROMPT }
                    ),
                    AssembledChatTurn(
                        role = "user",
                        label = "待总结对话片段",
                        content = "角色：${char.name}；玩家：${persona.name}\n\n以下是最近对话记录：\n$transcript"
                    )
                )
                val summaryAssembled = AssembledPromptResult(
                    turns = summaryTurns,
                    triggeredWorldInfo = emptyList(),
                    estimatedTokens = (transcript.length * 0.65).toInt().coerceAtLeast(1),
                    fullPlainPrompt = transcript
                )

                var resultText = ""
                aiService.streamCompletion(
                    assembled = summaryAssembled,
                    character = char,
                    persona = persona,
                    preset = preset.copy(maxResponseTokens = 2048, temperature = 0.45f),
                    apiConfig = effectiveApiCfg,
                    isImpersonate = false,
                    isContinue = false
                ).collect { accumulated ->
                    resultText = accumulated
                }

                val cleanSummary = ReasoningTextParser.stripThinkingBlocks(resultText).trim()
                if (cleanSummary.isBlank()) {
                    if (manualTrigger) showToast("总结结果为空，请检查所选模型状态")
                    return@launch
                }

                when (summaryCfg.writeTarget) {
                    SummaryWriteTarget.WORLD_INFO -> {
                        val sessionTitle = activeSession.value?.title ?: "当前存档"
                        val entry = WorldInfoEntryEntity(
                            id = "wi_auto_summary_$sessionId",
                            characterId = char.id,
                            title = "[剧情记忆总结] $sessionTitle",
                            keysCsv = "",
                            secondaryKeysCsv = "",
                            content = "[剧情前情提要]\n$cleanSummary",
                            enabled = true,
                            constant = true,
                            position = WorldInfoPosition.AFTER_CHAR.name,
                            depth = 2,
                            insertionOrder = 950
                        )
                        repository.upsertWorldInfo(entry)
                    }
                    SummaryWriteTarget.AUTHORS_NOTE -> {
                        val updatedNote = "[剧情摘要]\n$cleanSummary"
                        repository.upsertPreset(
                            preset.copy(authorsNote = updatedNote)
                        )
                    }
                }

                lastSummarizedCountBySession[sessionId] = history.size
                val statusMsg = "最近总结成功（共涵盖 ${history.size} 条消息，已${summaryCfg.writeTarget.label}）"
                _lastSummaryStatus.value = statusMsg
                showToast("后台剧情总结完成，已${summaryCfg.writeTarget.label}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Background auto summary failed", e)
                val errLine = UpstreamErrorTranslator.formatException(e, "后台剧情总结")
                    .lineSequence().firstOrNull() ?: "总结请求失败"
                _lastSummaryStatus.value = "上次总结失败：$errLine"
                if (manualTrigger) {
                    showToast(errLine)
                }
            } finally {
                _isAutoSummarizing.value = false
            }
        }
    }
}
