package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PromptBlock
import com.example.data.PromptBlockType
import com.example.data.PromptPresetEntity
import com.example.ui.theme.AstralViolet
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DialogueBorderGlow
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.SakuraPink
import com.example.ui.theme.StageDeepNight
import com.example.ui.theme.StageElevatedCard
import com.example.ui.theme.StageMidnightSurface
import com.example.ui.theme.StarlightGold
import com.example.ui.theme.TextMutedSlate
import com.example.ui.theme.TextPrimarySnow
import com.example.ui.theme.TextSecondaryMist
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromptStudioBottomSheet(
    presets: List<PromptPresetEntity>,
    activePreset: PromptPresetEntity,
    onSelectPreset: (String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onMoveBlock: (Int, Int) -> Unit,
    onToggleBlock: (String) -> Unit,
    onUpdateBlockContent: (String, String, String, String) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onAddCustomBlock: (String, String, String) -> Unit,
    onUpdateSamplers: (Float, Float, Int, Int, Int, Float, Int) -> Unit,
    onInspectPrompt: () -> Unit,
    onImportPreset: () -> Unit,
    onExportPreset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Prompt Order, 1 = Sampler Sliders
    var editingBlock by remember { mutableStateOf<PromptBlock?>(null) }
    var addingCustomBlock by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = GeometricSheetShape,
        containerColor = GeometricSheetBackdrop,
        contentColor = TextPrimarySnow,
        dragHandle = { GeometricSheetDragHandle() }
    ) {
        when {
            editingBlock != null -> {
                PromptBlockEditorView(
                    block = editingBlock!!,
                    onSave = { title, content, role ->
                        onUpdateBlockContent(editingBlock!!.id, title, content, role)
                        editingBlock = null
                    },
                    onCancel = { editingBlock = null }
                )
            }
            addingCustomBlock -> {
                PromptBlockEditorView(
                    block = PromptBlock(
                        id = "new",
                        title = "自定义破限 / 文风模块",
                        type = com.example.data.PromptBlockType.CUSTOM_PROMPT,
                        role = "system",
                        enabled = true,
                        content = "[System Directive: 在此输入自定义提示词或剧情走向指导…]"
                    ),
                    onSave = { title, content, role ->
                        onAddCustomBlock(title, content, role)
                        addingCustomBlock = false
                    },
                    onCancel = { addingCustomBlock = false }
                )
            }
            else -> {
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
                        Column {
                            Text(
                                text = "预设与提示词编排",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimarySnow
                            )
                            Text(
                                text = "调整系统提示词顺序、破限指令与采样参数",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryMist
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "关闭", tint = TextSecondaryMist)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = preset.id == activePreset.id,
                                onClick = { onSelectPreset(preset.id) },
                                label = { Text(preset.name) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onInspectPrompt,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TextPrimarySnow),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, tint = StageDeepNight, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("预览组装 Prompt", color = StageDeepNight, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = onImportPreset,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, DialogueBorderGlow),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, tint = TextPrimarySnow, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("导入 JSON", color = TextPrimarySnow, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = onExportPreset,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, DialogueBorderGlow),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = TextPrimarySnow, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("导出当前预设", color = TextPrimarySnow, fontSize = 12.sp)
                        }

                        if (presets.size > 1) {
                            OutlinedButton(
                                onClick = { onDeletePreset(activePreset.id) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DialogueBorderGlow),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("delete_active_preset_btn")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "删除当前预设", tint = CrimsonAlert, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("删除预设", color = CrimsonAlert, fontSize = 12.sp)
                            }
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
                                text = { Text("提示词顺序") }
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = { Text("采样与参数") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (selectedTab == 0) {
                        val blocks = activePreset.promptBlocks
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "自上而下依次拼装（已启用 ${blocks.count { it.enabled }} 块）",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryMist
                                    )
                                    OutlinedButton(
                                        onClick = { addingCustomBlock = true },
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        border = BorderStroke(1.dp, DialogueBorderGlow)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, tint = TextPrimarySnow, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text("新增积木", color = TextPrimarySnow, fontSize = 11.5.sp)
                                    }
                                }
                            }

                            itemsIndexed(blocks, key = { idx, b -> "${b.id}_$idx" }) { idx, block ->
                                PromptBlockItemRow(
                                    index = idx,
                                    totalCount = blocks.size,
                                    block = block,
                                    onMoveUp = { onMoveBlock(idx, -1) },
                                    onMoveDown = { onMoveBlock(idx, 1) },
                                    onToggle = { onToggleBlock(block.id) },
                                    onEdit = {
                                        if (!block.isMarker) {
                                            editingBlock = block
                                        }
                                    },
                                    onDelete = if (block.type == PromptBlockType.CUSTOM_PROMPT) {
                                        { onDeleteBlock(block.id) }
                                    } else {
                                        null
                                    }
                                )
                            }
                        }
                    } else {
                        SamplerSlidersPanel(
                            preset = activePreset,
                            onUpdateSamplers = onUpdateSamplers,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PromptBlockItemRow(
    index: Int,
    totalCount: Int,
    block: PromptBlock,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    GeometricSurface(
        backgroundColor = if (block.enabled) StageElevatedCard else Color(0xFF12141A),
        borderColor = DialogueBorderGlow,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xFF12141A),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, DialogueBorderGlow)
                ) {
                    Text(
                        text = "${index + 1}. ${block.type.badge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondaryMist,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = block.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (block.enabled) TextPrimarySnow else TextMutedSlate
                    )
                    Text(
                        text = if (block.isMarker) {
                            "动态插槽"
                        } else {
                            block.content.ifBlank { "点击编辑提示词文本…" }
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = TextMutedSlate,
                        maxLines = 2
                    )
                }

                IconButton(
                    onClick = onMoveUp,
                    enabled = index > 0,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.ArrowUpward,
                        contentDescription = "上移",
                        tint = if (index > 0) TextPrimarySnow else TextMutedSlate,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = onMoveDown,
                    enabled = index < totalCount - 1,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.ArrowDownward,
                        contentDescription = "下移",
                        tint = if (index < totalCount - 1) TextPrimarySnow else TextMutedSlate,
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (!block.isMarker) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "编辑",
                            tint = TextSecondaryMist,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "删除积木",
                            tint = CrimsonAlert,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Switch(
                    checked = block.enabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StageDeepNight,
                        checkedTrackColor = TextPrimarySnow
                    )
                )
            }
        }
    }
}

