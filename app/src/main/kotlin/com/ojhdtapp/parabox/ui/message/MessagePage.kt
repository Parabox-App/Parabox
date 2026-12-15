package com.ojhdtapp.parabox.ui.message

import com.ojhdtapp.parabox.ui.common.SearchBarAccountAvatarButton

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.flowWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.*
import com.ojhdtapp.parabox.ui.MainSharedEffect
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedViewModel
import com.ojhdtapp.parabox.ui.RootNavigateTarget
import com.ojhdtapp.parabox.ui.SettingNavigateTarget
import com.ojhdtapp.parabox.ui.common.*
import com.ojhdtapp.parabox.ui.navigation.suite.LocalBottomBarClearance
import com.ojhdtapp.parabox.ui.navigation.suite.LocalDrawerEnabled
import com.ojhdtapp.parabox.ui.navigation.suite.snackbarBottomBarPadding
import com.ojhdtapp.parabox.ui.navigation.suite.withBottomBarClearance
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.launch


internal suspend fun SnackbarHostState.showMessage(effect: MessagePageEffect.ShowSnackBar) {
    val result = showSnackbar(
        message = effect.message,
        actionLabel = effect.label,
        duration = SnackbarDuration.Short,
    )
    if (result == SnackbarResult.ActionPerformed) effect.callback?.invoke()
}

