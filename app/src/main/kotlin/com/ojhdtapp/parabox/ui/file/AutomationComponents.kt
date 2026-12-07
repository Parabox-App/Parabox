package com.ojhdtapp.parabox.ui.file

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.toFormattedTime
import com.ojhdtapp.parabox.data.local.entity.AutomationActionType
import com.ojhdtapp.parabox.data.local.entity.AutomationCloudProvider
import com.ojhdtapp.parabox.data.local.entity.AutomationLogEntity
import com.ojhdtapp.parabox.data.local.entity.AutomationLogStatus
import com.ojhdtapp.parabox.data.local.entity.AutomationRuleEntity
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.ui.common.MyFilterChip
import me.saket.cascade.CascadeDropdownMenu

internal fun LazyListScope.workAutomationSection(
    state: FilePageState,
    horizontalPadding: Dp,
    cardColor: Color,
    onEvent: (FilePageEvent) -> Unit,
) {
    val rules = state.automationRules
    val runningLogsCount = state.automationLogs.count { it.status == AutomationLogStatus.RUNNING }

    item(key = "section_automation_header") {
        WorkSectionHeader(
            title = if (rules.isNotEmpty()) {
                val activeCount = rules.count { it.enabled }
                "自动化 ($activeCount/${rules.size})"
            } else {
                "自动化"
            },
            horizontalPadding = horizontalPadding,
        )
    }

    if (rules.isEmpty()) {
        item(key = "section_automation_empty") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding),
                shape = RoundedCornerShape(24.dp),
                color = cardColor,
                onClick = { onEvent(FilePageEvent.OpenCreateAutomationRule) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoMode,
                            contentDescription = "自动化",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "暂无自动化规则",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "按来源、类型或大小筛选新文件，自动下载或上传至云服务",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(onClick = { onEvent(FilePageEvent.OpenCreateAutomationRule) }) {
                        Text("新建规则")
                    }
                }
            }
        }
    } else {
        itemsIndexed(
            items = rules,
            key = { _, rule -> "automation_rule_${rule.ruleId}" },
        ) { index, rule ->
            val topRadius = if (index == 0) 24.dp else 3.dp
            val bottomRadius = if (index == rules.lastIndex) 24.dp else 3.dp
            AutomationRuleItem(
                modifier = Modifier
                    .padding(horizontal = horizontalPadding)
                    .clip(
                        RoundedCornerShape(
                            topStart = topRadius,
                            topEnd = topRadius,
                            bottomStart = bottomRadius,
                            bottomEnd = bottomRadius,
                        )
                    )
                    .animateItem(),
                rule = rule,
                containerColor = cardColor,
                connections = state.allConnectionOptions,
                chats = state.allChats,
                onClick = { onEvent(FilePageEvent.ShowAutomationRuleDetail(rule)) },
                onToggle = { enabled -> onEvent(FilePageEvent.ToggleAutomationRule(rule.ruleId, enabled)) },
                onEdit = { onEvent(FilePageEvent.OpenEditAutomationRule(rule)) },
                onDelete = { onEvent(FilePageEvent.DeleteAutomationRule(rule.ruleId)) },
            )
        }
    }

    item(key = "section_automation_footer") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (rules.isNotEmpty()) {
                TextButton(onClick = { onEvent(FilePageEvent.OpenCreateAutomationRule) }) {
                    Icon(
                        modifier = Modifier.size(18.dp),
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "新建规则")
                }
            }
            TextButton(onClick = { onEvent(FilePageEvent.OpenAutomationLogs(true)) }) {
                Icon(
                    modifier = Modifier.size(18.dp),
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = if (runningLogsCount > 0) "执行记录 ($runningLogsCount)" else "执行记录")
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AutomationRuleItem(
    modifier: Modifier = Modifier,
    rule: AutomationRuleEntity,
    containerColor: Color,
    connections: List<ConnectionFilterOption>,
    chats: List<Chat>,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var menuExpanded by rememberSaveable("rule_menu_${rule.ruleId}") { mutableStateOf(false) }

    val actionIcon = when (rule.actionType) {
        AutomationActionType.DOWNLOAD_AND_UPLOAD -> Icons.Outlined.CloudUpload
        AutomationActionType.DOWNLOAD_UPLOAD_AND_DELETE_LOCAL -> Icons.Outlined.CloudDone
        else -> Icons.Outlined.Download
    }
    val filterSummary = remember(rule, connections, chats) {
        buildRuleFilterSummary(rule, connections, chats)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuExpanded = true
                },
            ),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (rule.enabled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = actionIcon,
                    contentDescription = null,
                    tint = if (rule.enabled) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rule.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (rule.enabled) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = filterSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildActionSubtitle(rule),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (rule.enabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Switch(
                checked = rule.enabled,
                onCheckedChange = onToggle,
            )

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "更多操作",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CascadeDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("查看详情") },
                        leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("编辑规则") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("删除", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AutomationRuleEditorSheet(
    draft: AutomationRuleDraft,
    state: FilePageState,
    onUpdateDraft: (AutomationRuleDraft) -> Unit,
    onOpenChatPicker: () -> Unit,
    onRemoveChat: (Long) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val connections = state.allConnectionOptions.ifEmpty { state.availableConnections }
    val chatById = remember(state.allChats) { state.allChats.associateBy { it.chatId } }
    val selectableCategories = remember { WorkFileCategory.entries.filter { it != WorkFileCategory.ALL } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (draft.editingRuleId != null) "编辑自动化规则" else "新建自动化规则",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = draft.name,
                onValueChange = { onUpdateDraft(draft.copy(name = it)) },
                label = { Text("规则名称") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // 1. Source Connection Filter
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "文件来源扩展连接",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (connections.isEmpty()) {
                    Text(
                        text = "暂无扩展连接",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(connections, key = { "rule_conn_${it.connectionId}" }) { conn ->
                            val selected = conn.connectionId in draft.selectedConnectionIds
                            MyFilterChip(
                                selected = selected,
                                label = { Text(conn.name) },
                                onClick = {
                                    val next = if (selected) {
                                        draft.selectedConnectionIds - conn.connectionId
                                    } else {
                                        draft.selectedConnectionIds + conn.connectionId
                                    }
                                    onUpdateDraft(draft.copy(selectedConnectionIds = next))
                                },
                            )
                        }
                    }
                }
            }

            // 2. Source Chat Filter
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "文件来源会话",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "rule_add_chat_chip") {
                        MyFilterChip(
                            selected = false,
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text("添加会话")
                                }
                            },
                            onClick = onOpenChatPicker,
                        )
                    }
                    items(draft.selectedChatIds.toList(), key = { "rule_chat_$it" }) { chatId ->
                        val chatName = chatById[chatId]?.name ?: "会话 #$chatId"
                        MyFilterChip(
                            selected = true,
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Forum,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = chatName,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "移除",
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            },
                            onClick = { onRemoveChat(chatId) },
                        )
                    }
                }
            }

            // 3. File Type Filter
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "文件类型",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(selectableCategories, key = { "rule_cat_${it.name}" }) { cat ->
                        val selected = cat in draft.selectedCategories
                        MyFilterChip(
                            selected = selected,
                            label = { Text(cat.label) },
                            onClick = {
                                val next = if (selected) {
                                    draft.selectedCategories - cat
                                } else {
                                    draft.selectedCategories + cat
                                }
                                onUpdateDraft(draft.copy(selectedCategories = next))
                            },
                        )
                    }
                }
            }

            // 4. File Size Filter (MB)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "文件大小范围",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "preset_any") {
                        MyFilterChip(
                            selected = draft.minSizeText.isBlank() && draft.maxSizeText.isBlank(),
                            label = { Text("不限") },
                            onClick = {
                                onUpdateDraft(draft.copy(minSizeText = "", maxSizeText = "", sizeUnit = AutomationSizeUnit.MB))
                            },
                        )
                    }
                    listOf("10", "50", "100").forEach { mb ->
                        item(key = "preset_le_$mb") {
                            MyFilterChip(
                                selected = draft.minSizeText.isBlank() && draft.maxSizeText == mb,
                                label = { Text("≤ $mb MB") },
                                onClick = {
                                    onUpdateDraft(
                                        draft.copy(
                                            minSizeText = "",
                                            maxSizeText = mb,
                                            sizeUnit = AutomationSizeUnit.MB,
                                        )
                                    )
                                },
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = draft.minSizeText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                                onUpdateDraft(draft.copy(minSizeText = input, sizeUnit = AutomationSizeUnit.MB))
                            }
                        },
                        label = { Text("最小 (MB)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                    Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = draft.maxSizeText,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                                onUpdateDraft(draft.copy(maxSizeText = input, sizeUnit = AutomationSizeUnit.MB))
                            }
                        },
                        label = { Text("最大 (MB)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 5. Action Behavior
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "执行行为",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                val actions = listOf(
                    Triple(
                        AutomationActionType.DOWNLOAD_ONLY,
                        "自动下载到本地",
                        "收到匹配文件后自动加入下载队列并保存到本地",
                    ),
                    Triple(
                        AutomationActionType.DOWNLOAD_AND_UPLOAD,
                        "自动下载后上传到云服务",
                        "下载到本地后自动上传至已连接的云服务，并保留本地文件",
                    ),
                    Triple(
                        AutomationActionType.DOWNLOAD_UPLOAD_AND_DELETE_LOCAL,
                        "自动下载后上传到云服务，然后删除本地",
                        "下载并上传至云服务成功后自动删除本地副本，节省设备存储空间",
                    ),
                )
                actions.forEach { (actionCode, title, desc) ->
                    val selected = draft.actionType == actionCode
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (selected) {
                                    Modifier.border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        onClick = { onUpdateDraft(draft.copy(actionType = actionCode)) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onUpdateDraft(draft.copy(actionType = actionCode)) },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // 6. Target Cloud Provider (shown when upload action is selected)
            if (AutomationActionType.requiresCloudUpload(draft.actionType)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "目标云服务",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AutomationCloudProvider.AUTO to "自动选择",
                            AutomationCloudProvider.GOOGLE_DRIVE to "Google Drive",
                            AutomationCloudProvider.ONEDRIVE to "OneDrive",
                        ).forEach { (code, label) ->
                            item(key = "cloud_provider_$code") {
                                MyFilterChip(
                                    selected = draft.cloudProvider == code,
                                    label = { Text(label) },
                                    onClick = { onUpdateDraft(draft.copy(cloudProvider = code)) },
                                )
                            }
                        }
                    }
                    val targetSignedIn = when (draft.cloudProvider) {
                        AutomationCloudProvider.GOOGLE_DRIVE -> state.googleDrive.isSignedIn
                        AutomationCloudProvider.ONEDRIVE -> state.oneDrive.isSignedIn
                        else -> state.hasAnyCloudService
                    }
                    if (!targetSignedIn) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "目标云服务尚未登录，请先在「云服务」设置页完成登录，否则规则触发时将无法上传。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("取消")
                }
                Button(
                    onClick = onSave,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (draft.editingRuleId != null) "保存修改" else "创建规则")
                }
            }
        }
    }
}

