package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ApiConnectionConfig
import com.example.data.AutoSummaryConfig
import com.example.data.CharacterCardEntity
import com.example.data.QuickActionEntity
import com.example.data.QuickActionType
import com.example.data.RegexRuleEntity
import com.example.data.SummaryWriteTarget
import com.example.data.TavernVariableEntity
import com.example.data.VariableScope
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DialogueBorderGlow
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.StageDeepNight
import com.example.ui.theme.StageElevatedCard
import com.example.ui.theme.StageMidnightSurface
import com.example.ui.theme.TextMutedSlate
import com.example.ui.theme.TextPrimarySnow
import com.example.ui.theme.TextSecondaryMist
import com.example.util.TavernRegexEngine
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TavernHelperBottomSheet(
    activeCharacter: CharacterCardEntity?,
    activeSessionId: String,
    apiConfig: ApiConnectionConfig,
    regexRules: List<RegexRuleEntity>,
    variables: List<TavernVariableEntity>,
    quickActions: List<QuickActionEntity>,
    enableHtmlStatusRender: Boolean,
    autoInjectVariables: Boolean,
    autoSummaryConfig: AutoSummaryConfig,
    isAutoSummarizing: Boolean,
    lastSummaryStatus: String?,
    onSaveRegexRule: (RegexRuleEntity) -> Unit,
    onToggleRegexRule: (RegexRuleEntity) -> Unit,
    onDeleteRegexRule: (String) -> Unit,
    onImportRegexJson: () -> Unit,
    onExportRegexJson: () -> Unit,
    onSaveVariable: (VariableScope, String, String) -> Unit,
    onDeleteVariable: (String) -> Unit,
    onToggleAutoInjectVariables: (Boolean) -> Unit,
    onSaveQuickAction: (QuickActionEntity) -> Unit,
    onToggleQuickAction: (QuickActionEntity) -> Unit,
    onDeleteQuickAction: (String) -> Unit,
    onExecuteQuickAction: (QuickActionEntity) -> Unit,
    onToggleHtmlRender: (Boolean) -> Unit,
    onUpdateAutoSummaryConfig: (AutoSummaryConfig) -> Unit,
    onRunSummaryNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) } // 0=正则, 1=变量, 2=快捷, 3=渲染与总结

    var editingRegex by remember { mutableStateOf<RegexRuleEntity?>(null) }
    var showNewRegex by remember { mutableStateOf(false) }

    var editingVar by remember { mutableStateOf<TavernVariableEntity?>(null) }
    var showNewVar by remember { mutableStateOf(false) }

    var editingQuickAction by remember { mutableStateOf<QuickActionEntity?>(null) }
    var showNewQuickAction by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StageMidnightSurface,
        shape = GeometricSheetShape,
        dragHandle = { GeometricSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 650.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "酒馆增强工具箱",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimarySnow
                    )
                    Text(
                        text = "正则引擎 · 分层变量与宏 · 快捷动作 · 沙箱状态栏与自动总结",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedSlate
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4-tab minimalist monochrome segmented bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf(
                    "正则 (${regexRules.count { it.enabled }})" to "helper_tab_regex",
                    "变量 (${variables.size})" to "helper_tab_vars",
                    "快捷 (${quickActions.count { it.enabled }})" to "helper_tab_quick",
                    "渲染与总结" to "helper_tab_summary"
                )
                tabs.forEachIndexed { idx, (title, tag) ->
                    val active = selectedTab == idx
                    GeometricChip(
                        backgroundColor = if (active) Color(0xFF232732) else Color(0xFF13151C),
                        isSelected = active,
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        onClick = { selectedTab = idx },
                        modifier = Modifier.testTag(tag)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (active) TextPrimarySnow else TextSecondaryMist
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = DialogueBorderGlow)
            Spacer(modifier = Modifier.height(12.dp))

            when (selectedTab) {
                0 -> RegexRulesTab(
                    activeCharacter = activeCharacter,
                    rules = regexRules,
                    onToggle = onToggleRegexRule,
                    onEdit = { editingRegex = it },
                    onDelete = onDeleteRegexRule,
                    onCreateNew = { showNewRegex = true },
                    onImportJson = onImportRegexJson,
                    onExportJson = onExportRegexJson
                )

                1 -> VariablesTab(
                    activeCharacter = activeCharacter,
                    activeSessionId = activeSessionId,
                    variables = variables,
                    autoInjectVariables = autoInjectVariables,
                    onToggleAutoInject = onToggleAutoInjectVariables,
                    onCreateNew = { showNewVar = true },
                    onEdit = { editingVar = it },
                    onDelete = onDeleteVariable
                )

                2 -> QuickActionsTab(
                    activeCharacter = activeCharacter,
                    actions = quickActions,
                    onToggle = onToggleQuickAction,
                    onEdit = { editingQuickAction = it },
                    onDelete = onDeleteQuickAction,
                    onExecute = onExecuteQuickAction,
                    onCreateNew = { showNewQuickAction = true },
                    onAddTemplate = onSaveQuickAction
                )

                3 -> FrontendAndSummaryTab(
                    apiConfig = apiConfig,
                    enableHtmlRender = enableHtmlStatusRender,
                    config = autoSummaryConfig,
                    isSummarizing = isAutoSummarizing,
                    lastStatus = lastSummaryStatus,
                    hasCharacter = activeCharacter != null,
                    onToggleHtmlRender = onToggleHtmlRender,
                    onUpdateConfig = onUpdateAutoSummaryConfig,
                    onRunSummaryNow = onRunSummaryNow
                )
            }
        }
    }

    if (showNewRegex || editingRegex != null) {
        RegexRuleEditorDialog(
            initial = editingRegex,
            activeCharacterId = activeCharacter?.id,
            activeCharacterName = activeCharacter?.name,
            onSave = { rule ->
                onSaveRegexRule(rule)
                showNewRegex = false
                editingRegex = null
            },
            onDismiss = {
                showNewRegex = false
                editingRegex = null
            }
        )
    }

    if (showNewVar || editingVar != null) {
        VariableEditorDialog(
            initial = editingVar,
            hasCharacter = activeCharacter != null,
            hasSession = activeSessionId.isNotBlank(),
            onSave = { scope, key, value ->
                onSaveVariable(scope, key, value)
                showNewVar = false
                editingVar = null
            },
            onDismiss = {
                showNewVar = false
                editingVar = null
            }
        )
    }

    if (showNewQuickAction || editingQuickAction != null) {
        QuickActionEditorDialog(
            initial = editingQuickAction,
            activeCharacterId = activeCharacter?.id,
            activeCharacterName = activeCharacter?.name,
            onSave = { action ->
                onSaveQuickAction(action)
                showNewQuickAction = false
                editingQuickAction = null
            },
            onDismiss = {
                showNewQuickAction = false
                editingQuickAction = null
            }
        )
    }
}