@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalAnimationGraphicsApi::class,
)
@Composable
fun MessagePage(
    modifier: Modifier = Modifier,
    viewModel: MessagePageViewModel,
    mainSharedViewModel: MainSharedViewModel,
    layoutType: LayoutType,
    onOpenChat: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val hapticFeedback = LocalHapticFeedback.current
    val snackBarHostState = remember { SnackbarHostState() }
    val state by viewModel.uiState.collectAsState()
    val mainSharedState by mainSharedViewModel.uiState.collectAsState()
    val drawerEnabled = LocalDrawerEnabled.current
    val listState = rememberLazyListState()
    val horizontalPadding by animateDpAsState(
        targetValue = when (layoutType) {
            LayoutType.NORMAL -> 16.dp
            LayoutType.SINGLE_PAGE -> 16.dp
            LayoutType.SPLIT -> 2.dp
        },
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
    )
    LaunchedEffect(viewModel, lifecycleOwner, layoutType) {
        viewModel.uiEffect.flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .filterIsInstance<MessagePageEffect.ShowSnackBar>()
            .collectLatest { effect ->
                if (layoutType == LayoutType.SPLIT && state.chatDetail.chat != null) return@collectLatest
                snackBarHostState.showMessage(effect)
            }
    }
    LaunchedEffect(Unit) {
        mainSharedViewModel.uiEffect.flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collectLatest {
                when (it) {
                    is MainSharedEffect.PageListScrollBy -> {
                        coroutineScope.launch {
                            if (!listState.canScrollForward) {
                                listState.animateScrollToItem(0)
                            } else {
                                listState.animateScrollBy(1000f)
                            }
                        }
                    }

                    else -> {}
                }
            }
    }
    val chatLazyPagingData = viewModel.chatPagingDataFlow.collectAsLazyPagingItems()
    val pinnedChatLazyPagingData = viewModel.pinnedChatPagingDataFlow.collectAsLazyPagingItems()
    val searchBarPadding by animateDpAsState(
        targetValue = if (mainSharedState.search.isActive || layoutType == LayoutType.SPLIT) 0.dp else 16.dp,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
    )
    val shouldHoverSearchBar by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 1
        }
    }
    val searchBarShadowElevation by animateDpAsState(
        targetValue = if (shouldHoverSearchBar) 3.dp else 0.dp
    )
    val menuPainter = rememberAnimatedVectorPainter(
        animatedImageVector = AnimatedImageVector.animatedVectorResource(id = R.drawable.avd_pathmorph_drawer_hamburger_to_arrow),
        atEnd = mainSharedState.search.isActive
    )

    val bottomBarClearance = LocalBottomBarClearance.current
    Scaffold(
        modifier = modifier,
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(
            WindowInsets.displayCutout.only(WindowInsetsSides.Bottom),
        ),
        snackbarHost = {
            SnackbarHost(
                modifier = Modifier.snackbarBottomBarPadding(),
                hostState = snackBarHostState,
            )
        },
        containerColor = Color.Transparent,
        topBar = {
            if (layoutType == LayoutType.SPLIT) {
                DockedSearchBar(
                    inputField = {
                        SearchBarDefaults.InputField(
                            query = mainSharedState.search.query,
                            onQueryChange = {
                                mainSharedViewModel.sendEvent(
                                    MainSharedEvent.QueryInput(it)
                                )
                            },
                            onSearch = {
                                if (it.isNotBlank()) {
                                    mainSharedViewModel.sendEvent(MainSharedEvent.SearchConfirm(it))
                                }
                            },
                            expanded = mainSharedState.search.isActive,
                            onExpandedChange = { mainSharedViewModel.sendEvent(MainSharedEvent.TriggerSearchBar(it)) },
                            enabled = true,
                            placeholder = { Text(text = stringResource(R.string.msg_search_parabox)) },
                            leadingIcon = {
                                IconButton(
                                    onClick = {
                                        if (mainSharedState.search.isActive) {
                                            mainSharedViewModel.sendEvent(MainSharedEvent.TriggerSearchBar(false))
                                        } else if (drawerEnabled) {
                                            mainSharedViewModel.sendEvent(MainSharedEvent.OpenDrawer(!mainSharedState.openDrawer.open))
                                        } else {
                                            mainSharedViewModel.sendEvent(MainSharedEvent.TriggerSearchBar(true))
                                        }
                                    }
                                ) {
                                    if (drawerEnabled) {
                                        Image(
                                            painter = menuPainter, contentDescription = "drawer",
                                            contentScale = ContentScale.FillBounds
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (mainSharedState.search.isActive) {
                                                Icons.AutoMirrored.Outlined.ArrowBack
                                            } else {
                                                Icons.Outlined.Search
                                            },
                                            contentDescription = if (mainSharedState.search.isActive) "back" else "search",
                                        )
                                    }
                                }
                            },
                            trailingIcon = {
                                AnimatedVisibility(
                                    visible = !mainSharedState.search.isActive,
                                    enter = fadeIn(),
                                    exit = fadeOut()
                                ) {
                                    SearchBarAccountAvatarButton(
                                        mainSharedState = mainSharedState,
                                        avatarSize = 36.dp,
                                        onClick = { mainSharedViewModel.sendEvent(MainSharedEvent.SearchAvatarClicked) },
                                    )
                                }
                            },
                            interactionSource = null,
                        )
                    },
                    expanded = mainSharedState.search.isActive,
                    onExpandedChange = { mainSharedViewModel.sendEvent(MainSharedEvent.TriggerSearchBar(it)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding)
                        .windowInsetsPadding(
                            WindowInsets.statusBars
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Top),
                        )
                        .clearFocusOnKeyboardDismiss(),
                    shape = SearchBarDefaults.dockedShape,
                    colors = SearchBarDefaults.colors(dividerColor = Color.Transparent),
                    tonalElevation = SearchBarDefaults.TonalElevation,
                    shadowElevation = searchBarShadowElevation,
                    content = {
                        SearchContent(
                            layoutType = layoutType,
                            state = mainSharedState,
                            onEvent = mainSharedViewModel::sendEvent
                        )
                    },
                )
            } else {
                SearchBar(
                    inputField = {
                        SearchBarDefaults.InputField(
                            query = mainSharedState.search.query,
                            onQueryChange = {
                                mainSharedViewModel.sendEvent(
                                    MainSharedEvent.QueryInput(it)
                                )
                            },
                            onSearch = {
                                if (it.isNotBlank()) {
                                    mainSharedViewModel.sendEvent(MainSharedEvent.SearchConfirm(it))
                                }
                            },
                            expanded = mainSharedState.search.isActive,
                            onExpandedChange = { mainSharedViewModel.sendEvent(MainSharedEvent.TriggerSearchBar(it)) },
                            enabled = true,
                            placeholder = { Text(text = stringResource(R.string.msg_search_parabox)) },
                            leadingIcon = {
                                IconButton(
                                    onClick = {
                                        if (mainSharedState.search.isActive) {
                                            mainSharedViewModel.sendEvent(MainSharedEvent.TriggerSearchBar(false))
                                        } else if (drawerEnabled) {
                                            mainSharedViewModel.sendEvent(MainSharedEvent.OpenDrawer(!mainSharedState.openDrawer.open))
                                        } else {
                                            mainSharedViewModel.sendEvent(MainSharedEvent.TriggerSearchBar(true))
                                        }
                                    }
                                ) {
                                    if (drawerEnabled) {
                                        Image(
                                            painter = menuPainter, contentDescription = "drawer",
                                            contentScale = ContentScale.FillBounds
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (mainSharedState.search.isActive) {
                                                Icons.AutoMirrored.Outlined.ArrowBack
                                            } else {
                                                Icons.Outlined.Search
                                            },
                                            contentDescription = if (mainSharedState.search.isActive) "back" else "search",
                                        )
                                    }
                                }
                            },
                            trailingIcon = {
                                AnimatedVisibility(
                                    visible = !mainSharedState.search.isActive,
                                    enter = fadeIn(),
                                    exit = fadeOut()
                                ) {
                                    SearchBarAccountAvatarButton(
                                        mainSharedState = mainSharedState,
                                        avatarSize = 36.dp,
                                        onClick = { mainSharedViewModel.sendEvent(MainSharedEvent.SearchAvatarClicked) },
                                    )
                                }
                            },
                            interactionSource = null,
                        )
                    },
                    expanded = mainSharedState.search.isActive,
                    onExpandedChange = { mainSharedViewModel.sendEvent(MainSharedEvent.TriggerSearchBar(it)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = searchBarPadding)
                        .clearFocusOnKeyboardDismiss(),
                    shape = SearchBarDefaults.inputFieldShape,
                    colors = SearchBarDefaults.colors(dividerColor = Color.Transparent),
                    tonalElevation = SearchBarDefaults.TonalElevation,
                    shadowElevation = searchBarShadowElevation,
                    windowInsets = SearchBarDefaults.windowInsets.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Top),
                    ),
                    content = {
                        SearchContent(
                            layoutType = layoutType,
                            state = mainSharedState,
                            onEvent = mainSharedViewModel::sendEvent
                        )
                    },
                )
            }

        }) { scaffoldPadding ->
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = scaffoldPadding.withBottomBarClearance(
                    if (chatLazyPagingData.itemCount > 0) bottomBarClearance else 0.dp,
                ),
            ) {
                item(
                    contentType = Unit
                ) {
                    Column {
                        if (pinnedChatLazyPagingData.itemCount > 0) {
                            Box(
                                modifier = Modifier
                                    .padding(
                                        start = horizontalPadding,
                                        end = horizontalPadding,
                                        top = 16.dp,
                                        bottom = 8.dp
                                    )
                            ) {
                                Text(
                                    text = stringResource(R.string.dropdown_menu_pin),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LazyRow(
                                verticalAlignment = Alignment.CenterVertically,
                                contentPadding = PaddingValues(horizontal = horizontalPadding)
                            ) {
                                items(
                                    count = pinnedChatLazyPagingData.itemCount,
                                    key = pinnedChatLazyPagingData.itemKey { it.chatId },
                                    contentType = pinnedChatLazyPagingData.itemContentType { "pinned_chat" }
                                ) { index ->
                                    val item = pinnedChatLazyPagingData[index]!!
                                    var isMenuVisible by rememberSaveable { mutableStateOf(false) }
                                    ChatDropdownMenu(
                                        chat = item,
                                        isMenuVisible = isMenuVisible,
                                        onEvent = viewModel::sendEvent,
                                        onDismiss = { isMenuVisible = false })
                                    PinnedChatItems(
                                        modifier = Modifier.animateItem(),
                                        chat = item,
                                        onClick = {
                                            viewModel.sendEvent(MessagePageEvent.LoadMessage(item))
                                            onOpenChat()
                                        },
                                        onLongClick = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isMenuVisible = true
                                        },
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .padding(start = horizontalPadding, end = horizontalPadding, top = 16.dp, bottom = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.main),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LazyRow(
                            verticalAlignment = Alignment.CenterVertically,
                            contentPadding = PaddingValues(
                                start = horizontalPadding,
                                end = horizontalPadding,
                                bottom = 16.dp
                            )
                        ) {
                            item {
                                MyFilterChip(
                                    modifier = Modifier.padding(end = 8.dp),
                                    selected = false, label = {
                                        Icon(
                                            imageVector = Icons.Outlined.FilterList,
                                            contentDescription = "filter"
                                        )
                                    },
                                    containerColor = Color.Transparent
                                ) {
                                    viewModel.sendEvent(MessagePageEvent.OpenEnabledChatFilterDialog(true))
                                }
                            }
                            items(items = mainSharedState.datastore.enabledChatFilterList) {
                                MyFilterChip(selected = it in state.selectedChatFilterLists,
                                    modifier = Modifier.padding(end = 8.dp),
                                    label = { Text(text = it.label ?: stringResource(id = it.labelResId)) }) {
                                    viewModel.sendEvent(
                                        MessagePageEvent.AddOrRemoveSelectedChatFilter(
                                            it
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                items(
                    count = chatLazyPagingData.itemCount,
                    key = chatLazyPagingData.itemKey { it.chat.chatId },
                    contentType = chatLazyPagingData.itemContentType { "chat" }
                ) { index ->
                    val topRadius = if (index == 0) 24.dp else 3.dp
                    val bottomRadius = if (index == chatLazyPagingData.itemSnapshotList.lastIndex) 24.dp else 3.dp
                    Box(
                        modifier = Modifier
                            .padding(horizontal = horizontalPadding)
                            .animateItem()
                    ) {
                        val item = chatLazyPagingData[index]
                        if (item == null) {
                            Box(
                                modifier = Modifier.clip(
                                    RoundedCornerShape(
                                        topStart = topRadius,
                                        topEnd = topRadius,
                                        bottomEnd = bottomRadius,
                                        bottomStart = bottomRadius
                                    )
                                )
                            ) {
                                EmptyChatItem()
                            }
                        } else {
                            var isMenuVisible by rememberSaveable { mutableStateOf(false) }
                            ChatDropdownMenu(
                                chat = item.chat,
                                isMenuVisible = isMenuVisible,
                                onEvent = viewModel::sendEvent,
                                onDismiss = { isMenuVisible = false })
                            val archiveActionDescription = stringResource(
                                if (item.chat.isArchived) {
                                    R.string.dropdown_menu_unarchive
                                } else {
                                    R.string.dropdown_menu_archive
                                }
                            )
                            SwipeToDismissBox(
                                enabled = mainSharedState.datastore.enableSwipeToDismiss,
                                restingTopCornerRadius = topRadius,
                                restingBottomCornerRadius = bottomRadius,
                                startToEndAction = SwipeDismissAction(
                                    icon = if (item.chat.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                    contentDescription = archiveActionDescription,
                                    colors = SwipeToDismissDefaults.archiveActionColors(),
                                    onDismiss = {
                                        viewModel.sendEvent(
                                            MessagePageEvent.UpdateChatArchive(
                                                item.chat.chatId,
                                                !item.chat.isArchived,
                                                item.chat.isArchived
                                            )
                                        )
                                    }
                                ),
                                endToStartAction = SwipeDismissAction(
                                    icon = Icons.Outlined.Done,
                                    contentDescription = stringResource(R.string.msg_mark_as_done),
                                    colors = SwipeToDismissDefaults.primaryActionColors(),
                                    onDismiss = {
                                        viewModel.sendEvent(
                                            MessagePageEvent.UpdateChatHide(
                                                item.chat.chatId,
                                                true,
                                                item.chat.isHidden
                                            )
                                        )
                                    }
                                )
                            ) {
                                LaunchedEffect(key1 = item.message, block = {
                                    if (item.message?.senderId?.let {
                                            !state.chatLatestMessageSenderCache.containsKey(it)
                                        } == true) {
                                        viewModel.sendEvent(
                                            MessagePageEvent.QueryLatestMessageSenderOfChatWithCache(
                                                item.message.senderId
                                            )
                                        )
                                    }
                                })
                                ChatItem(
                                    chatWithLatestMessage = item,
                                    contact = state.chatLatestMessageSenderCache[item.message?.senderId]
                                        ?: Resource.Loading(),
                                    isEditing = state.chatDetail.chat?.chatId == item.chat.chatId,
                                    isExpanded = layoutType == LayoutType.SPLIT,
                                    enableMarqueeEffectOnChatName = mainSharedState.datastore.enableMarqueeEffectOnChatName,
                                    onClick = {
                                        viewModel.sendEvent(MessagePageEvent.LoadMessage(item.chat))
                                        onOpenChat()
                                    },
                                    onLongClick = {
                                        isMenuVisible = true
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                )
                            }
                        }
                    }
                }
            }
            if (chatLazyPagingData.itemCount == 0) {
                EmptyChatNoticeBlock(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = bottomBarClearance),
                    mainSharedState = mainSharedState
                ) {
                    coroutineScope.launch {
                        mainSharedViewModel.sendEvent(MainSharedEvent.RootNavigate(RootNavigateTarget.Setting))
                        delay(300)
                        mainSharedViewModel.sendEvent(MainSharedEvent.SettingNavigate(SettingNavigateTarget.ADDONS))
                    }
                }
            }
        }
    }
}