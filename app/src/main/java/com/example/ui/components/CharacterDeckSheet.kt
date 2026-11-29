package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CharacterCardEntity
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
import org.json.JSONArray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterDeckBottomSheet(
    characters: List<CharacterCardEntity>,
    activeCharacterId: String,
    onSelectCharacter: (String) -> Unit,
    onSaveCharacter: (CharacterCardEntity) -> Unit,
    onDeleteCharacter: (String) -> Unit,
    onResetGreeting: (Int) -> Unit,
    onImportPngOrJson: () -> Unit,
    onExportPng: () -> Unit,
    onExportJson: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editingCharacter by remember { mutableStateOf<CharacterCardEntity?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = GeometricSheetShape,
        containerColor = GeometricSheetBackdrop,
        contentColor = TextPrimarySnow,
        dragHandle = { GeometricSheetDragHandle() }
    ) {
        if (editingCharacter != null) {
            CharacterEditorForm(
                initial = editingCharacter!!,
                onSave = { updated ->
                    onSaveCharacter(updated)
                    editingCharacter = null
                },
                onCancel = { editingCharacter = null }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.86f)
                    .padding(horizontal = 16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "角色卡工坊",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimarySnow
                        )
                        Text(
                            text = "支持 SillyTavern V2 PNG 与 JSON 导入导出",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondaryMist
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭", tint = TextSecondaryMist)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Action Bar: Import PNG/JSON, Export PNG, Export JSON, New Character
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onImportPngOrJson,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TextPrimarySnow),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("import_character_btn")
                    ) {
                        Icon(
                            Icons.Default.FileUpload,
                            contentDescription = null,
                            tint = StageDeepNight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("导入角色卡", color = StageDeepNight, fontWeight = FontWeight.SemiBold)
                    }

                    val hasActiveChar = activeCharacterId.isNotBlank() && characters.any { it.id == activeCharacterId }

                    OutlinedButton(
                        onClick = onExportPng,
                        enabled = hasActiveChar,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DialogueBorderGlow),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("export_character_png_btn")
                    ) {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = null,
                            tint = if (hasActiveChar) TextPrimarySnow else TextMutedSlate,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("导出 PNG", color = if (hasActiveChar) TextPrimarySnow else TextMutedSlate)
                    }

                    OutlinedButton(
                        onClick = onExportJson,
                        enabled = hasActiveChar,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DialogueBorderGlow),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Default.Download,
                            contentDescription = null,
                            tint = if (hasActiveChar) TextPrimarySnow else TextMutedSlate,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("导出 JSON", color = if (hasActiveChar) TextPrimarySnow else TextMutedSlate)
                    }

                    OutlinedButton(
                        onClick = {
                            editingCharacter = CharacterCardEntity(
                                id = "char_${System.currentTimeMillis()}",
                                name = "新角色",
                                subtitle = "自定义角色卡",
                                avatarResName = "",
                                description = "{{char}}的外貌与背景设定…",
                                personality = "性格特征…",
                                scenario = "{{user}}与{{char}}相遇的场景…",
                                firstMessage = "*{{char}}微笑着望向{{user}}。*\n\n“你好，{{user}}。”",
                                tagsCsv = "原创角色"
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DialogueBorderGlow),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("create_new_character_btn")
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            tint = TextPrimarySnow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("新建角色", color = TextPrimarySnow)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (characters.isEmpty()) {
                    GeometricSurface(
                        backgroundColor = StageElevatedCard,
                        borderColor = DialogueBorderGlow,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "当前还没有角色卡",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimarySnow
                            )
                            Text(
                                text = "您可以点击上方「导入角色卡」导入标准 SillyTavern V2 角色卡，或点击「新建角色」自行创建。",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondaryMist
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(characters, key = { it.id }) { char ->
                            val isSelected = char.id == activeCharacterId
                            CharacterDeckItemCard(
                                character = char,
                                isSelected = isSelected,
                                canDelete = true,
                                onSelect = {
                                    onSelectCharacter(char.id)
                                    onDismiss()
                                },
                                onEdit = { editingCharacter = char },
                                onDelete = { onDeleteCharacter(char.id) },
                                onSelectGreeting = { idx ->
                                    onSelectCharacter(char.id)
                                    onResetGreeting(idx)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterDeckItemCard(
    character: CharacterCardEntity,
    isSelected: Boolean,
    canDelete: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSelectGreeting: (Int) -> Unit
) {
    GeometricSurface(
        backgroundColor = if (isSelected) Color(0xFF21252F) else StageElevatedCard,
        borderColor = DialogueBorderGlow,
        shape = RoundedCornerShape(14.dp),
        isSelected = isSelected,
        contentPadding = PaddingValues(14.dp),
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.Top) {
                CharacterPortraitImage(
                    character = character,
                    modifier = Modifier
                        .size(width = 64.dp, height = 84.dp)
                        .clip(RoundedCornerShape(10.dp))
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = character.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimarySnow
                        )
                        if (isSelected) {
                            Surface(
                                color = Color(0xFF14171E),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, EmeraldActive.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldActive,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "当前",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldActive
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = character.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMist
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = character.description.replace("{{char}}", character.name),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedSlate,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        character.tags.forEach { tag ->
                            Surface(
                                color = Color(0xFF12141A),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, DialogueBorderGlow)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondaryMist,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (character.creatorNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color(0xFF12141A),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, DialogueBorderGlow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = character.creatorNotes,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = TextSecondaryMist,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    character.allGreetings.forEachIndexed { idx, _ ->
                        GeometricChip(
                            backgroundColor = Color(0xFF12141A),
                            shape = RoundedCornerShape(7.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            onClick = { onSelectGreeting(idx) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = TextSecondaryMist,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "开场白 #${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimarySnow
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "编辑角色卡",
                            tint = TextSecondaryMist,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "删除角色卡",
                                tint = CrimsonAlert,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterEditorForm(
    initial: CharacterCardEntity,
    onSave: (CharacterCardEntity) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var subtitle by remember { mutableStateOf(initial.subtitle) }
    var accentHex by remember { mutableStateOf(initial.accentColorHex) }
    var description by remember { mutableStateOf(initial.description) }
    var personality by remember { mutableStateOf(initial.personality) }
    var scenario by remember { mutableStateOf(initial.scenario) }
    var firstMessage by remember { mutableStateOf(initial.firstMessage) }
    var altGreetingText by remember {
        val extras = initial.allGreetings.drop(1)
        mutableStateOf(extras.joinToString("\n---\n"))
    }
    var mesExample by remember { mutableStateOf(initial.mesExample) }
    var postHistory by remember { mutableStateOf(initial.postHistoryInstructions) }
    var creatorNotes by remember { mutableStateOf(initial.creatorNotes) }
    var tagsCsv by remember { mutableStateOf(initial.tagsCsv) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.9f)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "编辑角色卡",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimarySnow
            )
            IconButton(onClick = onCancel) {
                Icon(Icons.Default.Close, contentDescription = "取消", tint = TextSecondaryMist)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text("角色字母标识色调", style = MaterialTheme.typography.labelLarge, color = TextSecondaryMist)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CharacterSolidColorOptions.forEach { (hexCode, label) ->
                val active = accentHex.equals(hexCode, ignoreCase = true)
                val swatch = parseHexColor(hexCode)
                GeometricChip(
                    backgroundColor = Color(0xFF14171E),
                    isSelected = active,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    onClick = { accentHex = hexCode }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(swatch)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (active) TextPrimarySnow else TextSecondaryMist
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("角色名称 (Name)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = subtitle,
            onValueChange = { subtitle = it },
            label = { Text("角色头衔 / 简介副标题") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("角色核心设定 (Description，支持 {{char}} 与 {{user}})") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = personality,
            onValueChange = { personality = it },
            label = { Text("性格特征 (Personality)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = scenario,
            onValueChange = { scenario = it },
            label = { Text("当前剧情场景 (Scenario)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = firstMessage,
            onValueChange = { firstMessage = it },
            label = { Text("默认开场白 (First Message)") },
            minLines = 4,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = altGreetingText,
            onValueChange = { altGreetingText = it },
            label = { Text("多分支备用开场白 (Alternate Greetings，用 --- 分隔多条)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = mesExample,
            onValueChange = { mesExample = it },
            label = { Text("对话范例 (Mes Example)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = postHistory,
            onValueChange = { postHistory = it },
            label = { Text("角色专属后置文风指令 (Character Post-History Note)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = creatorNotes,
            onValueChange = { creatorNotes = it },
            label = { Text("创作者备注与触发词提示 (Creator Notes)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = tagsCsv,
            onValueChange = { tagsCsv = it },
            label = { Text("标签 (用逗号分隔)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("取消")
            }
            Button(
                onClick = {
                    val altList = altGreetingText.split("\n---\n")
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                    val altJson = JSONArray(altList).toString()
                    onSave(
                        initial.copy(
                            name = name.ifBlank { "未命名角色" },
                            subtitle = subtitle,
                            accentColorHex = accentHex,
                            description = description,
                            personality = personality,
                            scenario = scenario,
                            firstMessage = firstMessage.ifBlank { "你好，{{user}}！" },
                            alternateGreetingsJson = altJson,
                            mesExample = mesExample,
                            postHistoryInstructions = postHistory,
                            creatorNotes = creatorNotes,
                            tagsCsv = tagsCsv
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = SakuraPink),
                modifier = Modifier.weight(1f)
            ) {
                Text("保存角色卡", color = StageDeepNight, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}
