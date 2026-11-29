package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiEngineMode
import com.example.data.ApiConnectionConfig
import com.example.data.ApiProfileEntity
import com.example.data.ReasoningParamFormat
import com.example.data.UserPersona
import com.example.data.formatReasoningLevelLabel
import com.example.data.formatReasoningLevelShort
import com.example.data.parseReasoningLevelsCsv
import com.example.ui.RuntimeCheckItem
import kotlin.math.roundToInt
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DialogueBorderGlow
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.SakuraPink
import com.example.ui.theme.StageDeepNight
import com.example.ui.theme.StageElevatedCard
import com.example.ui.theme.StarlightGold
import com.example.ui.theme.TextPrimarySnow
import com.example.ui.theme.TextSecondaryMist

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiAndPersonaBottomSheet(
    apiConfig: ApiConnectionConfig,
    apiProfiles: List<ApiProfileEntity>,
    isFetchingModels: Boolean,
    apiFetchError: String?,
    personas: List<UserPersona>,
    activePersonaId: String,
    stageBgHex: String,
    runtimeCheckItems: List<RuntimeCheckItem>,
    onUpdateStageColors: (String, String) -> Unit,
    onRunRuntimeSelfCheck: () -> Unit,
    onUpdateApiConfig: (ApiConnectionConfig) -> Unit,
    onSaveApiProfile: (String) -> Unit,
    onSelectApiProfile: (ApiProfileEntity) -> Unit,
    onDeleteApiProfile: (String) -> Unit,
    onFetchCustomModels: () -> Unit,
    onDismissApiFetchError: () -> Unit,
    onSelectPersona: (String) -> Unit,
    onSavePersona: (UserPersona) -> Unit,
    onDeletePersona: (String) -> Unit,
    onExportFullBackup: (includeApiKeys: Boolean) -> Unit,
    onImportFullBackup: (replaceAll: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = API, 1 = Persona, 2 = Runtime & Backup
    var showApiKey by remember { mutableStateOf(false) }

    var baseUrl by remember(apiConfig.customBaseUrl) { mutableStateOf(apiConfig.customBaseUrl) }
    var apiKey by remember(apiConfig.customApiKey) { mutableStateOf(apiConfig.customApiKey) }
    var customModel by remember(apiConfig.customModel) { mutableStateOf(apiConfig.customModel) }
    var reasoningLevelsCsv by remember(apiConfig.reasoningLevelsCsv) { mutableStateOf(apiConfig.reasoningLevelsCsv) }

    var editingPersona by remember { mutableStateOf<UserPersona?>(null) }
    var showSaveProfileDialog by remember { mutableStateOf(false) }

    var redactApiKeysOnExport by remember { mutableStateOf(true) }
    var replaceAllOnImport by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = GeometricSheetShape,
        containerColor = GeometricSheetBackdrop,
        contentColor = TextPrimarySnow,
        dragHandle = { GeometricSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "连接、人设与备份",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimarySnow
                    )
                    Text(
                        text = "以自定义 API 导入模型为准 · 思考强度对齐上游协议",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMist
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "关闭", tint = TextSecondaryMist)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            GeometricSurface(
                backgroundColor = StageElevatedCard,
                borderColor = DialogueBorderGlow,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = TextPrimarySnow,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("接口") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("人设") }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("备份与环境") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("驱动模式", style = MaterialTheme.typography.labelLarge, color = TextSecondaryMist)

                        AiEngineMode.entries.forEach { mode ->
                            val active = apiConfig.engineMode == mode
                            GeometricSurface(
                                backgroundColor = if (active) Color(0xFF21252F) else StageElevatedCard,
                                borderColor = DialogueBorderGlow,
                                shape = RoundedCornerShape(12.dp),
                                isSelected = active,
                                contentPadding = PaddingValues(12.dp),
                                onClick = {
                                    onUpdateApiConfig(
                                        apiConfig.copy(
                                            engineMode = mode,
                                            customBaseUrl = baseUrl,
                                            customApiKey = apiKey,
                                            customModel = customModel
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(mode.label, style = MaterialTheme.typography.titleSmall, color = TextPrimarySnow)
                                        Text(
                                            text = if (mode == AiEngineMode.LOCAL_VN_DIRECTOR) {
                                                "无网环境本地测试用，不消耗 Token"
                                            } else {
                                                "以您从自定义端点 /models 拉取导入的模型与上游思考参数为准"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondaryMist
                                        )
                                    }
                                    if (active) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldActive)
                                    }
                                }
                            }
                        }

                        // Saved Multi-API Profiles Strip
                        GeometricSurface(
                            backgroundColor = StageElevatedCard,
                            borderColor = DialogueBorderGlow,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(13.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "已保存连接方案 (${apiProfiles.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextPrimarySnow
                                    )
                                    OutlinedButton(
                                        onClick = { showSaveProfileDialog = true },
                                        shape = RoundedCornerShape(9.dp),
                                        border = BorderStroke(1.dp, DialogueBorderGlow),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("save_api_profile_button")
                                    ) {
                                        Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = TextPrimarySnow, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("保存当前方案", color = TextPrimarySnow, fontSize = 11.5.sp)
                                    }
                                }

                                if (apiProfiles.isEmpty()) {
                                    Text(
                                        text = "暂无已保存方案。配置好下方 Base URL 与 Key 并拉取模型后，可点击右上角保存为方案随时切换。",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryMist
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        apiProfiles.forEach { profile ->
                                            val isActive = apiConfig.activeProfileId == profile.id
                                            GeometricChip(
                                                backgroundColor = Color(0xFF12141A),
                                                isSelected = isActive,
                                                shape = RoundedCornerShape(9.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                onClick = { onSelectApiProfile(profile) }
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Column {
                                                        Text(
                                                            text = profile.name,
                                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                                            color = if (isActive) TextPrimarySnow else TextSecondaryMist
                                                        )
                                                        Text(
                                                            text = profile.model.ifBlank { "未选模型" },
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                            color = TextSecondaryMist
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onDeleteApiProfile(profile.id) },
                                                        modifier = Modifier.size(22.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = "删除方案",
                                                            tint = CrimsonAlert,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Custom Endpoint Configuration Card
                        GeometricSurface(
                            backgroundColor = StageElevatedCard,
                            borderColor = DialogueBorderGlow,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "自定义 OpenAI 兼容端点",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimarySnow
                                )
                                Text(
                                    text = "已移除所有内置默认模型。请填写上游 Base URL 与 API Key 后点击「拉取模型」，聊天输入框右侧的模型切换栏将自动同步已导入列表。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryMist
                                )

                                OutlinedTextField(
                                    value = baseUrl,
                                    onValueChange = {
                                        baseUrl = it
                                        onUpdateApiConfig(
                                            apiConfig.copy(
                                                customBaseUrl = it,
                                                customApiKey = apiKey,
                                                customModel = customModel
                                            )
                                        )
                                    },
                                    label = { Text("API Base URL (如 .../v1beta/openai 或 .../v1)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = apiKey,
                                    onValueChange = {
                                        apiKey = it
                                        onUpdateApiConfig(
                                            apiConfig.copy(
                                                customBaseUrl = baseUrl,
                                                customApiKey = it,
                                                customModel = customModel
                                            )
                                        )
                                    },
                                    label = { Text("API Key (Bearer 密钥，本地服务端可留空)") },
                                    singleLine = true,
                                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        Text(
                                            text = if (showApiKey) "隐藏" else "显示",
                                            color = SakuraPink,
                                            fontSize = 12.sp,
                                            modifier = Modifier
                                                .padding(end = 8.dp)
                                                .clickable { showApiKey = !showApiKey }
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customModel,
                                        onValueChange = {
                                            customModel = it
                                            onUpdateApiConfig(
                                                apiConfig.copy(
                                                    customBaseUrl = baseUrl,
                                                    customApiKey = apiKey,
                                                    customModel = it
                                                )
                                            )
                                        },
                                        label = { Text("模型名称 (Model ID)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Button(
                                        onClick = {
                                            onUpdateApiConfig(
                                                apiConfig.copy(
                                                    engineMode = AiEngineMode.CUSTOM_OPENAI,
                                                    customBaseUrl = baseUrl,
                                                    customApiKey = apiKey,
                                                    customModel = customModel
                                                )
                                            )
                                            onFetchCustomModels()
                                        },
                                        enabled = !isFetchingModels,
                                        colors = ButtonDefaults.buttonColors(containerColor = CyberCyan)
                                    ) {
                                        if (isFetchingModels) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = StageDeepNight)
                                        } else {
                                            Icon(Icons.Default.Refresh, contentDescription = null, tint = StageDeepNight, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("拉取模型", color = StageDeepNight, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                // Chinese upstream diagnostic error banner if model fetch failed
                                if (!apiFetchError.isNullOrBlank()) {
                                    GeometricSurface(
                                        backgroundColor = Color(0xFF211417),
                                        borderColor = CrimsonAlert.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(
                                                text = apiFetchError,
                                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                                color = Color(0xFFF5D0D4),
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = onDismissApiFetchError,
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "关闭提示", tint = TextSecondaryMist, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                    }
                                }

                                if (apiConfig.availableCustomModels.isEmpty()) {
                                    GeometricSurface(
                                        backgroundColor = Color(0xFF12141A),
                                        borderColor = DialogueBorderGlow,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "尚未导入任何模型。请先填入 Base URL 与 API Key，再点击「拉取模型」获取上游模型列表（或手动输入 Model ID）。",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondaryMist
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "已从上游导入的模型 (${apiConfig.availableCustomModels.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondaryMist
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        apiConfig.availableCustomModels.forEach { m ->
                                            FilterChip(
                                                selected = customModel == m,
                                                onClick = {
                                                    customModel = m
                                                    onUpdateApiConfig(
                                                        apiConfig.copy(
                                                            engineMode = AiEngineMode.CUSTOM_OPENAI,
                                                            customBaseUrl = baseUrl,
                                                            customApiKey = apiKey,
                                                            customModel = m
                                                        )
                                                    )
                                                },
                                                label = { Text(m, fontSize = 11.sp) }
                                            )
                                        }
                                    }
                                }

                                // Upstream-configured Thinking Protocol & Slider
                                GeometricSurface(
                                    backgroundColor = Color(0xFF12141A),
                                    borderColor = DialogueBorderGlow,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "上游思考强度协议与档位",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = TextPrimarySnow
                                        )
                                        Text(
                                            text = apiConfig.reasoningFormat.desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondaryMist
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ReasoningParamFormat.entries.forEach { fmt ->
                                                FilterChip(
                                                    selected = apiConfig.reasoningFormat == fmt,
                                                    onClick = {
                                                        onUpdateApiConfig(apiConfig.copy(reasoningFormat = fmt))
                                                    },
                                                    label = { Text(fmt.label, fontSize = 11.sp) }
                                                )
                                            }
                                        }

                                        OutlinedTextField(
                                            value = reasoningLevelsCsv,
                                            onValueChange = { raw ->
                                                reasoningLevelsCsv = raw
                                                val parsed = parseReasoningLevelsCsv(raw)
                                                val nextEffort = if (parsed.any { it.equals(apiConfig.reasoningEffort, ignoreCase = true) }) {
                                                    apiConfig.reasoningEffort
                                                } else {
                                                    parsed.first()
                                                }
                                                onUpdateApiConfig(
                                                    apiConfig.copy(
                                                        reasoningLevelsCsv = raw,
                                                        reasoningEffort = nextEffort
                                                    )
                                                )
                                            },
                                            label = { Text("上游思考档位列表（逗号分隔，off 表示不传参跟随上游默认）") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        // Quick official upstream parameter templates (spec levels only, zero hardcoded models)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(
                                                "Gemini/OpenAI 官方档位" to "off,none,minimal,low,medium,high,xhigh",
                                                "DeepSeek 官方档位" to "off,none,low,high,max",
                                                "通用完整档位" to "off,none,minimal,low,medium,high,xhigh,max"
                                            ).forEach { (tplLabel, tplCsv) ->
                                                FilterChip(
                                                    selected = reasoningLevelsCsv.trim() == tplCsv,
                                                    onClick = {
                                                        reasoningLevelsCsv = tplCsv
                                                        val parsed = parseReasoningLevelsCsv(tplCsv)
                                                        val nextEffort = if (parsed.any { it.equals(apiConfig.reasoningEffort, ignoreCase = true) }) {
                                                            apiConfig.reasoningEffort
                                                        } else {
                                                            parsed.first()
                                                        }
                                                        onUpdateApiConfig(
                                                            apiConfig.copy(
                                                                reasoningLevelsCsv = tplCsv,
                                                                reasoningEffort = nextEffort
                                                            )
                                                        )
                                                    },
                                                    label = { Text(tplLabel, fontSize = 10.5.sp) }
                                                )
                                            }
                                        }

                                        val levels = apiConfig.reasoningLevels
                                        val currentIdx = levels.indexOfFirst {
                                            it.equals(apiConfig.reasoningEffort, ignoreCase = true)
                                        }.let { if (it >= 0) it else 0 }
                                        val currentLevel = levels[currentIdx]

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "当前思考强度滑块",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = TextPrimarySnow
                                            )
                                            Text(
                                                text = formatReasoningLevelLabel(currentLevel),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = CyberCyan,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        if (levels.size > 1) {
                                            Slider(
                                                value = currentIdx.toFloat(),
                                                onValueChange = { value ->
                                                    val idx = value.roundToInt().coerceIn(0, levels.lastIndex)
                                                    onUpdateApiConfig(apiConfig.copy(reasoningEffort = levels[idx]))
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
                                                    .testTag("api_sheet_reasoning_slider")
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = formatReasoningLevelShort(levels.first()),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondaryMist
                                                )
                                                Text(
                                                    text = formatReasoningLevelShort(levels.last()),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondaryMist
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("启用 SSE 流式打字机输出 (Stream)", style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = apiConfig.streamEnabled,
                                        onCheckedChange = {
                                            onUpdateApiConfig(apiConfig.copy(streamEnabled = it))
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                1 -> {
                    if (editingPersona != null) {
                        var pName by remember { mutableStateOf(editingPersona!!.name) }
                        var pTitle by remember { mutableStateOf(editingPersona!!.title) }
                        var pDesc by remember { mutableStateOf(editingPersona!!.description) }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = pName,
                                onValueChange = { pName = it },
                                label = { Text("玩家姓名 ({{user}})") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = pTitle,
                                onValueChange = { pTitle = it },
                                label = { Text("身份头衔") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = pDesc,
                                onValueChange = { pDesc = it },
                                label = { Text("玩家外貌、性格与背景设定 (已持久化至本地数据库)") },
                                minLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = { editingPersona = null }, modifier = Modifier.weight(1f)) {
                                    Text("取消")
                                }
                                Button(
                                    onClick = {
                                        onSavePersona(
                                            editingPersona!!.copy(
                                                name = pName.ifBlank { "旅人" },
                                                title = pTitle,
                                                description = pDesc
                                            )
                                        )
                                        editingPersona = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SakuraPink),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("保存人设", color = StageDeepNight, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    editingPersona = UserPersona(
                                        id = "persona_${System.currentTimeMillis()}",
                                        name = "新玩家身份",
                                        title = "自由冒险者",
                                        description = "在此描述你在故事中的外貌、能力与性格特征…"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = StarlightGold)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = StageDeepNight)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("新增玩家人设", color = StageDeepNight, fontWeight = FontWeight.Bold)
                            }

                            personas.forEach { p ->
                                val selected = p.id == activePersonaId
                                GeometricSurface(
                                    backgroundColor = if (selected) Color(0xFF21252F) else StageElevatedCard,
                                    borderColor = DialogueBorderGlow,
                                    shape = RoundedCornerShape(14.dp),
                                    isSelected = selected,
                                    contentPadding = PaddingValues(14.dp),
                                    onClick = { onSelectPersona(p.id) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(p.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimarySnow)
                                                Text(p.title, style = MaterialTheme.typography.bodySmall, color = TextSecondaryMist)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OutlinedButton(
                                                    onClick = { editingPersona = p },
                                                    shape = RoundedCornerShape(9.dp),
                                                    border = BorderStroke(1.dp, DialogueBorderGlow),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Text("编辑", fontSize = 12.sp, color = TextPrimarySnow)
                                                }
                                                if (personas.size > 1) {
                                                    IconButton(
                                                        onClick = { onDeletePersona(p.id) },
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(Icons.Default.Delete, contentDescription = "删除人设", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(p.description, style = MaterialTheme.typography.bodySmall, color = TextSecondaryMist)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Full-Database Single-File Backup & Restore Center
                        GeometricSurface(
                            backgroundColor = StageElevatedCard,
                            borderColor = DialogueBorderGlow,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "本地整库备份与还原",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextPrimarySnow
                                )
                                Text(
                                    text = "将全部角色卡、世界书、预设、玩家人设、多存档聊天记录与 API 方案打包为单个 JSON 文件。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryMist
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("导出时剔除 API Key（推荐）", style = MaterialTheme.typography.bodySmall, color = TextPrimarySnow)
                                    Switch(
                                        checked = redactApiKeysOnExport,
                                        onCheckedChange = { redactApiKeysOnExport = it }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("导入时覆盖当前库（关闭则合并）", style = MaterialTheme.typography.bodySmall, color = TextPrimarySnow)
                                    Switch(
                                        checked = replaceAllOnImport,
                                        onCheckedChange = { replaceAllOnImport = it }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onExportFullBackup(!redactApiKeysOnExport) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = TextPrimarySnow),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("export_full_backup_btn")
                                    ) {
                                        Icon(Icons.Default.FileUpload, contentDescription = null, tint = StageDeepNight, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("导出 JSON", color = StageDeepNight, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onImportFullBackup(replaceAllOnImport) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, DialogueBorderGlow),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("import_full_backup_btn")
                                    ) {
                                        Icon(Icons.Default.CloudDownload, contentDescription = null, tint = TextPrimarySnow, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (replaceAllOnImport) "覆盖还原" else "合并导入",
                                            color = TextPrimarySnow,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "简约纯色背景",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimarySnow
                        )

                        MinimalistSolidPresets.chunked(3).forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowPresets.forEach { presetItem ->
                                    val selected = stageBgHex.equals(presetItem.bgHex, ignoreCase = true)
                                    val bgSwatch = parseHexColor(presetItem.bgHex)
                                    GeometricSurface(
                                        backgroundColor = StageElevatedCard,
                                        borderColor = DialogueBorderGlow,
                                        shape = RoundedCornerShape(10.dp),
                                        isSelected = selected,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        onClick = {
                                            onUpdateStageColors(presetItem.bgHex, presetItem.cardHex)
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(bgSwatch)
                                            )
                                            Spacer(modifier = Modifier.width(7.dp))
                                            Column {
                                                Text(
                                                    text = presetItem.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = TextPrimarySnow
                                                )
                                                Text(
                                                    text = presetItem.bgHex,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                    color = TextSecondaryMist
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "本地运行环境自检",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimarySnow
                            )
                            OutlinedButton(
                                onClick = onRunRuntimeSelfCheck,
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(1.dp, DialogueBorderGlow)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = TextPrimarySnow, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("重新自检", color = TextPrimarySnow, fontSize = 12.sp)
                            }
                        }

                        runtimeCheckItems.forEach { item ->
                            GeometricSurface(
                                backgroundColor = StageElevatedCard,
                                borderColor = if (item.passed) DialogueBorderGlow else CrimsonAlert.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = if (item.passed) EmeraldActive else CrimsonAlert,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimarySnow
                                        )
                                        Text(
                                            text = item.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondaryMist
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    if (showSaveProfileDialog) {
        var profileName by remember { mutableStateOf(customModel.take(20).ifBlank { "我的 API 方案" }) }
        AlertDialog(
            onDismissRequest = { showSaveProfileDialog = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = GeometricSheetBackdrop,
            titleContentColor = TextPrimarySnow,
            textContentColor = TextPrimarySnow,
            title = { Text("保存为独立 API 连接方案") },
            text = {
                    OutlinedTextField(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = { Text("方案名称（例如：主力中转 / 自建端点）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateApiConfig(
                            apiConfig.copy(
                                engineMode = AiEngineMode.CUSTOM_OPENAI,
                                customBaseUrl = baseUrl,
                                customApiKey = apiKey,
                                customModel = customModel
                            )
                        )
                        onSaveApiProfile(profileName)
                        showSaveProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StarlightGold)
                ) {
                    Text("保存方案", color = StageDeepNight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveProfileDialog = false }) {
                    Text("取消", color = TextSecondaryMist)
                }
            }
        )
    }
}
