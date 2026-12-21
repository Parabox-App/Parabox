package com.ojhdtapp.parabox.ui.message

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DockedSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.flowWithLifecycle
import androidx.paging.LoadState as PagingLoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.domain.model.filter.ChatFilter
import com.ojhdtapp.parabox.ui.MainSharedEffect
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.MainSharedViewModel
import com.ojhdtapp.parabox.ui.RootNavigateTarget
import com.ojhdtapp.parabox.ui.SettingNavigateTarget
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.SearchBarAccountAvatarButton
import com.ojhdtapp.parabox.ui.common.SearchContent
import com.ojhdtapp.parabox.ui.common.SwipeDismissAction
import com.ojhdtapp.parabox.ui.common.SwipeToDismissBox
import com.ojhdtapp.parabox.ui.common.SwipeToDismissDefaults
import com.ojhdtapp.parabox.ui.common.clearFocusOnKeyboardDismiss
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
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
    ExperimentalAnimationGraphicsApi::class,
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
    val motionScheme = MaterialTheme.motionScheme
    val snackBarHostState = remember { SnackbarHostState() }
    val state by viewModel.uiState.collectAsState()
    val mainSharedState by mainSharedViewModel.uiState.collectAsState()
    val drawerEnabled = LocalDrawerEnabled.current
    val listState = rememberLazyListState()
    val rawHorizontalPadding by animateDpAsState(
        targetValue = when (layoutType) {
            LayoutType.NORMAL -> 16.dp
            LayoutType.SINGLE_PAGE -> 16.dp
            LayoutType.SPLIT -> 2.dp
        },
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "message_page_horizontal_padding",
    )
    val horizontalPadding = rawHorizontalPadding.coerceAtLeast(0.dp)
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
    val rawSearchBarPadding by animateDpAsState(
        targetValue = if (mainSharedState.search.isActive || layoutType == LayoutType.SPLIT) 0.dp else 16.dp,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "message_page_search_bar_padding",
    )
    val searchBarPadding = rawSearchBarPadding.coerceAtLeast(0.dp)
    val shouldHoverSearchBar by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 1
        }
    }
    val rawSearchBarShadowElevation by animateDpAsState(
        targetValue = if (shouldHoverSearchBar) 3.dp else 0.dp,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "message_page_search_bar_shadow",
    )
    val searchBarShadowElevation = rawSearchBarShadowElevation.coerceAtLeast(0.dp)
    val menuPainter = rememberAnimatedVectorPainter(
        animatedImageVector = AnimatedImageVector.animatedVectorResource(id = R.drawable.avd_pathmorph_drawer_hamburger_to_arrow),
        atEnd = mainSharedState.search.isActive,
    )

    val hasSyncingConnection = mainSharedState.accountPanel.connections.any {
        it.status == MainSharedState.ConnectionStatusKind.CONNECTING ||
            it.status == MainSharedState.ConnectionStatusKind.RECONNECTING
    }
    val isPagingLoading = chatLazyPagingData.loadState.refresh is PagingLoadState.Loading
    val showSyncIndicator = !mainSharedState.search.isActive && (hasSyncingConnection || isPagingLoading)
    val isSearchLoading = mainSharedState.search.isActive &&
        mainSharedState.search.query.isNotBlank() &&
        (
            mainSharedState.search.chat.loadState == com.ojhdtapp.parabox.core.util.LoadState.LOADING ||
                mainSharedState.search.contact.loadState == com.ojhdtapp.parabox.core.util.LoadState.LOADING ||
                mainSharedState.search.message.loadState == com.ojhdtapp.parabox.core.util.LoadState.LOADING
            )

    var isPullRefreshing by remember { mutableStateOf(false) }
    val pullToRefreshState = rememberPullToRefreshState()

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
            Column(modifier = Modifier.fillMaxWidth()) {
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
                                                painter = menuPainter,
                                                contentDescription = "drawer",
                                                contentScale = ContentScale.FillBounds,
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        AnimatedVisibility(
                                            visible = mainSharedState.search.isActive && isSearchLoading,
                                            enter = scaleIn(
                                                initialScale = 0.6f,
                                                animationSpec = motionScheme.fastSpatialSpec(),
                                            ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                            exit = scaleOut(
                                                targetScale = 0.6f,
                                                animationSpec = motionScheme.fastSpatialSpec(),
                                            ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                        ) {
                                            ContainedLoadingIndicator(
                                                modifier = Modifier.size(26.dp),
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                indicatorColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            )
                                        }
                                        AnimatedVisibility(
                                            visible = mainSharedState.search.isActive && mainSharedState.search.query.isNotEmpty(),
                                            enter = scaleIn(
                                                initialScale = 0.7f,
                                                animationSpec = motionScheme.fastSpatialSpec(),
                                            ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                            exit = scaleOut(
                                                targetScale = 0.7f,
                                                animationSpec = motionScheme.fastSpatialSpec(),
                                            ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    mainSharedViewModel.sendEvent(MainSharedEvent.QueryInput(""))
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "clear search",
                                                )
                                            }
                                        }
                                        AnimatedVisibility(
                                            visible = !mainSharedState.search.isActive,
                                            enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                AnimatedVisibility(
                                                    visible = showSyncIndicator,
                                                    enter = scaleIn(
                                                        initialScale = 0.6f,
                                                        animationSpec = motionScheme.fastSpatialSpec(),
                                                    ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                                    exit = scaleOut(
                                                        targetScale = 0.6f,
                                                        animationSpec = motionScheme.fastSpatialSpec(),
                                                    ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                                ) {
                                                    ContainedLoadingIndicator(
                                                        modifier = Modifier.size(28.dp),
                                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                        indicatorColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    )
                                                }
                                                SearchBarAccountAvatarButton(
                                                    mainSharedState = mainSharedState,
                                                    avatarSize = 36.dp,
                                                    onClick = { mainSharedViewModel.sendEvent(MainSharedEvent.SearchAvatarClicked) },
                                                )
                                            }
                                        }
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
                                onEvent = mainSharedViewModel::sendEvent,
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
                                                painter = menuPainter,
                                                contentDescription = "drawer",
                                                contentScale = ContentScale.FillBounds,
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        AnimatedVisibility(
                                            visible = mainSharedState.search.isActive && isSearchLoading,
                                            enter = scaleIn(
                                                initialScale = 0.6f,
                                                animationSpec = motionScheme.fastSpatialSpec(),
                                            ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                            exit = scaleOut(
                                                targetScale = 0.6f,
                                                animationSpec = motionScheme.fastSpatialSpec(),
                                            ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                        ) {
                                            ContainedLoadingIndicator(
                                                modifier = Modifier.size(26.dp),
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                indicatorColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            )
                                        }
                                        AnimatedVisibility(
                                            visible = mainSharedState.search.isActive && mainSharedState.search.query.isNotEmpty(),
                                            enter = scaleIn(
                                                initialScale = 0.7f,
                                                animationSpec = motionScheme.fastSpatialSpec(),
                                            ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                            exit = scaleOut(
                                                targetScale = 0.7f,
                                                animationSpec = motionScheme.fastSpatialSpec(),
                                            ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    mainSharedViewModel.sendEvent(MainSharedEvent.QueryInput(""))
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = "clear search",
                                                )
                                            }
                                        }
                                        AnimatedVisibility(
                                            visible = !mainSharedState.search.isActive,
                                            enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                AnimatedVisibility(
                                                    visible = showSyncIndicator,
                                                    enter = scaleIn(
                                                        initialScale = 0.6f,
                                                        animationSpec = motionScheme.fastSpatialSpec(),
                                                    ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                                    exit = scaleOut(
                                                        targetScale = 0.6f,
                                                        animationSpec = motionScheme.fastSpatialSpec(),
                                                    ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                                ) {
                                                    ContainedLoadingIndicator(
                                                        modifier = Modifier.size(28.dp),
                                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                        indicatorColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    )
                                                }
                                                SearchBarAccountAvatarButton(
                                                    mainSharedState = mainSharedState,
                                                    avatarSize = 36.dp,
                                                    onClick = { mainSharedViewModel.sendEvent(MainSharedEvent.SearchAvatarClicked) },
                                                )
                                            }
                                        }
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
                                onEvent = mainSharedViewModel::sendEvent,
                            )
                        },
                    )
                }
            }
        },
    ) { scaffoldPadding ->
        PullToRefreshBox(
            isRefreshing = isPullRefreshing,
            onRefresh = {
                if (!isPullRefreshing) {
                    isPullRefreshing = true
                    chatLazyPagingData.refresh()
                    pinnedChatLazyPagingData.refresh()
                    mainSharedViewModel.sendEvent(MainSharedEvent.RefreshAccountPanel)
                    coroutineScope.launch {
                        delay(650)
                        isPullRefreshing = false
                    }
                }
            },
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullToRefreshState,
                    isRefreshing = isPullRefreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = scaffoldPadding.calculateTopPadding()),
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            val showEmptyChatState = chatLazyPagingData.itemCount == 0 && !isPagingLoading
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    contentPadding = if (showEmptyChatState) {
                        PaddingValues(top = scaffoldPadding.calculateTopPadding())
                    } else {
                        scaffoldPadding.withBottomBarClearance(bottomBarClearance)
                    },
                ) {
                    item(
                        contentType = Unit
                    ) {
                        Column {
                            if (pinnedChatLazyPagingData.itemCount > 0) {
                                SectionHeaderRow(
                                    title = stringResource(R.string.dropdown_menu_pin),
                                    count = null,
                                    badgeContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    badgeContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(
                                        start = horizontalPadding,
                                        end = horizontalPadding,
                                        top = 16.dp,
                                        bottom = 10.dp,
                                    ),
                                )
                                LazyRow(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(horizontal = horizontalPadding),
                                ) {
                                    items(
                                        count = pinnedChatLazyPagingData.itemCount,
                                        key = pinnedChatLazyPagingData.itemKey { it.chatId },
                                        contentType = pinnedChatLazyPagingData.itemContentType { "pinned_chat" },
                                    ) { index ->
                                        val item = pinnedChatLazyPagingData[index]!!
                                        var isMenuVisible by rememberSaveable { mutableStateOf(false) }
                                        ChatDropdownMenu(
                                            chat = item,
                                            isMenuVisible = isMenuVisible,
                                            onEvent = viewModel::sendEvent,
                                            onDismiss = { isMenuVisible = false },
                                        )
                                        PinnedChatItems(
                                            modifier = Modifier.animateItem(
                                                fadeInSpec = motionScheme.fastEffectsSpec(),
                                                fadeOutSpec = motionScheme.fastEffectsSpec(),
                                                placementSpec = motionScheme.defaultSpatialSpec(),
                                            ),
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

                            SectionHeaderRow(
                                title = stringResource(R.string.main),
                                count = mainSharedState.datastore.messageBadgeNum.takeIf { it > 0 },
                                badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(
                                    start = horizontalPadding,
                                    end = horizontalPadding,
                                    top = 18.dp,
                                    bottom = 10.dp,
                                ),
                            )

                            LazyRow(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(
                                    start = horizontalPadding,
                                    end = horizontalPadding,
                                    bottom = 14.dp,
                                ),
                            ) {
                                item(key = "filter_manage_action") {
                                    FilledTonalIconButton(
                                        onClick = {
                                            viewModel.sendEvent(MessagePageEvent.OpenEnabledChatFilterDialog(true))
                                        },
                                        shapes = IconButtonDefaults.shapes(
                                            shape = RoundedCornerShape(14.dp),
                                            pressedShape = CircleShape,
                                        ),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        ),
                                        modifier = Modifier.size(38.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.FilterList,
                                            contentDescription = "filter",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                items(
                                    items = mainSharedState.datastore.enabledChatFilterList,
                                    key = { it.key },
                                ) { filter ->
                                    val selected = filter in state.selectedChatFilterLists
                                    val resolvedFilterLabel = when (filter) {
                                        is ChatFilter.Connection -> {
                                            val conn = mainSharedState.accountPanel.connections
                                                .firstOrNull { it.connectionId == filter.connectionId }
                                            conn?.let { it.alias.ifBlank { it.extensionName } }
                                                ?.takeIf { it.isNotBlank() }
                                                ?: filter.label
                                        }
                                        else -> filter.label ?: stringResource(id = filter.labelResId)
                                    }
                                    FilledTonalToggleButton(
                                        checked = selected,
                                        onCheckedChange = {
                                            viewModel.sendEvent(
                                                MessagePageEvent.AddOrRemoveSelectedChatFilter(filter)
                                            )
                                        },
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
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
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
                                            text = resolvedFilterLabel,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            ),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    items(
                        count = chatLazyPagingData.itemCount,
                        key = chatLazyPagingData.itemKey { it.chat.chatId },
                        contentType = chatLazyPagingData.itemContentType { "chat" },
                    ) { index ->
                        val baseTopRadius = if (index == 0) 24.dp else 4.dp
                        val baseBottomRadius = if (index == chatLazyPagingData.itemSnapshotList.lastIndex) 24.dp else 4.dp
                        Box(
                            modifier = Modifier
                                .padding(horizontal = horizontalPadding)
                                .animateItem(
                                    fadeInSpec = motionScheme.fastEffectsSpec(),
                                    fadeOutSpec = motionScheme.fastEffectsSpec(),
                                    placementSpec = motionScheme.defaultSpatialSpec(),
                                ),
                        ) {
                            val item = chatLazyPagingData[index]
                            if (item == null) {
                                Box(
                                    modifier = Modifier.clip(
                                        RoundedCornerShape(
                                            topStart = baseTopRadius,
                                            topEnd = baseTopRadius,
                                            bottomEnd = baseBottomRadius,
                                            bottomStart = baseBottomRadius,
                                        )
                                    )
                                ) {
                                    EmptyChatItem()
                                }
                            } else {
                                var isMenuVisible by rememberSaveable { mutableStateOf(false) }
                                val isEditingInSplit = state.chatDetail.chat?.chatId == item.chat.chatId && layoutType == LayoutType.SPLIT
                                val isElevatedItem = isEditingInSplit || isMenuVisible
                                val topRadius by animateDpAsState(
                                    targetValue = if (isElevatedItem) 22.dp else baseTopRadius,
                                    animationSpec = motionScheme.fastSpatialSpec(),
                                    label = "chat_item_top_radius",
                                )
                                val bottomRadius by animateDpAsState(
                                    targetValue = if (isElevatedItem) 22.dp else baseBottomRadius,
                                    animationSpec = motionScheme.fastSpatialSpec(),
                                    label = "chat_item_bottom_radius",
                                )

                                ChatDropdownMenu(
                                    chat = item.chat,
                                    isMenuVisible = isMenuVisible,
                                    onEvent = viewModel::sendEvent,
                                    onDismiss = { isMenuVisible = false },
                                )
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
                                                    item.chat.isArchived,
                                                )
                                            )
                                        },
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
                                                    item.chat.isHidden,
                                                )
                                            )
                                        },
                                    ),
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
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                if (showEmptyChatState) {
                    EmptyChatNoticeBlock(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(bottom = bottomBarClearance + scaffoldPadding.calculateBottomPadding()),
                        mainSharedState = mainSharedState,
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
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SectionHeaderRow(
    title: String,
    count: Int?,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        AnimatedVisibility(
            visible = count != null && count > 0,
            enter = scaleIn(
                initialScale = 0.7f,
                animationSpec = motionScheme.fastSpatialSpec(),
            ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
            exit = scaleOut(
                targetScale = 0.7f,
                animationSpec = motionScheme.fastSpatialSpec(),
            ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
        ) {
            val badgeLabel = count?.let { if (it > 99) "99+" else "$it" }.orEmpty()
            Surface(
                shape = CircleShape,
                color = badgeContainerColor,
                contentColor = badgeContentColor,
            ) {
                AnimatedContent(
                    targetState = badgeLabel,
                    transitionSpec = {
                        fadeIn(animationSpec = motionScheme.fastEffectsSpec()) togetherWith
                            fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                    },
                    label = "section_header_badge",
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}
