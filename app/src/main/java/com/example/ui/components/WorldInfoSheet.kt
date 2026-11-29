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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PushPin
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CharacterCardEntity
import com.example.data.WorldInfoEntryEntity
import com.example.data.WorldInfoPosition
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldInfoBottomSheet(
    entries: List<WorldInfoEntryEntity>,
    activeCharacter: CharacterCardEntity?,
    currentlyTriggeredIds: Set<String>,
    onToggleEnabled: (WorldInfoEntryEntity) -> Unit,
    onToggleConstant: (WorldInfoEntryEntity) -> Unit,
    onSaveEntry: (WorldInfoEntryEntity) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onImportWorldInfo: () -> Unit,
    onExportWorldInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filterScope by remember { mutableIntStateOf(0) } // 0 = All, 1 = Global, 2 = Character-specific, 3 = Triggered
    var editingEntry by remember { mutableStateOf<WorldInfoEntryEntity?>(null) }

    val activeCharId = activeCharacter?.id
    val filteredEntries = remember(entries, filterScope, activeCharId, currentlyTriggeredIds) {
        when (filterScope) {
            1 -> entries.filter { it.characterId.isNullOrBlank() }
            2 -> if (activeCharId != null) entries.filter { it.characterId == activeCharId } else emptyList()
            3 -> entries.filter { it.id in currentlyTriggeredIds }
            else -> entries
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = GeometricSheetShape,
        containerColor = GeometricSheetBackdrop,
        contentColor = TextPrimarySnow,
        dragHandle = { GeometricSheetDragHandle() }
    ) {
        if (editingEntry != null) {
            WorldInfoEditorForm(
                initial = editingEntry!!,
                activeCharacter = activeCharacter,
                onSave = { updated ->
                    onSaveEntry(updated)
                    editingEntry = null
                },
                onCancel = { editingEntry = null }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.86f)
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "世界书",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimarySnow
                        )
                        Text(
                            text = "当对话中出现设定关键词时自动注入上下文",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryMist
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭", tint = TextSecondaryMist)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            editingEntry = WorldInfoEntryEntity(
                                id = "wi_${System.currentTimeMillis()}",
                                characterId = activeCharacter?.id,
                                title = "新建世界观词条",
                                keysCsv = "关键词1, 关键词2",
                                content = "【世界书设定】在此填写当对话提及上述关键词时需要注入给 AI 的背景知识…",
                                enabled = true,
                                constant = false,
                                position = WorldInfoPosition.AFTER_CHAR.name,
                                depth = 4,
                                insertionOrder = 100
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TextPrimarySnow),
                        modifier = Modifier.testTag("add_worldinfo_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = StageDeepNight, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("新增词条", color = StageDeepNight, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onImportWorldInfo,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DialogueBorderGlow)
                    ) {
                        Icon(Icons.Default.FileUpload, contentDescription = null, tint = TextPrimarySnow, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("导入 JSON", color = TextPrimarySnow)
                    }

                    OutlinedButton(
                        onClick = onExportWorldInfo,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DialogueBorderGlow)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = TextPrimarySnow, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("导出备份", color = TextPrimarySnow)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterScope == 0,
                        onClick = { filterScope = 0 },
                        label = { Text("全部 (${entries.size})") }
                    )
                    FilterChip(
                        selected = filterScope == 3,
                        onClick = { filterScope = 3 },
                        label = { Text("当前命中 (${currentlyTriggeredIds.size})") }
                    )
                    if (activeCharacter != null) {
                        FilterChip(
                            selected = filterScope == 2,
                            onClick = { filterScope = 2 },
                            label = { Text("${activeCharacter.name} 专属") }
                        )
                    }
                    FilterChip(
                        selected = filterScope == 1,
                        onClick = { filterScope = 1 },
                        label = { Text("全局通用") }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredEntries, key = { it.id }) { entry ->
                        val isTriggered = entry.id in currentlyTriggeredIds
                        WorldInfoEntryCard(
                            entry = entry,
                            isTriggeredNow = isTriggered,
                            onToggleEnabled = { onToggleEnabled(entry) },
                            onToggleConstant = { onToggleConstant(entry) },
                            onEdit = { editingEntry = entry },
                            onDelete = { onDeleteEntry(entry.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldInfoEntryCard(
    entry: WorldInfoEntryEntity,
    isTriggeredNow: Boolean,
    onToggleEnabled: () -> Unit,
    onToggleConstant: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    GeometricSurface(
        backgroundColor = if (isTriggeredNow && entry.enabled) Color(0xFF21252F) else StageElevatedCard,
        borderColor = DialogueBorderGlow,
        shape = RoundedCornerShape(14.dp),
        isSelected = isTriggeredNow && entry.enabled,
        contentPadding = PaddingValues(13.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (entry.enabled) TextPrimarySnow else TextMutedSlate
                        )
                        if (isTriggeredNow && entry.enabled) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = Color(0xFF12141A),
                                shape = RoundedCornerShape(5.dp),
                                border = BorderStroke(1.dp, EmeraldActive.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = EmeraldActive,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "已注入",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldActive
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${entry.positionEnum.label} · 权重 #${entry.insertionOrder}",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = TextMutedSlate
                    )
                }

                Switch(
                    checked = entry.enabled,
                    onCheckedChange = { onToggleEnabled() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StageDeepNight,
                        checkedTrackColor = TextPrimarySnow
                    )
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GeometricChip(
                    backgroundColor = Color(0xFF12141A),
                    isSelected = entry.constant,
                    shape = RoundedCornerShape(7.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    onClick = onToggleConstant
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.PushPin,
                            contentDescription = null,
                            tint = if (entry.constant) TextPrimarySnow else TextSecondaryMist,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (entry.constant) "常驻激活" else "关键词触发",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entry.constant) TextPrimarySnow else TextSecondaryMist
                        )
                    }
                }

                entry.primaryKeys.forEach { k ->
                    Surface(
                        color = Color(0xFF12141A),
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(1.dp, DialogueBorderGlow)
                    ) {
                        Text(
                            text = k,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondaryMist,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = entry.content,
                style = MaterialTheme.typography.bodySmall,
                color = if (entry.enabled) TextSecondaryMist else TextMutedSlate
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, contentDescription = "编辑词条", tint = TextSecondaryMist, modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "删除词条", tint = CrimsonAlert, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable
private fun WorldInfoEditorForm(
    initial: WorldInfoEntryEntity,
    activeCharacter: CharacterCardEntity?,
    onSave: (WorldInfoEntryEntity) -> Unit,
    onCancel: () -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var keysCsv by remember { mutableStateOf(initial.keysCsv) }
    var secondaryKeysCsv by remember { mutableStateOf(initial.secondaryKeysCsv) }
    var content by remember { mutableStateOf(initial.content) }
    var constant by remember { mutableStateOf(initial.constant) }
    var isGlobal by remember { mutableStateOf(initial.characterId.isNullOrBlank() || activeCharacter == null) }
    var position by remember { mutableStateOf(initial.positionEnum) }
    var depthText by remember { mutableStateOf(initial.depth.toString()) }
    var orderText by remember { mutableStateOf(initial.insertionOrder.toString()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.88f)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "编辑世界书词条",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimarySnow
            )
            IconButton(onClick = onCancel) {
                Icon(Icons.Default.Close, contentDescription = "取消", tint = TextSecondaryMist)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("词条标题 / 备注 (Comment)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = keysCsv,
            onValueChange = { keysCsv = it },
            label = { Text("主触发关键词 (用逗号分隔，支持 /正则/)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = secondaryKeysCsv,
            onValueChange = { secondaryKeysCsv = it },
            label = { Text("次要关键词 (可选，同时命中才触发)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            label = { Text("注入设定内容 (Content，支持 {{char}} 与 {{user}})") },
            minLines = 4,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text("上下文插入位置", style = MaterialTheme.typography.labelLarge, color = TextSecondaryMist)
        Spacer(modifier = Modifier.height(6.dp))

        WorldInfoPosition.entries.forEach { pos ->
            val selected = position == pos
            GeometricSurface(
                backgroundColor = if (selected) Color(0xFF21252F) else StageElevatedCard,
                borderColor = DialogueBorderGlow,
                shape = RoundedCornerShape(10.dp),
                isSelected = selected,
                contentPadding = PaddingValues(11.dp),
                onClick = { position = pos },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
            ) {
                Column {
                    Text(pos.label, style = MaterialTheme.typography.titleSmall, color = TextPrimarySnow)
                    Text(pos.desc, style = MaterialTheme.typography.bodySmall, color = TextSecondaryMist)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = orderText,
                onValueChange = { orderText = it },
                label = { Text("排序权重 (Order)") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = depthText,
                onValueChange = { depthText = it },
                label = { Text("插入深度 (@Depth)") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("常驻激活 (无需关键词始终注入)", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = constant, onCheckedChange = { constant = it })
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("设为全局词条 (所有角色共享)", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = isGlobal, onCheckedChange = { isGlobal = it })
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("取消")
            }
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.ifBlank { "未命名词条" },
                            characterId = if (isGlobal) null else activeCharacter?.id,
                            keysCsv = keysCsv,
                            secondaryKeysCsv = secondaryKeysCsv,
                            content = content,
                            constant = constant,
                            position = position.name,
                            depth = depthText.toIntOrNull()?.coerceIn(0, 20) ?: 4,
                            insertionOrder = orderText.toIntOrNull() ?: 100
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = StarlightGold),
                modifier = Modifier.weight(1f)
            ) {
                Text("保存词条", color = StageDeepNight, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}