@Composable
private fun SamplerSlidersPanel(
    preset: PromptPresetEntity,
    onUpdateSamplers: (Float, Float, Int, Int, Int, Float, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var temperature by remember(preset.id) { mutableFloatStateOf(preset.temperature) }
    var topP by remember(preset.id) { mutableFloatStateOf(preset.topP) }
    var topK by remember(preset.id) { mutableFloatStateOf(preset.topK.toFloat()) }
    var maxContext by remember(preset.id) { mutableFloatStateOf(preset.maxContextTokens.toFloat()) }
    var maxResponse by remember(preset.id) { mutableFloatStateOf(preset.maxResponseTokens.toFloat()) }
    var repPenalty by remember(preset.id) { mutableFloatStateOf(preset.repetitionPenalty) }
    var wiScanDepth by remember(preset.id) { mutableFloatStateOf(preset.wiScanDepth.toFloat()) }

    fun sync() {
        onUpdateSamplers(
            temperature,
            topP,
            topK.toInt(),
            maxContext.toInt(),
            maxResponse.toInt(),
            repPenalty,
            wiScanDepth.toInt()
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SamplerSliderCard(
            title = "Temperature (创作温度)",
            valueLabel = String.format(Locale.US, "%.2f", temperature),
            subtitle = "越高越富有想象力与戏剧性，越低越稳定严谨",
            value = temperature,
            valueRange = 0.1f..1.8f,
            onValueChange = {
                temperature = it
                sync()
            }
        )

        SamplerSliderCard(
            title = "Top-P (核采样阈值)",
            valueLabel = String.format(Locale.US, "%.2f", topP),
            subtitle = "控制候选词概率分布宽度 (推荐 0.90 - 0.98)",
            value = topP,
            valueRange = 0.2f..1.0f,
            onValueChange = {
                topP = it
                sync()
            }
        )

        GeometricSurface(
            backgroundColor = StageElevatedCard,
            borderColor = DialogueBorderGlow,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val currentMaxResp = maxResponse.toInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Max Response Tokens (单次回复上限)", style = MaterialTheme.typography.titleSmall, color = TextPrimarySnow)
                    Text(
                        text = if (currentMaxResp <= 0) "不限制" else "$currentMaxResp tokens",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimarySnow,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "思考模型会将思维链与正文一起计入上限；设为「不限制」或 ≥4096 可避免输出截断",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMist
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        0 to "不限制",
                        2048 to "2048",
                        4096 to "4096",
                        8192 to "8192",
                        16384 to "16384",
                        32768 to "32768"
                    ).forEach { (tok, label) ->
                        FilterChip(
                            selected = currentMaxResp == tok,
                            onClick = {
                                maxResponse = tok.toFloat()
                                sync()
                            },
                            label = { Text(label, fontSize = 11.5.sp) }
                        )
                    }
                }
                Slider(
                    value = maxResponse.coerceIn(0f, 32768f),
                    onValueChange = {
                        // Snap to 128-token increments; values below 128 map cleanly to 0 (unlimited)
                        val snapped = if (it < 128f) 0f else ((it / 128f).toInt() * 128).toFloat()
                        maxResponse = snapped
                        sync()
                    },
                    valueRange = 0f..32768f,
                    colors = SliderDefaults.colors(
                        thumbColor = TextPrimarySnow,
                        activeTrackColor = TextPrimarySnow,
                        inactiveTrackColor = DialogueBorderGlow
                    )
                )
            }
        }

        SamplerSliderCard(
            title = "Max Context (最大上下文容量)",
            valueLabel = "${maxContext.toInt()} tokens",
            subtitle = "发送给模型的历史记录与世界书总预算",
            value = maxContext.coerceIn(2048f, 131072f),
            valueRange = 2048f..131072f,
            onValueChange = {
                maxContext = ((it / 1024f).toInt() * 1024).coerceAtLeast(2048).toFloat()
                sync()
            }
        )

        SamplerSliderCard(
            title = "Repetition Penalty (重复惩罚)",
            valueLabel = String.format(Locale.US, "%.2f", repPenalty),
            subtitle = "抑制 AI 复读相同句式或口头禅",
            value = repPenalty,
            valueRange = 1.0f..1.5f,
            onValueChange = {
                repPenalty = it
                sync()
            }
        )

        SamplerSliderCard(
            title = "World Info Scan Depth (世界书扫描深度)",
            valueLabel = "最近 ${wiScanDepth.toInt()} 句",
            subtitle = "自动扫描最近多少条消息来匹配世界书触发关键词",
            value = wiScanDepth,
            valueRange = 1f..15f,
            onValueChange = {
                wiScanDepth = it
                sync()
            }
        )

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SamplerSliderCard(
    title: String,
    valueLabel: String,
    subtitle: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    GeometricSurface(
        backgroundColor = StageElevatedCard,
        borderColor = DialogueBorderGlow,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimarySnow)
                Text(valueLabel, style = MaterialTheme.typography.labelLarge, color = TextPrimarySnow, fontWeight = FontWeight.SemiBold)
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondaryMist)
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = TextPrimarySnow,
                    activeTrackColor = TextPrimarySnow,
                    inactiveTrackColor = DialogueBorderGlow
                )
            )
        }
    }
}

@Composable
private fun PromptBlockEditorView(
    block: PromptBlock,
    onSave: (String, String, String) -> Unit,
    onCancel: () -> Unit
) {
    var title by remember { mutableStateOf(block.title) }
    var content by remember { mutableStateOf(block.content) }
    var role by remember { mutableStateOf(block.role) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "编辑提示词积木",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = TextPrimarySnow
        )
        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("模块标题") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("system" to "System (系统指令)", "user" to "User (用户身份)", "assistant" to "Assistant (模型预填)").forEach { (r, label) ->
                FilterChip(
                    selected = role == r,
                    onClick = { role = r },
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            label = { Text("提示词内容 (支持 {{char}} 与 {{user}} 宏替换)") },
            minLines = 6,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("取消")
            }
            Button(
                onClick = { onSave(title, content, role) },
                colors = ButtonDefaults.buttonColors(containerColor = SakuraPink),
                modifier = Modifier.weight(1f)
            ) {
                Text("保存提示词", color = StageDeepNight, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
