package com.ojhdtapp.parabox.ui.message.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.PopupProperties
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.core.util.toFormattedTime
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.parabox.domain.model.filter.MessageFilter
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import com.ojhdtapp.parabox.ui.common.EmptySearchResultItem
import com.ojhdtapp.parabox.ui.common.MyFilterChip
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel
import kotlinx.coroutines.flow.Flow
import me.saket.cascade.CascadeDropdownMenu

internal data class HighlightedSnippet(
    val text: String,
    val matchRanges: List<IntRange>,
)

internal fun buildHighlightedSnippet(
    content: String,
    query: String,
    maxContextBefore: Int = 18,
): HighlightedSnippet {
    val normalized = content.replace('\n', ' ').trim()
    val trimmedQuery = query.trim()
    if (normalized.isEmpty() || trimmedQuery.isEmpty()) {
        return HighlightedSnippet(normalized, emptyList())
    }
    val firstIdx = normalized.indexOf(trimmedQuery, ignoreCase = true)
    if (firstIdx < 0) {
        return HighlightedSnippet(normalized, emptyList())
    }
    val displayText = if (firstIdx > maxContextBefore) {
        "…" + normalized.substring(firstIdx - maxContextBefore)
    } else {
        normalized
    }
    val ranges = mutableListOf<IntRange>()
    var searchStart = 0
    while (searchStart < displayText.length) {
        val found = displayText.indexOf(trimmedQuery, startIndex = searchStart, ignoreCase = true)
        if (found < 0) break
        ranges.add(found until (found + trimmedQuery.length))
        searchStart = found + trimmedQuery.length
    }
    return HighlightedSnippet(displayText, ranges)
}

