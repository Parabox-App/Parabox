package com.ojhdtapp.parabox.ui.common

import android.net.Uri
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewChatBottomSheet(
    state: MainSharedState.NewChatSheetState,
    onEvent: (MainSharedEvent) -> Unit,
    onChatReady: (Chat) -> Unit,
) {
    if (!state.visible) return

    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val editingChat = state.editingChat
    var selectedTab by remember(editingChat?.chatId) {
        mutableStateOf(
            if (editingChat != null) MainSharedState.NewChatSheetTab.COMPILE_CHAT
            else state.initialTab
        )
    }

    // Start Chat state
    var contactQuery by remember(editingChat?.chatId) { mutableStateOf("") }
    val selectedContacts = remember(editingChat?.chatId) { mutableStateListOf<Contact>() }
    var groupName by remember(editingChat?.chatId) { mutableStateOf("") }

    // Compile Chat state
    var chatQuery by remember(editingChat?.chatId) { mutableStateOf("") }
    var compiledName by remember(editingChat?.chatId) { mutableStateOf(editingChat?.name.orEmpty()) }
    var compiledAvatarUri by remember(editingChat?.chatId) {
        mutableStateOf<Uri?>(
            (editingChat?.avatar?.getModel() as? Uri)
                ?: (editingChat?.avatar?.getModel() as? String)?.takeIf { it.isNotBlank() }?.let(Uri::parse)
        )
    }
    var hasPickedCustomAvatar by remember(editingChat?.chatId) { mutableStateOf(false) }
    val selectedChats = remember(editingChat?.chatId, state.chats) {
        mutableStateListOf<Chat>().apply {
            if (editingChat != null) {
                val subIds = editingChat.subChatIds.toSet()
                addAll(state.chats.filter { it.chatId in subIds })
            }
        }
    }

    var localError by remember(state.errorMessage, selectedTab) {
        mutableStateOf(state.errorMessage)
    }
    LaunchedEffect(state.errorMessage) {
        localError = state.errorMessage
    }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            compiledAvatarUri = uri
            hasPickedCustomAvatar = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = { onEvent(MainSharedEvent.DismissNewChatSheet) },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Segmented Button: 发起会话 / 编集会话
            val tabs = listOf(
                MainSharedState.NewChatSheetTab.START_CHAT to (stringResource(R.string.new_contact) to Icons.Outlined.PersonAdd),
                MainSharedState.NewChatSheetTab.COMPILE_CHAT to (stringResource(R.string.msg_compiled_chat_tab) to Icons.Outlined.Forum),
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth(),
            ) {
                tabs.forEachIndexed { index, (tab, labelAndIcon) ->
                    val (label, icon) = labelAndIcon
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = {
                            if (editingChat == null) {
                                selectedTab = tab
                                localError = null
                            }
                        },
                        enabled = editingChat == null || tab == MainSharedState.NewChatSheetTab.COMPILE_CHAT,
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        icon = {},
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(SegmentedButtonDefaults.IconSize),
                            )
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = selectedTab,
                label = "new_chat_tab_content",
                modifier = Modifier.fillMaxWidth(),
            ) { tab ->
                when (tab) {
                    MainSharedState.NewChatSheetTab.START_CHAT -> {
                        StartChatSection(
                            contacts = state.contacts,
                            extensionNames = state.extensionNameMap,
                            query = contactQuery,
                            onQueryChange = { contactQuery = it },
                            selectedContacts = selectedContacts,
                            onToggleContact = { contact ->
                                localError = null
                                if (selectedContacts.any { it.contactId == contact.contactId }) {
                                    selectedContacts.removeAll { it.contactId == contact.contactId }
                                } else {
                                    selectedContacts.add(contact)
                                }
                            },
                            groupName = groupName,
                            onGroupNameChange = { groupName = it },
                        )
                    }

                    MainSharedState.NewChatSheetTab.COMPILE_CHAT -> {
                        CompileChatSection(
                            chats = state.chats.filter { it.chatId != editingChat?.chatId },
                            extensionNames = state.extensionNameMap,
                            query = chatQuery,
                            onQueryChange = { chatQuery = it },
                            compiledName = compiledName,
                            onCompiledNameChange = {
                                compiledName = it
                                localError = null
                            },
                            avatarModel = compiledAvatarUri ?: selectedChats.firstOrNull()?.avatar?.getModel(),
                            onPickAvatar = {
                                avatarPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            selectedChats = selectedChats,
                            onToggleChat = { chat ->
                                localError = null
                                if (selectedChats.any { it.chatId == chat.chatId }) {
                                    selectedChats.removeAll { it.chatId == chat.chatId }
                                } else {
                                    selectedChats.add(chat)
                                }
                            },
                        )
                    }
                }
            }

            // Inline error message
            AnimatedVisibility(visible = !localError.isNullOrBlank()) {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, start = 4.dp, end = 4.dp),
                    text = localError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Confirm Button
            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                enabled = !state.isSubmitting,
                shape = RoundedCornerShape(24.dp),
                onClick = {
                    when (selectedTab) {
                        MainSharedState.NewChatSheetTab.START_CHAT -> {
                            if (selectedContacts.isEmpty()) {
                                localError = context.getString(R.string.msg_error_select_at_least_one_contact)
                                return@Button
                            }
                            val distinctExtensions = selectedContacts
                                .map { it.pkg to it.connectionId }
                                .distinct()
                            if (distinctExtensions.size > 1) {
                                localError = context.getString(R.string.msg_error_contacts_same_connection)
                                return@Button
                            }
                            localError = null
                            onEvent(
                                MainSharedEvent.SubmitStartChat(
                                    contacts = selectedContacts.toList(),
                                    groupName = groupName.trim().ifBlank { null },
                                    onSuccess = onChatReady,
                                )
                            )
                        }

                        MainSharedState.NewChatSheetTab.COMPILE_CHAT -> {
                            if (selectedChats.isEmpty()) {
                                localError = context.getString(R.string.msg_error_select_at_least_one_sub_chat)
                                return@Button
                            }
                            val resolvedName = compiledName.trim()
                                .ifBlank { selectedChats.joinToString("、") { it.name }.take(24) }
                            localError = null
                            onEvent(
                                MainSharedEvent.SubmitCompiledChat(
                                    name = resolvedName,
                                    customAvatarSourceUri = if (hasPickedCustomAvatar) compiledAvatarUri else null,
                                    existingAvatar = if (!hasPickedCustomAvatar) editingChat?.avatar else null,
                                    subChatIds = selectedChats.map { it.chatId },
                                    editingChatId = editingChat?.chatId,
                                    onSuccess = onChatReady,
                                )
                            )
                        }
                    }
                },
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = when {
                            selectedTab == MainSharedState.NewChatSheetTab.START_CHAT -> stringResource(R.string.new_contact)
                            editingChat != null -> stringResource(R.string.msg_save_compiled_chat)
                            else -> stringResource(R.string.msg_create_compiled_chat)
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun StartChatSection(
    contacts: List<Contact>,
    extensionNames: Map<Long, String>,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedContacts: List<Contact>,
    onToggleContact: (Contact) -> Unit,
    groupName: String,
    onGroupNameChange: (String) -> Unit,
) {
    val filteredContacts = remember(contacts, query, extensionNames) {
        val q = query.trim()
        if (q.isEmpty()) {
            contacts
        } else {
            contacts.filter { c ->
                c.name.contains(q, ignoreCase = true) ||
                    c.uid.contains(q, ignoreCase = true) ||
                    extensionNames[c.connectionId].orEmpty().contains(q, ignoreCase = true)
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            placeholder = { Text(text = stringResource(R.string.msg_search_contacts)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.padding(start = 20.dp, end = 4.dp),
                )
            },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "clear")
                    }
                }
            } else null,
        )

        AnimatedVisibility(visible = selectedContacts.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(selectedContacts, key = { it.contactId }) { contact ->
                    InputChip(
                        selected = true,
                        onClick = { onToggleContact(contact) },
                        label = {
                            Text(
                                text = contact.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        avatar = {
                            CommonAvatar(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(LocalAvatarShape.current),
                                model = CommonAvatarModel(contact.avatar.getModel(), contact.name),
                                backgroundColor = MaterialTheme.colorScheme.primary,
                                textColor = MaterialTheme.colorScheme.onPrimary,
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "remove",
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
            }
        }

        AnimatedVisibility(visible = selectedContacts.size > 1) {
            OutlinedTextField(
                value = groupName,
                onValueChange = onGroupNameChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text(text = stringResource(R.string.msg_group_name_optional)) },
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp, max = 300.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            if (filteredContacts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.msg_no_contacts_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(filteredContacts, key = { it.contactId }) { contact ->
                        val isSelected = selectedContacts.any { it.contactId == contact.contactId }
                        val extLabel = extensionNames[contact.connectionId] ?: contact.pkg.substringAfterLast('.')
                        SelectableEntityRow(
                            avatarModel = contact.avatar.getModel(),
                            title = contact.name,
                            subtitle = extLabel,
                            selected = isSelected,
                            onClick = { onToggleContact(contact) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompileChatSection(
    chats: List<Chat>,
    extensionNames: Map<Long, String>,
    query: String,
    onQueryChange: (String) -> Unit,
    compiledName: String,
    onCompiledNameChange: (String) -> Unit,
    avatarModel: Any?,
    onPickAvatar: () -> Unit,
    selectedChats: List<Chat>,
    onToggleChat: (Chat) -> Unit,
) {
    val filteredChats = remember(chats, query, extensionNames) {
        val q = query.trim()
        if (q.isEmpty()) {
            chats
        } else {
            chats.filter { c ->
                c.name.contains(q, ignoreCase = true) ||
                    c.uid.contains(q, ignoreCase = true) ||
                    c.extensionId?.let { extensionNames[it] }.orEmpty().contains(q, ignoreCase = true)
            }
        }
    }

    var showEditNameDialog by remember { mutableStateOf(false) }
    var editingNameDraft by remember { mutableStateOf(compiledName) }

    if (showEditNameDialog) {
        ParaboxAlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            title = { Text(text = stringResource(R.string.msg_edit_chat_name)) },
            text = {
                OutlinedTextField(
                    value = editingNameDraft,
                    onValueChange = { editingNameDraft = it },
                    singleLine = true,
                    placeholder = { Text(text = stringResource(R.string.msg_enter_chat_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCompiledNameChange(editingNameDraft.trim())
                        showEditNameDialog = false
                    },
                ) {
                    Text(text = stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text(text = stringResource(R.string.cancel))
                }
            },
        )
    }

    val displayName = compiledName.trim()
        .ifBlank { selectedChats.joinToString("、") { it.name }.take(24) }
    val hasDisplayName = displayName.isNotBlank()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Hero Avatar with Edit badge (matching AccountStatusPanel)
        Box(
            modifier = Modifier
                .size(76.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onPickAvatar,
                ),
            contentAlignment = Alignment.Center,
        ) {
            CommonAvatar(
                modifier = Modifier
                    .size(68.dp)
                    .clip(LocalAvatarShape.current),
                model = CommonAvatarModel(
                    model = avatarModel,
                    name = displayName.ifBlank { stringResource(R.string.msg_new_chat_avatar_fallback) },
                ),
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                textColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(26.dp)
                    .border(2.dp, MaterialTheme.colorScheme.surfaceContainerLow, CircleShape),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "pick avatar",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Editable compiled chat title row (matching AccountStatusPanel)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    editingNameDraft = compiledName
                    showEditNameDialog = true
                }
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = if (hasDisplayName) displayName else stringResource(R.string.msg_unnamed_chat),
                style = MaterialTheme.typography.titleLarge,
                color = if (hasDisplayName) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                modifier = Modifier.size(16.dp),
                imageVector = Icons.Outlined.Edit,
                contentDescription = "edit chat name",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            placeholder = { Text(text = stringResource(R.string.msg_search_existing_chats)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.padding(start = 20.dp, end = 4.dp),
                )
            },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "clear")
                    }
                }
            } else null,
        )

        AnimatedVisibility(visible = selectedChats.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                items(selectedChats, key = { it.chatId }) { chat ->
                    InputChip(
                        selected = true,
                        onClick = { onToggleChat(chat) },
                        label = {
                            Text(
                                text = chat.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        avatar = {
                            CommonAvatar(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(LocalAvatarShape.current),
                                model = CommonAvatarModel(chat.avatar.getModel(), chat.name),
                                backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                                textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "remove",
                                modifier = Modifier.size(16.dp),
                            )
                        },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 160.dp, max = 260.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
        ) {
            if (filteredChats.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.msg_no_chats_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(filteredChats, key = { it.chatId }) { chat ->
                        val isSelected = selectedChats.any { it.chatId == chat.chatId }
                        val extLabel = when {
                            chat.subChatIds.isNotEmpty() -> stringResource(R.string.msg_compiled_chat_count, chat.subChatIds.size)
                            chat.extensionId != null -> extensionNames[chat.extensionId] ?: chat.pkg.substringAfterLast('.')
                            else -> chat.pkg.substringAfterLast('.')
                        }
                        SelectableEntityRow(
                            avatarModel = chat.avatar.getModel(),
                            title = chat.name,
                            subtitle = extLabel,
                            selected = isSelected,
                            onClick = { onToggleChat(chat) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableEntityRow(
    avatarModel: Any?,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bgColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val titleColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
    val subColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CommonAvatar(
            modifier = Modifier
                .size(40.dp)
                .clip(LocalAvatarShape.current),
            model = CommonAvatarModel(avatarModel, title),
            backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
            textColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(22.dp),
        )
    }
}
