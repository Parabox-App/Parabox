package com.ojhdtapp.parabox.ui.message.chat

import androidx.compose.ui.res.stringResource
import com.ojhdtapp.parabox.R

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import com.ojhdtapp.parabox.ui.message.chat.video.VideoPlayerActivity
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import com.ojhdtapp.parabox.domain.service.entity_extraction.EntityExtractionEngine
import com.ojhdtapp.parabox.domain.service.entity_extraction.ExtractedEntity
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.core.util.toFormattedTime
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.core.util.AnimatedMediaKind
import com.ojhdtapp.parabox.core.util.ExtensionMediaLoader
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.domain.model.contains
import com.ojhdtapp.parabox.domain.service.translation.MessageTextPreprocessor
import com.ojhdtapp.parabox.domain.service.translation.MessageTranslationUiState
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.ExpressiveInlineTranslationBlock
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.ExpressiveReplacedTranslationContent
import kotlinx.coroutines.delay
import java.util.Locale
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import com.ojhdtapp.parabox.ui.common.ParaboxAlertDialog
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.AudioLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.FileLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.ForwardLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.ImageLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.ImageStackLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.LocationLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.LoopingVideoLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.MessageContentContainer
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.PlainTextLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.QuoteReplyLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.TgsStickerLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.UnsupportedLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.VideoLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAnnotatedText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAtAll
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAudio
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxLocation
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxQuoteReply
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxUnsupported
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.message.simplifyText
import com.origeek.imageViewer.previewer.ImagePreviewerState
import me.saket.swipe.SwipeAction
import me.saket.swipe.SwipeableActionsBox
import me.saket.swipe.rememberSwipeableActionsState
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MessageItem(
    modifier: Modifier = Modifier,
    state: MessagePageState.ChatDetail,
    messageWithSender: ChatPageUiModel.MessageWithSender,
    previewerState: ImagePreviewerState,
    isFirst: Boolean = true,
    isLast: Boolean = true,
    isHighlighted: Boolean = false,
    shouldDisplayTime: Boolean = false,
    enableImageStack: Boolean = true,
    displayVideoFileAsVideo: Boolean = true,
    onImageClick: (elementId: Long) -> Unit,
    onQuoteReplyClick: (quoteMessageUid: String) -> Unit = {},
    resolveQuoteFallback: ((quoteMessageUid: String) -> Pair<String?, String>?)? = null,
    onAvatarClick: () -> Unit,
    onAvatarLongClick: () -> Unit,
    readOnly: Boolean = false,
    forwardOwnerMessageId: Long? = null,
    forwardOwnerExtensionId: Long? = null,
    enableEntityExtraction: Boolean = false,
    entityExtractionEngine: EntityExtractionEngine? = null,
    onEntityClick: (entity: ExtractedEntity, messageText: String) -> Unit = { _, _ -> },
    onAtClick: (pkg: String, at: ParaboxAt) -> Unit = { _, _ -> },
    enableTranslation: Boolean = false,
    autoTranslateIncoming: Boolean = false,
    translationDisplayMode: DataStoreKeys.TranslationDisplayMode = DataStoreKeys.TranslationDisplayMode.INLINE_BILINGUAL,
    translationTargetLang: String = "",
    translationIgnoredLangs: Set<String> = emptySet(),
    onEvent: (e: MessagePageEvent) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val view = LocalView.current
    val hapticFeedback = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val isSelected by remember(state.selectedMessageList.size, readOnly) {
        derivedStateOf {
            !readOnly && state.selectedMessageList.contains(messageWithSender.message.messageId)
        }
    }
    val effectiveForwardMessageId = forwardOwnerMessageId ?: messageWithSender.message.messageId
    val effectiveForwardExtensionId = forwardOwnerExtensionId ?: messageWithSender.message.extensionId
    val singleMessageStaticImages = remember(messageWithSender.message) {
        MessageImageStackGrouper.extractSingleMessageStaticImages(messageWithSender.message)
    }
    val hasSingleMessageImageStack = enableImageStack &&
        singleMessageStaticImages.size >= MessageImageStackGrouper.DEFAULT_MIN_IMAGE_COUNT
    var singleStackExpanded by rememberSaveable("single_stack_expanded_${messageWithSender.message.messageId}") {
        mutableStateOf(false)
    }
    val disableSwipeActions = readOnly || (hasSingleMessageImageStack && !singleStackExpanded)
    val isSentByMe = messageWithSender.message.sentByMe
    val sendStatus = state.sendingStates[messageWithSender.message.messageId]
    val isVerified = messageWithSender.message.verified || sendStatus is MessagePageState.MessageSendStatus.Sent
    val showSendingSpinner = isSentByMe && sendStatus is MessagePageState.MessageSendStatus.Sending
    val failedReason: String? = if (isSentByMe && !isVerified && !showSendingSpinner) {
        (sendStatus as? MessagePageState.MessageSendStatus.Failed)?.errorMessage ?: stringResource(R.string.msg_send_failed_default_desc)
    } else {
        null
    }
    var showFailedDialog by rememberSaveable { mutableStateOf(false) }
    val resolvedTargetLang = remember(translationTargetLang) {
        MessageTextPreprocessor.normalizeLanguageTag(
            translationTargetLang.trim().ifBlank { Locale.getDefault().language }
        ) ?: "en"
    }
    val translationState = state.translationsByMessageId[messageWithSender.message.messageId]
        ?: MessageTranslationUiState.None
    val detectedSourceLang = state.detectedLanguagesByMessageId[messageWithSender.message.messageId]
    var peekOriginalInReplaceMode by rememberSaveable("peek_original_${messageWithSender.message.messageId}") {
        mutableStateOf(false)
    }

    LaunchedEffect(messageWithSender.message.messageId, enableTranslation, autoTranslateIncoming, readOnly) {
        if (enableTranslation && !readOnly) {
            delay(150)
            onEvent(MessagePageEvent.MessageEnteredViewport(messageWithSender.message))
        }
    }

    if (showFailedDialog && failedReason != null) {
        ParaboxAlertDialog(
            onDismissRequest = { showFailedDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = "send failed",
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text(text = stringResource(R.string.msg_send_failed_dialog_title)) },
            text = { Text(text = failedReason) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFailedDialog = false
                        onEvent(MessagePageEvent.RetrySendMessage(messageWithSender.message))
                    }
                ) {
                    Text(text = stringResource(R.string.msg_retry))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showFailedDialog = false
                        onEvent(MessagePageEvent.DeleteFailedMessage(messageWithSender.message.messageId))
                    }
                ) {
                    Text(text = stringResource(R.string.msg_delete), color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }

    val motionScheme = MaterialTheme.motionScheme
    val rawTopStartRadius by animateDpAsState(
        targetValue = if (isFirst) 24.dp else 4.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "msg_top_radius",
    )
    val rawBottomStartRadius by animateDpAsState(
        targetValue = if (isLast) 24.dp else 4.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "msg_bottom_radius",
    )
    val topStartRadius = rawTopStartRadius.coerceAtLeast(0.dp)
    val bottomStartRadius = rawBottomStartRadius.coerceAtLeast(0.dp)
    val backgroundColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> MaterialTheme.colorScheme.tertiaryContainer
            isSelected -> MaterialTheme.colorScheme.primaryContainer
            isSentByMe -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.secondaryContainer
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "msg_bg_color",
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> MaterialTheme.colorScheme.onTertiaryContainer
            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
            isSentByMe -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSecondaryContainer
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "msg_text_color",
    )
    val swipeableActionsState = rememberSwipeableActionsState()
    val reachThreshold by remember {
        derivedStateOf {
            abs(swipeableActionsState.offset.value) > with(density) { 48.dp.toPx() }
        }
    }
    LaunchedEffect(reachThreshold) {
        if (reachThreshold) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (reachThreshold) 1f else 0.75f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "msg_swipe_badge_scale",
    )
    SwipeableActionsBox(
        modifier = modifier.fillMaxWidth(),
        state = swipeableActionsState,
        startActions = if (disableSwipeActions) emptyList() else listOf(SwipeAction(
            icon = {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .scale(scale),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            modifier = Modifier.size(16.dp),
                            imageVector = Icons.Outlined.Checklist,
                            contentDescription = "select or not",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            background = Color.Transparent,
            onSwipe = {
                onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
            }
        )),
        endActions = if (disableSwipeActions) emptyList() else listOf(SwipeAction(
            icon = {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .scale(scale),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            modifier = Modifier.size(16.dp),
                            imageVector = Icons.AutoMirrored.Outlined.Reply,
                            contentDescription = "reply",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            background = Color.Transparent,
            onSwipe = {
                onEvent(MessagePageEvent.ChooseQuoteReply(messageWithSender))
            }
        )),
        swipeThreshold = 48.dp,
        backgroundUntilSwipeThreshold = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(),
            horizontalArrangement = if (isSentByMe) Arrangement.End else Arrangement.Start
        ) {
            if (!isSentByMe) {
                if (isFirst) {
                    CommonAvatar(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(LocalAvatarShape.current)
                            .combinedClickable(
                                onClick = onAvatarClick,
                                onLongClick = onAvatarLongClick
                            ),
                        model = CommonAvatarModel(
                            model = messageWithSender.sender.avatar.getModel(),
                            name = messageWithSender.sender.name
                        )
                    )
                } else {
                    Spacer(modifier = Modifier.width(42.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = if (isSentByMe) Alignment.End else Alignment.Start
            ) {
                var isMenuVisible by rememberSaveable { mutableStateOf(false) }
                val isFavorited = messageWithSender.message.messageId in state.favoritedMessageIds
                DisableSelection {
                    MessageDropdownMenu(
                        message = messageWithSender.message,
                        isVerified = isVerified,
                        isFavorited = isFavorited,
                        isMenuVisible = isMenuVisible,
                        readOnly = readOnly,
                        enableTranslation = enableTranslation,
                        detectedSourceLang = detectedSourceLang,
                        targetLang = resolvedTargetLang,
                        ignoredLangs = translationIgnoredLangs,
                        translationState = translationState,
                        onEvent = onEvent,
                        onReply = {
                            onEvent(MessagePageEvent.ChooseQuoteReply(messageWithSender))
                        },
                        onDismiss = { isMenuVisible = false })
                }
                if (isFirst && (!isSentByMe || shouldDisplayTime)) {
                    DisableSelection {
                        Row(verticalAlignment = Alignment.Bottom) {
                            if (!isSentByMe) {
                                Text(
                                    text = messageWithSender.sender.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (shouldDisplayTime) {
                                if (!isSentByMe) Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = messageWithSender.message.timestamp.toFormattedTime(context),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = if (isSentByMe) Arrangement.End else Arrangement.Start,
                ) {
                    if (isSentByMe) {
                        when {
                            showSendingSpinner -> {
                                val sendingStroke = with(density) {
                                    Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                                }
                                CircularWavyProgressIndicator(
                                    modifier = Modifier
                                        .padding(end = 8.dp, bottom = 10.dp)
                                        .size(18.dp),
                                    stroke = sendingStroke,
                                    trackStroke = sendingStroke,
                                )
                            }
                            failedReason != null -> {
                                IconButton(
                                    modifier = Modifier
                                        .padding(end = 2.dp, bottom = 2.dp)
                                        .size(32.dp),
                                    onClick = { showFailedDialog = true },
                                ) {
                                    Icon(
                                        modifier = Modifier.size(20.dp),
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = "send error",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .layout { measurable, constraints ->
                                val placeable = measurable.measure(
                                    constraints.copy(
                                        maxWidth = constraints.maxWidth - with(density) {
                                            90.dp.roundToPx()
                                        }.coerceAtLeast(0),
                                    )
                                )
                                layout(placeable.width, placeable.height) {
                                    placeable.placeRelative(0, 0)
                                }
                            }
                            .animateContentSize(animationSpec = motionScheme.defaultSpatialSpec()),
                        shape = if (isSentByMe) {
                            RoundedCornerShape(
                                topStart = 24.dp,
                                topEnd = topStartRadius,
                                bottomStart = 24.dp,
                                bottomEnd = bottomStartRadius
                            )
                        } else {
                            RoundedCornerShape(
                                topStart = topStartRadius,
                                topEnd = 24.dp,
                                bottomStart = bottomStartRadius,
                                bottomEnd = 24.dp
                            )
                        },
                        border = BorderStroke(3.dp, backgroundColor),
                        color = backgroundColor,
                        onClick = {
                            if (state.selectedMessageList.isEmpty()) {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                isMenuVisible = true
                            } else {
                                onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                            }
                        }
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            LaunchedEffect(Unit) {
                                messageWithSender.message.contents.filterIsInstance<ParaboxAt>().forEach {
                                    if (it.target.uid.isNotBlank() && it.target.uid != "0" &&
                                        !state.atCache.containsKey("${messageWithSender.sender.pkg}${it.target.uid}")
                                    ) {
                                        onEvent(
                                            MessagePageEvent.QueryAtTargetWithCache(
                                                messageWithSender.sender.pkg,
                                                it.target.uid
                                            )
                                        )
                                    }
                                }
                            }
                            val simplifyContent = messageWithSender.message.contents.simplifyText()
                            val isPureTextMessage = remember(simplifyContent) {
                                val nonNull = simplifyContent.filterNotNull()
                                nonNull.isNotEmpty() && nonNull.all { it is ParaboxPlainText || it is ParaboxAnnotatedText }
                            }
                            val replaceModeSuccess = if (
                                enableTranslation &&
                                translationDisplayMode == DataStoreKeys.TranslationDisplayMode.REPLACE_ORIGINAL &&
                                isPureTextMessage &&
                                !hasSingleMessageImageStack &&
                                translationState is MessageTranslationUiState.Success
                            ) {
                                translationState
                            } else {
                                null
                            }
                            if (replaceModeSuccess != null) {
                                ExpressiveReplacedTranslationContent(
                                    uiState = replaceModeSuccess,
                                    showingOriginal = peekOriginalInReplaceMode,
                                    isSentByMe = isSentByMe,
                                    textColor = textColor,
                                    onToggleOriginal = { peekOriginalInReplaceMode = !peekOriginalInReplaceMode },
                                ) {
                                    MessageContentContainer(shouldBreak = simplifyContent.filterNotNull().map { false }) {
                                        simplifyContent.forEachIndexed { index, paraboxMessageElement ->
                                            paraboxMessageElement?.toLayout(
                                                textColor = textColor,
                                                isSentByMe = isSentByMe,
                                                elementId = messageWithSender.message.contentsId[index],
                                                pkg = messageWithSender.message.pkg,
                                                messageTimestamp = messageWithSender.message.timestamp,
                                                messageFullText = messageWithSender.message.contentString,
                                                enableEntityExtraction = enableEntityExtraction && state.selectedMessageList.isEmpty(),
                                                entityExtractionEngine = entityExtractionEngine,
                                                onEntityClick = onEntityClick,
                                                enableAtClick = state.selectedMessageList.isEmpty(),
                                                onAtClick = onAtClick,
                                                atCache = state.atCache,
                                                previewerState = previewerState,
                                                onImageClick = onImageClick,
                                                onImageLongClick = {},
                                                onVideoClick = { _, _ -> },
                                                onVideoLongClick = {},
                                                transferTasksByResourceKey = state.transferTasksByResourceKey,
                                                displayVideoFileAsVideo = displayVideoFileAsVideo,
                                                onFileClick = { _, _ -> },
                                                onFileLongClick = {},
                                                onLocationClick = {},
                                                onQuoteReplyClick = onQuoteReplyClick,
                                                resolveQuoteFallback = resolveQuoteFallback,
                                            )
                                        }
                                    }
                                }
                            } else if (hasSingleMessageImageStack) {
                                val stackedElementIds = remember(singleMessageStaticImages) {
                                    singleMessageStaticImages.map { it.elementId }.toSet()
                                }
                                val nonStackedElements = simplifyContent.mapIndexedNotNull { idx, elem ->
                                    if (elem == null) null
                                    else if (elem is ParaboxImage && messageWithSender.message.contentsId.getOrNull(idx) in stackedElementIds) null
                                    else idx to elem
                                }
                                if (nonStackedElements.isNotEmpty()) {
                                    MessageContentContainer(shouldBreak = nonStackedElements.map { (_, it) ->
                                        it is ParaboxImage || it is ParaboxQuoteReply || it is ParaboxForward || it is ParaboxAudio || it is ParaboxFile || it is ParaboxVideo || it is ParaboxLocation
                                    }) {
                                        nonStackedElements.forEach { (index, paraboxMessageElement) ->
                                            paraboxMessageElement.toLayout(
                                                textColor = textColor,
                                                isSentByMe = isSentByMe,
                                                elementId = messageWithSender.message.contentsId[index],
                                                pkg = messageWithSender.message.pkg,
                                                messageTimestamp = messageWithSender.message.timestamp,
                                                messageFullText = messageWithSender.message.contentString,
                                                enableEntityExtraction = enableEntityExtraction && state.selectedMessageList.isEmpty(),
                                                entityExtractionEngine = entityExtractionEngine,
                                                onEntityClick = onEntityClick,
                                                enableAtClick = state.selectedMessageList.isEmpty(),
                                                onAtClick = onAtClick,
                                                atCache = state.atCache,
                                                previewerState = previewerState,
                                                onImageClick = { id ->
                                                    if (!readOnly && state.selectedMessageList.isNotEmpty()) {
                                                        onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                                    } else {
                                                        onImageClick(id)
                                                    }
                                                },
                                                onImageLongClick = {
                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    isMenuVisible = true
                                                },
                                                onVideoClick = { video, bounds ->
                                                    if (!readOnly && state.selectedMessageList.isNotEmpty()) {
                                                        onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                                    } else {
                                                        VideoPlayerActivity.launch(
                                                            context = context,
                                                            video = video,
                                                            sourceView = view,
                                                            sourceBounds = bounds,
                                                        )
                                                    }
                                                },
                                                onVideoLongClick = {
                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    isMenuVisible = true
                                                },
                                                transferTasksByResourceKey = state.transferTasksByResourceKey,
                                                displayVideoFileAsVideo = displayVideoFileAsVideo,
                                                onFileClick = { file, task ->
                                                    if (!readOnly && state.selectedMessageList.isNotEmpty()) {
                                                        onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                                    } else {
                                                        when (task?.status) {
                                                            com.ojhdtapp.parabox.data.local.entity.TransferStatus.RUNNING,
                                                            com.ojhdtapp.parabox.data.local.entity.TransferStatus.PENDING ->
                                                                onEvent(MessagePageEvent.PauseTransfer(task.taskId))
                                                            com.ojhdtapp.parabox.data.local.entity.TransferStatus.PAUSED ->
                                                                onEvent(MessagePageEvent.ResumeTransfer(task.taskId))
                                                            com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED -> {
                                                                val uri = task.localUri
                                                                if (!uri.isNullOrBlank()) {
                                                                    onEvent(MessagePageEvent.OpenDownloadedFile(uri, task.mimeType))
                                                                } else {
                                                                    onEvent(MessagePageEvent.DownloadFile(file, messageWithSender.message.messageId))
                                                                }
                                                            }
                                                            else -> onEvent(MessagePageEvent.DownloadFile(file, messageWithSender.message.messageId))
                                                        }
                                                    }
                                                },
                                                onFileLongClick = {
                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    isMenuVisible = true
                                                },
                                                onLocationClick = { loc ->
                                                    if (!readOnly && state.selectedMessageList.isNotEmpty()) {
                                                        onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                                    } else {
                                                        onEvent(MessagePageEvent.OpenLocationPreviewer(loc))
                                                    }
                                                },
                                                onQuoteReplyClick = onQuoteReplyClick,
                                                resolveQuoteFallback = resolveQuoteFallback,
                                                loadingForwardIds = state.loadingForwardIds,
                                                forwardErrors = state.forwardErrors,
                                                onLoadForwardClick = { forwardId ->
                                                    if (!readOnly && state.selectedMessageList.isNotEmpty()) {
                                                        onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                                    } else {
                                                        onEvent(
                                                            MessagePageEvent.LoadForwardMessage(
                                                                messageId = effectiveForwardMessageId,
                                                                extensionId = effectiveForwardExtensionId,
                                                                forwardId = forwardId,
                                                            )
                                                        )
                                                    }
                                                },
                                                onOpenForwardClick = { forward ->
                                                    if (!readOnly && state.selectedMessageList.isNotEmpty()) {
                                                        onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                                    } else {
                                                        onEvent(
                                                            MessagePageEvent.OpenForwardViewer(
                                                                messageId = effectiveForwardMessageId,
                                                                extensionId = effectiveForwardExtensionId,
                                                                forward = forward,
                                                            )
                                                        )
                                                    }
                                                },
                                                animateAudioPlayButtonUri = state.animateAudioPlayButtonUri,
                                                onAudioPlayButtonEntranceConsumed = {
                                                    onEvent(MessagePageEvent.ConsumeAudioPlayButtonAnimation)
                                                },
                                            )
                                        }
                                    }
                                }
                                ImageStackLayout(
                                    stackKey = "single_stack_${messageWithSender.message.messageId}",
                                    images = singleMessageStaticImages,
                                    isSentByMe = isSentByMe,
                                    previewerState = previewerState,
                                    borderColor = backgroundColor,
                                    onImageClick = { id ->
                                        if (!readOnly && state.selectedMessageList.isNotEmpty()) {
                                            onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                        } else {
                                            onImageClick(id)
                                        }
                                    },
                                    onLongClick = {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                        isMenuVisible = true
                                    },
                                    onExpandedChanged = { singleStackExpanded = it },
                                )
                            } else {
                            MessageContentContainer(shouldBreak = simplifyContent.filterNotNull().map {
                                it is ParaboxImage || it is ParaboxQuoteReply || it is ParaboxForward || it is ParaboxAudio || it is ParaboxFile || it is ParaboxVideo || it is ParaboxLocation
                            }) {
                                simplifyContent.forEachIndexed { index, paraboxMessageElement ->
                                    paraboxMessageElement?.toLayout(
                                        textColor = textColor,
                                        isSentByMe = isSentByMe,
                                        elementId = messageWithSender.message.contentsId[index],
                                        pkg = messageWithSender.message.pkg,
                                        messageTimestamp = messageWithSender.message.timestamp,
                                        messageFullText = messageWithSender.message.contentString,
                                        enableEntityExtraction = enableEntityExtraction && state.selectedMessageList.isEmpty(),
                                        entityExtractionEngine = entityExtractionEngine,
                                        onEntityClick = onEntityClick,
                                        enableAtClick = state.selectedMessageList.isEmpty(),
                                        onAtClick = onAtClick,
                                        atCache = state.atCache,
                                        previewerState = previewerState,
                                        onImageClick = { id ->
                                            if (state.selectedMessageList.isNotEmpty()) {
                                                onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                            } else {
                                                onImageClick(id)
                                            }
                                        },
                                        onImageLongClick = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isMenuVisible = true
                                        },
                                        onVideoClick = { video, bounds ->
                                            if (state.selectedMessageList.isNotEmpty()) {
                                                onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                            } else {
                                                VideoPlayerActivity.launch(
                                                    context = context,
                                                    video = video,
                                                    sourceView = view,
                                                    sourceBounds = bounds,
                                                )
                                            }
                                        },
                                        onVideoLongClick = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isMenuVisible = true
                                        },
                                        transferTasksByResourceKey = state.transferTasksByResourceKey,
                                        displayVideoFileAsVideo = displayVideoFileAsVideo,
                                        onFileClick = { file, task ->
                                            if (state.selectedMessageList.isNotEmpty()) {
                                                onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                            } else {
                                                when (task?.status) {
                                                    com.ojhdtapp.parabox.data.local.entity.TransferStatus.RUNNING,
                                                    com.ojhdtapp.parabox.data.local.entity.TransferStatus.PENDING ->
                                                        onEvent(MessagePageEvent.PauseTransfer(task.taskId))
                                                    com.ojhdtapp.parabox.data.local.entity.TransferStatus.PAUSED ->
                                                        onEvent(MessagePageEvent.ResumeTransfer(task.taskId))
                                                    com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED -> {
                                                        val uri = task.localUri
                                                        if (!uri.isNullOrBlank()) {
                                                            onEvent(MessagePageEvent.OpenDownloadedFile(uri, task.mimeType))
                                                        } else {
                                                            onEvent(MessagePageEvent.DownloadFile(file, messageWithSender.message.messageId))
                                                        }
                                                    }
                                                    else -> onEvent(MessagePageEvent.DownloadFile(file, messageWithSender.message.messageId))
                                                }
                                            }
                                        },
                                        onFileLongClick = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isMenuVisible = true
                                        },
                                        onLocationClick = { loc ->
                                            if (state.selectedMessageList.isNotEmpty()) {
                                                onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                            } else {
                                                onEvent(MessagePageEvent.OpenLocationPreviewer(loc))
                                            }
                                        },
                                        onQuoteReplyClick = onQuoteReplyClick,
                                        resolveQuoteFallback = resolveQuoteFallback,
                                        loadingForwardIds = state.loadingForwardIds,
                                        forwardErrors = state.forwardErrors,
                                        onLoadForwardClick = { forwardId ->
                                            if (!readOnly && state.selectedMessageList.isNotEmpty()) {
                                                onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                            } else {
                                                onEvent(
                                                    MessagePageEvent.LoadForwardMessage(
                                                        messageId = effectiveForwardMessageId,
                                                        extensionId = effectiveForwardExtensionId,
                                                        forwardId = forwardId,
                                                    )
                                                )
                                            }
                                        },
                                        onOpenForwardClick = { forward ->
                                            if (!readOnly && state.selectedMessageList.isNotEmpty()) {
                                                onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(messageWithSender.message))
                                            } else {
                                                onEvent(
                                                    MessagePageEvent.OpenForwardViewer(
                                                        messageId = effectiveForwardMessageId,
                                                        extensionId = effectiveForwardExtensionId,
                                                        forward = forward,
                                                    )
                                                )
                                            }
                                        },
                                        animateAudioPlayButtonUri = state.animateAudioPlayButtonUri,
                                        onAudioPlayButtonEntranceConsumed = {
                                            onEvent(MessagePageEvent.ConsumeAudioPlayButtonAnimation)
                                        },
                                    )
                                }
                            }
                            }
                            if (enableTranslation && replaceModeSuccess == null) {
                                ExpressiveInlineTranslationBlock(
                                    uiState = translationState,
                                    isSentByMe = isSentByMe,
                                    onToggleCollapse = {
                                        onEvent(MessagePageEvent.ToggleTranslationVisibility(messageWithSender.message.messageId))
                                    },
                                    onRetry = {
                                        onEvent(
                                            MessagePageEvent.TranslateMessage(
                                                message = messageWithSender.message,
                                                forceRetranslate = true,
                                            )
                                        )
                                    },
                                )
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {

                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                AnimatedVisibility(
                    visible = isLast,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }


}

fun MessageItemSelf(
    modifier: Modifier = Modifier,
    message: Message,
    onEvent: (e: MessagePageEvent) -> Unit,
) {

}

@Composable
private fun ParaboxMessageElement.toLayout(
    textColor: Color,
    isSentByMe: Boolean,
    elementId: Long,
    pkg: String,
    messageTimestamp: Long = System.currentTimeMillis(),
    messageFullText: String = "",
    enableEntityExtraction: Boolean = false,
    entityExtractionEngine: EntityExtractionEngine? = null,
    onEntityClick: (entity: ExtractedEntity, messageText: String) -> Unit = { _, _ -> },
    enableAtClick: Boolean = true,
    onAtClick: (pkg: String, at: ParaboxAt) -> Unit = { _, _ -> },
    previewerState: ImagePreviewerState,
    atCache: Map<String, Resource<Contact>>,
    onImageClick: (elementId: Long) -> Unit,
    onImageLongClick: () -> Unit,
    onVideoClick: (ParaboxVideo, android.graphics.Rect?) -> Unit,
    onVideoLongClick: () -> Unit,
    transferTasksByResourceKey: Map<String, com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity>,
    displayVideoFileAsVideo: Boolean = true,
    onFileClick: (ParaboxFile, com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity?) -> Unit,
    onFileLongClick: () -> Unit,
    onLocationClick: (ParaboxLocation) -> Unit,
    onQuoteReplyClick: (quoteMessageUid: String) -> Unit,
    resolveQuoteFallback: ((quoteMessageUid: String) -> Pair<String?, String>?)?,
    loadingForwardIds: Set<String> = emptySet(),
    forwardErrors: Map<String, String> = emptyMap(),
    onLoadForwardClick: (forwardId: String) -> Unit = {},
    onOpenForwardClick: (ParaboxForward) -> Unit = {},
    animateAudioPlayButtonUri: String? = null,
    onAudioPlayButtonEntranceConsumed: () -> Unit = {},
) {
    when (this) {
        is ParaboxPlainText -> {
            val primary = MaterialTheme.colorScheme.primary
            val entities by produceState(
                initialValue = emptyList<ExtractedEntity>(),
                key1 = text,
                key2 = messageTimestamp,
                key3 = enableEntityExtraction,
            ) {
                value = if (enableEntityExtraction && entityExtractionEngine != null && text.isNotBlank()) {
                    entityExtractionEngine.extract(
                        text = text,
                        referenceTimeMillis = messageTimestamp,
                    )
                } else {
                    emptyList()
                }
            }
            val annotated = remember(text, textColor, primary, entities, messageFullText) {
                buildAnnotatedString {
                    withStyle(SpanStyle(color = textColor)) {
                        append(text)
                    }
                    val contextText = messageFullText.ifBlank { text }
                    entities.forEach { entity ->
                        if (entity.startIndex >= 0 && entity.endIndex <= text.length && entity.startIndex < entity.endIndex) {
                            addLink(
                                clickable = LinkAnnotation.Clickable(
                                    tag = "entity_${entity.type.name}_${entity.startIndex}",
                                    styles = TextLinkStyles(
                                        style = SpanStyle(
                                            color = primary,
                                            textDecoration = TextDecoration.Underline,
                                        ),
                                    ),
                                    linkInteractionListener = {
                                        onEntityClick(entity, contextText)
                                    },
                                ),
                                start = entity.startIndex,
                                end = entity.endIndex,
                            )
                        }
                    }
                }
            }
            PlainTextLayout(text = annotated)
        }

        // Annotated
        is ParaboxAt -> {
            val primary = MaterialTheme.colorScheme.primary
            val displayName = target.basicInfo.name?.takeIf { it.isNotBlank() }?.let { "@$it" }
                ?: atCache["${pkg}${target.uid}"].takeIf { it is Resource.Success }?.data?.name?.let { "@$it" }
                ?: contentToString()
            val annotated = remember(displayName, primary, enableAtClick, pkg, this) {
                buildAnnotatedString {
                    if (enableAtClick) {
                        addLink(
                            clickable = LinkAnnotation.Clickable(
                                tag = "at_${target.uid}",
                                styles = TextLinkStyles(style = SpanStyle(color = primary)),
                                linkInteractionListener = { onAtClick(pkg, this@toLayout) },
                            ),
                            start = 0,
                            end = displayName.length,
                        )
                    }
                    withStyle(SpanStyle(color = primary)) {
                        append(displayName)
                    }
                }
            }
            PlainTextLayout(text = annotated)
        }

        is ParaboxAtAll -> PlainTextLayout(text = buildAnnotatedString {
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                append(contentToString())
            }
        })

        is ParaboxAnnotatedText -> {
            val primary = MaterialTheme.colorScheme.primary
            val (assembledText, atSpans) = remember(this, pkg, atCache) {
                val sb = StringBuilder()
                val spans = mutableListOf<Pair<IntRange, ParaboxAt?>>()
                forEach { paraboxText ->
                    val start = sb.length
                    when (paraboxText) {
                        is ParaboxAt -> {
                            val targetName = paraboxText.target.basicInfo.name?.takeIf { it.isNotBlank() }?.let { "@$it" }
                                ?: atCache["${pkg}${paraboxText.target.uid}"].takeIf { it is Resource.Success }?.data?.name?.let { "@$it" }
                                ?: paraboxText.contentToString()
                            sb.append(targetName)
                            if (sb.length > start) spans += (start until sb.length) to paraboxText
                        }

                        is ParaboxAtAll -> {
                            sb.append(paraboxText.contentToString())
                            if (sb.length > start) spans += (start until sb.length) to null
                        }

                        else -> {
                            sb.append(paraboxText.contentToString())
                        }
                    }
                }
                sb.toString() to spans
            }
            val atRanges = remember(atSpans) { atSpans.map { it.first } }
            val entities by produceState(
                initialValue = emptyList<ExtractedEntity>(),
                key1 = assembledText,
                key2 = messageTimestamp,
                key3 = enableEntityExtraction,
            ) {
                value = if (enableEntityExtraction && entityExtractionEngine != null && assembledText.isNotBlank()) {
                    entityExtractionEngine.extract(
                        text = assembledText,
                        referenceTimeMillis = messageTimestamp,
                        excludedRanges = atRanges,
                    )
                } else {
                    emptyList()
                }
            }
            val annotated = remember(assembledText, atSpans, textColor, primary, entities, messageFullText, enableAtClick, pkg) {
                buildAnnotatedString {
                    withStyle(SpanStyle(color = textColor)) {
                        append(assembledText)
                    }
                    atSpans.forEach { (range, paraboxAt) ->
                        val start = range.first
                        val end = range.last + 1
                        if (enableAtClick && paraboxAt != null) {
                            addLink(
                                clickable = LinkAnnotation.Clickable(
                                    tag = "at_${paraboxAt.target.uid}_$start",
                                    styles = TextLinkStyles(style = SpanStyle(color = primary)),
                                    linkInteractionListener = { onAtClick(pkg, paraboxAt) },
                                ),
                                start = start,
                                end = end,
                            )
                        } else {
                            addStyle(
                                style = SpanStyle(color = primary),
                                start = start,
                                end = end,
                            )
                        }
                    }
                    val contextText = messageFullText.ifBlank { assembledText }
                    entities.forEach { entity ->
                        if (entity.startIndex >= 0 && entity.endIndex <= assembledText.length && entity.startIndex < entity.endIndex) {
                            addLink(
                                clickable = LinkAnnotation.Clickable(
                                    tag = "entity_${entity.type.name}_${entity.startIndex}",
                                    styles = TextLinkStyles(
                                        style = SpanStyle(
                                            color = primary,
                                            textDecoration = TextDecoration.Underline,
                                        ),
                                    ),
                                    linkInteractionListener = {
                                        onEntityClick(entity, contextText)
                                    },
                                ),
                                start = entity.startIndex,
                                end = entity.endIndex,
                            )
                        }
                    }
                }
            }
            PlainTextLayout(text = annotated)
        }


        is ParaboxImage -> when (ExtensionMediaLoader.detectAnimatedMediaKind(fileName)) {
            AnimatedMediaKind.TGS_LOTTIE -> TgsStickerLayout(
                model = resourceInfo.getModel(),
                widthPx = width,
                heightPx = height,
                elementId = elementId,
                previewerState = previewerState,
                onClick = onImageClick,
                onLongClick = onImageLongClick,
            )
            AnimatedMediaKind.LOOPING_VIDEO -> LoopingVideoLayout(
                model = resourceInfo.getModel(),
                widthPx = width,
                heightPx = height,
                elementId = elementId,
                previewerState = previewerState,
                onClick = onImageClick,
                onLongClick = onImageLongClick,
            )
            AnimatedMediaKind.IMAGE -> ImageLayout(
                model = resourceInfo.getModel(),
                widthPx = width,
                heightPx = height,
                elementId = elementId,
                previewerState = previewerState,
                onClick = onImageClick,
                onLongClick = onImageLongClick,
            )
        }

        is ParaboxAudio -> {
            val resUri = resourceInfo.getModel()?.toString()
            val shouldAnimatePlayButton = isSentByMe &&
                !animateAudioPlayButtonUri.isNullOrBlank() &&
                resUri == animateAudioPlayButtonUri
            AudioLayout(
                elementId = elementId,
                resourceInfo = resourceInfo,
                lengthSeconds = length,
                fileName = fileName,
                textColor = textColor,
                isSentByMe = isSentByMe,
                animatePlayButtonEntrance = shouldAnimatePlayButton,
                onPlayButtonEntranceConsumed = onAudioPlayButtonEntranceConsumed,
            )
        }
        is ParaboxVideo -> {
            val videoKey = com.ojhdtapp.parabox.domain.service.transfer.TransferManager.buildResourceKey(
                resourceInfo,
                com.ojhdtapp.parabox.data.local.entity.TransferDestination.LOCAL,
                fileName ?: "video.mp4",
            )
            val videoTask = transferTasksByResourceKey[videoKey]
            val effectiveVideo = if (
                thumbnailResourceInfo == null &&
                videoTask?.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED &&
                !videoTask.localUri.isNullOrBlank()
            ) {
                runCatching { android.net.Uri.parse(videoTask.localUri) }.getOrNull()?.let { localUri ->
                    copy(
                        resourceInfo = com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(
                            localUri
                        )
                    )
                } ?: this
            } else {
                this
            }
            VideoLayout(
                video = effectiveVideo,
                elementId = elementId,
                onClick = { bounds -> onVideoClick(effectiveVideo, bounds) },
                onLongClick = onVideoLongClick,
            )
        }
        is ParaboxFile -> {
            val key = com.ojhdtapp.parabox.domain.service.transfer.TransferManager.buildResourceKey(
                resourceInfo,
                com.ojhdtapp.parabox.data.local.entity.TransferDestination.LOCAL,
                name,
            )
            val task = transferTasksByResourceKey[key]
            val completedLocalUri = if (
                task?.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED &&
                !task.localUri.isNullOrBlank()
            ) {
                runCatching { android.net.Uri.parse(task.localUri) }.getOrNull()
            } else {
                null
            }
            val playableVideo = if (displayVideoFileAsVideo) {
                com.ojhdtapp.parabox.core.util.video.VideoMetadataUtil.toPlayableVideoOrNull(
                    file = this,
                    localCompletedUri = completedLocalUri,
                )
            } else {
                null
            }
            if (playableVideo != null) {
                VideoLayout(
                    video = playableVideo,
                    elementId = elementId,
                    onClick = { bounds -> onVideoClick(playableVideo, bounds) },
                    onLongClick = onVideoLongClick,
                )
            } else {
                FileLayout(
                    file = this,
                    transferTask = task,
                    textColor = textColor,
                    onClick = { onFileClick(this, task) },
                    onLongClick = onFileLongClick,
                )
            }
        }
        is ParaboxLocation -> LocationLayout(
            name = name,
            description = description,
            latitude = latitude,
            longitude = longitude,
            textColor = textColor,
            onClick = { onLocationClick(this) },
        )
        is ParaboxQuoteReply -> {
            val rawSenderName = sender?.basicInfo?.name?.takeIf { it.isNotBlank() }
            val senderNameNeedsFallback = rawSenderName == null || rawSenderName == sender?.uid
            val rawSummary = messages.joinToString(" ") { it.contentToString() }.trim()
            val quoteId = id?.takeIf { it.isNotBlank() }
            val fallback = if ((senderNameNeedsFallback || rawSummary.isEmpty()) && quoteId != null) {
                resolveQuoteFallback?.invoke(quoteId)
            } else {
                null
            }
            QuoteReplyLayout(
                senderName = if (senderNameNeedsFallback) fallback?.first ?: rawSenderName else rawSenderName,
                summary = rawSummary.ifEmpty { fallback?.second.orEmpty() },
                textColor = textColor,
                onClick = quoteId?.let { targetUid -> { onQuoteReplyClick(targetUid) } },
            )
        }
        is ParaboxForward -> {
            val forwardId = resolveForwardId()
            ForwardLayout(
                forward = this,
                textColor = textColor,
                isLoading = forwardId != null && forwardId in loadingForwardIds,
                errorMessage = forwardId?.let { forwardErrors[it] },
                onLoadClick = forwardId?.let { id -> { onLoadForwardClick(id) } },
                onOpenClick = { onOpenForwardClick(this) },
            )
        }
        is ParaboxUnsupported -> UnsupportedLayout()
    }
}
