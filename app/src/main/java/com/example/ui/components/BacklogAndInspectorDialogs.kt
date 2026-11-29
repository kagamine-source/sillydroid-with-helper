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
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.ai.AssembledPromptResult
import com.example.data.ChatMessageEntity
import com.example.data.ChatSessionEntity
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
import com.example.ui.theme.TextPrimarySnow
import com.example.ui.theme.TextSecondaryMist

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BacklogHistoryBottomSheet(
    sessions: List<ChatSessionEntity>,
    activeSessionId: String,
    messages: List<ChatMessageEntity>,
    onSelectSession: (String) -> Unit,
    onCreateNewSession: (String) -> Unit,
    onForkCurrentSession: (String) -> Unit,
    onRenameSession: (String, String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onSwipeMessage: (ChatMessageEntity, Int) -> Unit,
    onEditMessage: (ChatMessageEntity) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onResetConversation: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var renamingSession by remember { mutableStateOf<ChatSessionEntity?>(null) }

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
                        text = "多存档与历史记录",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimarySnow
                    )
                    Text(
                        text = "切换或分叉平行剧情存档，回溯每一句对话分支",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMist
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = {
                            onResetConversation()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("重置", color = CrimsonAlert, fontSize = 12.sp)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭", tint = TextSecondaryMist)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Multi-Session Save Manager Card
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "剧情存档 (${sessions.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimarySnow
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onCreateNewSession("") },
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(1.dp, DialogueBorderGlow),
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 3.dp),
                                modifier = Modifier.testTag("create_new_session_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = TextPrimarySnow, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("新建空档", color = TextPrimarySnow, fontSize = 11.5.sp)
                            }
                            OutlinedButton(
                                onClick = { onForkCurrentSession("") },
                                shape = RoundedCornerShape(9.dp),
                                border = BorderStroke(1.dp, DialogueBorderGlow),
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 3.dp),
                                modifier = Modifier.testTag("fork_session_btn")
                            ) {
                                Icon(Icons.Default.CallSplit, contentDescription = null, tint = TextPrimarySnow, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("分叉当前", color = TextPrimarySnow, fontSize = 11.5.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        sessions.forEach { session ->
                            val isActive = session.id == activeSessionId
                            GeometricChip(
                                backgroundColor = Color(0xFF12141A),
                                isSelected = isActive,
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                onClick = { onSelectSession(session.id) },
                                modifier = Modifier.testTag("session_slot_${session.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (isActive) "• ${session.title}" else session.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                        color = if (isActive) TextPrimarySnow else TextSecondaryMist
                                    )
                                    IconButton(
                                        onClick = { renamingSession = session },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = "重命名存档",
                                            tint = TextSecondaryMist,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    if (sessions.size > 1) {
                                        IconButton(
                                            onClick = { onDeleteSession(session.id) },
                                            modifier = Modifier.size(22.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "删除存档",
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

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    GeometricSurface(
                        backgroundColor = if (msg.isUser) Color(0xFF1F232C) else StageElevatedCard,
                        borderColor = DialogueBorderGlow,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(13.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = msg.speakerName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (msg.isUser) TextSecondaryMist else TextPrimarySnow
                                )

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (msg.swipes.size > 1) {
                                        TextButton(
                                            onClick = { onSwipeMessage(msg, -1) },
                                            enabled = msg.activeSwipeIndex > 0
                                        ) {
                                            Text("‹", color = TextPrimarySnow, fontSize = 18.sp)
                                        }
                                        Text(
                                            text = "${msg.activeSwipeIndex + 1}/${msg.swipes.size}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondaryMist
                                        )
                                        TextButton(
                                            onClick = { onSwipeMessage(msg, 1) },
                                            enabled = msg.activeSwipeIndex < msg.swipes.size - 1
                                        ) {
                                            Text("›", color = TextPrimarySnow, fontSize = 18.sp)
                                        }
                                    }

                                    IconButton(
                                        onClick = { onEditMessage(msg) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "编辑", tint = TextSecondaryMist, modifier = Modifier.size(16.dp))
                                    }
                                    if (messages.size > 1) {
                                        IconButton(
                                            onClick = { onDeleteMessage(msg.id) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "删除", tint = CrimsonAlert, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            if (msg.triggeredWorldInfoTitles.isNotEmpty()) {
                                Text(
                                    text = "命中世界书: ${msg.triggeredWorldInfoTitles.joinToString("、")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryMist,
                                    modifier = Modifier.padding(vertical = 3.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            CollapsibleReasoningDialogue(rawText = msg.currentText, fontSize = 14.sp, lineHeight = 22.sp)
                        }
                    }
                }
            }
        }
    }

    if (renamingSession != null) {
        var titleInput by remember(renamingSession) { mutableStateOf(renamingSession!!.title) }
        AlertDialog(
            onDismissRequest = { renamingSession = null },
            containerColor = StageMidnightSurface,
            titleContentColor = TextPrimarySnow,
            textContentColor = TextPrimarySnow,
            title = { Text("重命名剧情存档") },
            text = {
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("存档名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameSession(renamingSession!!.id, titleInput)
                        renamingSession = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberCyan)
                ) {
                    Text("确认", color = StageDeepNight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingSession = null }) {
                    Text("取消", color = TextSecondaryMist)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromptInspectorBottomSheet(
    assembled: AssembledPromptResult,
    preset: PromptPresetEntity,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .fillMaxHeight(0.86f)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Prompt 组装检查器",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimarySnow
                    )
                    Text(
                        text = "预估 ~${assembled.estimatedTokens} / ${preset.maxContextTokens} Tokens · 命中世界书 ${assembled.triggeredWorldInfo.size} 条",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMist
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "关闭", tint = TextSecondaryMist)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(assembled.turns) { turn ->
                    GeometricSurface(
                        backgroundColor = StageElevatedCard,
                        borderColor = DialogueBorderGlow,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(13.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = turn.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimarySnow
                                )
                                Text(
                                    text = turn.role.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryMist
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = turn.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryMist
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickAuthorsNoteDialog(
    preset: PromptPresetEntity,
    onSave: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf(preset.authorsNote) }
    var depth by remember { mutableFloatStateOf(preset.authorsNoteDepth.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        containerColor = GeometricSheetBackdrop,
        titleContentColor = TextPrimarySnow,
        textContentColor = TextPrimarySnow,
        title = {
            Text("作者注释")
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "作者注释会以指定深度插入最新对话附近，用于引导剧情走向、补充氛围或记录关键状态。",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMist
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("注释内容 (支持 {{char}} 与 {{user}})") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "插入深度：@Depth ${depth.toInt()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimarySnow
                )
                Slider(
                    value = depth,
                    onValueChange = { depth = it },
                    valueRange = 0f..8f
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(note, depth.toInt())
                    onDismiss()
                },
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TextPrimarySnow)
            ) {
                Text("应用", color = StageDeepNight, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = TextSecondaryMist)
            }
        }
    )
}

@Composable
fun EditMessageDialog(
    message: ChatMessageEntity,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var editedText by remember(message) { mutableStateOf(message.currentText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        containerColor = GeometricSheetBackdrop,
        titleContentColor = TextPrimarySnow,
        textContentColor = TextPrimarySnow,
        title = {
            Text("编辑 ${message.speakerName} 的台词")
        },
        text = {
            OutlinedTextField(
                value = editedText,
                onValueChange = { editedText = it },
                minLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(editedText)
                    onDismiss()
                },
                shape = RoundedCornerShape(9.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TextPrimarySnow)
            ) {
                Text("保存修改", color = StageDeepNight, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = TextSecondaryMist)
            }
        }
    )
}
