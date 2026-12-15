package com.ojhdtapp.parabox.ui.contact

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DockedSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.RootNavigateTarget
import com.ojhdtapp.parabox.ui.SettingNavigateTarget
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.MyFilterChip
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
    val snackBarHostState = remember { SnackbarHostState() }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val contactListData by viewModel.contactListData.collectAsStateWithLifecycle()

    val menuPainter = rememberAnimatedVectorPainter(
        animatedImageVector = AnimatedImageVector.animatedVectorResource(id = R.drawable.avd_pathmorph_drawer_hamburger_to_arrow),
        atEnd = mainSharedState.search.isActive,
    )
    val listState = rememberLazyListState()

    val horizontalPadding by animateDpAsState(
        targetValue = when (layoutType) {
            LayoutType.NORMAL -> 16.dp
            LayoutType.SINGLE_PAGE -> 16.dp
            LayoutType.SPLIT -> 2.dp
        },
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "contact_horizontal_padding",
    )
    val searchBarPadding by animateDpAsState(
        targetValue = if (mainSharedState.search.isActive || layoutType == LayoutType.SPLIT) 0.dp else 16.dp,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "contact_search_bar_padding",
    )
    val shouldHoverSearchBar by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
    }
    val searchBarShadowElevation by animateDpAsState(
        targetValue = if (shouldHoverSearchBar) 3.dp else 0.dp,
        label = "contact_search_bar_elevation",
    )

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
                        val drawerEnabled = LocalDrawerEnabled.current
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
                        AnimatedVisibility(
                            visible = !mainSharedState.search.isActive,
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            SearchBarAccountAvatarButton(
                                mainSharedState = mainSharedState,
                                avatarSize = 36.dp,
                                onClick = { onMainSharedEvent(MainSharedEvent.SearchAvatarClicked) },
                            )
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
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = state.isRefreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = scaffoldPadding.calculateTopPadding()),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    color = MaterialTheme.colorScheme.primary,
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            if (showEmptyState) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = scaffoldPadding.calculateTopPadding()),
                ) {
                    if (connections.isNotEmpty()) {
                        ContactFilterBar(
                            friendOnly = state.friendOnly,
                            selectedConnectionId = state.selectedConnectionId,
                            connections = connections,
                            horizontalPadding = horizontalPadding,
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
            } else {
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
                                ContactFilterBar(
                                    friendOnly = state.friendOnly,
                                    selectedConnectionId = state.selectedConnectionId,
                                    connections = connections,
                                    horizontalPadding = horizontalPadding,
                                    onToggleFriendOnly = { viewModel.sendEvent(ContactPageEvent.ToggleFriendOnly) },
                                    onSelectConnection = {
                                        viewModel.sendEvent(ContactPageEvent.SelectConnectionFilter(it))
                                    },
                                )
                                Text(
                                    modifier = Modifier.padding(
                                        start = horizontalPadding,
                                        end = horizontalPadding,
                                        top = 4.dp,
                                        bottom = 4.dp,
                                    ),
                                    text = if (state.friendOnly) {
                                        stringResource(R.string.msg_all_friends_count, contactListData.displayedCount)
                                    } else {
                                        stringResource(R.string.msg_all_contacts_count, contactListData.displayedCount)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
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
                                        modifier = Modifier.padding(horizontal = horizontalPadding),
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
                                        modifier = Modifier.padding(horizontal = horizontalPadding),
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

@Composable
private fun ContactFilterBar(
    friendOnly: Boolean,
    selectedConnectionId: Long?,
    connections: List<MainSharedState.ConnectionAccountItem>,
    horizontalPadding: Dp,
    onToggleFriendOnly: () -> Unit,
    onSelectConnection: (Long?) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            top = 12.dp,
            bottom = 8.dp,
        ),
    ) {
        item(key = "filter_friend_only") {
            MyFilterChip(
                selected = friendOnly,
                label = { Text(text = stringResource(R.string.msg_friends_only)) },
                onClick = onToggleFriendOnly,
            )
        }
        if (connections.isNotEmpty()) {
            item(key = "filter_divider") {
                VerticalDivider(
                    modifier = Modifier.height(18.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
            }
            items(
                items = connections,
                key = { "filter_conn_${it.connectionId}" },
            ) { conn ->
                val chipLabel = conn.alias.ifBlank { conn.extensionName }
                MyFilterChip(
                    selected = selectedConnectionId == conn.connectionId,
                    label = { Text(text = chipLabel) },
                    onClick = { onSelectConnection(conn.connectionId) },
                )
            }
        }
    }
}
