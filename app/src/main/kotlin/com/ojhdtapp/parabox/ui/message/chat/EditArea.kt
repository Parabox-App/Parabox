package com.ojhdtapp.parabox.ui.message.chat

import android.Manifest
import android.os.Build
import android.view.inputmethod.EditorInfo
import android.util.Log
import android.view.MotionEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.TransferableContent
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NavigateNext
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.KeyboardVoice
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.ui.text.input.ImeAction
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import com.ojhdtapp.parabox.ui.common.ParaboxAlertDialog
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.core.util.audio.LocalAudioRecorder
import com.ojhdtapp.parabox.core.util.launchSetting
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.ImageSendingLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.QuoteReplySendingLayout
import com.ojhdtapp.parabox.ui.message.chat.video.VideoPlayerActivity
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.flow.collectLatest
import org.apache.commons.io.FileUtils
import java.io.File

@OptIn(ExperimentalComposeUiApi::class)
private val inlineChatInput = PlatformTextInputInterceptor { request, nextHandler ->
    nextHandler.startInputMethod(
        PlatformTextInputMethodRequest { editorInfo ->
            val connection = request.createInputConnection(editorInfo)
            editorInfo.imeOptions = editorInfo.imeOptions or EditorInfo.IME_FLAG_NO_FULLSCREEN
            connection
        },
    )
}