@Composable
private fun RegexRulesTab(
    activeCharacter: CharacterCardEntity?,
    rules: List<RegexRuleEntity>,
    onToggle: (RegexRuleEntity) -> Unit,
    onEdit: (RegexRuleEntity) -> Unit,
    onDelete: (String) -> Unit,
    onCreateNew: () -> Unit,
    onImportJson: () -> Unit,
    onExportJson: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCreateNew,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TextPrimarySnow,
                    contentColor = StageDeepNight
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag("add_regex_rule_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("新建正则", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onImportJson,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .testTag("import_regex_json_btn")
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, tint = TextPrimarySnow, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("导入 JSON", color = TextPrimarySnow, style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = onExportJson,
                enabled = rules.isNotEmpty(),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, tint = TextSecondaryMist, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("导出", color = TextSecondaryMist, style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (rules.isEmpty()) {
            GeometricSurface(
                backgroundColor = StageElevatedCard,
                borderColor = DialogueBorderGlow,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "暂无正则规则",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimarySnow
                    )
                    Text(
                        text = "支持导入 SillyTavern 正则 JSON，或手动添加规则以区分「仅显示清洗」与「仅提示词剥离（如发给 AI 前剥离 HTML 状态栏节省 Token）」。",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMist
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
            ) {
                items(rules, key = { it.id }) { rule ->
                    val scopeLabel = if (rule.characterId.isNullOrBlank()) {
                        "全局"
                    } else if (rule.characterId == activeCharacter?.id) {
                        "当前角色"
                    } else {
                        "角色专属"
                    }
                    val modeLabel = when {
                        rule.affectDisplay && rule.affectPrompt -> "显示 + 提示词"
                        rule.affectPrompt -> "仅提示词"
                        else -> "仅显示"
                    }
                    GeometricSurface(
                        backgroundColor = StageElevatedCard,
                        borderColor = DialogueBorderGlow,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (rule.enabled) TextPrimarySnow else TextMutedSlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "$scopeLabel · $modeLabel · ${if (rule.applyToAi) "AI" else ""}${if (rule.applyToUser && rule.applyToAi) "/" else ""}${if (rule.applyToUser) "玩家" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMutedSlate
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = rule.enabled,
                                        onCheckedChange = { onToggle(rule) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = StageDeepNight,
                                            checkedTrackColor = TextPrimarySnow
                                        )
                                    )
                                    IconButton(onClick = { onEdit(rule) }) {
                                        Icon(Icons.Default.Edit, contentDescription = "编辑正则", tint = TextSecondaryMist, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDelete(rule.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "删除正则", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = rule.findRegex,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp
                                ),
                                color = TextSecondaryMist,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VariablesTab(
    activeCharacter: CharacterCardEntity?,
    activeSessionId: String,
    variables: List<TavernVariableEntity>,
    autoInjectVariables: Boolean,
    onToggleAutoInject: (Boolean) -> Unit,
    onCreateNew: () -> Unit,
    onEdit: (TavernVariableEntity) -> Unit,
    onDelete: (String) -> Unit
) {
    var scopeFilter by remember { mutableStateOf<VariableScope?>(null) }

    val filteredVars = remember(variables, scopeFilter, activeCharacter?.id, activeSessionId) {
        variables.filter { v ->
            val matchesContext = when (v.scopeEnum) {
                VariableScope.GLOBAL -> true
                VariableScope.CHARACTER -> v.scopeId == activeCharacter?.id
                VariableScope.SESSION -> v.scopeId == activeSessionId
                VariableScope.MESSAGE -> true
            }
            matchesContext && (scopeFilter == null || v.scopeEnum == scopeFilter)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        GeometricSurface(
            backgroundColor = Color(0xFF13151C),
            borderColor = DialogueBorderGlow,
            shape = RoundedCornerShape(11.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "自动注入可见变量到提示词",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimarySnow
                    )
                    Text(
                        text = "带 $ 前缀的元数据键自动隐藏，仅用于前端状态栏",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = TextMutedSlate
                    )
                }
                Switch(
                    checked = autoInjectVariables,
                    onCheckedChange = onToggleAutoInject,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = StageDeepNight,
                        checkedTrackColor = TextPrimarySnow
                    )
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
                val filterOptions = listOf(
                    null to "全部",
                    VariableScope.SESSION to "存档",
                    VariableScope.CHARACTER to "角色",
                    VariableScope.GLOBAL to "全局"
                )
                filterOptions.forEach { (scope, label) ->
                    val active = scopeFilter == scope
                    GeometricChip(
                        backgroundColor = if (active) Color(0xFF232732) else Color(0xFF12141A),
                        isSelected = active,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        onClick = { scopeFilter = scope }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) TextPrimarySnow else TextSecondaryMist
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onCreateNew,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TextPrimarySnow,
                    contentColor = StageDeepNight
                ),
                shape = RoundedCornerShape(9.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("add_variable_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("新增", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "可用宏：{{getvar::键}}  {{setvar::键::值}}  {{addvar::键::1}}  {{format_variables}}",
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp
            ),
            color = TextMutedSlate
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredVars.isEmpty()) {
            GeometricSurface(
                backgroundColor = StageElevatedCard,
                borderColor = DialogueBorderGlow,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "当前作用域下暂无变量。点击「新增」可记录好感度、地点、物品栏，或使用 \$meta 前缀保存仅前端可见的隐藏变量。",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMist
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 350.dp)
            ) {
                items(filteredVars, key = { it.id }) { item ->
                    GeometricSurface(
                        backgroundColor = StageElevatedCard,
                        borderColor = DialogueBorderGlow,
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.varKey,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = TextPrimarySnow
                                    )
                                    Text(
                                        text = item.scopeEnum.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = TextSecondaryMist,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFF12141A))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                    if (item.isHiddenMeta) {
                                        Text(
                                            text = "仅前端",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = TextMutedSlate,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(Color(0xFF12141A))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.varValue,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondaryMist,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row {
                                IconButton(onClick = { onEdit(item) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "编辑变量", tint = TextSecondaryMist, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDelete(item.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "删除变量", tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionsTab(
    activeCharacter: CharacterCardEntity?,
    actions: List<QuickActionEntity>,
    onToggle: (QuickActionEntity) -> Unit,
    onEdit: (QuickActionEntity) -> Unit,
    onDelete: (String) -> Unit,
    onExecute: (QuickActionEntity) -> Unit,
    onCreateNew: () -> Unit,
    onAddTemplate: (QuickActionEntity) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCreateNew,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TextPrimarySnow,
                    contentColor = StageDeepNight
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag("add_quick_action_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("新建快捷按钮", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Quick optional templates (user clicks explicitly to add)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("常用模板：", style = MaterialTheme.typography.labelSmall, color = TextMutedSlate)
            GeometricChip(
                backgroundColor = Color(0xFF13151C),
                shape = RoundedCornerShape(7.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                onClick = {
                    onAddTemplate(
                        QuickActionEntity(
                            id = "qa_${System.currentTimeMillis()}",
                            label = "推进剧情",
                            characterId = null,
                            actionType = QuickActionType.SEND_MESSAGE.name,
                            payload = "*时间向前推移，周围的气氛悄然变化，请继续推进当前场景的剧情发展。*"
                        )
                    )
                }
            ) {
                Text("+ 推进剧情", style = MaterialTheme.typography.labelSmall, color = TextSecondaryMist)
            }
            GeometricChip(
                backgroundColor = Color(0xFF13151C),
                shape = RoundedCornerShape(7.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                onClick = {
                    onAddTemplate(
                        QuickActionEntity(
                            id = "qa_${System.currentTimeMillis() + 1}",
                            label = "立即总结",
                            characterId = null,
                            actionType = QuickActionType.RUN_SUMMARY.name,
                            payload = ""
                        )
                    )
                }
            ) {
                Text("+ 立即总结", style = MaterialTheme.typography.labelSmall, color = TextSecondaryMist)
            }
            GeometricChip(
                backgroundColor = Color(0xFF13151C),
                shape = RoundedCornerShape(7.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                onClick = {
                    onAddTemplate(
                        QuickActionEntity(
                            id = "qa_${System.currentTimeMillis() + 2}",
                            label = "查看状态",
                            characterId = null,
                            actionType = QuickActionType.SEND_MESSAGE.name,
                            payload = "(OOC: 请简要汇报 {{char}} 当前的心境、位置与关键状态。)"
                        )
                    )
                }
            ) {
                Text("+ 查看状态", style = MaterialTheme.typography.labelSmall, color = TextSecondaryMist)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (actions.isEmpty()) {
            GeometricSurface(
                backgroundColor = StageElevatedCard,
                borderColor = DialogueBorderGlow,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "暂无快捷动作按钮。创建后会自动展示在聊天输入框上方，支持一键发送指令、填入模板、更新变量或触发后台剧情总结。",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondaryMist
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
            ) {
                items(actions, key = { it.id }) { action ->
                    val scopeLabel = if (action.characterId.isNullOrBlank()) "全局"
                    else if (action.characterId == activeCharacter?.id) "当前角色" else "角色专属"
                    GeometricSurface(
                        backgroundColor = StageElevatedCard,
                        borderColor = DialogueBorderGlow,
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = action.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (action.enabled) TextPrimarySnow else TextMutedSlate
                                )
                                Text(
                                    text = "$scopeLabel · ${action.actionTypeEnum.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMutedSlate
                                )
                                if (action.payload.isNotBlank()) {
                                    Text(
                                        text = action.payload,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondaryMist,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onExecute(action) }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "立即执行", tint = TextPrimarySnow, modifier = Modifier.size(19.dp))
                                }
                                Switch(
                                    checked = action.enabled,
                                    onCheckedChange = { onToggle(action) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = StageDeepNight,
                                        checkedTrackColor = TextPrimarySnow
                                    )
                                )
                                IconButton(onClick = { onEdit(action) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "编辑", tint = TextSecondaryMist, modifier = Modifier.size(17.dp))
                                }
                                IconButton(onClick = { onDelete(action.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "删除", tint = CrimsonAlert, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FrontendAndSummaryTab(
    apiConfig: ApiConnectionConfig,
    enableHtmlRender: Boolean,
    config: AutoSummaryConfig,
    isSummarizing: Boolean,
    lastStatus: String?,
    hasCharacter: Boolean,
    onToggleHtmlRender: (Boolean) -> Unit,
    onUpdateConfig: (AutoSummaryConfig) -> Unit,
    onRunSummaryNow: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section 1: Sandboxed HTML Status Bar Renderer
        GeometricSurface(
            backgroundColor = StageElevatedCard,
            borderColor = DialogueBorderGlow,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Widgets,
                            contentDescription = null,
                            tint = TextPrimarySnow,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "前端 HTML/CSS/JS 状态栏沙箱渲染",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimarySnow
                            )
                            Text(
                                text = "自动识别对话中的 HTML 状态面板并以隔离 WebView 渲染",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = TextSecondaryMist
                            )
                        }
                    }
                    Switch(
                        checked = enableHtmlRender,
                        onCheckedChange = onToggleHtmlRender,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StageDeepNight,
                            checkedTrackColor = TextPrimarySnow
                        ),
                        modifier = Modifier.testTag("toggle_html_render_switch")
                    )
                }
                Text(
                    text = "安全策略：禁用本地文件读取与外网请求，仅开放受控变量与快捷交互桥接（兼容 TavernHelper 基础接口）。",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = TextMutedSlate
                )
            }
        }

        // Section 2: Background Silent Auto-Summary Engine
        GeometricSurface(
            backgroundColor = StageElevatedCard,
            borderColor = DialogueBorderGlow,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = TextPrimarySnow,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "后台静默自动剧情总结",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimarySnow
                            )
                            Text(
                                text = "独立后台协程提炼长对话记忆，不阻塞正常聊天",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = TextSecondaryMist
                            )
                        }
                    }
                    Switch(
                        checked = config.enabled,
                        onCheckedChange = { onUpdateConfig(config.copy(enabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StageDeepNight,
                            checkedTrackColor = TextPrimarySnow
                        ),
                        modifier = Modifier.testTag("toggle_auto_summary_switch")
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = DialogueBorderGlow)

                // Trigger interval slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("自动触发间隔", style = MaterialTheme.typography.labelMedium, color = TextSecondaryMist)
                        Text(
                            "每 ${config.everyNTurns} 条消息触发一次",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimarySnow,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = config.everyNTurns.toFloat(),
                        onValueChange = {
                            onUpdateConfig(config.copy(everyNTurns = it.roundToInt().coerceIn(4, 24)))
                        },
                        valueRange = 4f..24f,
                        steps = 9,
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimarySnow,
                            activeTrackColor = TextPrimarySnow,
                            inactiveTrackColor = DialogueBorderGlow
                        )
                    )
                }

                // Write target selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("总结写入目标", style = MaterialTheme.typography.labelMedium, color = TextSecondaryMist)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryWriteTarget.entries.forEach { target ->
                            val selected = config.writeTarget == target
                            GeometricChip(
                                backgroundColor = if (selected) Color(0xFF232732) else Color(0xFF12141A),
                                isSelected = selected,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                onClick = { onUpdateConfig(config.copy(writeTarget = target)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = target.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) TextPrimarySnow else TextSecondaryMist,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Summary model picker (follow active or pick imported lightweight model)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "总结专用模型（留空则跟随当前对话模型）",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondaryMist
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GeometricChip(
                            backgroundColor = if (config.summaryModel.isBlank()) Color(0xFF232732) else Color(0xFF12141A),
                            isSelected = config.summaryModel.isBlank(),
                            shape = RoundedCornerShape(7.dp),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                            onClick = { onUpdateConfig(config.copy(summaryModel = "")) }
                        ) {
                            Text(
                                text = "跟随当前模型",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (config.summaryModel.isBlank()) TextPrimarySnow else TextSecondaryMist
                            )
                        }
                        apiConfig.availableCustomModels.forEach { modelId ->
                            val selected = config.summaryModel == modelId
                            GeometricChip(
                                backgroundColor = if (selected) Color(0xFF232732) else Color(0xFF12141A),
                                isSelected = selected,
                                shape = RoundedCornerShape(7.dp),
                                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp),
                                onClick = { onUpdateConfig(config.copy(summaryModel = modelId)) }
                            ) {
                                Text(
                                    text = modelId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) TextPrimarySnow else TextSecondaryMist,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = config.summaryPrompt,
                    onValueChange = { onUpdateConfig(config.copy(summaryPrompt = it)) },
                    label = { Text("总结指令模板") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!lastStatus.isNullOrBlank()) {
                    Text(
                        text = lastStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldActive
                    )
                }

                Button(
                    onClick = onRunSummaryNow,
                    enabled = hasCharacter && !isSummarizing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TextPrimarySnow,
                        contentColor = StageDeepNight
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag("run_summary_now_btn")
                ) {
                    if (isSummarizing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = StageDeepNight
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("正在后台总结剧情…", fontWeight = FontWeight.SemiBold)
                    } else {
                        Text("立即后台总结当前剧情", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun RegexRuleEditorDialog(
    initial: RegexRuleEntity?,
    activeCharacterId: String?,
    activeCharacterName: String?,
    onSave: (RegexRuleEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var findRegex by remember { mutableStateOf(initial?.findRegex ?: "") }
    var replaceString by remember { mutableStateOf(initial?.replaceString ?: "") }
    var bindToChar by remember { mutableStateOf(!initial?.characterId.isNullOrBlank()) }
    var applyToAi by remember { mutableStateOf(initial?.applyToAi ?: true) }
    var applyToUser by remember { mutableStateOf(initial?.applyToUser ?: false) }
    var affectDisplay by remember { mutableStateOf(initial?.affectDisplay ?: true) }
    var affectPrompt by remember { mutableStateOf(initial?.affectPrompt ?: false) }
    var testInput by remember { mutableStateOf("") }
    var testPreview by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StageMidnightSurface,
        title = {
            Text(
                text = if (initial == null) "新建正则规则" else "编辑正则规则",
                color = TextPrimarySnow
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("规则名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = findRegex,
                    onValueChange = { findRegex = it },
                    label = { Text("匹配正则 (支持 /pattern/gis 或标准正则)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = replaceString,
                    onValueChange = { replaceString = it },
                    label = { Text("替换为 (留空表示清除，支持 \$1 / {{match}})") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ToggleFilterChip("仅显示生效", affectDisplay, { affectDisplay = !affectDisplay }, Modifier.weight(1f))
                    ToggleFilterChip("提示词生效", affectPrompt, { affectPrompt = !affectPrompt }, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ToggleFilterChip("作用于 AI 回复", applyToAi, { applyToAi = !applyToAi }, Modifier.weight(1f))
                    ToggleFilterChip("作用于玩家输入", applyToUser, { applyToUser = !applyToUser }, Modifier.weight(1f))
                }

                if (activeCharacterId != null) {
                    ToggleFilterChip(
                        label = if (bindToChar) "作用域：仅绑定「${activeCharacterName ?: "当前角色"}」" else "作用域：全局生效",
                        selected = bindToChar,
                        onClick = { bindToChar = !bindToChar },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Live regex tester
                OutlinedTextField(
                    value = testInput,
                    onValueChange = { testInput = it },
                    label = { Text("实时测试样本（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        val res = TavernRegexEngine.testSingleRule(testInput, findRegex, replaceString)
                        testPreview = res.fold(
                            onSuccess = { "替换结果：$it" },
                            onFailure = { "正则语法错误：${it.localizedMessage}" }
                        )
                    }
                ) {
                    Text("测试匹配效果", color = TextPrimarySnow)
                }
                if (testPreview != null) {
                    Text(
                        text = testPreview!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondaryMist
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (findRegex.isBlank()) return@Button
                    onSave(
                        RegexRuleEntity(
                            id = initial?.id ?: "regex_${System.currentTimeMillis()}",
                            name = name.trim().ifBlank { "未命名正则" },
                            characterId = if (bindToChar) activeCharacterId else null,
                            findRegex = findRegex.trim(),
                            replaceString = replaceString,
                            enabled = initial?.enabled ?: true,
                            applyToUser = applyToUser,
                            applyToAi = applyToAi,
                            affectDisplay = affectDisplay,
                            affectPrompt = affectPrompt,
                            minDepth = initial?.minDepth ?: 0,
                            maxDepth = initial?.maxDepth ?: 999,
                            orderIndex = initial?.orderIndex ?: 100
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TextPrimarySnow,
                    contentColor = StageDeepNight
                )
            ) {
                Text("保存", fontWeight = FontWeight.SemiBold)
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
private fun VariableEditorDialog(
    initial: TavernVariableEntity?,
    hasCharacter: Boolean,
    hasSession: Boolean,
    onSave: (VariableScope, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedScope by remember {
        mutableStateOf(
            initial?.scopeEnum ?: when {
                hasSession -> VariableScope.SESSION
                hasCharacter -> VariableScope.CHARACTER
                else -> VariableScope.GLOBAL
            }
        )
    }
    var varKey by remember { mutableStateOf(initial?.varKey ?: "") }
    var varValue by remember { mutableStateOf(initial?.varValue ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StageMidnightSurface,
        title = {
            Text(
                text = if (initial == null) "新增变量" else "编辑变量",
                color = TextPrimarySnow
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val scopes = listOf(
                        VariableScope.SESSION to hasSession,
                        VariableScope.CHARACTER to hasCharacter,
                        VariableScope.GLOBAL to true
                    )
                    scopes.forEach { (scope, enabled) ->
                        ToggleFilterChip(
                            label = scope.badge,
                            selected = selectedScope == scope,
                            onClick = { if (enabled) selectedScope = scope },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = varKey,
                    onValueChange = { varKey = it },
                    label = { Text("变量名（\$开头将仅用于前端，不发给 AI）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = varValue,
                    onValueChange = { varValue = it },
                    label = { Text("变量值（支持文本、数字或 JSON）") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val k = varKey.trim()
                    if (k.isNotEmpty()) {
                        onSave(selectedScope, k, varValue)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TextPrimarySnow,
                    contentColor = StageDeepNight
                )
            ) {
                Text("保存", fontWeight = FontWeight.SemiBold)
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
private fun QuickActionEditorDialog(
    initial: QuickActionEntity?,
    activeCharacterId: String?,
    activeCharacterName: String?,
    onSave: (QuickActionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var actionType by remember { mutableStateOf(initial?.actionTypeEnum ?: QuickActionType.SEND_MESSAGE) }
    var payload by remember { mutableStateOf(initial?.payload ?: "") }
    var bindToChar by remember { mutableStateOf(!initial?.characterId.isNullOrBlank()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StageMidnightSurface,
        title = {
            Text(
                text = if (initial == null) "新建快捷按钮" else "编辑快捷按钮",
                color = TextPrimarySnow
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("按钮名称（建议 2~6 字）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("触发行为", style = MaterialTheme.typography.labelMedium, color = TextSecondaryMist)
                    QuickActionType.entries.forEach { t ->
                        val active = actionType == t
                        GeometricChip(
                            backgroundColor = if (active) Color(0xFF232732) else Color(0xFF12141A),
                            isSelected = active,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            onClick = { actionType = t },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(t.label, style = MaterialTheme.typography.labelMedium, color = TextPrimarySnow)
                                Text(t.desc, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), color = TextMutedSlate)
                            }
                        }
                    }
                }

                if (actionType != QuickActionType.RUN_SUMMARY) {
                    val hint = when (actionType) {
                        QuickActionType.SET_VARIABLE -> "变量表达式（如：好感度+=5 或 地点=咖啡馆）"
                        else -> "指令内容（支持 {{char}}、{{user}}、{{getvar::...}}）"
                    }
                    OutlinedTextField(
                        value = payload,
                        onValueChange = { payload = it },
                        label = { Text(hint) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (activeCharacterId != null) {
                    ToggleFilterChip(
                        label = if (bindToChar) "仅当前角色「${activeCharacterName ?: ""}」显示" else "全局显示",
                        selected = bindToChar,
                        onClick = { bindToChar = !bindToChar },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanLabel = label.trim()
                    if (cleanLabel.isNotEmpty()) {
                        onSave(
                            QuickActionEntity(
                                id = initial?.id ?: "qa_${System.currentTimeMillis()}",
                                label = cleanLabel,
                                characterId = if (bindToChar) activeCharacterId else null,
                                actionType = actionType.name,
                                payload = payload.trim(),
                                enabled = initial?.enabled ?: true,
                                orderIndex = initial?.orderIndex ?: 100
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = TextPrimarySnow,
                    contentColor = StageDeepNight
                )
            ) {
                Text("保存", fontWeight = FontWeight.SemiBold)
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
private fun ToggleFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GeometricChip(
        backgroundColor = if (selected) Color(0xFF232732) else Color(0xFF12141A),
        isSelected = selected,
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) TextPrimarySnow else TextSecondaryMist,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
