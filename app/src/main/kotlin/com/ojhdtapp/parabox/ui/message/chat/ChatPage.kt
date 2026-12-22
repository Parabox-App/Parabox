package com.ojhdtapp.parabox.ui.message.chat

import androidx.compose.ui.res.stringResource
import com.ojhdtapp.parabox.R

import android.os.Build
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.flowWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.ChatPickerDialog
import com.ojhdtapp.parabox.ui.common.DismissibleBottomSheet
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.LocalSystemUiController
import com.ojhdtapp.parabox.ui.common.PredictiveBackDefaults
import com.ojhdtapp.parabox.ui.message.MessagePageEffect
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import com.ojhdtapp.parabox.ui.message.MessagePageViewModel
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel
import com.ojhdtapp.parabox.ui.message.chat.top_bar.NormalChatTopBar
import com.ojhdtapp.parabox.ui.theme.LocalDarkTheme
import com.ojhdtapp.parabox.ui.theme.MonetThemeGenerator
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun rememberChatImagePreviewerState(
    state: MessagePageState,
): ImagePreviewerState {
    val latestState = rememberUpdatedState(state)
    return remember {
        ImagePreviewerState(
            pageCount = {
                latestState.value.chatDetail.imagePreviewerState.imageSnapshotList.size
            },
            getKey = { index ->
                val current = latestState.value.chatDetail
                val imageItem = current.imagePreviewerState.imageSnapshotList.getOrNull(index)
                val elementId = imageItem?.elementId ?: 0L
                if (current.infoAreaState.expanded) {
                    "info_area_$elementId"
                } else {
                    elementId
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatPage(
    modifier: Modifier = Modifier,
    viewModel: MessagePageViewModel,
    state: MessagePageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    previewerState: ImagePreviewerState,
    messageLazyPagingItems: LazyPagingItems<ChatPageUiModel>,
    onNavigateBack: () -> Unit,
    onToggleInfoArea: () -> Unit,
    onEvent: (MessagePageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    if (layoutType == LayoutType.SPLIT) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Crossfade(
                targetState = state.chatDetail.chat == null,
                label = "chat_empty_normal_crossfade",
            ) { isEmpty ->
                if (isEmpty) {
                    EmptyChatPage(
                        modifier = modifier,
                        layoutType = layoutType,
                        withStatusBarPadding = false,
                    )
                } else {
                    NormalChatPage(
                        modifier = modifier,
                        viewModel = viewModel,
                        state = state,
                        mainSharedState = mainSharedState,
                        layoutType = layoutType,
                        previewerState = previewerState,
                        messageLazyPagingItems = messageLazyPagingItems,
                        renderPreviewerOverlay = false,
                        handleInfoAreaInline = false,
                        onNavigateBack = onNavigateBack,
                        onToggleInfoArea = onToggleInfoArea,
                        onEvent = onEvent,
                        onMainSharedEvent = onMainSharedEvent,
                    )
                }
            }
        }
    } else {
        NormalChatPage(
            modifier = modifier,
            viewModel = viewModel,
            state = state,
            mainSharedState = mainSharedState,
            layoutType = layoutType,
            previewerState = previewerState,
            messageLazyPagingItems = messageLazyPagingItems,
            renderPreviewerOverlay = false,
            handleInfoAreaInline = false,
            onNavigateBack = onNavigateBack,
            onToggleInfoArea = onToggleInfoArea,
            onEvent = onEvent,
            onMainSharedEvent = onMainSharedEvent,
        )
    }
}

/**
 * Extra pane for Chat Info rendered by Navigation 3 [androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy.extraPane].
 */
@Composable
fun ChatInfoExtraPane(
    modifier: Modifier = Modifier,
    viewModel: MessagePageViewModel,
    state: MessagePageState,
    layoutType: LayoutType,
    previewerState: ImagePreviewerState,
    messageLazyPagingItems: LazyPagingItems<ChatPageUiModel>,
    onOpenChatFavorites: (chatId: Long) -> Unit = {},
    onClose: () -> Unit,
    onEvent: (MessagePageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val containerModifier = if (layoutType == LayoutType.SPLIT) {
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    } else {
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    }

    val memberListData by viewModel.chatMemberListData.collectAsStateWithLifecycle()

    Box(modifier = containerModifier) {
        if (state.chatDetail.chat != null) {
            InfoArea(
                modifier = Modifier.fillMaxSize(),
                memberListData = memberListData,
                infoAreaState = state.chatDetail.infoAreaState,
                transferTasksByResourceKey = state.chatDetail.transferTasksByResourceKey,
                chatFavoriteCount = state.chatDetail.favoritedMessageIds.size,
                previewerState = previewerState,
                imageSnapshotList = state.chatDetail.imagePreviewerState.imageSnapshotList,
                onOpenChatFavorites = onOpenChatFavorites,
                onImageClick = { _, elementId ->
                    coroutineScope.launch {
                        refreshImageSnapshotList(
                            elementId = elementId,
                            oldList = state.chatDetail.imagePreviewerState.imageSnapshotList,
                            messageLazyPagingItems = messageLazyPagingItems,
                            onEvent = onEvent,
                        )
                    }
                },
                onLazyGridEndReached = {
                    coroutineScope.launch {
                        val oldList = state.chatDetail.imagePreviewerState.imageSnapshotList
                        val oldMediaList = state.chatDetail.infoAreaState.mediaSnapshotList
                        val lastIndex = maxOf(
                            oldList.lastOrNull()?.indexInPaging ?: -1,
                            oldMediaList.lastOrNull()?.indexInPaging ?: -1,
                        )
                        if (lastIndex >= 0) {
                            if (lastIndex < messageLazyPagingItems.itemCount) {
                                messageLazyPagingItems[lastIndex]
                            } else if (messageLazyPagingItems.itemCount > 0) {
                                messageLazyPagingItems[messageLazyPagingItems.itemCount - 1]
                                Log.d("parabox", "$lastIndex/${messageLazyPagingItems.itemCount} index out of bound")
                            }
                        } else if (messageLazyPagingItems.itemCount > 0) {
                            messageLazyPagingItems[messageLazyPagingItems.itemCount - 1]
                        }
                        delay(200)
                        refreshImageSnapshotList(
                            elementId = null,
                            oldList = oldList,
                            messageLazyPagingItems = messageLazyPagingItems,
                            onEvent = onEvent,
                        )
                        refreshInfoMediaSnapshotList(
                            oldList = oldMediaList,
                            messageLazyPagingItems = messageLazyPagingItems,
                            onEvent = onEvent,
                        )
                        refreshInfoFileSnapshotList(
                            oldList = state.chatDetail.infoAreaState.fileSnapshotList,
                            messageLazyPagingItems = messageLazyPagingItems,
                            onEvent = onEvent,
                        )
                    }
                },
                onShowContactDetail = {
                    onMainSharedEvent(MainSharedEvent.ShowContactDetailDialog(it))
                },
                onClose = onClose,
                onEvent = onEvent,
                onMainSharedEvent = onMainSharedEvent,
            )
        }
    }
}

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun NormalChatPage(
    modifier: Modifier = Modifier,
    viewModel: MessagePageViewModel,
    state: MessagePageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    previewerState: ImagePreviewerState = rememberChatImagePreviewerState(state),
    messageLazyPagingItems: LazyPagingItems<ChatPageUiModel> = viewModel.messagePagingDataFlow.collectAsLazyPagingItems(),
    renderPreviewerOverlay: Boolean = true,
    handleInfoAreaInline: Boolean = true,
    onNavigateBack: () -> Unit = {},
    onToggleInfoArea: (() -> Unit)? = null,
    onEvent: (e: MessagePageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val systemUiController = LocalSystemUiController.current
    val density = LocalDensity.current
    val currentChat = state.chatDetail.chat
    val chatId = currentChat?.chatId
    val validChatIds = remember(currentChat) {
        currentChat?.let {
            buildSet {
                add(it.chatId)
                addAll(it.subChatIds)
            }
        } ?: emptySet()
    }
    val lazyListState = remember(chatId) { LazyListState() }
    val fabExtended by remember(lazyListState) {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex > 2
        }
    }
    val entryUnreadCount = state.chatDetail.entryUnreadCount
    val atLatestOffsetThresholdPx = remember(density) { with(density) { 24.dp.roundToPx() } }
    val itemSnapshot = messageLazyPagingItems.itemSnapshotList
    val enableImageStack = mainSharedState.datastore.enableImageStack
    val imageStackSlots = remember(itemSnapshot, enableImageStack) {
        if (enableImageStack) {
            MessageImageStackGrouper.computeCrossMessageStacks(itemSnapshot)
        } else {
            emptyMap()
        }
    }
    val currentImageStackSlots by rememberUpdatedState(imageStackSlots)
    val editStateForRecording = state.chatDetail.editAreaState
    val showLiveRecordingBubble = editStateForRecording.mode == EditAreaMode.AUDIO_RECORDER &&
        editStateForRecording.audioRecorderState !is AudioRecorderState.Ready
    val currentShowLiveRecordingBubble by rememberUpdatedState(showLiveRecordingBubble)
    var isRestoringReadPosition by remember(chatId) { mutableStateOf(chatId != null) }

    LaunchedEffect(chatId, lazyListState, isRestoringReadPosition, entryUnreadCount, atLatestOffsetThresholdPx) {
        if (chatId == null || isRestoringReadPosition || entryUnreadCount <= 0) return@LaunchedEffect
        snapshotFlow {
            lazyListState.firstVisibleItemIndex == 0 &&
                lazyListState.firstVisibleItemScrollOffset <= atLatestOffsetThresholdPx
        }.firstOrNull { it }?.let {
            onEvent(MessagePageEvent.ClearEntryUnreadCount)
        }
    }

    LaunchedEffect(chatId, lazyListState) {
        val chat = currentChat
        if (chat == null) {
            isRestoringReadPosition = false
            return@LaunchedEffect
        }
        isRestoringReadPosition = true
        try {
            if (viewModel.consumeExplicitScrollPending(chat.chatId)) {
                return@LaunchedEffect
            }
            val restorable = viewModel.loadReadPositionForRestore(chat) ?: return@LaunchedEffect
            val anchorPos = restorable.position
            if (restorable.estimatedIndex == 0 && anchorPos.anchorScrollOffsetPx == 0) {
                return@LaunchedEffect
            }

            val userDraggedState = mutableStateOf(false)
            val dragWatcher = launch {
                lazyListState.interactionSource.interactions.collect { interaction ->
                    if (interaction is DragInteraction.Start) {
                        userDraggedState.value = true
                    }
                }
            }
            try {
                val ready = withTimeoutOrNull(3000L) {
                    snapshotFlow {
                        val snap = messageLazyPagingItems.itemSnapshotList
                        val isMine = ChatReadPositionHelper.isSnapshotForChat(snap, validChatIds)
                        val isEmptyLoaded = snap.isEmpty() &&
                            messageLazyPagingItems.loadState.refresh is androidx.paging.LoadState.NotLoading
                        isMine || isEmptyLoaded || userDraggedState.value
                    }.firstOrNull { it }
                }
                if (ready != true || userDraggedState.value || messageLazyPagingItems.itemCount == 0) {
                    return@LaunchedEffect
                }

                fun findTarget(): Int {
                    val snap = messageLazyPagingItems.itemSnapshotList
                    if (!ChatReadPositionHelper.isSnapshotForChat(snap, validChatIds)) return -1
                    return ChatReadPositionHelper.findAnchorIndexInSnapshot(
                        snapshot = snap,
                        imageStackSlots = currentImageStackSlots,
                        anchorMessageId = anchorPos.anchorMessageId,
                    )
                }

                var targetIndex = findTarget()
                if (targetIndex < 0 && messageLazyPagingItems.itemCount > 0 && !userDraggedState.value) {
                    var probeIndex = restorable.estimatedIndex.coerceIn(0, messageLazyPagingItems.itemCount - 1)
                    lazyListState.scrollToItem(probeIndex)
                    val foundFirst = withTimeoutOrNull(2000L) {
                        snapshotFlow {
                            if (userDraggedState.value) Int.MIN_VALUE else findTarget()
                        }.firstOrNull { it >= 0 || it == Int.MIN_VALUE }
                    }
                    if (foundFirst != null && foundFirst >= 0) {
                        targetIndex = foundFirst
                    } else if (!userDraggedState.value) {
                        repeat(4) {
                            if (targetIndex >= 0 || userDraggedState.value || messageLazyPagingItems.itemCount == 0) {
                                return@repeat
                            }
                            val nextProbe = ChatReadPositionHelper.computeNextProbeIndex(
                                snapshot = messageLazyPagingItems.itemSnapshotList,
                                currentProbeIndex = probeIndex,
                                anchorTimestamp = anchorPos.anchorMessageTimestamp,
                                totalItemCount = messageLazyPagingItems.itemCount,
                            ) ?: return@repeat
                            probeIndex = nextProbe
                            lazyListState.scrollToItem(probeIndex)
                            val found = withTimeoutOrNull(1200L) {
                                snapshotFlow {
                                    if (userDraggedState.value) Int.MIN_VALUE else findTarget()
                                }.firstOrNull { it >= 0 || it == Int.MIN_VALUE }
                            }
                            if (found != null && found >= 0) {
                                targetIndex = found
                            }
                        }
                    }
                }

                if (!userDraggedState.value) {
                    val leadingOffset = if (currentShowLiveRecordingBubble) 1 else 0
                    if (targetIndex >= 0) {
                        lazyListState.scrollToItem(
                            index = targetIndex + leadingOffset,
                            scrollOffset = anchorPos.anchorScrollOffsetPx.coerceAtLeast(0),
                        )
                    } else {
                        lazyListState.scrollToItem(0)
                    }
                }
            } finally {
                dragWatcher.cancel()
            }
        } finally {
            isRestoringReadPosition = false
        }
    }

    LaunchedEffect(chatId, lazyListState, atLatestOffsetThresholdPx) {
        val targetChatId = chatId ?: return@LaunchedEffect
        snapshotFlow {
            if (isRestoringReadPosition) return@snapshotFlow null
            val visibleIndices = lazyListState.layoutInfo.visibleItemsInfo.map { it.index }
            ChatReadPositionHelper.captureAnchor(
                chatId = targetChatId,
                validChatIds = validChatIds,
                visibleListIndices = visibleIndices,
                firstVisibleItemIndex = lazyListState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = lazyListState.firstVisibleItemScrollOffset,
                snapshot = messageLazyPagingItems.itemSnapshotList,
                imageStackSlots = currentImageStackSlots,
                leadingTransientItemCount = if (currentShowLiveRecordingBubble) 1 else 0,
                atLatestOffsetThresholdPx = atLatestOffsetThresholdPx,
                nowMs = 0L,
            )
        }.collect { anchor ->
            if (anchor != null) {
                viewModel.onReadPositionObserved(anchor)
            }
        }
    }

    LaunchedEffect(chatId, lazyListState, atLatestOffsetThresholdPx) {
        val tracker = ChatLatestScrollTracker(atLatestOffsetThresholdPx)
        var isUserDragging = false
        var autoScrollJob: kotlinx.coroutines.Job? = null

        launch {
            lazyListState.interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is DragInteraction.Start -> {
                        isUserDragging = true
                        autoScrollJob?.cancel()
                    }

                    is DragInteraction.Stop,
                    is DragInteraction.Cancel,
                    -> {
                        isUserDragging = false
                    }
                }
            }
        }

        snapshotFlow {
            val firstItem = messageLazyPagingItems.itemSnapshotList.firstOrNull()
            ChatScrollObservation(
                latestItemId = firstItem?.id,
                latestSentByMe = (firstItem as? ChatPageUiModel.MessageWithSender)?.message?.sentByMe == true,
                firstVisibleItemIndex = lazyListState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = lazyListState.firstVisibleItemScrollOffset,
                isUserDragging = isUserDragging,
                isAutoScrolling = autoScrollJob?.isActive == true,
                isRestoringPosition = isRestoringReadPosition,
            )
        }.collect { observation ->
            if (tracker.onObservation(observation)) {
                autoScrollJob?.cancel()
                autoScrollJob = launch {
                    withFrameNanos {}
                    if (lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 0) {
                        lazyListState.animateScrollToItem(0)
                    }
                }
            }
        }
    }

    // Trigger A: fetch older remote history immediately when local Room pages are exhausted
    LaunchedEffect(chatId, lazyListState) {
        val chat = currentChat ?: return@LaunchedEffect
        snapshotFlow {
            val totalItems = messageLazyPagingItems.itemCount
            val lastVisibleIndex = lazyListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val localAppendEnded = messageLazyPagingItems.loadState.append.endOfPaginationReached
            localAppendEnded && totalItems > 0 && lastVisibleIndex >= totalItems - 8
        }.collect { shouldFetchBoundary ->
            if (shouldFetchBoundary) {
                viewModel.loadOlderHistory(chat)
            }
        }
    }

    // Trigger B: optional sliding-window gap healing while scrolling through history
    val enableHistoryGapHeal = mainSharedState.datastore.enableHistoryGapHeal
    LaunchedEffect(chatId, lazyListState, enableHistoryGapHeal) {
        val chat = currentChat ?: return@LaunchedEffect
        if (!enableHistoryGapHeal) return@LaunchedEffect
        var lastHealedIndex = 0
        var settleJob: kotlinx.coroutines.Job? = null

        fun resolveViewportTarget(firstVisible: Int, lastVisible: Int): PendingGapHealRequest? {
            val snapshot = messageLazyPagingItems.itemSnapshotList
            if (snapshot.isEmpty()) return null
            val start = firstVisible.coerceIn(0, snapshot.lastIndex)
            val end = lastVisible.coerceIn(start, snapshot.lastIndex)
            val visibleAnchors = ArrayList<VisibleMessageAnchor>(end - start + 1)
            for (i in start..end) {
                val entry = snapshot[i] as? ChatPageUiModel.MessageWithSender ?: continue
                visibleAnchors.add(
                    VisibleMessageAnchor(
                        uid = entry.message.uid,
                        timestamp = entry.message.timestamp,
                        verified = entry.message.verified,
                    )
                )
            }
            return HistoryGapAnchorSelector.select(visibleAnchors)
        }

        fun dispatchGapHeal(target: PendingGapHealRequest) {
            viewModel.healHistoryGapAt(
                chat = chat,
                anchorUid = target.anchorUid,
                anchorTimestamp = target.anchorTimestamp,
                targetOlderUid = target.targetOlderUid,
                targetOlderTimestamp = target.targetOlderTimestamp,
            )
        }

        data class GapHealViewportState(
            val firstVisible: Int,
            val lastVisible: Int,
            val isScrolling: Boolean,
            val target: PendingGapHealRequest?,
        )

        snapshotFlow {
            val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
            val firstVisible = visibleItems.firstOrNull()?.index ?: -1
            val lastVisible = visibleItems.lastOrNull()?.index ?: -1
            // Read itemSnapshotList inside snapshotFlow so replacing Paging placeholders
            // at the stopped viewport automatically re-triggers gap heal with real items.
            val target = if (firstVisible >= 0 && lastVisible >= firstVisible) {
                resolveViewportTarget(firstVisible, lastVisible)
            } else {
                null
            }
            GapHealViewportState(
                firstVisible = firstVisible,
                lastVisible = lastVisible,
                isScrolling = lazyListState.isScrollInProgress,
                target = target,
            )
        }.collect { vp ->
            // Skip at the very bottom (index 0) where onChatFocusEnter already syncs the latest 30 messages
            if (vp.firstVisible <= 0 && vp.lastVisible <= 12) {
                settleJob?.cancel()
                return@collect
            }
            val target = vp.target ?: run {
                settleJob?.cancel()
                return@collect
            }
            if (kotlin.math.abs(vp.lastVisible - lastHealedIndex) >= 15) {
                settleJob?.cancel()
                lastHealedIndex = vp.lastVisible
                dispatchGapHeal(target)
            } else if (!vp.isScrolling) {
                settleJob?.cancel()
                settleJob = launch {
                    delay(300L)
                    lastHealedIndex = vp.lastVisible
                    dispatchGapHeal(target)
                }
            } else {
                settleJob?.cancel()
            }
        }
    }

    if (renderPreviewerOverlay) {
        ChatImagePreviewerEffectHost(
            viewModel = viewModel,
            state = state,
            layoutType = layoutType,
            previewerState = previewerState,
            messageLazyPagingItems = messageLazyPagingItems,
            onEvent = onEvent,
        )
    }

    val imeInsets = WindowInsets.ime
    val imeVisible = WindowInsets.isImeVisible
    val hasImeInset by remember(imeInsets, density) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    val imeOccupiesBottom = imeVisible || hasImeInset
    val editState = state.chatDetail.editAreaState

    DisposableEffect(chatId, lifecycleOwner) {
        if (currentChat != null) {
            viewModel.onChatFocusEnter(currentChat)
        }
        var firstResumeSeen = false
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                if (currentChat != null) {
                    viewModel.onChatForegroundStart(currentChat)
                }
            } else if (event == Lifecycle.Event.ON_RESUME) {
                if (firstResumeSeen && currentChat != null) {
                    viewModel.onChatFocusEnter(currentChat, forceSync = true)
                }
                firstResumeSeen = true
            } else if (event == Lifecycle.Event.ON_STOP) {
                viewModel.onChatForegroundStop()
                viewModel.flushCurrentDraft()
                viewModel.flushReadPosition(chatId)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onChatForegroundStop()
            viewModel.flushCurrentDraft()
            viewModel.flushReadPosition(chatId)
            if (currentChat != null) {
                viewModel.onChatFocusExit(currentChat)
            }
        }
    }

    LaunchedEffect(
        chatId,
        editState.input.text.toString(),
        editState.chosenQuoteReply?.message?.messageId,
        editState.pendingAtMentions,
    ) {
        if (chatId != null) {
            viewModel.onDraftInputChanged(chatId)
        }
    }
    val editorRequester = remember(chatId) { FocusRequester() }
    var editorFocused by remember(chatId) { mutableStateOf(false) }
    val chatSearchState = state.chatDetail.chatSearchState
    val imeScrollModifier = rememberChatImeScrollModifier(
        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && chatId != null &&
            !chatSearchState.isActive && !editState.expanded && editState.mode == EditAreaMode.NORMAL,
        chatId = chatId,
        listState = lazyListState,
        editorRequester = editorRequester,
        editorFocused = editorFocused,
    )
    val snackBarHostState = remember { SnackbarHostState() }
    var snackBarJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var highlightedMessageUid by remember { mutableStateOf<String?>(null) }
    var highlightJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun matchesQuoteUid(messageUid: String, quoteUid: String): Boolean {
        if (messageUid == quoteUid) return true
        // QQ and similar protocols may encode quote target as "<chatUid>:<seq>:0" while the
        // stored message uid includes a non-zero random suffix "<chatUid>:<seq>:<random>".
        if (quoteUid.endsWith(":0")) {
            val prefix = quoteUid.removeSuffix("0")
            if (prefix.length > 2 && messageUid.startsWith(prefix)) return true
        }
        return messageUid.startsWith("$quoteUid:")
    }

    val resolveQuoteFallback: (String) -> Pair<String?, String>? = remember(messageLazyPagingItems) {
        { quoteUid ->
            val snapshot = messageLazyPagingItems.itemSnapshotList
            var found: Pair<String?, String>? = null
            for (i in 0 until snapshot.size) {
                val entry = snapshot[i] as? ChatPageUiModel.MessageWithSender ?: continue
                if (matchesQuoteUid(entry.message.uid, quoteUid)) {
                    found = entry.sender.name to entry.message.contentString
                    break
                }
            }
            found
        }
    }

    val hapticFeedback = LocalHapticFeedback.current

    fun handleAtClick(pkg: String, at: com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt) {
        val hasValidUid = at.target.uid.isNotBlank() && at.target.uid != "0"
        val cachedContact = if (hasValidUid) {
            (state.chatDetail.atCache["$pkg${at.target.uid}"] as? com.ojhdtapp.parabox.core.util.Resource.Success)?.data
        } else {
            null
        }
        if (cachedContact != null) {
            onMainSharedEvent(MainSharedEvent.LoadContactDetailDialog(cachedContact.contactId))
        } else {
            onMainSharedEvent(
                MainSharedEvent.LoadContactDetailDialogByPlatformInfo(
                    pkg = pkg,
                    uid = at.target.uid,
                    fallbackName = at.target.basicInfo.name?.removePrefix("@")?.trim()?.takeIf { it.isNotBlank() },
                    chatId = state.chatDetail.chat?.chatId,
                    onNotFound = {
                        snackBarJob?.cancel()
                        snackBarJob = coroutineScope.launch {
                            snackBarHostState.showSnackbar(
                                message = context.getString(R.string.msg_contact_info_not_found),
                                withDismissAction = true,
                            )
                        }
                    },
                )
            )
        }
    }

    fun handleAvatarLongClick(contact: com.ojhdtapp.parabox.domain.model.Contact) {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        onEvent(MessagePageEvent.InsertAtMention(contact))
        runCatching { editorRequester.requestFocus() }
    }
    var activeEntitySheet by remember {
        mutableStateOf<Pair<com.ojhdtapp.parabox.domain.service.entity_extraction.ExtractedEntity, String>?>(null)
    }

    EntityActionBottomSheet(
        entity = activeEntitySheet?.first,
        messageContextText = activeEntitySheet?.second.orEmpty(),
        onDismiss = { activeEntitySheet = null },
        onCopyText = { text -> onEvent(MessagePageEvent.CopyTextToClipboard(text)) },
        onOpenContact = { contactId ->
            onMainSharedEvent(MainSharedEvent.LoadContactDetailDialog(contactId))
        },
        onSearchInApp = { query ->
            onEvent(MessagePageEvent.ToggleChatSearch(true))
            onEvent(MessagePageEvent.UpdateChatSearchQuery(query))
            onEvent(MessagePageEvent.SubmitChatSearch)
        },
    )

    fun jumpToMessageByUid(targetUid: String) {
        coroutineScope.launch {
            val snapshot = messageLazyPagingItems.itemSnapshotList
            var targetIndex = -1
            var matchedMessageUid = targetUid
            for (i in 0 until snapshot.size) {
                val entry = snapshot[i] as? ChatPageUiModel.MessageWithSender ?: continue
                if (matchesQuoteUid(entry.message.uid, targetUid)) {
                    targetIndex = when (val slot = imageStackSlots[i]) {
                        is ImageStackSlot.Member -> slot.headIndexInPaging
                        else -> i
                    }
                    matchedMessageUid = entry.message.uid
                    break
                }
            }
            if (targetIndex >= 0) {
                lazyListState.animateScrollToItem(targetIndex)
                highlightJob?.cancel()
                highlightedMessageUid = matchedMessageUid
                highlightJob = launch {
                    delay(1500)
                    if (highlightedMessageUid == matchedMessageUid) {
                        highlightedMessageUid = null
                    }
                }
            } else {
                snackBarJob?.cancel()
                snackBarJob = launch {
                    snackBarHostState.showSnackbar(
                        message = context.getString(R.string.msg_original_msg_not_loaded),
                        withDismissAction = true,
                    )
                }
            }
        }
    }

    fun scrollAndHighlightMessage(messageId: Long, uid: String, estimatedIndex: Int) {
        coroutineScope.launch {
            fun findInSnapshot(): Int {
                val snapshot = messageLazyPagingItems.itemSnapshotList
                for (i in 0 until snapshot.size) {
                    val entry = snapshot[i] as? ChatPageUiModel.MessageWithSender ?: continue
                    if (entry.message.messageId == messageId || (uid.isNotBlank() && entry.message.uid == uid)) {
                        return i
                    }
                }
                return -1
            }

            var targetIndex = findInSnapshot()
            if (targetIndex < 0 && messageLazyPagingItems.itemCount > 0) {
                val clamped = estimatedIndex.coerceIn(0, messageLazyPagingItems.itemCount - 1)
                lazyListState.scrollToItem(clamped)
                val found = withTimeoutOrNull(2500L) {
                    snapshotFlow { findInSnapshot() }.firstOrNull { it >= 0 }
                }
                if (found != null) {
                    targetIndex = found
                } else if (messageLazyPagingItems.itemCount > 0) {
                    // TimeDivider items can shift the raw SQL offset slightly; probe forward a bit.
                    val retryIndex = (clamped + 12).coerceIn(0, messageLazyPagingItems.itemCount - 1)
                    if (retryIndex != clamped) {
                        lazyListState.scrollToItem(retryIndex)
                        targetIndex = withTimeoutOrNull(1500L) {
                            snapshotFlow { findInSnapshot() }.firstOrNull { it >= 0 }
                        } ?: -1
                    }
                }
            }

            if (targetIndex >= 0) {
                lazyListState.animateScrollToItem(targetIndex)
                val highlightKey = uid.ifBlank { messageId.toString() }
                highlightJob?.cancel()
                highlightedMessageUid = highlightKey
                highlightJob = launch {
                    delay(2000)
                    if (highlightedMessageUid == highlightKey) {
                        highlightedMessageUid = null
                    }
                }
            } else {
                snackBarJob?.cancel()
                snackBarJob = launch {
                    snackBarHostState.showSnackbar(
                        message = context.getString(R.string.msg_cannot_locate_target_msg),
                        withDismissAction = true,
                    )
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiEffect.flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
            .collectLatest { effect ->
                when (effect) {
                    is MessagePageEffect.ShowSnackBar -> {
                        snackBarJob?.cancel()
                        snackBarJob = launch {
                            delay(4000)
                            snackBarHostState.currentSnackbarData?.dismiss()
                        }
                        val result = snackBarHostState.showSnackbar(
                            message = effect.message,
                            actionLabel = effect.label,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            effect.callback?.invoke()
                        }
                    }

                    is MessagePageEffect.ScrollToMessage -> {
                        scrollAndHighlightMessage(
                            messageId = effect.messageId,
                            uid = effect.uid,
                            estimatedIndex = effect.estimatedIndex,
                        )
                    }

                    else -> Unit
                }
            }
    }

    // Single priority-ordered transient back handler (never shadows route navigation or sheets/previewers)
    val transientBackAction: (() -> Unit)? = when {
        chatSearchState.isActive -> {
            { onEvent(MessagePageEvent.ToggleChatSearch(false)) }
        }
        state.chatDetail.selectedMessageList.isNotEmpty() -> {
            { onEvent(MessagePageEvent.ClearSelectedMessage) }
        }
        !editState.expanded && editState.mode != EditAreaMode.NORMAL -> {
            { onEvent(MessagePageEvent.UpdateEditAreaMode(EditAreaMode.NORMAL)) }
        }
        !editState.expanded && editState.chosenQuoteReply != null -> {
            { onEvent(MessagePageEvent.ChooseQuoteReply(null)) }
        }
        else -> null
    }
    BackHandler(enabled = transientBackAction != null && (!imeOccupiesBottom || chatSearchState.isActive)) {
        transientBackAction?.invoke()
    }

    val composerBackground = MaterialTheme.colorScheme.surfaceContainer
    val isDarkTheme = LocalDarkTheme.current
    val chatBackgroundUri = mainSharedState.datastore.chatBackgroundUri
    val hasCustomBackground = chatBackgroundUri.isNotBlank()
    val useTransparentBlur = hasCustomBackground && mainSharedState.datastore.enableChatBackgroundBlur
    val barTintAlpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.32f else 0.62f
    val topBarUseLightContent = remember(
        useTransparentBlur,
        mainSharedState.datastore.chatBackgroundTopLuminance,
        isDarkTheme,
        composerBackground,
        barTintAlpha,
    ) {
        val topLum = mainSharedState.datastore.chatBackgroundTopLuminance
        if (!useTransparentBlur || topLum == null) {
            null
        } else {
            MonetThemeGenerator.shouldUseLightContentOnBlurBar(
                regionLuminance = topLum,
                isDarkTheme = isDarkTheme,
                barTintColor = composerBackground,
                barTintAlpha = barTintAlpha,
            )
        }
    }
    val bottomBarUseLightContent = remember(
        useTransparentBlur,
        mainSharedState.datastore.chatBackgroundBottomLuminance,
        isDarkTheme,
        composerBackground,
        barTintAlpha,
    ) {
        val bottomLum = mainSharedState.datastore.chatBackgroundBottomLuminance
        if (!useTransparentBlur || bottomLum == null) {
            null
        } else {
            MonetThemeGenerator.shouldUseLightContentOnBlurBar(
                regionLuminance = bottomLum,
                isDarkTheme = isDarkTheme,
                barTintColor = composerBackground,
                barTintAlpha = barTintAlpha,
            )
        }
    }
    DisposableEffect(useTransparentBlur, topBarUseLightContent, chatSearchState.isActive) {
        val useLight = topBarUseLightContent
        if (useTransparentBlur && !chatSearchState.isActive && useLight != null) {
            systemUiController.setStatusBarColor(isLight = !useLight)
        } else {
            systemUiController.reset()
        }
        onDispose {
            systemUiController.reset()
        }
    }
    val chatHazeState = rememberHazeState()
    val chatBarBlurStyle = remember(composerBackground) {
        HazeStyle(
            backgroundColor = composerBackground,
            blurRadius = 20.dp,
            noiseFactor = 0f,
            tint = HazeTint(composerBackground.copy(alpha = 0.32f)),
        )
    }
    @OptIn(ExperimentalHazeApi::class)
    fun Modifier.chatBarBlurSurface(): Modifier {
        return if (!useTransparentBlur) {
            this.background(composerBackground)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            this.hazeEffect(state = chatHazeState, style = chatBarBlurStyle) {
                this.inputScale = HazeInputScale.Fixed(0.5f)
            }
        } else {
            this.background(composerBackground.copy(alpha = 0.62f))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (size.width > 0 && size.height > 0) {
                    onMainSharedEvent(
                        MainSharedEvent.UpdateChatViewportAspectRatio(
                            size.width.toFloat() / size.height.toFloat(),
                        )
                    )
                }
            }
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        if (hasCustomBackground) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (useTransparentBlur) Modifier.hazeSource(chatHazeState, zIndex = 0f)
                        else Modifier,
                    ),
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(chatBackgroundUri)
                        .crossfade(true)
                        .build(),
                    contentDescription = "chat_background",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (isDarkTheme) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f)),
                    )
                }
            }
        }
        // Draw the composer surface behind the transparent system navigation bar.
        Spacer(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsBottomHeight(WindowInsets.navigationBars.union(WindowInsets.displayCutout))
                .chatBarBlurSurface(),
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                ),
        ) {
            val compact = isCompactChatInput(maxHeight)
            val showHeader = showChatHeader(maxHeight, imeOccupiesBottom) || chatSearchState.isActive
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackBarHostState) },
                topBar = {
                    if (showHeader) NormalChatTopBar(
                        chatDetail = state.chatDetail,
                        layoutType = layoutType,
                        shouldDisplayAvatar = mainSharedState.datastore.displayAvatarOnTopAppBar,
                        useTransparentBlur = useTransparentBlur,
                        useLightContentOnBlur = topBarUseLightContent,
                        hazeState = chatHazeState,
                        onNavigateBack = {
                            if (state.chatDetail.selectedMessageList.isNotEmpty()) {
                                onEvent(MessagePageEvent.ClearSelectedMessage)
                            } else {
                                onNavigateBack()
                            }
                        },
                        onToggleInfoArea = {
                            if (onToggleInfoArea != null) {
                                onToggleInfoArea()
                            } else {
                                onEvent(MessagePageEvent.OpenInfoArea(!state.chatDetail.infoAreaState.expanded))
                            }
                        },
                        onEvent = onEvent,
                    )
                },
                containerColor = if (hasCustomBackground) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
            ) { paddingValues ->
                val topOverlayPadding = if (useTransparentBlur && showHeader) {
                    paddingValues.calculateTopPadding()
                } else {
                    0.dp
                }
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (useTransparentBlur) {
                                Modifier.consumeWindowInsets(paddingValues)
                            } else {
                                Modifier
                                    .padding(paddingValues)
                                    .consumeWindowInsets(paddingValues)
                            },
                        )
                        .then(
                            if (showHeader) Modifier else Modifier.windowInsetsPadding(
                                WindowInsets.statusBars.union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Top),
                            ),
                        ),
                ) {
                    val locationMode = editState.mode == EditAreaMode.LOCATION_PICKER
                    val memeExpanded = !locationMode &&
                        editState.toolbarState == ToolbarState.Emoji &&
                        editState.memePanelExpanded
                    val targetPreferredHeight = when {
                        locationMode -> 320.dp
                        memeExpanded -> 340.dp
                        else -> 160.dp
                    }
                    val targetSheetHeight = chatPanelHeight(maxHeight, targetPreferredHeight, compact)
                    val motionScheme = MaterialTheme.motionScheme
                    val rawSheetHeight by animateDpAsState(
                        targetValue = targetSheetHeight,
                        animationSpec = motionScheme.defaultSpatialSpec(),
                        label = "chat_panel_height",
                    )
                    val sheetHeight = rawSheetHeight.coerceAtLeast(0.dp)
                    DismissibleBottomSheet(
                        modifier = Modifier.fillMaxSize(),
                        expanded = editState.expanded,
                        imeOccupiesBottom = imeOccupiesBottom,
                        onRequestDismissIme = {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                        },
                        onExpandedChange = { open ->
                            onEvent(MessagePageEvent.OpenEditArea(open))
                        },
                        sheetContent = {
                            Crossfade(
                                modifier = Modifier.chatBarBlurSurface(),
                                targetState = state.chatDetail.editAreaState.mode == EditAreaMode.LOCATION_PICKER,
                                label = "location toolbar",
                            ) { isLocationPicker ->
                                if (isLocationPicker) {
                                    LocationPicker(
                                        modifier = Modifier.fillMaxSize(),
                                        state = state.chatDetail.editAreaState,
                                        onEvent = onEvent,
                                    )
                                } else {
                                    Toolbar(
                                        modifier = Modifier.fillMaxSize(),
                                        panelHeight = sheetHeight,
                                        state = state.chatDetail.editAreaState,
                                        onEvent = onEvent,
                                    )
                                }
                            }
                        },
                        gesturesEnabled = !locationMode && !memeExpanded && editState.audioRecorderState !is AudioRecorderState.Recording,
                        predictiveBackEnabled = transientBackAction == null && !previewerState.canClose,
                        sheetHeight = sheetHeight,
                    ) {
                        LaunchedEffect(showLiveRecordingBubble) {
                            if (showLiveRecordingBubble) {
                                lazyListState.animateScrollToItem(0)
                            }
                        }

                        val messageListContent: @Composable (Modifier, PaddingValues) -> Unit = { listContainerModifier, listPadding ->
                            SelectionContainer(modifier = listContainerModifier) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize().then(imeScrollModifier),
                                    state = lazyListState,
                                    contentPadding = listPadding,
                                    reverseLayout = true,
                                ) {
                                        if (showLiveRecordingBubble) {
                                            item(key = "live_recording_audio_bubble") {
                                                com.ojhdtapp.parabox.ui.message.chat.contents_layout.LiveRecordingAudioBubble(
                                                    modifier = Modifier.animateItem(),
                                                    recorderState = editState.audioRecorderState,
                                                    recordedAudioFile = editState.recordedAudioFile,
                                                    recordedDurationMs = editState.recordedAudioDurationMs,
                                                )
                                            }
                                        }
                                        items(
                                            count = messageLazyPagingItems.itemCount,
                                            key = messageLazyPagingItems.itemKey { it.id },
                                        ) {
                                            val item = messageLazyPagingItems[it]
                                            when (item) {
                                                is ChatPageUiModel.MessageWithSender -> {
                                                    when (val stackSlot = imageStackSlots[it]) {
                                                        is ImageStackSlot.Member -> Unit
                                                        is ImageStackSlot.Head -> {
                                                            val before = messageLazyPagingItems.peek(stackSlot.oldestIndexInPaging + 1)
                                                            val after = if (stackSlot.newestIndexInPaging > 0) {
                                                                messageLazyPagingItems.peek(stackSlot.newestIndexInPaging - 1)
                                                            } else null
                                                            val stackHighlighted = highlightedMessageUid != null && stackSlot.messages.any { entry ->
                                                                entry.message.uid == highlightedMessageUid ||
                                                                    entry.message.messageId.toString() == highlightedMessageUid
                                                            }
                                                            MessageImageStackItem(
                                                                modifier = Modifier.animateItem(
                                                                    fadeInSpec = motionScheme.fastEffectsSpec(),
                                                                    fadeOutSpec = motionScheme.fastEffectsSpec(),
                                                                    placementSpec = motionScheme.defaultSpatialSpec(),
                                                                ),
                                                                state = state.chatDetail,
                                                                head = stackSlot,
                                                                previewerState = previewerState,
                                                                isFirst = !((before as? ChatPageUiModel.MessageWithSender)?.sender?.platformEqual(
                                                                    item.sender,
                                                                ) ?: false),
                                                                isLast = !((after as? ChatPageUiModel.MessageWithSender)?.sender?.platformEqual(
                                                                    item.sender,
                                                                ) ?: false),
                                                                isHighlighted = stackHighlighted,
                                                                shouldDisplayTime = mainSharedState.datastore.displayTimeOnEachMsg,
                                                                onImageClick = { elementId ->
                                                                    coroutineScope.launch {
                                                                        refreshImageSnapshotList(
                                                                            elementId = elementId,
                                                                            oldList = state.chatDetail.imagePreviewerState.imageSnapshotList,
                                                                            messageLazyPagingItems = messageLazyPagingItems,
                                                                            onEvent = onEvent,
                                                                        )
                                                                    }
                                                                },
                                                                onAvatarClick = {
                                                                    onMainSharedEvent(MainSharedEvent.LoadContactDetailDialog(item.sender.contactId))
                                                                },
                                                                onAvatarLongClick = {
                                                                    handleAvatarLongClick(item.sender)
                                                                },
                                                                onEvent = onEvent,
                                                            )
                                                        }
                                                        null -> {
                                                            val before = messageLazyPagingItems.peek(it + 1)
                                                            val after = if (it > 0) messageLazyPagingItems.peek(it - 1) else null
                                                            MessageItem(
                                                                modifier = Modifier.animateItem(
                                                                    fadeInSpec = motionScheme.fastEffectsSpec(),
                                                                    fadeOutSpec = motionScheme.fastEffectsSpec(),
                                                                    placementSpec = motionScheme.defaultSpatialSpec(),
                                                                ),
                                                                state = state.chatDetail,
                                                                messageWithSender = item,
                                                                previewerState = previewerState,
                                                                isFirst = !((before as? ChatPageUiModel.MessageWithSender)?.sender?.platformEqual(
                                                                    item.sender,
                                                                ) ?: false),
                                                                isLast = !((after as? ChatPageUiModel.MessageWithSender)?.sender?.platformEqual(
                                                                    item.sender,
                                                                ) ?: false),
                                                                isHighlighted = highlightedMessageUid != null &&
                                                                    (item.message.uid == highlightedMessageUid ||
                                                                        item.message.messageId.toString() == highlightedMessageUid),
                                                                shouldDisplayTime = mainSharedState.datastore.displayTimeOnEachMsg,
                                                                enableImageStack = enableImageStack,
                                                                displayVideoFileAsVideo = mainSharedState.datastore.displayVideoFileAsVideo,
                                                                onImageClick = { elementId ->
                                                                    coroutineScope.launch {
                                                                        refreshImageSnapshotList(
                                                                            elementId = elementId,
                                                                            oldList = state.chatDetail.imagePreviewerState.imageSnapshotList,
                                                                            messageLazyPagingItems = messageLazyPagingItems,
                                                                            onEvent = onEvent,
                                                                        )
                                                                    }
                                                                },
                                                                onQuoteReplyClick = { quoteUid ->
                                                                    jumpToMessageByUid(quoteUid)
                                                                },
                                                                resolveQuoteFallback = resolveQuoteFallback,
                                                                onAvatarClick = {
                                                                    onMainSharedEvent(MainSharedEvent.LoadContactDetailDialog(item.sender.contactId))
                                                                },
                                                                onAvatarLongClick = {
                                                                    handleAvatarLongClick(item.sender)
                                                                },
                                                                enableEntityExtraction = mainSharedState.datastore.enableEntityExtraction,
                                                                entityExtractionEngine = viewModel.entityExtractionEngine,
                                                                onEntityClick = { entity, msgText ->
                                                                    activeEntitySheet = entity to msgText
                                                                },
                                                                onAtClick = ::handleAtClick,
                                                                enableTranslation = mainSharedState.datastore.enableTranslation,
                                                                autoTranslateIncoming = mainSharedState.datastore.autoTranslateIncoming,
                                                                translationDisplayMode = mainSharedState.datastore.translationDisplayMode,
                                                                translationTargetLang = mainSharedState.datastore.translationTargetLang,
                                                                translationIgnoredLangs = mainSharedState.datastore.translationIgnoredLangs,
                                                                onEvent = onEvent,
                                                            )
                                                        }
                                                    }
                                                }

                                                is ChatPageUiModel.Divider -> {
                                                    TimeDivider(
                                                        modifier = Modifier.animateItem(
                                                            fadeInSpec = motionScheme.fastEffectsSpec(),
                                                            fadeOutSpec = motionScheme.fastEffectsSpec(),
                                                            placementSpec = motionScheme.defaultSpatialSpec(),
                                                        ),
                                                        timestamp = item.timestamp,
                                                        hasCustomBackground = hasCustomBackground,
                                                    )
                                                }

                                                null -> {
                                                    // Non-zero height placeholder prevents LazyColumn from subcomposing
                                                    // thousands of 0px Paging placeholders in a single measure pass when
                                                    // scrolling directly into unloaded history.
                                                    Spacer(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(56.dp),
                                                    )
                                                }
                                            }
                                        }
                                        when (state.chatDetail.historySyncState) {
                                            HistorySyncStatus.LOADING -> {
                                                item(key = "history_sync_loading") {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 12.dp),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        ContainedLoadingIndicator(
                                                            modifier = Modifier.size(32.dp),
                                                        )
                                                    }
                                                }
                                            }

                                            HistorySyncStatus.ERROR -> {
                                                item(key = "history_sync_error") {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 8.dp),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        TextButton(
                                                            onClick = {
                                                                currentChat?.let { chat ->
                                                                    viewModel.loadOlderHistory(chat, forceRetry = true)
                                                                }
                                                            }
                                                        ) {
                                                            Text(text = stringResource(R.string.msg_history_load_failed_retry))
                                                        }
                                                    }
                                                }
                                            }

                                            HistorySyncStatus.IDLE,
                                            HistorySyncStatus.END_REACHED,
                                            -> Unit
                                        }
                                    }
                                }
                            }

                        if (useTransparentBlur) {
                            var editAreaHeightPx by remember { mutableIntStateOf(0) }
                            val editAreaHeightDp = with(density) { editAreaHeightPx.toDp() }
                            Box(modifier = Modifier.fillMaxSize()) {
                                messageListContent(
                                    Modifier
                                        .fillMaxSize()
                                        .hazeSource(chatHazeState, zIndex = 1f),
                                    PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = topOverlayPadding,
                                        bottom = editAreaHeightDp,
                                    ),
                                )
                                val editAreaDragHandle = Modifier.panelDragHandle(
                                    enabled = editState.mode == EditAreaMode.NORMAL &&
                                        !memeExpanded &&
                                        editState.audioRecorderState !is AudioRecorderState.Recording,
                                )
                                androidx.compose.animation.AnimatedVisibility(
                                    modifier = Modifier.align(Alignment.BottomEnd),
                                    visible = fabExtended,
                                    enter = scaleIn(
                                        initialScale = 0.7f,
                                        animationSpec = motionScheme.fastSpatialSpec(),
                                    ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                    exit = scaleOut(
                                        targetScale = 0.7f,
                                        animationSpec = motionScheme.fastSpatialSpec(),
                                    ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                ) {
                                    ScrollToLatestFab(
                                        modifier = Modifier.padding(
                                            end = 16.dp,
                                            bottom = editAreaHeightDp + 16.dp,
                                        ),
                                        unreadCount = entryUnreadCount,
                                        onClick = {
                                            onEvent(MessagePageEvent.ClearEntryUnreadCount)
                                            coroutineScope.launch {
                                                lazyListState.animateScrollToItem(0)
                                            }
                                        },
                                    )
                                }
                                EditArea(
                                    containerModifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .onSizeChanged { editAreaHeightPx = it.height },
                                    dragHandleModifier = editAreaDragHandle,
                                    panelOpenFraction = openFraction,
                                    isPanelDragging = isDragging,
                                    useTransparentBlur = true,
                                    useLightContentOnBlur = bottomBarUseLightContent,
                                    hazeState = chatHazeState,
                                    compact = compact,
                                    sendViaEnter = mainSharedState.datastore.sendViaEnter,
                                    editorRequester = editorRequester,
                                    previewerState = previewerState,
                                    reversePreviewLayout = !state.chatDetail.infoAreaState.expanded,
                                    onEditorFocusChanged = { editorFocused = it },
                                    state = editState,
                                    onQuoteReplyClick = { quoteUid ->
                                        jumpToMessageByUid(quoteUid)
                                    },
                                    onEvent = onEvent,
                                )
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.weight(1f)) {
                                    messageListContent(
                                        Modifier.fillMaxSize(),
                                        PaddingValues(horizontal = 16.dp),
                                    )
                                    androidx.compose.animation.AnimatedVisibility(
                                        modifier = Modifier.align(Alignment.BottomEnd),
                                        visible = fabExtended,
                                        enter = scaleIn(
                                            initialScale = 0.7f,
                                            animationSpec = motionScheme.fastSpatialSpec(),
                                        ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                        exit = scaleOut(
                                            targetScale = 0.7f,
                                            animationSpec = motionScheme.fastSpatialSpec(),
                                        ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                    ) {
                                        ScrollToLatestFab(
                                            modifier = Modifier.padding(end = 16.dp, bottom = 16.dp),
                                            unreadCount = entryUnreadCount,
                                            onClick = {
                                                onEvent(MessagePageEvent.ClearEntryUnreadCount)
                                                coroutineScope.launch {
                                                    lazyListState.animateScrollToItem(0)
                                                }
                                            },
                                        )
                                    }
                                }

                                EditArea(
                                    modifier = Modifier.background(composerBackground),
                                    dragHandleModifier = Modifier.panelDragHandle(
                                        enabled = editState.mode == EditAreaMode.NORMAL &&
                                            !memeExpanded &&
                                            editState.audioRecorderState !is AudioRecorderState.Recording,
                                    ),
                                    panelOpenFraction = openFraction,
                                    isPanelDragging = isDragging,
                                    compact = compact,
                                    sendViaEnter = mainSharedState.datastore.sendViaEnter,
                                    editorRequester = editorRequester,
                                    previewerState = previewerState,
                                    reversePreviewLayout = !state.chatDetail.infoAreaState.expanded,
                                    onEditorFocusChanged = { editorFocused = it },
                                    state = editState,
                                    onQuoteReplyClick = { quoteUid ->
                                        jumpToMessageByUid(quoteUid)
                                    },
                                    onEvent = onEvent,
                                )
                            }
                        }
                    }
                    AnimatedVisibility(
                        modifier = Modifier.padding(top = topOverlayPadding),
                        visible = chatSearchState.isActive,
                        enter = expandVertically(
                            animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                            expandFrom = Alignment.Top,
                        ) + fadeIn(tween(durationMillis = 200)),
                        exit = shrinkVertically(
                            animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
                            shrinkTowards = Alignment.Top,
                        ) + fadeOut(tween(durationMillis = 150)),
                    ) {
                        ChatSearchPanel(
                            modifier = Modifier.fillMaxSize(),
                            searchState = chatSearchState,
                            contactPagingDataFlow = viewModel.contactPagingDataFlow,
                            onEvent = onEvent,
                            onMainSharedEvent = onMainSharedEvent,
                        )
                    }
                }
            }
        }

        // Inline fallback for BubbleActivity (standalone single-page host without ListDetailSceneStrategy)
        if (handleInfoAreaInline) {
            val inlineBackProgress = remember { Animatable(0f) }
            PredictiveBackHandler(enabled = state.chatDetail.infoAreaState.expanded && !previewerState.canClose && !imeOccupiesBottom) { backEvents ->
                try {
                    backEvents.collect { event ->
                        inlineBackProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
                    }
                    onEvent(MessagePageEvent.OpenInfoArea(false))
                    inlineBackProgress.snapTo(0f)
                } catch (e: CancellationException) {
                    inlineBackProgress.animateTo(0f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                }
            }
            AnimatedVisibility(
                visible = state.chatDetail.infoAreaState.expanded,
                enter = slideInHorizontally { it },
                exit = slideOutHorizontally { it },
            ) {
                val p = inlineBackProgress.value
                ChatInfoExtraPane(
                    modifier = Modifier.graphicsLayer {
                        val scale = lerp(1f, 0.92f, p)
                        scaleX = scale
                        scaleY = scale
                        translationX = size.width * 0.15f * p
                    },
                    viewModel = viewModel,
                    state = state,
                    layoutType = layoutType,
                    previewerState = previewerState,
                    messageLazyPagingItems = messageLazyPagingItems,
                    onClose = { onEvent(MessagePageEvent.OpenInfoArea(false)) },
                    onEvent = onEvent,
                    onMainSharedEvent = onMainSharedEvent,
                )
            }
        }

        val forwardState = state.chatDetail.forwardState
        if (forwardState.showModeDialog) {
            AlertDialog(
                onDismissRequest = { onEvent(MessagePageEvent.DismissForwardFlow) },
                title = { Text(text = stringResource(R.string.msg_select_forward_mode)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ListItem(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onEvent(MessagePageEvent.SelectForwardMode(MessagePageState.ForwardMode.INDIVIDUAL))
                                },
                            headlineContent = { Text(text = stringResource(R.string.msg_forward_one_by_one)) },
                            supportingContent = { Text(text = stringResource(R.string.msg_forward_one_by_one_desc, forwardState.pendingMessages.size)) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                        ListItem(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onEvent(MessagePageEvent.SelectForwardMode(MessagePageState.ForwardMode.MERGED))
                                },
                            headlineContent = { Text(text = stringResource(R.string.msg_forward_merged)) },
                            supportingContent = { Text(text = stringResource(R.string.msg_forward_merged_desc)) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { onEvent(MessagePageEvent.DismissForwardFlow) }) {
                        Text(text = stringResource(R.string.cancel))
                    }
                },
            )
        }

        ChatPickerDialog(
            openDialog = forwardState.showChatPickerDialog,
            data = forwardState.filteredChats,
            query = forwardState.chatPickerQuery,
            onQueryChange = { onEvent(MessagePageEvent.UpdateForwardChatPickerQuery(it)) },
            loadState = forwardState.chatPickerLoadState,
            onConfirm = { targetChat ->
                onEvent(MessagePageEvent.ConfirmForwardToChat(targetChat))
            },
            onDismiss = { onEvent(MessagePageEvent.DismissForwardFlow) },
        )

        if (renderPreviewerOverlay) {
            ForwardViewerOverlay(
                state = state.chatDetail,
                layoutType = layoutType,
                previewerState = previewerState,
                displayVideoFileAsVideo = mainSharedState.datastore.displayVideoFileAsVideo,
                onEvent = onEvent,
            )
            MyImagePreviewer(
                previewerState = previewerState,
                state = state.chatDetail,
                layoutType = layoutType,
                onEvent = onEvent,
            )
            LocationPreviewer(
                state = state.chatDetail,
                onEvent = onEvent,
            )
        }
    }
}

/**
 * Shared effect host for opening and paging images inside [MyImagePreviewer],
 * lifted above both [ChatPage] (detailPane) and [ChatInfoExtraPane] (extraPane).
 */
@Composable
fun ChatImagePreviewerEffectHost(
    viewModel: MessagePageViewModel,
    state: MessagePageState,
    layoutType: LayoutType,
    previewerState: ImagePreviewerState,
    messageLazyPagingItems: LazyPagingItems<ChatPageUiModel>,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val systemUiController = LocalSystemUiController.current

    LaunchedEffect(previewerState.currentPage) {
        if (previewerState.canClose) {
            Log.d(
                "parabox",
                "scroll gettingIndex=${previewerState.currentPage}/${state.chatDetail.imagePreviewerState.imageSnapshotList.lastIndex}",
            )
            if (previewerState.currentPage == state.chatDetail.imagePreviewerState.imageSnapshotList.lastIndex &&
                state.chatDetail.imagePreviewerState.imageSnapshotList.isNotEmpty() &&
                !state.chatDetail.forwardViewerState.visible &&
                state.chatDetail.imagePreviewerState.imageSnapshotList.last().indexInPaging >= 0
            ) {
                val imagePreviewerItem = state.chatDetail.imagePreviewerState.imageSnapshotList.last()
                if (imagePreviewerItem.indexInPaging < messageLazyPagingItems.itemCount) {
                    messageLazyPagingItems[imagePreviewerItem.indexInPaging]
                } else if (messageLazyPagingItems.itemCount > 0) {
                    messageLazyPagingItems[messageLazyPagingItems.itemCount - 1]
                    Log.d(
                        "parabox",
                        "${imagePreviewerItem.indexInPaging}/${messageLazyPagingItems.itemCount} index out of bound",
                    )
                }
                delay(200)
                refreshImageSnapshotList(
                    elementId = imagePreviewerItem.elementId,
                    oldList = state.chatDetail.imagePreviewerState.imageSnapshotList,
                    messageLazyPagingItems = messageLazyPagingItems,
                    onEvent = onEvent,
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiEffect.flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED).collectLatest {
            when (it) {
                is MessagePageEffect.ImagePreviewerOpenTransform -> {
                    if (it.index > -1) {
                        if (previewerState.canOpen) {
                            previewerState.openTransform(it.index)
                            if (layoutType == LayoutType.NORMAL) {
                                systemUiController.setStatusBarColor(false)
                            }
                        } else {
                            previewerState.scrollToPage(it.index, 0f)
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

suspend fun refreshImageSnapshotList(
    elementId: Long?,
    oldList: List<MessagePageState.ImagePreviewerState.ImagePreviewerItem>,
    messageLazyPagingItems: LazyPagingItems<ChatPageUiModel>,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val newList = oldList.toMutableList().apply {
        messageLazyPagingItems.itemSnapshotList.forEachIndexed { index, chatPageUiModel ->
            if (chatPageUiModel is ChatPageUiModel.MessageWithSender) {
                val tempList = mutableListOf<MessagePageState.ImagePreviewerState.ImagePreviewerItem>()
                chatPageUiModel.message.contents.forEachIndexed { mIndex, paraboxMessageElement ->
                    if (paraboxMessageElement is ParaboxImage) {
                        val mElementId = chatPageUiModel.message.contentsId[mIndex]
                        if (this.find { it.elementId == mElementId } == null) {
                            Log.d(
                                "parabox",
                                "image add;elementId = $mElementId;indexOfPaging=$index;itemCount=${messageLazyPagingItems.itemCount}",
                            )
                            tempList.add(
                                0,
                                MessagePageState.ImagePreviewerState.ImagePreviewerItem(
                                    image = paraboxMessageElement,
                                    elementId = mElementId,
                                    indexInPaging = index,
                                ),
                            )
                        }
                    }
                }
                addAll(tempList)
            }
        }
    }.sortedBy { it.indexInPaging }
    val targetElementIndex = newList.indexOfFirst { it.elementId == elementId }
    Log.d("parabox", "image clicked;index: $targetElementIndex")
    onEvent(
        MessagePageEvent.UpdateImagePreviewerSnapshotList(
            newList,
            targetElementIndex,
        ),
    )
}

fun refreshInfoMediaSnapshotList(
    oldList: List<MessagePageState.InfoAreaState.InfoMediaItem>,
    messageLazyPagingItems: LazyPagingItems<ChatPageUiModel>,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val newList = oldList.toMutableList().apply {
        messageLazyPagingItems.itemSnapshotList.forEachIndexed { index, chatPageUiModel ->
            if (chatPageUiModel is ChatPageUiModel.MessageWithSender) {
                val tempList = mutableListOf<MessagePageState.InfoAreaState.InfoMediaItem>()
                chatPageUiModel.message.contents.forEachIndexed { mIndex, element ->
                    val mElementId = chatPageUiModel.message.contentsId[mIndex]
                    if (this.find { it.elementId == mElementId } == null) {
                        when (element) {
                            is ParaboxImage -> tempList.add(
                                0,
                                MessagePageState.InfoAreaState.InfoMediaItem.Image(
                                    image = element,
                                    elementId = mElementId,
                                    indexInPaging = index,
                                ),
                            )
                            is com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo -> tempList.add(
                                0,
                                MessagePageState.InfoAreaState.InfoMediaItem.Video(
                                    video = element,
                                    elementId = mElementId,
                                    indexInPaging = index,
                                ),
                            )
                            else -> Unit
                        }
                    }
                }
                addAll(tempList)
            }
        }
    }.sortedBy { it.indexInPaging }
    onEvent(MessagePageEvent.UpdateInfoMediaSnapshotList(newList))
}

fun refreshInfoFileSnapshotList(
    oldList: List<MessagePageState.InfoAreaState.InfoFileItem>,
    messageLazyPagingItems: LazyPagingItems<ChatPageUiModel>,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val newList = oldList.toMutableList().apply {
        messageLazyPagingItems.itemSnapshotList.forEachIndexed { index, chatPageUiModel ->
            if (chatPageUiModel is ChatPageUiModel.MessageWithSender) {
                val tempList = mutableListOf<MessagePageState.InfoAreaState.InfoFileItem>()
                chatPageUiModel.message.contents.forEachIndexed { mIndex, element ->
                    if (element is com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile) {
                        val mElementId = chatPageUiModel.message.contentsId[mIndex]
                        if (this.find { it.elementId == mElementId } == null) {
                            tempList.add(
                                0,
                                MessagePageState.InfoAreaState.InfoFileItem(
                                    file = element,
                                    elementId = mElementId,
                                    indexInPaging = index,
                                    timestamp = chatPageUiModel.message.timestamp,
                                    senderName = chatPageUiModel.sender.name,
                                ),
                            )
                        }
                    }
                }
                addAll(tempList)
            }
        }
    }.sortedBy { it.indexInPaging }
    onEvent(MessagePageEvent.UpdateInfoFileSnapshotList(newList))
}

@Composable
private fun ScrollToLatestFab(
    modifier: Modifier = Modifier,
    unreadCount: Int,
    onClick: () -> Unit,
) {
    val badgeText = if (unreadCount > 99) "99+" else unreadCount.toString()
    ExtendedFloatingActionButton(
        modifier = modifier,
        expanded = unreadCount > 0,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = Icons.Outlined.ArrowDownward,
                contentDescription = "to_latest",
            )
        },
        text = {
            Text(
                text = stringResource(R.string.chat_unread_count_label, badgeText),
                maxLines = 1,
            )
        },
    )
}