@OptIn(
    ExperimentalPermissionsApi::class, ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalHazeApi::class
)
@Composable
fun EditArea(
    modifier: Modifier = Modifier,
    containerModifier: Modifier = Modifier,
    dragHandleModifier: Modifier = Modifier,
    panelOpenFraction: Float = 0f,
    isPanelDragging: Boolean = false,
    useTransparentBlur: Boolean = false,
    useLightContentOnBlur: Boolean? = null,
    hazeState: HazeState? = null,
    state: MessagePageState.EditAreaState,
    compact: Boolean,
    sendViaEnter: Boolean = false,
    editorRequester: FocusRequester,
    previewerState: ImagePreviewerState? = null,
    reversePreviewLayout: Boolean = true,
    onEditorFocusChanged: (Boolean) -> Unit,
    onQuoteReplyClick: (quoteMessageUid: String) -> Unit = {},
    onEvent: (e: MessagePageEvent) -> Unit
) {
    val context = LocalContext.current
    val motionScheme = MaterialTheme.motionScheme
    val coroutineScope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current
    val audioRecorder = LocalAudioRecorder.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val bottomRowPadding = if (compact) 4.dp else 14.dp
    val controlPadding = if (compact) 0.dp else 8.dp
    val audioPermissionState =
        rememberPermissionState(permission = Manifest.permission.RECORD_AUDIO)
    if (state.showSubChatRoleDialog && state.availableSubChats.isNotEmpty()) {
        ParaboxAlertDialog(
            onDismissRequest = {
                onEvent(MessagePageEvent.ShowSubChatRoleDialog(false))
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.SwitchAccount,
                    contentDescription = null,
                )
            },
            title = {
                Text(text = stringResource(R.string.msg_select_sender_role))
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(
                        items = state.availableSubChats,
                        key = { it.chatId },
                    ) { subChat ->
                        val isSelected = state.selectedSubChat?.chatId == subChat.chatId
                        val extName = state.subChatExtensionNames[subChat.chatId].orEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onEvent(MessagePageEvent.SelectSubChatRole(subChat))
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CommonAvatar(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(LocalAvatarShape.current),
                                model = CommonAvatarModel(
                                    model = subChat.avatar.getModel(),
                                    name = subChat.name,
                                ),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subChat.name.ifBlank { subChat.uid },
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (extName.isNotBlank()) {
                                    Text(
                                        text = extName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    onEvent(MessagePageEvent.SelectSubChatRole(subChat))
                                },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEvent(MessagePageEvent.ShowSubChatRoleDialog(false))
                    }
                ) {
                    Text(text = stringResource(R.string.cancel))
                }
            },
        )
    }
    if (state.showVoicePermissionDeniedDialog) {
        ParaboxAlertDialog(
            onDismissRequest = {
                onEvent(MessagePageEvent.ShowVoicePermissionDeniedDialog(false))
            },
            icon = { Icon(Icons.Outlined.KeyboardVoice, contentDescription = null) },
            title = {
                Text(text = stringResource(R.string.request_permission))
            },
            text = {
                Text(
                    stringResource(id = R.string.audio_permission_text)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEvent(MessagePageEvent.ShowVoicePermissionDeniedDialog(false))
                        audioPermissionState.launchPermissionRequest()
                    }
                ) {
                    Text(stringResource(R.string.try_request_permission))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onEvent(MessagePageEvent.ShowVoicePermissionDeniedDialog(false))
                        context.launchSetting()
                    }
                ) {
                    Text(stringResource(R.string.redirect_to_setting))
                }
            }
        )
    }
    val editAreaShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val barSurfaceColor = MaterialTheme.colorScheme.surfaceContainer
    val applyBlur = useTransparentBlur && hazeState != null
    val adaptiveContentColor by animateColorAsState(
        targetValue = when {
            applyBlur && useLightContentOnBlur == true -> Color.White
            applyBlur && useLightContentOnBlur == false -> Color(0xFF1C1B1F)
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "edit_area_content_color",
    )
    val adaptiveSecondaryContentColor by animateColorAsState(
        targetValue = when {
            applyBlur && useLightContentOnBlur == true -> Color.White.copy(alpha = 0.72f)
            applyBlur && useLightContentOnBlur == false -> Color(0xFF1C1B1F).copy(alpha = 0.68f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "edit_area_secondary_content_color",
    )
    val surfaceModifier = if (applyBlur && hazeState != null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blurStyle = remember(barSurfaceColor) {
                HazeStyle(
                    backgroundColor = barSurfaceColor,
                    blurRadius = 20.dp,
                    noiseFactor = 0f,
                    tint = HazeTint(barSurfaceColor.copy(alpha = 0.32f)),
                )
            }
            containerModifier
                .clip(editAreaShape)
                .hazeEffect(state = hazeState, style = blurStyle) {
                    this.inputScale = HazeInputScale.Fixed(0.5f)
                }
        } else {
            containerModifier
                .clip(editAreaShape)
                .background(barSurfaceColor.copy(alpha = 0.62f))
        }
    } else {
        containerModifier
    }
    val isRecording by remember(state) {
        derivedStateOf {
            state.mode == EditAreaMode.AUDIO_RECORDER &&
                (state.audioRecorderState is AudioRecorderState.Recording || state.audioRecorderState is AudioRecorderState.Confirmed)
        }
    }
    val isPanelHighlighted = isPanelDragging || panelOpenFraction > 0.08f
    val rawHandleWidth by animateDpAsState(
        targetValue = if (isPanelHighlighted) 44.dp else 32.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "edit_area_drag_handle_width",
    )
    val handleColor by animateColorAsState(
        targetValue = if (isPanelHighlighted) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
        } else {
            adaptiveSecondaryContentColor.copy(alpha = 0.28f)
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "edit_area_drag_handle_color",
    )
    Surface(
        modifier = surfaceModifier.then(dragHandleModifier),
        shape = editAreaShape,
        color = if (applyBlur) Color.Transparent else MaterialTheme.colorScheme.surface,
        contentColor = adaptiveContentColor,
        tonalElevation = if (applyBlur) 0.dp else 3.dp,
    ) {
        Column(
            modifier = (if (applyBlur) Modifier else modifier).fillMaxWidth(),
        ) {
            val hideDragHandle = state.mode == EditAreaMode.LOCATION_PICKER ||
                (state.expanded && state.toolbarState == ToolbarState.Emoji && state.memePanelExpanded)
            val topRowPadding by animateDpAsState(
                targetValue = if (hideDragHandle) bottomRowPadding else 2.dp,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "edit_area_top_row_padding",
            )
            AnimatedVisibility(
                visible = !hideDragHandle,
                enter = expandVertically(animationSpec = motionScheme.fastSpatialSpec()) +
                    fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                exit = shrinkVertically(animationSpec = motionScheme.fastSpatialSpec()) +
                    fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = if (compact) 4.dp else 8.dp,
                            bottom = if (compact) 2.dp else 4.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = rawHandleWidth.coerceAtLeast(24.dp), height = 3.5.dp)
                            .clip(CircleShape)
                            .background(handleColor),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = topRowPadding.coerceAtLeast(0.dp),
                        bottom = bottomRowPadding,
                    ),
                verticalAlignment = Alignment.Bottom,
            ) {
            val isToolsOpen = state.expanded && state.toolbarState == ToolbarState.Tools
            val isEmojiOpen = state.expanded && state.toolbarState == ToolbarState.Emoji
            val toolsIconRotation by animateFloatAsState(
                targetValue = if (isToolsOpen) 45f else 0f,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "tools_icon_rotation",
            )
            val activeButtonContainerColor = MaterialTheme.colorScheme.secondaryContainer
            val toolsContainerColor by animateColorAsState(
                targetValue = if (isToolsOpen) {
                    activeButtonContainerColor
                } else {
                    activeButtonContainerColor.copy(alpha = 0f)
                },
                animationSpec = motionScheme.fastEffectsSpec(),
                label = "tools_btn_container",
            )
            val toolsContentColor by animateColorAsState(
                targetValue = if (isToolsOpen) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    adaptiveContentColor
                },
                animationSpec = motionScheme.fastEffectsSpec(),
                label = "tools_btn_content",
            )
            val emojiContainerColor by animateColorAsState(
                targetValue = if (isEmojiOpen) {
                    activeButtonContainerColor
                } else {
                    activeButtonContainerColor.copy(alpha = 0f)
                },
                animationSpec = motionScheme.fastEffectsSpec(),
                label = "emoji_btn_container",
            )
            val emojiContentColor by animateColorAsState(
                targetValue = if (isEmojiOpen) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    adaptiveContentColor
                },
                animationSpec = motionScheme.fastEffectsSpec(),
                label = "emoji_btn_content",
            )
            Crossfade(
                targetState = state.mode,
                label = "mode",
                modifier = Modifier
                    .padding(start = if (compact) 4.dp else 16.dp, top = controlPadding, bottom = controlPadding),
            ) {
                if (it == EditAreaMode.LOCATION_PICKER) {
                    IconButton(onClick = { onEvent(MessagePageEvent.UpdateEditAreaMode(EditAreaMode.NORMAL)) }) {
                        Icon(
                            imageVector = Icons.Outlined.Cancel,
                            contentDescription = "cancel"
                        )
                    }
                } else {
                    Crossfade(targetState = state.iconShrink, label = "icon_shrink") {
                        if (it) {
                            IconButton(onClick = { onEvent(MessagePageEvent.UpdateIconShrink(false)) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.NavigateNext,
                                    contentDescription = "expand"
                                )
                            }
                        } else {
                            IconButton(
                                enabled = !isRecording,
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = toolsContainerColor,
                                    contentColor = toolsContentColor,
                                ),
                                onClick = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onEvent(MessagePageEvent.ToggleToolbar(ToolbarState.Tools))
                                }) {
                                Icon(
                                    imageVector = Icons.Outlined.AddCircleOutline,
                                    contentDescription = "more",
                                    modifier = Modifier.graphicsLayer {
                                        rotationZ = toolsIconRotation
                                    },
                                )
                            }
                        }
                    }
                }

            }
            AnimatedVisibility(
                modifier = Modifier.padding(vertical = controlPadding),
                visible = !state.iconShrink,
                enter = expandHorizontally(animationSpec = motionScheme.fastSpatialSpec()) +
                    fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                exit = shrinkHorizontally(animationSpec = motionScheme.fastSpatialSpec()) +
                    fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
            ) {
                Crossfade(
                    targetState = state.mode == EditAreaMode.LOCATION_PICKER
                ) {
                    if (it) {
                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = "location",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                    } else {
                        IconButton(
                            enabled = !isRecording,
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = emojiContainerColor,
                                contentColor = emojiContentColor,
                            ),
                            onClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                onEvent(MessagePageEvent.ToggleToolbar(ToolbarState.Emoji))
                            }) {
                            Icon(
                                imageVector = Icons.Outlined.EmojiEmotions,
                                contentDescription = "emoji"
                            )
                        }
                    }
                }

            }
            Spacer(modifier = Modifier.width(8.dp))
            AnimatedVisibility(
                visible = state.mode == EditAreaMode.AUDIO_RECORDER && state.audioRecorderState is AudioRecorderState.Done,
                enter = expandHorizontally(),
                exit = shrinkHorizontally(),
            ) {
                Surface(
                    modifier = Modifier.padding(end = 16.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    onClick = {
                        onEvent(MessagePageEvent.UpdateAudioRecorderState(AudioRecorderState.Ready))
                    }
                ) {
                    Box(
                        modifier = Modifier.size(TextFieldDefaults.MinHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = "clear",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                val inputBackground by animateColorAsState(
                    targetValue = when {
                        state.mode == EditAreaMode.AUDIO_RECORDER -> MaterialTheme.colorScheme.primaryContainer
                        applyBlur && useLightContentOnBlur == true -> Color.White.copy(alpha = 0.18f)
                        applyBlur && useLightContentOnBlur == false -> Color.Black.copy(alpha = 0.08f)
                        applyBlur -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f)
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    label = "edit_area_input_bg",
                )
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = inputBackground,
                    contentColor = adaptiveContentColor,
                ) {
                    AnimatedContent(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = motionScheme.defaultSpatialSpec()),
                        targetState = state.mode, label = "audio/text",
                        transitionSpec = {
                            when {
                                initialState == EditAreaMode.NORMAL && targetState == EditAreaMode.AUDIO_RECORDER -> {
                                    (slideInHorizontally(animationSpec = motionScheme.fastSpatialSpec()) { it } +
                                        fadeIn(animationSpec = motionScheme.fastEffectsSpec()))
                                        .togetherWith(
                                            slideOutHorizontally(animationSpec = motionScheme.fastSpatialSpec()) { -it } +
                                                fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                                        )
                                }

                                initialState == EditAreaMode.AUDIO_RECORDER && targetState == EditAreaMode.NORMAL -> {
                                    (slideInHorizontally(animationSpec = motionScheme.fastSpatialSpec()) { -it } +
                                        fadeIn(animationSpec = motionScheme.fastEffectsSpec()))
                                        .togetherWith(
                                            slideOutHorizontally(animationSpec = motionScheme.fastSpatialSpec()) { it } +
                                                fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                                        )
                                }

                                else -> {
                                    fadeIn(animationSpec = motionScheme.fastEffectsSpec())
                                        .togetherWith(fadeOut(animationSpec = motionScheme.fastEffectsSpec()))
                                }
                            }
                        }) {
                        when (it) {
                            EditAreaMode.LOCATION_PICKER -> {
                                val pickerState = state.locationPickerState
                                val locationQueryState = rememberTextFieldState(initialText = pickerState.searchQuery)
                                val latestQuery by rememberUpdatedState(pickerState.searchQuery)
                                LaunchedEffect(pickerState.searchQuery) {
                                    if (locationQueryState.text.toString() != pickerState.searchQuery) {
                                        locationQueryState.setTextAndPlaceCursorAtEnd(pickerState.searchQuery)
                                    }
                                }
                                LaunchedEffect(locationQueryState) {
                                    snapshotFlow { locationQueryState.text.toString() }.collect { text ->
                                        if (text != latestQuery) {
                                            onEvent(MessagePageEvent.UpdateLocationSearchQuery(text))
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = if (compact) 48.dp else TextFieldDefaults.MinHeight)
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = stringResource(R.string.msg_search_location),
                                        tint = adaptiveSecondaryContentColor,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (locationQueryState.text.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.msg_search_location_or_poi),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = adaptiveSecondaryContentColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        BasicTextField(
                                            state = locationQueryState,
                                            modifier = Modifier.fillMaxWidth(),
                                            lineLimits = TextFieldLineLimits.SingleLine,
                                            textStyle = MaterialTheme.typography.bodyLarge.merge(
                                                TextStyle(color = adaptiveContentColor)
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            onKeyboardAction = KeyboardActionHandler {
                                                val query = locationQueryState.text.toString()
                                                if (query.isNotBlank()) {
                                                    onEvent(MessagePageEvent.UpdateLocationSearchQuery(query))
                                                }
                                            },
                                        )
                                    }
                                    when {
                                        pickerState.isSearching -> {
                                            ContainedLoadingIndicator(
                                                modifier = Modifier.size(22.dp),
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                indicatorColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            )
                                        }
                                        pickerState.searchQuery.isNotEmpty() -> {
                                            IconButton(
                                                onClick = { onEvent(MessagePageEvent.ClearLocationSearch) },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = stringResource(R.string.msg_clear_search),
                                                    tint = adaptiveSecondaryContentColor,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            EditAreaMode.AUDIO_RECORDER -> {
                                val interactionSource = remember { MutableInteractionSource() }
                                Row(
                                    modifier = Modifier.indication(
                                        interactionSource,
                                        LocalIndication.current
                                    ),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(TextFieldDefaults.MinHeight)
                                            .pointerInput(Unit) {
                                                awaitEachGesture {
                                                    awaitFirstDown(requireUnconsumed = false)
                                                    val press = PressInteraction.Press(Offset.Zero)
                                                    val startTimestamp = System.currentTimeMillis()
                                                    var currentState: AudioRecorderState = AudioRecorderState.Recording
                                                    val targetFile = FileUtil.createTempFile(
                                                        context,
                                                        FileUtil.DEFAULT_AUDIO_NAME,
                                                        FileUtil.DEFAULT_AUDIO_EXTENSION
                                                    )
                                                    onEvent(
                                                        MessagePageEvent.UpdateAudioRecorderState(
                                                            AudioRecorderState.Recording
                                                        )
                                                    )
                                                    interactionSource.tryEmit(press)
                                                    // record start
                                                    audioRecorder.start(context, targetFile)

                                                    try {
                                                        while (true) {
                                                            val event = awaitPointerEvent()
                                                            val activeChange = event.changes.firstOrNull { it.pressed }
                                                            if (activeChange == null) {
                                                                break
                                                            }
                                                            activeChange.consume()
                                                            if (activeChange.position.y < -150f) {
                                                                if (currentState !is AudioRecorderState.Confirmed) {
                                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                    currentState = AudioRecorderState.Confirmed
                                                                    onEvent(
                                                                        MessagePageEvent.UpdateAudioRecorderState(currentState)
                                                                    )
                                                                }
                                                            } else {
                                                                if (currentState !is AudioRecorderState.Recording) {
                                                                    currentState = AudioRecorderState.Recording
                                                                    onEvent(
                                                                        MessagePageEvent.UpdateAudioRecorderState(currentState)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    } finally {
                                                        val stoppedOk = audioRecorder.stop()
                                                        val durationMs = System.currentTimeMillis() - startTimestamp
                                                        interactionSource.tryEmit(
                                                            PressInteraction.Release(press)
                                                        )
                                                        if (!stoppedOk || !targetFile.exists() || targetFile.length() <= 0L) {
                                                            onEvent(MessagePageEvent.ShowSendErrorNotice(context.getString(R.string.msg_record_audio_failed)))
                                                            onEvent(MessagePageEvent.UpdateRecordedAudio(null, 0L))
                                                            onEvent(
                                                                MessagePageEvent.UpdateAudioRecorderState(
                                                                    AudioRecorderState.Ready
                                                                )
                                                            )
                                                        } else if (durationMs <= 1000L) {
                                                            targetFile.delete()
                                                            onEvent(MessagePageEvent.ShowSendErrorNotice(context.getString(R.string.msg_record_audio_too_short)))
                                                            onEvent(MessagePageEvent.UpdateRecordedAudio(null, 0L))
                                                            onEvent(
                                                                MessagePageEvent.UpdateAudioRecorderState(
                                                                    AudioRecorderState.Ready
                                                                )
                                                            )
                                                        } else if (currentState is AudioRecorderState.Confirmed) {
                                                            onEvent(
                                                                MessagePageEvent.SendAudioMessage(
                                                                    audioFile = targetFile,
                                                                    durationMs = durationMs,
                                                                )
                                                            )
                                                            onEvent(
                                                                MessagePageEvent.UpdateAudioRecorderState(
                                                                    AudioRecorderState.Ready
                                                                )
                                                            )
                                                        } else {
                                                            onEvent(MessagePageEvent.UpdateRecordedAudio(targetFile, durationMs))
                                                            onEvent(
                                                                MessagePageEvent.UpdateAudioRecorderState(
                                                                    AudioRecorderState.Done
                                                                )
                                                            )
                                                        }
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(state.audioRecorderState.textResId),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            EditAreaMode.NORMAL -> {
                                Column(
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Column(
                                        modifier = if (compact) {
                                            Modifier.weight(1f, fill = false)
                                                .heightIn(max = 48.dp)
                                                .verticalScroll(rememberScrollState())
                                        } else Modifier,
                                    ) {
                                        // quote reply
                                        AnimatedVisibility(
                                            visible = state.chosenQuoteReply != null,
                                            enter = expandVertically(animationSpec = motionScheme.defaultSpatialSpec()) +
                                                fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                            exit = shrinkVertically(animationSpec = motionScheme.defaultSpatialSpec()) +
                                                fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                        ) {
                                            QuoteReplySendingLayout(
                                                model = state.chosenQuoteReply,
                                                onClick = {
                                                    state.chosenQuoteReply?.message?.uid
                                                        ?.takeIf { it.isNotBlank() }
                                                        ?.let(onQuoteReplyClick)
                                                },
                                                onCancel = {
                                                    onEvent(MessagePageEvent.ChooseQuoteReply(null))
                                                }
                                            )
                                        }
                                        // image
                                        AnimatedVisibility(
                                            visible = state.chosenImageList.isNotEmpty(),
                                            enter = expandVertically(animationSpec = motionScheme.defaultSpatialSpec()) +
                                                fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                            exit = shrinkVertically(animationSpec = motionScheme.defaultSpatialSpec()) +
                                                fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                        ) {
                                            LazyRow(
                                                modifier = Modifier
                                                    .padding(top = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                contentPadding = PaddingValues(horizontal = 16.dp)
                                            ) {
                                                itemsIndexed(
                                                    items = state.chosenImageList,
                                                    key = { _, item -> item }) { index, item ->
                                                    val elementId = pendingImageElementId(item)
                                                    val isVideo = remember(item) {
                                                        runCatching { context.contentResolver.getType(item) }
                                                            .getOrNull()?.startsWith("video/") == true
                                                    }
                                                    ImageSendingLayout(
                                                        modifier = Modifier.animateItem(),
                                                        model = item,
                                                        previewIndex = index,
                                                        elementId = elementId,
                                                        previewerState = previewerState,
                                                        onClick = {
                                                            if (isVideo) {
                                                                VideoPlayerActivity.launch(
                                                                    context = context,
                                                                    video = ParaboxVideo(
                                                                        fileName = "video.mp4",
                                                                        resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(item),
                                                                    ),
                                                                )
                                                            } else {
                                                                val imageUris = state.chosenImageList.filter { candidate ->
                                                                    runCatching { context.contentResolver.getType(candidate) }
                                                                        .getOrNull()?.startsWith("video/") != true
                                                                }
                                                                val orderedUris = if (reversePreviewLayout) {
                                                                    imageUris.asReversed()
                                                                } else {
                                                                    imageUris
                                                                }
                                                                val snapshots = orderedUris.map { uri ->
                                                                    MessagePageState.ImagePreviewerState.ImagePreviewerItem(
                                                                        image = ParaboxImage(
                                                                            resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(uri),
                                                                        ),
                                                                        elementId = pendingImageElementId(uri),
                                                                        indexInPaging = -1,
                                                                    )
                                                                }
                                                                val targetIndex = snapshots.indexOfFirst { it.elementId == elementId }
                                                                if (targetIndex >= 0) {
                                                                    onEvent(
                                                                        MessagePageEvent.UpdateImagePreviewerSnapshotList(
                                                                            list = snapshots,
                                                                            targetElementIndex = targetIndex,
                                                                        )
                                                                    )
                                                                }
                                                            }
                                                        },
                                                        onEdit = {
                                                            onEvent(MessagePageEvent.OpenImageEditor(item))
                                                        },
                                                        onCancel = {
                                                            onEvent(MessagePageEvent.ChooseImageUri(item))
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    val interactionSource = remember { MutableInteractionSource() }
                                    LaunchedEffect(state.input.text) {
                                            when {
                                                // can be optimized
                                                state.input.text.length > 6 -> {
                                                    if (!state.iconShrink) {
                                                        onEvent(MessagePageEvent.UpdateIconShrink(true))
                                                    }
                                                }

                                                state.input.text.isEmpty() -> {
                                                    onEvent(MessagePageEvent.UpdateIconShrink(false))
                                                }
                                            }
                                    }
                                    InterceptPlatformTextInput(inlineChatInput) {
                                        val canSend = state.input.text.isNotBlank() || state.chosenImageList.isNotEmpty()
                                        BasicTextField(
                                            modifier = Modifier
                                                .defaultMinSize(
                                                    minWidth = TextFieldDefaults.MinWidth,
                                                    minHeight = if (compact) 48.dp else TextFieldDefaults.MinHeight
                                                )
                                                .padding(end = if (state.availableSubChats.isNotEmpty()) 48.dp else 0.dp)
                                                .focusRequester(editorRequester)
                                                .onFocusChanged { focus ->
                                                    onEditorFocusChanged(focus.isFocused)
                                                    if (focus.isFocused && state.expanded) {
                                                        onEvent(MessagePageEvent.OpenEditArea(false))
                                                    }
                                                }
                                                .onPreviewKeyEvent { keyEvent ->
                                                    if (!sendViaEnter) return@onPreviewKeyEvent false
                                                    val isEnterKey = keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter
                                                    val hasModifier = keyEvent.isShiftPressed ||
                                                        keyEvent.isCtrlPressed ||
                                                        keyEvent.isAltPressed ||
                                                        keyEvent.isMetaPressed
                                                    if (!isEnterKey || hasModifier || state.input.composition != null) {
                                                        return@onPreviewKeyEvent false
                                                    }
                                                    when (keyEvent.type) {
                                                        KeyEventType.KeyDown -> {
                                                            if (keyEvent.nativeKeyEvent.repeatCount == 0 && canSend) {
                                                                onEvent(MessagePageEvent.SendMessage)
                                                            }
                                                            true
                                                        }
                                                        KeyEventType.KeyUp -> true
                                                        else -> false
                                                    }
                                                }
                                                .contentReceiver { transferableContent ->
                                                    transferableContent.consume {
                                                        it.uri?.let {
                                                            onEvent(MessagePageEvent.ChooseImageUri(it))
                                                            true
                                                        } ?: false
                                                    }
                                                },
                                            state = state.input,
                                            lineLimits = if (compact) TextFieldLineLimits.MultiLine(maxHeightInLines = 2)
                                                else TextFieldLineLimits.Default,
                                            keyboardOptions = KeyboardOptions(
                                                imeAction = if (sendViaEnter) ImeAction.Send else ImeAction.Default,
                                            ),
                                            onKeyboardAction = if (sendViaEnter) {
                                                KeyboardActionHandler {
                                                    if (canSend) {
                                                        onEvent(MessagePageEvent.SendMessage)
                                                    }
                                                }
                                            } else {
                                                null
                                            },
                                            textStyle = MaterialTheme.typography.bodyLarge.merge(
                                                TextStyle(color = adaptiveContentColor)
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            decorator = TextFieldDefaults.decorator(
                                                state = state.input,
                                                enabled = true,
                                                lineLimits = if (compact) TextFieldLineLimits.MultiLine(maxHeightInLines = 2)
                                                    else TextFieldLineLimits.Default,
                                                outputTransformation = null,
                                                interactionSource = interactionSource,
                                                placeholder = {
                                                    Text(
                                                        text = stringResource(R.string.input_placeholder),
                                                        color = adaptiveSecondaryContentColor,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Clip,
                                                    )
                                                },
                                                contentPadding = TextFieldDefaults.contentPaddingWithoutLabel(
                                                    top = if (compact) 8.dp else 16.dp,
                                                    bottom = if (compact) 8.dp else 16.dp,
                                                ),
                                                colors = TextFieldDefaults.colors(
                                                    cursorColor = MaterialTheme.colorScheme.primary,
                                                    focusedContainerColor = Color.Transparent,
                                                    unfocusedContainerColor = Color.Transparent,
                                                    disabledContainerColor = Color.Transparent,
                                                    focusedIndicatorColor = Color.Transparent,
                                                    unfocusedIndicatorColor = Color.Transparent,
                                                    disabledIndicatorColor = Color.Transparent,
                                                ),
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.availableSubChats.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                onEvent(MessagePageEvent.ShowSubChatRoleDialog(true))
                            }
                        ) {
                            val selected = state.selectedSubChat
                            if (selected != null) {
                                val avatarShape = LocalAvatarShape.current
                                CommonAvatar(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(avatarShape)
                                        .border(
                                            width = 1.5.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = avatarShape,
                                        ),
                                    model = CommonAvatarModel(
                                        model = selected.avatar.getModel(),
                                        name = selected.name,
                                    ),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.SwitchAccount,
                                    contentDescription = stringResource(R.string.msg_select_sender_role),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    Crossfade(targetState = state, label = "audio/text switch btn") {
                        if (it.mode == EditAreaMode.NORMAL && it.input.text.isEmpty() && it.chosenImageList.isEmpty() && it.chosenQuoteReply == null) {
                            IconButton(onClick = {
                                if (audioPermissionState.status.isGranted) {
                                    onEvent(MessagePageEvent.UpdateEditAreaMode(EditAreaMode.AUDIO_RECORDER))
                                    onEvent(MessagePageEvent.OpenEditArea(false))
                                } else {
                                    onEvent(MessagePageEvent.ShowVoicePermissionDeniedDialog(true))
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardVoice,
                                    contentDescription = "voice"
                                )
                            }
                        } else if (it.mode == EditAreaMode.AUDIO_RECORDER && state.audioRecorderState is AudioRecorderState.Ready) {
                            IconButton(onClick = {
                                onEvent(MessagePageEvent.UpdateEditAreaMode(EditAreaMode.NORMAL))
                            }) {
                                Icon(
                                    imageVector = Icons.Outlined.Keyboard,
                                    contentDescription = "keyboard",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(
                visible = ((state.input.text.isNotEmpty() || state.chosenImageList.isNotEmpty()) && state.mode == EditAreaMode.NORMAL) ||
                    (state.audioRecorderState is AudioRecorderState.Done && state.mode == EditAreaMode.AUDIO_RECORDER) ||
                    state.mode == EditAreaMode.LOCATION_PICKER,
                enter = expandHorizontally(
                    expandFrom = Alignment.Start,
                    animationSpec = motionScheme.fastSpatialSpec(),
                ) + scaleIn(
                    initialScale = 0.65f,
                    animationSpec = motionScheme.fastSpatialSpec(),
                ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                exit = shrinkHorizontally(
                    shrinkTowards = Alignment.Start,
                    animationSpec = motionScheme.fastSpatialSpec(),
                ) + scaleOut(
                    targetScale = 0.65f,
                    animationSpec = motionScheme.fastSpatialSpec(),
                ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
            ) {
                val sendInteractionSource = remember { MutableInteractionSource() }
                val isSendPressed by sendInteractionSource.collectIsPressedAsState()
                val rawSendCorner by animateDpAsState(
                    targetValue = if (isSendPressed) 14.dp else 28.dp,
                    animationSpec = motionScheme.fastSpatialSpec(),
                    label = "send_fab_corner",
                )
                FloatingActionButton(
                    onClick = {
                        onEvent(MessagePageEvent.SendMessage)
                    },
                    interactionSource = sendInteractionSource,
                    modifier = Modifier.padding(end = 16.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                    ),
                    shape = RoundedCornerShape(rawSendCorner.coerceAtLeast(0.dp)),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "send",
                    )
                }
            }
            }
        }
    }
}

private fun pendingImageElementId(uri: android.net.Uri): Long {
    // Dedicated negative ID space so pending-image TransformImageView keys never collide with DB elementIds
    return -((uri.toString().hashCode().toLong() and 0x7FFFFFFFL) + 10_000_000L)
}