@Composable
internal fun AutomationRuleDetailDialog(
    rule: AutomationRuleEntity,
    state: FilePageState,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val connMap = remember(state.allConnectionOptions, state.availableConnections) {
        (state.allConnectionOptions + state.availableConnections).associate { it.connectionId to it.name }
    }
    val chatMap = remember(state.allChats) { state.allChats.associate { it.chatId to it.name } }
    val ruleLogs = remember(state.automationLogs, rule.ruleId) {
        state.automationLogs.filter { it.ruleId == rule.ruleId }
    }
    val successCount = ruleLogs.count { it.status == AutomationLogStatus.SUCCESS }

    val connNames = rule.connectionIdList().map { connMap[it] ?: "连接 #$it" }
    val chatNames = rule.chatIdList().map { chatMap[it] ?: "会话 #$it" }
    val catNames = rule.fileCategoryList().map { name ->
        WorkFileCategory.entries.firstOrNull { it.name == name }?.label ?: name
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = rule.name,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = onToggle,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AutomationDetailRow("来源连接", if (connNames.isEmpty()) "全部连接" else connNames.joinToString("、"))
                AutomationDetailRow("来源会话", if (chatNames.isEmpty()) "全部会话" else chatNames.joinToString("、"))
                AutomationDetailRow("文件类型", if (catNames.isEmpty()) "全部类型" else catNames.joinToString("、"))
                AutomationDetailRow("文件大小", formatSizeRange(rule.minSizeBytes, rule.maxSizeBytes))
                AutomationDetailRow("执行行为", AutomationActionType.label(rule.actionType))
                if (AutomationActionType.requiresCloudUpload(rule.actionType)) {
                    AutomationDetailRow("目标云服务", AutomationCloudProvider.label(rule.cloudProvider))
                }
                AutomationDetailRow("更新时间", rule.updatedAt.toFormattedTime(context))

                if (ruleLogs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "执行记录",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    val displayLogs = ruleLogs.take(20)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        displayLogs.forEachIndexed { idx, log ->
                            val topRadius = if (idx == 0) 16.dp else 3.dp
                            val bottomRadius = if (idx == displayLogs.lastIndex) 16.dp else 3.dp
                            AutomationLogRow(
                                log = log,
                                shape = RoundedCornerShape(
                                    topStart = topRadius,
                                    topEnd = topRadius,
                                    bottomStart = bottomRadius,
                                    bottomEnd = bottomRadius,
                                ),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "删除",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "编辑",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AutomationLogsSheet(
    state: FilePageState,
    onSelectFilter: (AutomationLogFilterTab) -> Unit,
    onClearLogs: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val logs = state.filteredAutomationLogs

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "自动化执行记录",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (state.automationLogs.isNotEmpty()) {
                    TextButton(onClick = onClearLogs) {
                        Text("清空记录")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                items(AutomationLogFilterTab.entries) { tab ->
                    MyFilterChip(
                        selected = state.automationLogFilter == tab,
                        label = { Text(tab.label) },
                        onClick = { onSelectFilter(tab) },
                    )
                }
            }

            if (logs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "暂无自动化执行记录",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 28.dp),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    itemsIndexed(
                        items = logs,
                        key = { _, log -> log.logId },
                    ) { index, log ->
                        val topRadius = if (index == 0) 20.dp else 3.dp
                        val bottomRadius = if (index == logs.lastIndex) 20.dp else 3.dp
                        AutomationLogRow(
                            log = log,
                            shape = RoundedCornerShape(
                                topStart = topRadius,
                                topEnd = topRadius,
                                bottomStart = bottomRadius,
                                bottomEnd = bottomRadius,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutomationLogRow(
    log: AutomationLogEntity,
    shape: RoundedCornerShape,
) {
    val context = LocalContext.current
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        when (log.status) {
                            AutomationLogStatus.SUCCESS -> MaterialTheme.colorScheme.primaryContainer
                            AutomationLogStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.secondaryContainer
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                when (log.status) {
                    AutomationLogStatus.RUNNING -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    AutomationLogStatus.SUCCESS -> {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "成功",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = "失败",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = log.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = log.triggeredAt.toFormattedTime(context),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append("规则：")
                        append(log.ruleName)
                        if (log.fileSize > 0L) {
                            append(" · ")
                            append(FileUtil.formatFileSize(log.fileSize))
                        }
                        if (log.chatName.isNotBlank()) {
                            append(" · ")
                            append(log.chatName)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                log.detailMessage?.takeIf { it.isNotBlank() }?.let { detail ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (log.status == AutomationLogStatus.FAILED) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AutomationDetailRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(72.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun buildRuleFilterSummary(
    rule: AutomationRuleEntity,
    connections: List<ConnectionFilterOption>,
    chats: List<Chat>,
): String {
    val parts = mutableListOf<String>()
    val connIds = rule.connectionIdList()
    if (connIds.isNotEmpty()) {
        val connMap = connections.associate { it.connectionId to it.name }
        val first = connMap[connIds.first()] ?: "连接#${connIds.first()}"
        parts.add(if (connIds.size == 1) first else "$first 等${connIds.size}个连接")
    }
    val chatIds = rule.chatIdList()
    if (chatIds.isNotEmpty()) {
        val chatMap = chats.associate { it.chatId to it.name }
        val first = chatMap[chatIds.first()] ?: "会话#${chatIds.first()}"
        parts.add(if (chatIds.size == 1) first else "$first 等${chatIds.size}个会话")
    }
    val cats = rule.fileCategoryList()
    if (cats.isNotEmpty()) {
        val labels = cats.mapNotNull { name -> WorkFileCategory.entries.firstOrNull { it.name == name }?.label }
        if (labels.isNotEmpty()) {
            parts.add(labels.joinToString("/"))
        }
    }
    val sizeLabel = formatSizeRange(rule.minSizeBytes, rule.maxSizeBytes)
    if (sizeLabel != "不限") {
        parts.add(sizeLabel)
    }
    return if (parts.isEmpty()) "匹配全部接收文件" else parts.joinToString(" · ")
}

private fun buildActionSubtitle(rule: AutomationRuleEntity): String {
    val base = AutomationActionType.shortLabel(rule.actionType)
    return if (AutomationActionType.requiresCloudUpload(rule.actionType)) {
        "$base · ${AutomationCloudProvider.label(rule.cloudProvider)}"
    } else {
        base
    }
}

internal fun formatSizeRange(minBytes: Long?, maxBytes: Long?): String = when {
    minBytes != null && maxBytes != null -> "${FileUtil.formatFileSize(minBytes)} ~ ${FileUtil.formatFileSize(maxBytes)}"
    minBytes != null -> "≥ ${FileUtil.formatFileSize(minBytes)}"
    maxBytes != null -> "≤ ${FileUtil.formatFileSize(maxBytes)}"
    else -> "不限"
}
