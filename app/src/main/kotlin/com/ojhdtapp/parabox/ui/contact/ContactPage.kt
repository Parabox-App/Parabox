package com.ojhdtapp.parabox.ui.contact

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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.RootNavigateTarget
import com.ojhdtapp.parabox.ui.SettingNavigateTarget
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.SearchBarAccountAvatarButton
import com.ojhdtapp.parabox.ui.common.SearchContent
import com.ojhdtapp.parabox.ui.common.clearFocusOnKeyboardDismiss
import com.ojhdtapp.parabox.ui.navigation.suite.LocalBottomBarClearance
import com.ojhdtapp.parabox.ui.navigation.suite.LocalDrawerEnabled
import com.ojhdtapp.parabox.ui.navigation.suite.snackbarBottomBarPadding
import com.ojhdtapp.parabox.ui.navigation.suite.withBottomBarClearance
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalAnimationGraphicsApi::class,
    ExperimentalFoundationApi::class,
)
@Composable
fun ContactPage(
    modifier: Modifier = Modifier,
    viewModel: ContactPageViewModel,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onOpenContactDetail: () -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val motionScheme = MaterialTheme.motionScheme
    val snackBarHostState = remember { SnackbarHostState() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val contactListData by viewModel.contactListData.collectAsStateWithLifecycle()
    val drawerEnabled = LocalDrawerEnabled.current

    val menuPainter = rememberAnimatedVectorPainter(
        animatedImageVector = AnimatedImageVector.animatedVectorResource(id = R.drawable.avd_pathmorph_drawer_hamburger_to_arrow),
        atEnd = mainSharedState.search.isActive,
    )
    val listState = rememberLazyListState()

    val rawHorizontalPadding by animateDpAsState(
        targetValue = when (layoutType) {
            LayoutType.NORMAL -> 16.dp
            LayoutType.SINGLE_PAGE -> 16.dp
            LayoutType.SPLIT -> 2.dp
        },
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "contact_horizontal_padding",
    )
    val horizontalPadding = rawHorizontalPadding.coerceAtLeast(0.dp)

    val rawSearchBarPadding by animateDpAsState(
        targetValue = if (mainSharedState.search.isActive || layoutType == LayoutType.SPLIT) 0.dp else 16.dp,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "contact_search_bar_padding",
    )
    val searchBarPadding = rawSearchBarPadding.coerceAtLeast(0.dp)

    val shouldHoverSearchBar by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }
    val rawSearchBarShadowElevation by animateDpAsState(
        targetValue = if (shouldHoverSearchBar) 3.dp else 0.dp,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "contact_search_bar_elevation",
    )
    val searchBarShadowElevation = rawSearchBarShadowElevation.coerceAtLeast(0.dp)

    // Scroll back to top whenever filter criteria change
    LaunchedEffect(state.friendOnly, state.selectedConnectionId) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.scrollToItem(0)
        }
    }

    val connections = mainSharedState.accountPanel.connections
    // Auto-clear connection filter if the selected connection was removed
    LaunchedEffect(connections, state.selectedConnectionId) {
        val selectedId = state.selectedConnectionId
        if (selectedId != null && connections.none { it.connectionId == selectedId }) {
            viewModel.sendEvent(ContactPageEvent.SelectConnectionFilter(null))
        }
    }

    val hasSyncingConnection = connections.any {
        it.status == MainSharedState.ConnectionStatusKind.CONNECTING ||
            it.status == MainSharedState.ConnectionStatusKind.RECONNECTING
    }
    val showSyncIndicator = !mainSharedState.search.isActive &&
        (hasSyncingConnection || state.isRefreshing || !contactListData.isLoaded)
    val isSearchLoading = mainSharedState.search.isActive &&
        mainSharedState.search.query.isNotBlank() &&
        (
            mainSharedState.search.chat.loadState == LoadState.LOADING ||
                mainSharedState.search.contact.loadState == LoadState.LOADING ||
                mainSharedState.search.message.loadState == LoadState.LOADING
            )

    val bottomBarClearance = LocalBottomBarClearance.current
    val isSplit = layoutType == LayoutType.SPLIT
    val selectedContactId = state.contactDetail.contactWithExtensionInfo?.contact?.contactId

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
            val searchInputField: @Composable () -> Unit = {
                SearchBarDefaults.InputField(
                    query = mainSharedState.search.query,
                    onQueryChange = {
                        onMainSharedEvent(MainSharedEvent.QueryInput(it))
                    },
                    onSearch = {
                        if (it.isNotBlank()) {
                            onMainSharedEvent(MainSharedEvent.SearchConfirm(it))
                        }
                    },
                    expanded = mainSharedState.search.isActive,
                    onExpandedChange = { onMainSharedEvent(MainSharedEvent.TriggerSearchBar(it)) },
                    enabled = true,
                    placeholder = { Text(text = stringResource(R.string.msg_search_parabox)) },
                    leadingIcon = {
                        IconButton(
                            onClick = {
                                if (mainSharedState.search.isActive) {
                                    onMainSharedEvent(MainSharedEvent.TriggerSearchBar(false))
                                } else if (drawerEnabled) {
                                    onMainSharedEvent(MainSharedEvent.OpenDrawer(!mainSharedState.openDrawer.open))
                                } else {
                                    onMainSharedEvent(MainSharedEvent.TriggerSearchBar(true))
                                }
                            },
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
                                        onMainSharedEvent(MainSharedEvent.QueryInput(""))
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
                                        onClick = { onMainSharedEvent(MainSharedEvent.SearchAvatarClicked) },
                                    )
                                }
                            }
                        }
                    },
                    interactionSource = null,
                )
            }

            if (isSplit) {
                DockedSearchBar(
                    inputField = searchInputField,
                    expanded = mainSharedState.search.isActive,
                    onExpandedChange = { onMainSharedEvent(MainSharedEvent.TriggerSearchBar(it)) },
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
                            onEvent = onMainSharedEvent,
                        )
                    },
                )
            } else {
                SearchBar(
                    inputField = searchInputField,
                    expanded = mainSharedState.search.isActive,
                    onExpandedChange = { onMainSharedEvent(MainSharedEvent.TriggerSearchBar(it)) },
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
                            onEvent = onMainSharedEvent,
                        )
                    },
                )
            }
        },
    ) { scaffoldPadding ->
        val showEmptyState = contactListData.isLoaded && contactListData.entries.isEmpty()
        val listContentPadding = scaffoldPadding.withBottomBarClearance(
            if (!showEmptyState) bottomBarClearance + 16.dp else 0.dp,
        )

        val pullToRefreshState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.sendEvent(ContactPageEvent.RefreshContacts) },
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullToRefreshState,
                    isRefreshing = state.isRefreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = scaffoldPadding.calculateTopPadding()),
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                !contactListData.isLoaded -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(scaffoldPadding)
                            .padding(bottom = bottomBarClearance),
                        contentAlignment = Alignment.Center,
                    ) {
                        ContainedLoadingIndicator()
                    }
                }

                showEmptyState -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = scaffoldPadding.calculateTopPadding()),
                    ) {
                        ContactSectionTitleRow(
                            title = stringResource(R.string.contact_person),
                            count = null,
                            badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(
                                start = horizontalPadding,
                                end = horizontalPadding,
                                top = 18.dp,
                                bottom = 10.dp,
                            ),
                        )
                        if (connections.isNotEmpty()) {
                            ContactFilterBar(
                                friendOnly = state.friendOnly,
                                selectedConnectionId = state.selectedConnectionId,
                                connections = connections,
                                isRefreshing = state.isRefreshing,
                                horizontalPadding = horizontalPadding,
                                onRefresh = { viewModel.sendEvent(ContactPageEvent.RefreshContacts) },
                                onToggleFriendOnly = { viewModel.sendEvent(ContactPageEvent.ToggleFriendOnly) },
                                onSelectConnection = { viewModel.sendEvent(ContactPageEvent.SelectConnectionFilter(it)) },
                            )
                        }
                        EmptyContactNoticeBlock(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(bottom = bottomBarClearance + scaffoldPadding.calculateBottomPadding()),
                            mainSharedState = mainSharedState,
                            hasConnections = connections.isNotEmpty(),
                            friendOnly = state.friendOnly,
                            hasConnectionFilter = state.selectedConnectionId != null,
                            totalContactsCount = contactListData.totalContactsCount,
                            isRefreshing = state.isRefreshing,
                            onAddConnection = {
                                coroutineScope.launch {
                                    onMainSharedEvent(MainSharedEvent.RootNavigate(RootNavigateTarget.Setting))
                                    delay(300)
                                    onMainSharedEvent(MainSharedEvent.SettingNavigate(SettingNavigateTarget.ADDONS))
                                }
                            },
                            onShowAllContacts = {
                                viewModel.sendEvent(ContactPageEvent.SetFriendOnly(false))
                            },
                            onClearConnectionFilter = {
                                viewModel.sendEvent(ContactPageEvent.SelectConnectionFilter(null))
                            },
                            onRefreshContacts = {
                                viewModel.sendEvent(ContactPageEvent.RefreshContacts)
                            },
                        )
                    }
                }

                else -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = listContentPadding,
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            item(
                                key = "contact_header",
                                contentType = "header",
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    ContactSectionTitleRow(
                                        title = stringResource(R.string.contact_person),
                                        count = contactListData.displayedCount.takeIf { it > 0 },
                                        badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(
                                            start = horizontalPadding,
                                            end = horizontalPadding,
                                            top = 18.dp,
                                            bottom = 10.dp,
                                        ),
                                    )
                                    ContactFilterBar(
                                        friendOnly = state.friendOnly,
                                        selectedConnectionId = state.selectedConnectionId,
                                        connections = connections,
                                        isRefreshing = state.isRefreshing,
                                        horizontalPadding = horizontalPadding,
                                        onRefresh = { viewModel.sendEvent(ContactPageEvent.RefreshContacts) },
                                        onToggleFriendOnly = { viewModel.sendEvent(ContactPageEvent.ToggleFriendOnly) },
                                        onSelectConnection = {
                                            viewModel.sendEvent(ContactPageEvent.SelectConnectionFilter(it))
                                        },
                                    )
                                }
                            }

                            items(
                                items = contactListData.entries,
                                key = { it.stableKey },
                                contentType = { entry ->
                                    when (entry) {
                                        is ContactListEntry.SectionHeader -> "section_header"
                                        is ContactListEntry.ContactRow -> "contact_row"
                                    }
                                },
                            ) { entry ->
                                when (entry) {
                                    is ContactListEntry.SectionHeader -> {
                                        ContactSectionHeader(
                                            letter = entry.letter,
                                            modifier = Modifier
                                                .padding(horizontal = horizontalPadding)
                                                .animateItem(
                                                    fadeInSpec = motionScheme.fastEffectsSpec(),
                                                    fadeOutSpec = motionScheme.fastEffectsSpec(),
                                                    placementSpec = motionScheme.defaultSpatialSpec(),
                                                ),
                                        )
                                    }

                                    is ContactListEntry.ContactRow -> {
                                        ContactListItemRow(
                                            contactWithExtensionInfo = entry.item,
                                            isFirstInSection = entry.isFirstInSection,
                                            isLastInSection = entry.isLastInSection,
                                            isSelected = entry.item.contact.contactId == selectedContactId,
                                            isExpanded = isSplit,
                                            showFriendBadge = !state.friendOnly,
                                            onClick = {
                                                viewModel.sendEvent(ContactPageEvent.LoadContactDetail(entry.item))
                                                onOpenContactDetail()
                                            },
                                            modifier = Modifier
                                                .padding(horizontal = horizontalPadding)
                                                .animateItem(
                                                    fadeInSpec = motionScheme.fastEffectsSpec(),
                                                    fadeOutSpec = motionScheme.fastEffectsSpec(),
                                                    placementSpec = motionScheme.defaultSpatialSpec(),
                                                ),
                                        )
                                    }
                                }
                            }
                        }

                        ContactFastScroller(
                            listState = listState,
                            entryIndexToLetter = contactListData.entryIndexToLetter,
                            headerItemCount = 1,
                            contentPadding = listContentPadding,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ContactSectionTitleRow(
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
            val badgeLabel = count?.toString().orEmpty()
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
                    label = "contact_section_header_badge",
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ContactFilterBar(
    friendOnly: Boolean,
    selectedConnectionId: Long?,
    connections: List<MainSharedState.ConnectionAccountItem>,
    isRefreshing: Boolean,
    horizontalPadding: Dp,
    onRefresh: () -> Unit,
    onToggleFriendOnly: () -> Unit,
    onSelectConnection: (Long?) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            bottom = 14.dp,
        ),
    ) {
        if (connections.isNotEmpty()) {
            item(key = "filter_sync_action") {
                FilledTonalIconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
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
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.msg_sync_contacts),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        item(key = "filter_friend_only") {
            ContactFilterToggleButton(
                selected = friendOnly,
                label = stringResource(R.string.msg_friends_only),
                onClick = onToggleFriendOnly,
            )
        }
        if (connections.isNotEmpty()) {
            item(key = "filter_divider") {
                VerticalDivider(
                    modifier = Modifier.height(18.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                )
            }
            items(
                items = connections,
                key = { "filter_conn_${it.connectionId}" },
            ) { conn ->
                val chipLabel = conn.alias.ifBlank { conn.extensionName }
                ContactFilterToggleButton(
                    selected = selectedConnectionId == conn.connectionId,
                    label = chipLabel,
                    onClick = { onSelectConnection(conn.connectionId) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ContactFilterToggleButton(
    selected: Boolean,
    label: String,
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
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }
}
