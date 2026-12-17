package com.ojhdtapp.parabox.ui.file

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun LazyListScope.workAutomationSection(
    state: FilePageState,
    horizontalPadding: Dp,
    cardColor: Color,
    onEvent: (FilePageEvent) -> Unit,
) {
    val rules = state.automationRules
    val runningLogsCount = state.automationLogs.count { it.status == AutomationLogStatus.RUNNING }

    item(key = "section_automation_header") {
        val activeCount = rules.count { it.enabled }
        WorkSectionHeader(
            title = stringResource(R.string.file_automation_header),
            badgeText = if (rules.isNotEmpty()) "$activeCount/${rules.size}" else null,
            badgeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            badgeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            horizontalPadding = horizontalPadding,
        )
    }

    if (rules.isEmpty()) {
        item(key = "section_automation_empty") {
            val motionScheme = MaterialTheme.motionScheme
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (isPressed) 0.985f else 1f,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "automation_empty_press_scale",
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    },
                shape = RoundedCornerShape(24.dp),
                color = cardColor,
                interactionSource = interactionSource,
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
                            .size(50.dp)
                            .clip(MaterialShapes.SoftBurst.toShape())
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoMode,
                            contentDescription = stringResource(R.string.file_automation_header),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.file_automation_empty_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.file_automation_empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = { onEvent(FilePageEvent.OpenCreateAutomationRule) },
                        shape = CircleShape,
                    ) {
                        Text(stringResource(R.string.file_automation_create_rule_short))
                    }
                }
            }
        }
    } else {
        itemsIndexed(
            items = rules,
            key = { _, rule -> "automation_rule_${rule.ruleId}" },
        ) { index, rule ->
            val motionScheme = MaterialTheme.motionScheme
            val topRadius = if (index == 0) 24.dp else 4.dp
            val bottomRadius = if (index == rules.lastIndex) 24.dp else 4.dp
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
                    .animateItem(
                        fadeInSpec = motionScheme.fastEffectsSpec(),
                        fadeOutSpec = motionScheme.fastEffectsSpec(),
                        placementSpec = motionScheme.defaultSpatialSpec(),
                    ),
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
                    Text(text = stringResource(R.string.file_automation_create_rule_short))
                }
            }
            TextButton(onClick = { onEvent(FilePageEvent.OpenAutomationLogs(true)) }) {
                Icon(
                    modifier = Modifier.size(18.dp),
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (runningLogsCount > 0) {
                        stringResource(R.string.file_automation_logs_count, runningLogsCount)
                    } else {
                        stringResource(R.string.file_automation_logs)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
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
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "automation_rule_press_scale",
    )
    var menuExpanded by rememberSaveable("rule_menu_${rule.ruleId}") { mutableStateOf(false) }

    val actionIcon = when (rule.actionType) {
        AutomationActionType.DOWNLOAD_AND_UPLOAD -> Icons.Outlined.CloudUpload
        AutomationActionType.DOWNLOAD_UPLOAD_AND_DELETE_LOCAL -> Icons.Outlined.CloudDone
        else -> Icons.Outlined.Download
    }
    val filterSummary = remember(rule, connections, chats) {
        buildRuleFilterSummary(context, rule, connections, chats)
    }
    val iconContainerColor by animateColorAsState(
        targetValue = if (rule.enabled) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "automation_icon_bg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (rule.enabled) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "automation_icon_tint",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .combinedClickable(
                interactionSource = interactionSource,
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
                    .size(46.dp)
                    .clip(if (rule.enabled) MaterialShapes.Clover4Leaf.toShape() else CircleShape)
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = actionIcon,
                    contentDescription = null,
                    tint = iconTint,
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
                    text = buildActionSubtitle(context, rule),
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
                        contentDescription = stringResource(R.string.file_cd_more_actions),
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CascadeDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    shape = RoundedCornerShape(22.dp),
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.file_action_view_details)) },
                        leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.file_automation_edit_rule_short)) },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.file_action_delete), color = MaterialTheme.colorScheme.error) },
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
                text = stringResource(
                    if (draft.editingRuleId != null) R.string.file_automation_edit_rule_title
                    else R.string.file_automation_create_rule_title
                ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = draft.name,
                onValueChange = { onUpdateDraft(draft.copy(name = it)) },
                label = { Text(stringResource(R.string.file_automation_rule_name)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // 1. Source Connection Filter
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.file_automation_source_connection),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (connections.isEmpty()) {
                    Text(
                        text = stringResource(R.string.file_automation_no_connections),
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
                    text = stringResource(R.string.file_automation_source_chat),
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
                                    Text(stringResource(R.string.file_automation_add_chat))
                                }
                            },
                            onClick = onOpenChatPicker,
                        )
                    }
                    items(draft.selectedChatIds.toList(), key = { "rule_chat_$it" }) { chatId ->
                        val chatName = chatById[chatId]?.name ?: stringResource(R.string.file_chat_id_fallback, chatId)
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
                                        contentDescription = stringResource(R.string.file_cd_remove),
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
                    text = stringResource(R.string.file_automation_file_type),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(selectableCategories, key = { "rule_cat_${it.name}" }) { cat ->
                        val selected = cat in draft.selectedCategories
                        MyFilterChip(
                            selected = selected,
                            label = { Text(stringResource(cat.labelRes)) },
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
                    text = stringResource(R.string.file_automation_file_size_range),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "preset_any") {
                        MyFilterChip(
                            selected = draft.minSizeText.isBlank() && draft.maxSizeText.isBlank(),
                            label = { Text(stringResource(R.string.file_automation_size_unlimited)) },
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
                        label = { Text(stringResource(R.string.file_automation_min_size_mb)) },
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
                        label = { Text(stringResource(R.string.file_automation_max_size_mb)) },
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
                    text = stringResource(R.string.file_automation_action_behavior),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                val actions = listOf(
                    Triple(
                        AutomationActionType.DOWNLOAD_ONLY,
                        stringResource(R.string.file_automation_action_download_only),
                        stringResource(R.string.file_automation_action_download_only_desc),
                    ),
                    Triple(
                        AutomationActionType.DOWNLOAD_AND_UPLOAD,
                        stringResource(R.string.file_automation_action_download_and_upload),
                        stringResource(R.string.file_automation_action_download_and_upload_desc),
                    ),
                    Triple(
                        AutomationActionType.DOWNLOAD_UPLOAD_AND_DELETE_LOCAL,
                        stringResource(R.string.file_automation_action_download_upload_delete_local_full),
                        stringResource(R.string.file_automation_action_download_upload_delete_local_desc),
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
                        text = stringResource(R.string.file_automation_target_cloud),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    val autoSelectLabel = stringResource(R.string.file_automation_cloud_auto_short)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            AutomationCloudProvider.AUTO to autoSelectLabel,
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
                                    text = stringResource(R.string.file_automation_cloud_not_signed_in_warning),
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
                    Text(stringResource(R.string.file_action_cancel))
                }
                Button(
                    onClick = onSave,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        stringResource(
                            if (draft.editingRuleId != null) R.string.file_action_save_changes
                            else R.string.file_automation_create_rule_button
                        )
                    )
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

    val connNames = rule.connectionIdList().map { connMap[it] ?: context.getString(R.string.file_connection_id_fallback, it) }
    val chatNames = rule.chatIdList().map { chatMap[it] ?: context.getString(R.string.file_chat_id_fallback, it) }
    val catNames = rule.fileCategoryList().map { name ->
        WorkFileCategory.entries.firstOrNull { it.name == name }?.let { context.getString(it.labelRes) } ?: name
    }
    val listSep = stringResource(R.string.file_list_separator)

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
                AutomationDetailRow(
                    stringResource(R.string.file_detail_source_connection),
                    if (connNames.isEmpty()) stringResource(R.string.file_automation_all_connections) else connNames.joinToString(listSep),
                )
                AutomationDetailRow(
                    stringResource(R.string.file_detail_source_chat),
                    if (chatNames.isEmpty()) stringResource(R.string.file_automation_all_chats) else chatNames.joinToString(listSep),
                )
                AutomationDetailRow(
                    stringResource(R.string.file_automation_file_type),
                    if (catNames.isEmpty()) stringResource(R.string.file_automation_all_types) else catNames.joinToString(listSep),
                )
                AutomationDetailRow(
                    stringResource(R.string.file_automation_file_size),
                    formatSizeRange(context, rule.minSizeBytes, rule.maxSizeBytes),
                )
                AutomationDetailRow(
                    stringResource(R.string.file_automation_action_behavior),
                    stringResource(AutomationActionType.labelRes(rule.actionType)),
                )
                if (AutomationActionType.requiresCloudUpload(rule.actionType)) {
                    AutomationDetailRow(
                        stringResource(R.string.file_automation_target_cloud),
                        stringResource(AutomationCloudProvider.labelRes(rule.cloudProvider)),
                    )
                }
                AutomationDetailRow(
                    stringResource(R.string.file_automation_updated_at),
                    rule.updatedAt.toFormattedTime(context),
                )

                if (ruleLogs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.file_automation_logs),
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
                        contentDescription = stringResource(R.string.file_action_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.file_action_edit),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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
                    text = stringResource(R.string.file_automation_logs_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (state.automationLogs.isNotEmpty()) {
                    TextButton(onClick = onClearLogs) {
                        Text(stringResource(R.string.file_automation_clear_logs))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                val tabs = AutomationLogFilterTab.entries
                tabs.forEachIndexed { index, tab ->
                    val selected = state.automationLogFilter == tab
                    val shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        tabs.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    TonalToggleButton(
                        checked = selected,
                        onCheckedChange = { onSelectFilter(tab) },
                        shapes = shapes,
                        colors = ToggleButtonDefaults.tonalToggleButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                    ) {
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (logs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.file_automation_logs_empty),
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
                    .size(38.dp)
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
                        LoadingIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    AutomationLogStatus.SUCCESS -> {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = stringResource(R.string.file_automation_status_success),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = stringResource(R.string.file_automation_status_failed),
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
                        append(context.getString(R.string.file_automation_log_rule_prefix, log.ruleName))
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
    context: Context,
    rule: AutomationRuleEntity,
    connections: List<ConnectionFilterOption>,
    chats: List<Chat>,
): String {
    val parts = mutableListOf<String>()
    val connIds = rule.connectionIdList()
    if (connIds.isNotEmpty()) {
        val connMap = connections.associate { it.connectionId to it.name }
        val first = connMap[connIds.first()] ?: context.getString(R.string.file_connection_id_fallback, connIds.first())
        parts.add(
            if (connIds.size == 1) first
            else context.getString(R.string.file_automation_connections_summary, first, connIds.size)
        )
    }
    val chatIds = rule.chatIdList()
    if (chatIds.isNotEmpty()) {
        val chatMap = chats.associate { it.chatId to it.name }
        val first = chatMap[chatIds.first()] ?: context.getString(R.string.file_chat_id_fallback, chatIds.first())
        parts.add(
            if (chatIds.size == 1) first
            else context.getString(R.string.file_automation_chats_summary, first, chatIds.size)
        )
    }
    val cats = rule.fileCategoryList()
    if (cats.isNotEmpty()) {
        val labels = cats.mapNotNull { name ->
            WorkFileCategory.entries.firstOrNull { it.name == name }?.let { context.getString(it.labelRes) }
        }
        if (labels.isNotEmpty()) {
            parts.add(labels.joinToString("/"))
        }
    }
    if (rule.minSizeBytes != null || rule.maxSizeBytes != null) {
        parts.add(formatSizeRange(context, rule.minSizeBytes, rule.maxSizeBytes))
    }
    return if (parts.isEmpty()) context.getString(R.string.file_automation_match_all_files) else parts.joinToString(" · ")
}

private fun buildActionSubtitle(context: Context, rule: AutomationRuleEntity): String {
    val base = AutomationActionType.shortLabel(context, rule.actionType)
    return if (AutomationActionType.requiresCloudUpload(rule.actionType)) {
        "$base · ${AutomationCloudProvider.label(context, rule.cloudProvider)}"
    } else {
        base
    }
}

internal fun formatSizeRange(context: Context, minBytes: Long?, maxBytes: Long?): String = when {
    minBytes != null && maxBytes != null -> "${FileUtil.formatFileSize(minBytes)} ~ ${FileUtil.formatFileSize(maxBytes)}"
    minBytes != null -> "≥ ${FileUtil.formatFileSize(minBytes)}"
    maxBytes != null -> "≤ ${FileUtil.formatFileSize(maxBytes)}"
    else -> context.getString(R.string.file_automation_size_unlimited)
}