@Composable
private fun rememberHighlightedText(
    content: String,
    query: String,
    highlightColor: Color,
): AnnotatedString = remember(content, query, highlightColor) {
    val snippet = buildHighlightedSnippet(content, query)
    buildAnnotatedString {
        if (snippet.matchRanges.isEmpty()) {
            append(snippet.text)
            return@buildAnnotatedString
        }
        var cursor = 0
        snippet.matchRanges.forEach { range ->
            if (range.first > cursor) {
                append(snippet.text.substring(cursor, range.first))
            }
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = highlightColor)) {
                append(snippet.text.substring(range.first, range.last + 1))
            }
            cursor = range.last + 1
        }
        if (cursor < snippet.text.length) {
            append(snippet.text.substring(cursor))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatSearchPanel(
    modifier: Modifier = Modifier,
    searchState: MessagePageState.ChatSearchState,
    contactPagingDataFlow: Flow<PagingData<ContactWithExtensionInfo>>,
    onEvent: (MessagePageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showSenderPicker by rememberSaveable { mutableStateOf(false) }

    if (showSenderPicker) {
        ChatSenderPickerDialog(
            contactPagingDataFlow = contactPagingDataFlow,
            onDismiss = { showSenderPicker = false },
            onSelect = { filter ->
                showSenderPicker = false
                onEvent(MessagePageEvent.UpdateChatSearchSenderFilter(filter))
            },
        )
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 4-dimensional M3 FilterChip bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 1. Sender Filter
                val senderSelected = searchState.senderFilter !is MessageFilter.SenderFilter.All
                MyFilterChip(
                    selected = senderSelected,
                    label = {
                        Text(
                            text = searchState.senderFilter.getLabel(context)
                                ?: stringResource(id = searchState.senderFilter.labelResId),
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = if (senderSelected) Icons.Outlined.Close else Icons.Outlined.ArrowDropDown,
                            contentDescription = "sender_filter",
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    },
                ) {
                    if (senderSelected) {
                        onEvent(MessagePageEvent.UpdateChatSearchSenderFilter(MessageFilter.SenderFilter.All))
                    } else {
                        showSenderPicker = true
                    }
                }

                // 2. Date Filter
                var dateMenuExpanded by rememberSaveable { mutableStateOf(false) }
                val dateSelected = searchState.dateFilter !is MessageFilter.DateFilter.All
                Box(modifier = Modifier.wrapContentSize()) {
                    MyFilterChip(
                        selected = dateSelected,
                        label = {
                            Text(
                                text = searchState.dateFilter.getLabel(context)
                                    ?: stringResource(id = searchState.dateFilter.labelResId),
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDropDown,
                                contentDescription = "date_filter",
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                    ) {
                        dateMenuExpanded = true
                    }
                    CascadeDropdownMenu(
                        expanded = dateMenuExpanded,
                        onDismissRequest = { dateMenuExpanded = false },
                        properties = PopupProperties(
                            dismissOnBackPress = true,
                            dismissOnClickOutside = true,
                            focusable = true,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.time_filter_all_label)) },
                            onClick = {
                                dateMenuExpanded = false
                                onEvent(MessagePageEvent.UpdateChatSearchDateFilter(MessageFilter.DateFilter.All))
                            },
                        )
                        MessageFilter.DateFilter.allFilterList.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(text = preset.label ?: stringResource(id = preset.labelResId)) },
                                onClick = {
                                    dateMenuExpanded = false
                                    onEvent(MessagePageEvent.UpdateChatSearchDateFilter(preset))
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(text = stringResource(R.string.msg_custom)) },
                            onClick = {
                                dateMenuExpanded = false
                                onMainSharedEvent(
                                    MainSharedEvent.PickDateRange { range ->
                                        if (range != null) {
                                            onEvent(
                                                MessagePageEvent.UpdateChatSearchDateFilter(
                                                    MessageFilter.DateFilter.Custom(
                                                        timestampStart = range.first,
                                                        timestampEnd = range.second,
                                                    )
                                                )
                                            )
                                        }
                                    }
                                )
                            },
                        )
                    }
                }

                // 3. Content Type Filter
                var typeMenuExpanded by rememberSaveable { mutableStateOf(false) }
                val typeSelected = searchState.contentTypeFilter !is MessageFilter.ContentTypeFilter.All
                Box(modifier = Modifier.wrapContentSize()) {
                    MyFilterChip(
                        selected = typeSelected,
                        label = {
                            Text(
                                text = searchState.contentTypeFilter.getLabel(context)
                                    ?: stringResource(id = searchState.contentTypeFilter.labelResId),
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDropDown,
                                contentDescription = "type_filter",
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                    ) {
                        typeMenuExpanded = true
                    }
                    CascadeDropdownMenu(
                        expanded = typeMenuExpanded,
                        onDismissRequest = { typeMenuExpanded = false },
                        properties = PopupProperties(
                            dismissOnBackPress = true,
                            dismissOnClickOutside = true,
                            focusable = true,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(R.string.msg_all_types)) },
                            onClick = {
                                typeMenuExpanded = false
                                onEvent(
                                    MessagePageEvent.UpdateChatSearchContentTypeFilter(
                                        MessageFilter.ContentTypeFilter.All
                                    )
                                )
                            },
                        )
                        MessageFilter.ContentTypeFilter.allFilterList.forEach { typeFilter ->
                            DropdownMenuItem(
                                text = { Text(text = stringResource(id = typeFilter.labelResId)) },
                                onClick = {
                                    typeMenuExpanded = false
                                    onEvent(MessagePageEvent.UpdateChatSearchContentTypeFilter(typeFilter))
                                },
                            )
                        }
                    }
                }

                // 4. Source Extension Filter
                var extMenuExpanded by rememberSaveable { mutableStateOf(false) }
                val extSelected = searchState.extensionFilter !is MessageFilter.ExtensionFilter.All
                Box(modifier = Modifier.wrapContentSize()) {
                    MyFilterChip(
                        selected = extSelected,
                        label = {
                            Text(
                                text = searchState.extensionFilter.getLabel(context)
                                    ?: stringResource(id = searchState.extensionFilter.labelResId),
                            )
                        },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDropDown,
                                contentDescription = "extension_filter",
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        },
                    ) {
                        extMenuExpanded = true
                    }
                    CascadeDropdownMenu(
                        expanded = extMenuExpanded,
                        onDismissRequest = { extMenuExpanded = false },
                        properties = PopupProperties(
                            dismissOnBackPress = true,
                            dismissOnClickOutside = true,
                            focusable = true,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(R.string.msg_all_extensions)) },
                            onClick = {
                                extMenuExpanded = false
                                onEvent(
                                    MessagePageEvent.UpdateChatSearchExtensionFilter(
                                        MessageFilter.ExtensionFilter.All
                                    )
                                )
                            },
                        )
                        searchState.availableExtensions.forEach { (extId, extName) ->
                            DropdownMenuItem(
                                text = { Text(text = extName) },
                                onClick = {
                                    extMenuExpanded = false
                                    onEvent(
                                        MessagePageEvent.UpdateChatSearchExtensionFilter(
                                            MessageFilter.ExtensionFilter.Custom(
                                                extensionName = extName,
                                                extensionId = extId,
                                            )
                                        )
                                    )
                                },
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (!searchState.hasActiveCriteria) {
                    item(key = "search_prompt") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.msg_search_chat_history_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    // Section 1: Local DB results
                    val showLocalHeader = searchState.localLoadState == LoadState.LOADING ||
                        searchState.localResults.isNotEmpty()
                    if (showLocalHeader) {
                        item(key = "local_header") {
                            Text(
                                text = stringResource(R.string.msg_local_results_count, searchState.localResults.size),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            )
                        }
                    }
                    if (searchState.localLoadState == LoadState.LOADING) {
                        itemsIndexed(listOf(0, 1, 2), key = { idx, _ -> "local_loading_$idx" }) { index, _ ->
                            val topRadius = if (index == 0) 24.dp else 4.dp
                            val bottomRadius = if (index == 2) 24.dp else 4.dp
                            EmptySearchResultItem(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = topRadius,
                                            topEnd = topRadius,
                                            bottomStart = bottomRadius,
                                            bottomEnd = bottomRadius,
                                        )
                                    ),
                                hasSubtitle = true,
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = searchState.localResults,
                            key = { _, item -> "local_${item.message.messageId}" },
                        ) { index, item ->
                            val topRadius = if (index == 0) 24.dp else 4.dp
                            val bottomRadius = if (index == searchState.localResults.lastIndex) 24.dp else 4.dp
                            ChatSearchMessageItem(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = topRadius,
                                            topEnd = topRadius,
                                            bottomStart = bottomRadius,
                                            bottomEnd = bottomRadius,
                                        )
                                    ),
                                item = item,
                                query = searchState.query,
                                onClick = {
                                    keyboardController?.hide()
                                    onEvent(
                                        MessagePageEvent.JumpToMessage(
                                            messageId = item.message.messageId,
                                            uid = item.message.uid,
                                            timestamp = item.message.timestamp,
                                        )
                                    )
                                },
                            )
                        }
                    }

                    // Section 2: Remote extension supplemental results
                    val showRemoteSection = searchState.remoteLoadState == LoadState.LOADING ||
                        searchState.remoteResults.isNotEmpty()
                    if (showRemoteSection) {
                        item(key = "remote_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (searchState.remoteLoadState == LoadState.LOADING) {
                                        stringResource(R.string.msg_searching_remote_history)
                                    } else {
                                        stringResource(R.string.msg_remote_results_count, searchState.remoteResults.size)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                AnimatedVisibility(
                                    visible = searchState.remoteLoadState == LoadState.LOADING,
                                    enter = fadeIn(),
                                    exit = fadeOut(),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                    )
                                }
                            }
                        }
                    }
                    if (searchState.remoteLoadState == LoadState.LOADING) {
                        itemsIndexed(listOf(0, 1), key = { idx, _ -> "remote_loading_$idx" }) { index, _ ->
                            val topRadius = if (index == 0) 24.dp else 4.dp
                            val bottomRadius = if (index == 1) 24.dp else 4.dp
                            EmptySearchResultItem(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = topRadius,
                                            topEnd = topRadius,
                                            bottomStart = bottomRadius,
                                            bottomEnd = bottomRadius,
                                        )
                                    ),
                                hasSubtitle = true,
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = searchState.remoteResults,
                            key = { _, item -> "remote_${item.message.messageId}" },
                        ) { index, item ->
                            val topRadius = if (index == 0) 24.dp else 4.dp
                            val bottomRadius = if (index == searchState.remoteResults.lastIndex) 24.dp else 4.dp
                            ChatSearchMessageItem(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = topRadius,
                                            topEnd = topRadius,
                                            bottomStart = bottomRadius,
                                            bottomEnd = bottomRadius,
                                        )
                                    ),
                                item = item,
                                query = searchState.query,
                                onClick = {
                                    keyboardController?.hide()
                                    onEvent(
                                        MessagePageEvent.JumpToMessage(
                                            messageId = item.message.messageId,
                                            uid = item.message.uid,
                                            timestamp = item.message.timestamp,
                                        )
                                    )
                                },
                            )
                        }
                    }

                    // Empty state when both local and remote finished empty
                    if (searchState.localLoadState != LoadState.LOADING &&
                        searchState.remoteLoadState != LoadState.LOADING &&
                        searchState.localResults.isEmpty() &&
                        searchState.remoteResults.isEmpty()
                    ) {
                        item(key = "no_results") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.no_search_result),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatSearchMessageItem(
    modifier: Modifier = Modifier,
    item: ChatPageUiModel.MessageWithSender,
    query: String,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val highlightedContent = rememberHighlightedText(
        content = item.message.contentString.ifBlank { stringResource(R.string.msg_non_text_placeholder) },
        query = query,
        highlightColor = MaterialTheme.colorScheme.primary,
    )
    val senderName = if (item.message.sentByMe && item.sender.name.isBlank()) stringResource(R.string.msg_me) else item.sender.name
    val formattedTime = remember(item.message.timestamp) {
        item.message.timestamp.toFormattedTime(context)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        tonalElevation = 0.dp,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CommonAvatar(
                modifier = Modifier
                    .size(40.dp)
                    .clip(LocalAvatarShape.current)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                model = CommonAvatarModel(
                    model = item.sender.avatar.getModel(),
                    name = senderName,
                ),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = senderName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = highlightedContent,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ChatSenderPickerDialog(
    contactPagingDataFlow: Flow<PagingData<ContactWithExtensionInfo>>,
    onDismiss: () -> Unit,
    onSelect: (MessageFilter.SenderFilter) -> Unit,
) {
    val contacts = contactPagingDataFlow.collectAsLazyPagingItems()
    val filterQueryState = rememberTextFieldState()
    val filterQuery = filterQueryState.text.toString()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                val meLabel = stringResource(R.string.msg_me)
                Text(
                    text = stringResource(R.string.msg_select_sender),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    state = filterQueryState,
                    modifier = Modifier.fillMaxWidth(),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    placeholder = { Text(stringResource(R.string.msg_filter_chat_members_hint)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                    },
                    shape = RoundedCornerShape(16.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (filterQuery.isBlank() || meLabel.contains(filterQuery, ignoreCase = true)) {
                        item(key = "sender_me") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelect(
                                            MessageFilter.SenderFilter.Custom(
                                                senderName = meLabel,
                                                senderId = -1L,
                                                sentByMeOnly = true,
                                            )
                                        )
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.msg_me_sent_by_self),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    items(count = contacts.itemCount) { index ->
                        val entry = contacts[index] ?: return@items
                        val contact = entry.contact
                        if (filterQuery.isNotBlank() &&
                            !contact.name.contains(filterQuery, ignoreCase = true) &&
                            !contact.uid.contains(filterQuery, ignoreCase = true)
                        ) {
                            return@items
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelect(
                                        MessageFilter.SenderFilter.Custom(
                                            senderName = contact.name,
                                            senderId = contact.contactId,
                                            senderUid = contact.uid,
                                        )
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CommonAvatar(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(LocalAvatarShape.current)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                model = CommonAvatarModel(
                                    model = contact.avatar.getModel(),
                                    name = contact.name,
                                ),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = contact.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(text = stringResource(id = R.string.cancel))
                    }
                }
            }
        }
    }
}
