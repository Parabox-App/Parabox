package com.ojhdtapp.parabox.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.core.util.splitKeeping
import com.ojhdtapp.parabox.domain.model.filter.ChatFilter
import com.ojhdtapp.parabox.domain.model.filter.MessageFilter
import com.ojhdtapp.parabox.domain.use_case.Query.Companion.SEARCH_RECENT_DATA_NUM
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import kotlinx.coroutines.launch
import me.saket.cascade.CascadeDropdownMenu

enum class SearchContentType {
    RECENT, TYPING, DONE
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SearchContent(
    modifier: Modifier = Modifier,
    layoutType: LayoutType,
    state: MainSharedState,
    onEvent: (e: MainSharedEvent) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val searchPageState by remember(state.search) {
        derivedStateOf {
            when {
                state.search.showRecent && state.search.query.isBlank() -> SearchContentType.RECENT
                state.search.showRecent && state.search.query.isNotBlank() -> SearchContentType.TYPING
                else -> SearchContentType.DONE
            }
        }
    }
    AnimatedContent(
        targetState = searchPageState,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(animationSpec = motionScheme.fastEffectsSpec()) +
                scaleIn(
                    initialScale = 0.98f,
                    animationSpec = motionScheme.fastSpatialSpec(),
                )) togetherWith
                fadeOut(animationSpec = motionScheme.fastEffectsSpec())
        },
        label = "search_pages",
    ) { pageType ->
        when (pageType) {
            SearchContentType.RECENT -> {
                RecentSearchContent(
                    layoutType = layoutType,
                    state = state.search,
                    onEvent = onEvent,
                )
            }

            SearchContentType.TYPING -> {
                TypingSearchContent(
                    layoutType = layoutType,
                    state = state.search,
                    onEvent = onEvent,
                )
            }

            SearchContentType.DONE -> {
                DoneSearchContent(
                    layoutType = layoutType,
                    state = state.search,
                    onEvent = onEvent,
                )
            }
        }
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun RecentSearchContent(
    modifier: Modifier = Modifier,
    layoutType: LayoutType,
    state: MainSharedState.Search,
    onEvent: (e: MainSharedEvent) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val primaryColor = MaterialTheme.colorScheme.primary
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)

    val isAllEmpty = state.recentQuery.isEmpty() && state.recentQueryState != LoadState.LOADING &&
        state.chat.result.isEmpty() && state.chat.loadState != LoadState.LOADING &&
        state.contact.result.isEmpty() && state.contact.loadState != LoadState.LOADING &&
        state.message.result.isEmpty() && state.message.loadState != LoadState.LOADING

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (isAllEmpty) {
            item(key = "recent_empty") {
                SearchEmptyState(
                    message = stringResource(R.string.msg_search_parabox),
                )
            }
        }

        if (state.recentQuery.isNotEmpty()) {
            item(key = "recent_query_header") {
                SearchSectionHeader(
                    title = stringResource(R.string.msg_recent_searches),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
            item(key = "recent_query_pills") {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.recentQuery.forEach { query ->
                        RecentQueryPill(
                            text = query.value,
                            onClick = { onEvent(MainSharedEvent.SearchConfirm(query.value)) },
                            onDelete = { onEvent(MainSharedEvent.DeleteRecentQuery(query.id)) },
                        )
                    }
                }
            }
        }

        if (state.contact.result.isNotEmpty()) {
            item(key = "recent_contacts_header") {
                SearchSectionHeader(
                    title = stringResource(R.string.msg_recent_contacts),
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 8.dp,
                    ),
                )
            }
            item(key = "recent_contacts_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 6.dp),
                ) {
                    items(
                        items = state.contact.result,
                        key = { "recent_contact_${it.contactId}" },
                    ) { contact ->
                        SearchResultItemVertical(
                            modifier = Modifier.animateItem(
                                fadeInSpec = motionScheme.fastEffectsSpec(),
                                fadeOutSpec = motionScheme.fastEffectsSpec(),
                                placementSpec = motionScheme.defaultSpatialSpec(),
                            ),
                            avatarModel = contact.avatar.getModel(),
                            title = buildHighlightedText(
                                text = contact.name,
                                query = state.query,
                                highlightColor = primaryColor,
                                highlightBackground = highlightBg,
                            ),
                            subTitle = null,
                        ) {
                            onEvent(MainSharedEvent.LoadContactDetailDialog(contact.contactId))
                        }
                    }
                }
            }
        }

        if (state.chat.result.isNotEmpty()) {
            item(key = "recent_chats_header") {
                SearchSectionHeader(
                    title = stringResource(R.string.msg_recent_chats),
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 8.dp,
                    ),
                )
            }
            itemsIndexed(
                items = state.chat.result,
                key = { _, item -> "recent_chat_${item.chatId}" },
            ) { index, chat ->
                SearchResultItem(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = motionScheme.fastEffectsSpec(),
                            fadeOutSpec = motionScheme.fastEffectsSpec(),
                            placementSpec = motionScheme.defaultSpatialSpec(),
                        ),
                    shape = groupedItemShape(index, state.chat.result.size),
                    avatarModel = chat.avatar.getModel(),
                    title = buildHighlightedText(
                        text = chat.name,
                        query = state.query,
                        highlightColor = primaryColor,
                        highlightBackground = highlightBg,
                    ),
                    subTitle = null,
                ) {
                    onEvent(MainSharedEvent.LoadMessage(chat))
                    if (layoutType != LayoutType.SPLIT) {
                        onEvent(MainSharedEvent.TriggerSearchBar(false))
                    }
                }
            }
        }

        if (state.message.result.isNotEmpty()) {
            item(key = "recent_messages_header") {
                SearchSectionHeader(
                    title = stringResource(R.string.msg_latest_messages),
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = 8.dp,
                    ),
                )
            }
            itemsIndexed(
                items = state.message.result,
                key = { _, item -> "recent_msg_${item.message.messageId}" },
            ) { index, msg ->
                SearchResultItem(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = motionScheme.fastEffectsSpec(),
                            fadeOutSpec = motionScheme.fastEffectsSpec(),
                            placementSpec = motionScheme.defaultSpatialSpec(),
                        ),
                    shape = groupedItemShape(index, state.message.result.size),
                    avatarModel = msg.contact?.avatar?.getModel(),
                    subTitle = msg.chat?.let { chat ->
                        buildHighlightedText(
                            text = chat.name,
                            query = state.query,
                            highlightColor = primaryColor,
                            highlightBackground = highlightBg,
                        )
                    },
                    title = buildAnnotatedString {
                        msg.contact?.name?.takeIf { it.isNotBlank() }?.let { sender ->
                            withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Medium)) {
                                append(sender)
                                append(": ")
                            }
                        }
                        append(
                            buildHighlightedText(
                                text = msg.message.contentString,
                                query = state.query,
                                highlightColor = primaryColor,
                                highlightBackground = highlightBg,
                            )
                        )
                    },
                ) {
                    msg.chat?.let { chat ->
                        onEvent(MainSharedEvent.LoadMessage(chat, msg.message.messageId))
                        if (layoutType != LayoutType.SPLIT) {
                            onEvent(MainSharedEvent.TriggerSearchBar(false))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TypingSearchContent(
    modifier: Modifier = Modifier,
    layoutType: LayoutType,
    state: MainSharedState.Search,
    onEvent: (e: MainSharedEvent) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val primaryColor = MaterialTheme.colorScheme.primary
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)

    val noAnyResult = state.chat.result.isEmpty() && state.chat.loadState != LoadState.LOADING &&
        state.contact.result.isEmpty() && state.contact.loadState != LoadState.LOADING &&
        state.message.result.isEmpty() && state.message.loadState != LoadState.LOADING

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (state.recentQuery.isNotEmpty()) {
            itemsIndexed(
                items = state.recentQuery,
                key = { _, item -> "typing_recent_${item.id}" },
            ) { index, query ->
                SearchResultItem(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = motionScheme.fastEffectsSpec(),
                            fadeOutSpec = motionScheme.fastEffectsSpec(),
                            placementSpec = motionScheme.defaultSpatialSpec(),
                        ),
                    shape = groupedItemShape(index, state.recentQuery.size),
                    avatarModel = null,
                    title = buildHighlightedText(
                        text = query.value,
                        query = state.query,
                        highlightColor = primaryColor,
                        highlightBackground = highlightBg,
                    ),
                    subTitle = null,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = "history",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = false, radius = 16.dp),
                                ) {
                                    onEvent(MainSharedEvent.DeleteRecentQuery(query.id))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "delete recent query",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                ) {
                    onEvent(MainSharedEvent.SearchConfirm(query.value))
                }
            }
        }

        if (noAnyResult) {
            item(key = "typing_empty") {
                SearchEmptyState(
                    message = stringResource(R.string.no_search_result),
                )
            }
        }

        if (state.contact.result.isNotEmpty()) {
            item(key = "typing_contacts_header") {
                SearchSectionHeader(
                    title = stringResource(R.string.contact_person),
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 8.dp,
                    ),
                )
            }
            item(key = "typing_contacts_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 4.dp),
                ) {
                    items(
                        items = state.contact.result,
                        key = { "typing_contact_${it.contactId}" },
                    ) { contact ->
                        SearchResultItemVertical(
                            modifier = Modifier.animateItem(
                                fadeInSpec = motionScheme.fastEffectsSpec(),
                                fadeOutSpec = motionScheme.fastEffectsSpec(),
                                placementSpec = motionScheme.defaultSpatialSpec(),
                            ),
                            avatarModel = contact.avatar.getModel(),
                            title = buildHighlightedText(
                                text = contact.name,
                                query = state.query,
                                highlightColor = primaryColor,
                                highlightBackground = highlightBg,
                            ),
                            subTitle = null,
                        ) {
                            onEvent(MainSharedEvent.LoadContactDetailDialog(contact.contactId))
                        }
                    }
                }
            }
        }

        if (state.chat.loadState == LoadState.LOADING || state.chat.result.isNotEmpty()) {
            item(key = "typing_chats_header") {
                SearchSectionHeader(
                    title = stringResource(R.string.contact),
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 8.dp,
                    ),
                )
            }
            if (state.chat.loadState == LoadState.LOADING && state.query.isNotBlank()) {
                items(3, key = { "typing_chat_loading_$it" }) { index ->
                    EmptySearchResultItem(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth(),
                        shape = groupedItemShape(index, 3),
                    )
                }
            } else {
                val hasMoreChats = state.chat.result.size >= SEARCH_RECENT_DATA_NUM
                val totalChatRows = state.chat.result.size + if (hasMoreChats) 1 else 0
                itemsIndexed(
                    items = state.chat.result,
                    key = { _, item -> "typing_chat_${item.chatId}" },
                ) { index, chat ->
                    SearchResultItem(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = motionScheme.fastEffectsSpec(),
                                fadeOutSpec = motionScheme.fastEffectsSpec(),
                                placementSpec = motionScheme.defaultSpatialSpec(),
                            ),
                        shape = groupedItemShape(index, totalChatRows),
                        avatarModel = chat.avatar.getModel(),
                        title = buildHighlightedText(
                            text = chat.name,
                            query = state.query,
                            highlightColor = primaryColor,
                            highlightBackground = highlightBg,
                        ),
                        subTitle = null,
                    ) {
                        onEvent(MainSharedEvent.LoadMessage(chat))
                        if (layoutType != LayoutType.SPLIT) {
                            onEvent(MainSharedEvent.TriggerSearchBar(false))
                        }
                    }
                }
                if (hasMoreChats) {
                    item(key = "typing_chat_view_all") {
                        SearchResultItem(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .fillMaxWidth(),
                            shape = groupedItemShape(totalChatRows - 1, totalChatRows),
                            avatarModel = null,
                            title = AnnotatedString(stringResource(R.string.msg_view_full_results)),
                            subTitle = null,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.MoreHoriz,
                                    contentDescription = "more",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowOutward,
                                    contentDescription = "jump",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        ) {
                            onEvent(MainSharedEvent.SearchConfirm(state.query))
                        }
                    }
                }
            }
        }

        if (state.message.loadState == LoadState.LOADING || state.message.result.isNotEmpty()) {
            item(key = "typing_messages_header") {
                SearchSectionHeader(
                    title = stringResource(R.string.message),
                    modifier = Modifier.padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 14.dp,
                        bottom = 8.dp,
                    ),
                )
            }
            if (state.message.loadState == LoadState.LOADING && state.query.isNotBlank()) {
                items(3, key = { "typing_msg_loading_$it" }) { index ->
                    EmptySearchResultItem(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth(),
                        shape = groupedItemShape(index, 3),
                        hasSubtitle = true,
                    )
                }
            } else {
                val hasMoreMessages = state.message.result.size >= SEARCH_RECENT_DATA_NUM
                val totalMsgRows = state.message.result.size + if (hasMoreMessages) 1 else 0
                itemsIndexed(
                    items = state.message.result,
                    key = { _, item -> "typing_msg_${item.message.messageId}" },
                ) { index, msg ->
                    SearchResultItem(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = motionScheme.fastEffectsSpec(),
                                fadeOutSpec = motionScheme.fastEffectsSpec(),
                                placementSpec = motionScheme.defaultSpatialSpec(),
                            ),
                        shape = groupedItemShape(index, totalMsgRows),
                        avatarModel = msg.chat?.avatar?.getModel(),
                        subTitle = msg.chat?.let { chat ->
                            buildHighlightedText(
                                text = chat.name,
                                query = state.query,
                                highlightColor = primaryColor,
                                highlightBackground = highlightBg,
                            )
                        },
                        title = buildAnnotatedString {
                            msg.contact?.name?.takeIf { it.isNotBlank() }?.let { sender ->
                                withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Medium)) {
                                    append(sender)
                                    append(": ")
                                }
                            }
                            append(
                                buildHighlightedText(
                                    text = msg.message.contentString,
                                    query = state.query,
                                    highlightColor = primaryColor,
                                    highlightBackground = highlightBg,
                                )
                            )
                        },
                    ) {
                        msg.chat?.let { chat ->
                            onEvent(MainSharedEvent.LoadMessage(chat, msg.message.messageId))
                            if (layoutType != LayoutType.SPLIT) {
                                onEvent(MainSharedEvent.TriggerSearchBar(false))
                            }
                        }
                    }
                }
                if (hasMoreMessages) {
                    item(key = "typing_msg_view_all") {
                        SearchResultItem(
                            modifier = Modifier
                                .padding(horizontal = 16.dp)
                                .fillMaxWidth(),
                            shape = groupedItemShape(totalMsgRows - 1, totalMsgRows),
                            avatarModel = null,
                            title = AnnotatedString(stringResource(R.string.msg_view_full_results)),
                            subTitle = null,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.MoreHoriz,
                                    contentDescription = "more",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowOutward,
                                    contentDescription = "jump",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        ) {
                            onEvent(MainSharedEvent.SearchConfirm(state.query))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun DoneSearchContent(
    modifier: Modifier = Modifier,
    layoutType: LayoutType,
    state: MainSharedState.Search,
    onEvent: (e: MainSharedEvent) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    Column(modifier = modifier.fillMaxSize()) {
        val tabList = listOf(
            stringResource(R.string.message),
            stringResource(R.string.contact_person),
            stringResource(R.string.contact),
        )
        val pagerState = rememberPagerState { tabList.size }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            tabList.forEachIndexed { index, title ->
                val selected = index == pagerState.currentPage
                val shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    tabList.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
                FilledTonalToggleButton(
                    checked = selected,
                    onCheckedChange = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(index)
                        }
                    },
                    shapes = shapes,
                    colors = FilledTonalToggleButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        HorizontalPager(
            modifier = Modifier.weight(1f),
            state = pagerState,
        ) { page ->
            when (page) {
                0 -> DoneSearchMessageContent(
                    modifier = Modifier.fillMaxSize(),
                    layoutType = layoutType,
                    state = state,
                    onEvent = onEvent,
                )

                1 -> DoneSearchContactContent(
                    modifier = Modifier.fillMaxSize(),
                    state = state,
                    onEvent = onEvent,
                )

                2 -> DoneSearchChatContent(
                    modifier = Modifier.fillMaxSize(),
                    layoutType = layoutType,
                    state = state,
                    onEvent = onEvent,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DoneSearchMessageContent(
    modifier: Modifier = Modifier,
    layoutType: LayoutType,
    state: MainSharedState.Search,
    onEvent: (e: MainSharedEvent) -> Unit,
) {
    val context = LocalContext.current
    val motionScheme = MaterialTheme.motionScheme
    val primaryColor = MaterialTheme.colorScheme.primary
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)

    LazyColumn(
        modifier = modifier
            .navigationBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "done_msg_filters") {
            Row(
                modifier = Modifier
                    .padding(top = 4.dp, bottom = 12.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Spacer(modifier = Modifier.width(8.dp))
                state.message.filterList.forEach { filter ->
                    var isMenuVisible by rememberSaveable { mutableStateOf(false) }
                    val isActive = filter !is MessageFilter.SenderFilter.All &&
                        filter !is MessageFilter.ChatFilter.All &&
                        filter !is MessageFilter.DateFilter.All

                    Box(modifier = Modifier.wrapContentSize()) {
                        SearchFilterTogglePill(
                            label = filter.getLabel(context) ?: stringResource(id = filter.labelResId),
                            selected = isActive,
                            showDropdownArrow = true,
                            onClick = {
                                when (filter) {
                                    is MessageFilter.SenderFilter -> {
                                        if (filter is MessageFilter.SenderFilter.All) {
                                            onEvent(MainSharedEvent.PickContact { contact ->
                                                if (contact != null) {
                                                    onEvent(
                                                        MainSharedEvent.UpdateSearchDoneMessageFilter(
                                                            MessageFilter.SenderFilter.Custom(
                                                                senderName = contact.name,
                                                                senderId = contact.contactId,
                                                            )
                                                        )
                                                    )
                                                }
                                            })
                                        } else {
                                            onEvent(
                                                MainSharedEvent.UpdateSearchDoneMessageFilter(
                                                    MessageFilter.SenderFilter.All
                                                )
                                            )
                                        }
                                    }

                                    is MessageFilter.ChatFilter -> {
                                        if (filter is MessageFilter.ChatFilter.All) {
                                            onEvent(MainSharedEvent.PickChat { chat ->
                                                if (chat != null) {
                                                    onEvent(
                                                        MainSharedEvent.UpdateSearchDoneMessageFilter(
                                                            MessageFilter.ChatFilter.Custom(
                                                                chatName = chat.name,
                                                                chatId = chat.chatId,
                                                            )
                                                        )
                                                    )
                                                }
                                            })
                                        } else {
                                            onEvent(
                                                MainSharedEvent.UpdateSearchDoneMessageFilter(
                                                    MessageFilter.ChatFilter.All
                                                )
                                            )
                                        }
                                    }

                                    is MessageFilter.DateFilter -> {
                                        isMenuVisible = true
                                    }

                                    else -> {}
                                }
                            },
                        )

                        if (filter is MessageFilter.DateFilter) {
                            CascadeDropdownMenu(
                                expanded = isMenuVisible,
                                onDismissRequest = { isMenuVisible = false },
                                properties = PopupProperties(
                                    dismissOnBackPress = true,
                                    dismissOnClickOutside = true,
                                    focusable = true,
                                ),
                                shape = RoundedCornerShape(22.dp),
                            ) {
                                DropdownMenuItem(
                                    text = { Text(text = stringResource(id = R.string.time_filter_all_label)) },
                                    onClick = {
                                        isMenuVisible = false
                                        onEvent(MainSharedEvent.UpdateSearchDoneMessageFilter(MessageFilter.DateFilter.All))
                                    },
                                )
                                MessageFilter.DateFilter.allFilterList.forEach { preset ->
                                    DropdownMenuItem(
                                        text = { Text(text = preset.label ?: stringResource(id = preset.labelResId)) },
                                        onClick = {
                                            isMenuVisible = false
                                            onEvent(MainSharedEvent.UpdateSearchDoneMessageFilter(preset))
                                        },
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(text = stringResource(R.string.msg_custom)) },
                                    onClick = {
                                        isMenuVisible = false
                                        onEvent(MainSharedEvent.PickDateRange { range ->
                                            if (range != null) {
                                                onEvent(
                                                    MainSharedEvent.UpdateSearchDoneMessageFilter(
                                                        MessageFilter.DateFilter.Custom(
                                                            timestampStart = range.first,
                                                            timestampEnd = range.second,
                                                        )
                                                    )
                                                )
                                            }
                                        })
                                    },
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
        }

        if (state.message.loadState == LoadState.LOADING) {
            items(3, key = { "done_msg_loading_$it" }) { index ->
                EmptySearchResultItem(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth(),
                    shape = groupedItemShape(index, 3),
                    hasSubtitle = true,
                )
            }
        } else {
            itemsIndexed(
                items = state.message.filterResult,
                key = { _, res -> "done_msg_${res.message.messageId}" },
            ) { index, res ->
                SearchResultItem(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = motionScheme.fastEffectsSpec(),
                            fadeOutSpec = motionScheme.fastEffectsSpec(),
                            placementSpec = motionScheme.defaultSpatialSpec(),
                        ),
                    shape = groupedItemShape(index, state.message.filterResult.size),
                    avatarModel = res.contact?.avatar?.getModel(),
                    subTitle = res.chat?.let { chat ->
                        buildHighlightedText(
                            text = chat.name,
                            query = state.query,
                            highlightColor = primaryColor,
                            highlightBackground = highlightBg,
                        )
                    },
                    title = buildAnnotatedString {
                        res.contact?.name?.takeIf { it.isNotBlank() }?.let { sender ->
                            withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.Medium)) {
                                append(sender)
                                append(": ")
                            }
                        }
                        append(
                            buildHighlightedText(
                                text = res.message.contentString,
                                query = state.query,
                                highlightColor = primaryColor,
                                highlightBackground = highlightBg,
                            )
                        )
                    },
                ) {
                    res.chat?.let { chat ->
                        onEvent(MainSharedEvent.LoadMessage(chat, res.message.messageId))
                        if (layoutType != LayoutType.SPLIT) {
                            onEvent(MainSharedEvent.TriggerSearchBar(false))
                        }
                    }
                }
            }
            if (state.message.filterResult.isEmpty()) {
                item(key = "done_msg_empty") {
                    SearchEmptyState(
                        message = stringResource(R.string.no_search_result),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DoneSearchContactContent(
    modifier: Modifier = Modifier,
    state: MainSharedState.Search,
    onEvent: (e: MainSharedEvent) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val primaryColor = MaterialTheme.colorScheme.primary
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)

    LazyColumn(
        modifier = modifier
            .navigationBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (state.contact.loadState == LoadState.LOADING) {
            items(3, key = { "done_contact_loading_$it" }) { index ->
                EmptySearchResultItem(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth(),
                    shape = groupedItemShape(index, 3),
                )
            }
        } else {
            itemsIndexed(
                items = state.contact.result,
                key = { _, res -> "done_contact_${res.contactId}" },
            ) { index, res ->
                SearchResultItem(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = motionScheme.fastEffectsSpec(),
                            fadeOutSpec = motionScheme.fastEffectsSpec(),
                            placementSpec = motionScheme.defaultSpatialSpec(),
                        ),
                    shape = groupedItemShape(index, state.contact.result.size),
                    avatarModel = res.avatar.getModel(),
                    title = buildHighlightedText(
                        text = res.name,
                        query = state.query,
                        highlightColor = primaryColor,
                        highlightBackground = highlightBg,
                    ),
                    subTitle = null,
                ) {
                    onEvent(MainSharedEvent.LoadContactDetailDialog(res.contactId))
                }
            }
            if (state.contact.result.isEmpty()) {
                item(key = "done_contact_empty") {
                    SearchEmptyState(
                        message = stringResource(R.string.no_search_result),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DoneSearchChatContent(
    modifier: Modifier = Modifier,
    layoutType: LayoutType,
    state: MainSharedState.Search,
    onEvent: (e: MainSharedEvent) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val primaryColor = MaterialTheme.colorScheme.primary
    val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)

    LazyColumn(
        modifier = modifier
            .navigationBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "done_chat_filters") {
            Row(
                modifier = Modifier
                    .padding(top = 4.dp, bottom = 12.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Spacer(modifier = Modifier.width(8.dp))
                ChatFilter.allFilterList.forEach { filter ->
                    val selected = filter in state.chat.enabledFilterList
                    SearchFilterTogglePill(
                        label = filter.label ?: stringResource(id = filter.labelResId),
                        selected = selected,
                        showDropdownArrow = false,
                        onClick = {
                            onEvent(MainSharedEvent.UpdateSearchDoneChatFilter(filter))
                        },
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
        }

        if (state.chat.loadState == LoadState.LOADING) {
            items(3, key = { "done_chat_loading_$it" }) { index ->
                EmptySearchResultItem(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth(),
                    shape = groupedItemShape(index, 3),
                )
            }
        } else {
            itemsIndexed(
                items = state.chat.filterResult,
                key = { _, res -> "done_chat_${res.chatId}" },
            ) { index, res ->
                SearchResultItem(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = motionScheme.fastEffectsSpec(),
                            fadeOutSpec = motionScheme.fastEffectsSpec(),
                            placementSpec = motionScheme.defaultSpatialSpec(),
                        ),
                    shape = groupedItemShape(index, state.chat.filterResult.size),
                    avatarModel = res.avatar.getModel(),
                    title = buildHighlightedText(
                        text = res.name,
                        query = state.query,
                        highlightColor = primaryColor,
                        highlightBackground = highlightBg,
                    ),
                    subTitle = null,
                ) {
                    onEvent(MainSharedEvent.LoadMessage(res))
                    if (layoutType != LayoutType.SPLIT) {
                        onEvent(MainSharedEvent.TriggerSearchBar(false))
                    }
                }
            }
            if (state.chat.filterResult.isEmpty()) {
                item(key = "done_chat_empty") {
                    SearchEmptyState(
                        message = stringResource(R.string.no_search_result),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SearchResultItem(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    avatarModel: Any?,
    title: AnnotatedString,
    subTitle: AnnotatedString?,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "search_item_press_scale",
    )

    Surface(
        modifier = modifier.graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        },
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        tonalElevation = 0.dp,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val boxShape = if (leadingIcon != null) CircleShape else LocalAvatarShape.current
            Box(
                modifier = Modifier
                    .clip(boxShape)
                    .size(38.dp)
                    .background(
                        if (leadingIcon != null) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center,
            ) {
                leadingIcon?.invoke() ?: CommonAvatar(
                    modifier = Modifier.fillMaxSize(),
                    model = CommonAvatarModel(model = avatarModel, name = title.text),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = title,
                    style = if (subTitle?.isNotBlank() == true) {
                        MaterialTheme.typography.titleSmall
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subTitle?.isNotBlank() == true) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(12.dp))
                trailingIcon()
            }
        }
    }
}

@Composable
fun EmptySearchResultItem(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    hasSubtitle: Boolean = false,
) {
    val transition = rememberInfiniteTransition(label = "search_skeleton_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "search_skeleton_alpha",
    )
    val placeholderColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = pulseAlpha)

    Surface(
        modifier = modifier,
        shape = shape,
        tonalElevation = 0.dp,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(LocalAvatarShape.current)
                    .background(placeholderColor),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.48f)
                        .height(13.dp)
                        .clip(CircleShape)
                        .background(placeholderColor),
                )
                if (hasSubtitle) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(11.dp)
                            .clip(CircleShape)
                            .background(placeholderColor.copy(alpha = pulseAlpha * 0.75f)),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SearchResultItemVertical(
    modifier: Modifier = Modifier,
    avatarModel: Any?,
    title: AnnotatedString,
    subTitle: AnnotatedString?,
    onClick: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "search_vertical_item_scale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .width(width = 76.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CommonAvatar(
                modifier = Modifier
                    .clip(LocalAvatarShape.current)
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                model = CommonAvatarModel(model = avatarModel, name = title.text),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subTitle?.isNotBlank() == true) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RecentQueryPill(
    text: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "recent_query_pill_scale",
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
        },
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 12.dp),
                        onClick = onDelete,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "delete recent query",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SearchFilterTogglePill(
    label: String,
    selected: Boolean,
    showDropdownArrow: Boolean,
    onClick: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    FilledTonalToggleButton(
        checked = selected,
        onCheckedChange = { onClick() },
        shapes = ToggleButtonShapes(
            shape = RoundedCornerShape(14.dp),
            pressedShape = RoundedCornerShape(10.dp),
            checkedShape = CircleShape,
        ),
        colors = FilledTonalToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = if (showDropdownArrow) 10.dp else 14.dp,
            top = 0.dp,
            bottom = 0.dp,
        ),
        modifier = Modifier.height(38.dp),
    ) {
        AnimatedVisibility(
            visible = selected,
            enter = expandHorizontally(animationSpec = motionScheme.fastSpatialSpec()) +
                fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
            exit = shrinkHorizontally(animationSpec = motionScheme.fastSpatialSpec()) +
                fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Done,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
        )
        if (showDropdownArrow) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Outlined.ArrowDropDown,
                contentDescription = "expand",
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SearchSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SearchEmptyState(
    message: String,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "search_empty_shape")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "search_empty_rotation",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(72.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = rotation }
                    .clip(MaterialShapes.SoftBurst.toShape())
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
            )
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "search result",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun groupedItemShape(index: Int, totalCount: Int): Shape {
    val topRadius = if (index == 0) 24.dp else 4.dp
    val bottomRadius = if (index == totalCount - 1) 24.dp else 4.dp
    return RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius,
    )
}

private fun buildHighlightedText(
    text: String,
    query: String,
    highlightColor: Color,
    highlightBackground: Color,
): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    return buildAnnotatedString {
        text.splitKeeping(query).forEach { segment ->
            if (segment.equals(query, ignoreCase = true)) {
                withStyle(
                    style = SpanStyle(
                        fontWeight = FontWeight.SemiBold,
                        color = highlightColor,
                        background = highlightBackground,
                    )
                ) {
                    append(segment)
                }
            } else {
                append(segment)
            }
        }
    }
}
