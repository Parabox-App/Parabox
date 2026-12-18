package com.ojhdtapp.parabox.ui.message.chat

import android.content.Context
import android.net.Uri
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.data.local.Converters
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.common.PredictiveBackDefaults
import com.ojhdtapp.parabox.ui.common.WindowOverlay
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

internal object ChatOriginalAvatarStore {
    private const val CUSTOM_AVATAR_MARKER = "/chat_avatars/chat_avatar_"

    fun isCustomChatAvatar(avatar: ParaboxResourceInfo): Boolean {
        val uriStr = (avatar as? ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo)?.uri?.toString()
        return uriStr != null && uriStr.contains(CUSTOM_AVATAR_MARKER)
    }

    fun saveOriginalAvatarIfAbsent(
        context: Context,
        chatId: Long,
        originalAvatar: ParaboxResourceInfo,
    ) {
        if (isCustomChatAvatar(originalAvatar)) return
        runCatching {
            val dir = File(context.filesDir, "chat_avatars").apply { mkdirs() }
            val file = File(dir, "original_avatar_$chatId.json")
            if (!file.exists()) {
                file.writeText(Converters.encodeResource(originalAvatar))
            }
        }
    }

    fun loadOriginalAvatar(
        context: Context,
        chatId: Long,
    ): ParaboxResourceInfo? {
        return runCatching {
            val file = File(File(context.filesDir, "chat_avatars"), "original_avatar_$chatId.json")
            if (!file.exists()) return null
            Converters.decodeResource(file.readText())
        }.getOrNull()
    }
}

@Composable
fun EditChatInfoDialog(
    openDialog: Boolean,
    chat: Chat?,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        avatar: ParaboxResourceInfo,
        customAvatarSourceUri: Uri?,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    WindowOverlay(zIndex = 25f) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    // Keep last non-null chat so exit animation can finish smoothly without jumping.
    var activeChat by remember { mutableStateOf(chat) }
    if (chat != null) {
        activeChat = chat
    }

    val isVisible = openDialog && activeChat != null

    LaunchedEffect(isVisible) {
        if (isVisible) {
            backProgress.snapTo(0f)
        }
    }

    // Register PredictiveBackHandler inside the Activity window only while visible
    // so it sits at the top of the LIFO stack above InfoArea and Navigation back handlers.
    if (isVisible) {
        PredictiveBackHandler(enabled = true) { backEvents ->
            try {
                backEvents.collect { event ->
                    swipeEdge = event.swipeEdge
                    backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
                }
                keyboardController?.hide()
                onDismiss()
            } catch (e: CancellationException) {
                backProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier
            .fillMaxSize()
            .zIndex(20f),
        enter = EnterTransition.None,
        exit = ExitTransition.None,
    ) {
        val currentChat = activeChat ?: return@AnimatedVisibility
        val avatarShape = LocalAvatarShape.current
        val containerColor = MaterialTheme.colorScheme.surfaceContainerHigh

        val hasSavedCustomAvatar = remember(currentChat.chatId, currentChat.avatar) {
            ChatOriginalAvatarStore.isCustomChatAvatar(currentChat.avatar)
        }
        val savedOriginalAvatar = remember(currentChat.chatId, hasSavedCustomAvatar) {
            if (hasSavedCustomAvatar) {
                ChatOriginalAvatarStore.loadOriginalAvatar(context, currentChat.chatId)
            } else {
                null
            }
        }

        var nameInput by remember(currentChat.chatId) {
            mutableStateOf(currentChat.name)
        }
        var pickedAvatarUri by remember(currentChat.chatId) {
            mutableStateOf<Uri?>(null)
        }
        var restoreOriginalAvatar by remember(currentChat.chatId) {
            mutableStateOf(false)
        }
        var showEmptyNameError by remember(currentChat.chatId) {
            mutableStateOf(false)
        }
        LaunchedEffect(openDialog, currentChat.chatId) {
            if (openDialog) {
                nameInput = currentChat.name
                pickedAvatarUri = null
                restoreOriginalAvatar = false
                showEmptyNameError = false
            }
        }

        val avatarPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            if (uri != null) {
                pickedAvatarUri = uri
                restoreOriginalAvatar = false
            }
        }

        val previewAvatarModel: Any? = when {
            pickedAvatarUri != null -> pickedAvatarUri
            restoreOriginalAvatar && savedOriginalAvatar != null -> savedOriginalAvatar.getModel()
            else -> currentChat.avatar.getModel()
        }
        val canResetAvatar = pickedAvatarUri != null ||
            (hasSavedCustomAvatar && !restoreOriginalAvatar && savedOriginalAvatar != null)

        val trimmedName = nameInput.trim()
        val hasChanges = trimmedName != currentChat.name.trim() ||
            pickedAvatarUri != null ||
            (restoreOriginalAvatar && savedOriginalAvatar != null)
        val canSave = trimmedName.isNotEmpty() && hasChanges

        fun submit() {
            if (trimmedName.isEmpty()) {
                showEmptyNameError = true
                return
            }
            val targetAvatar = if (restoreOriginalAvatar && savedOriginalAvatar != null) {
                savedOriginalAvatar
            } else {
                currentChat.avatar
            }
            keyboardController?.hide()
            onConfirm(trimmedName, targetAvatar, pickedAvatarUri)
        }

        val currentProgress = backProgress.value
        val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
        val scrimAlpha = lerp(0.48f, 0.14f, currentProgress)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .animateEnterExit(
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(150)),
                    )
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            keyboardController?.hide()
                            onDismiss()
                        },
                    ),
            )
            Surface(
                modifier = Modifier
                    .animateEnterExit(
                        enter = fadeIn(tween(180)) + scaleIn(
                            initialScale = 0.94f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ),
                        exit = fadeOut(tween(150)) + scaleOut(
                            targetScale = 0.94f,
                            animationSpec = tween(150),
                        ),
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .widthIn(min = 280.dp, max = 380.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val scale = lerp(1f, PredictiveBackDefaults.DialogMinScale, currentProgress)
                        scaleX = scale
                        scaleY = scale
                        translationX = direction * PredictiveBackDefaults.DialogMaxShift.toPx() * currentProgress
                        alpha = lerp(1f, PredictiveBackDefaults.DialogMinAlpha, currentProgress)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(28.dp),
                color = containerColor,
                tonalElevation = AlertDialogDefaults.TonalElevation,
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Compact header row (matching AccountStatusPanel style)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.msg_edit_chat_info),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                keyboardController?.hide()
                                onDismiss()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.msg_close),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Hero Avatar with Edit badge (matching AccountStatusPanel)
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                avatarPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        CommonAvatar(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(avatarShape),
                            model = CommonAvatarModel(
                                model = previewAvatarModel,
                                name = trimmedName.ifBlank { currentChat.name },
                            ),
                            backgroundColor = MaterialTheme.colorScheme.primary,
                            textColor = MaterialTheme.colorScheme.onPrimary,
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .zIndex(2f)
                                .size(26.dp)
                                .border(2.dp, containerColor, CircleShape),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    modifier = Modifier.size(14.dp),
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.msg_change_avatar),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = canResetAvatar) {
                        TextButton(
                            onClick = {
                                if (pickedAvatarUri != null && !hasSavedCustomAvatar) {
                                    pickedAvatarUri = null
                                } else {
                                    pickedAvatarUri = null
                                    restoreOriginalAvatar = true
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.msg_reset_avatar),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(if (canResetAvatar) 8.dp else 16.dp))

                    // Chat name input
                    OutlinedTextField(
                        modifier = Modifier.fillMaxWidth(),
                        value = nameInput,
                        onValueChange = {
                            nameInput = it
                            if (showEmptyNameError && it.isNotBlank()) {
                                showEmptyNameError = false
                            }
                        },
                        label = { Text(stringResource(R.string.msg_edit_chat_name_label)) },
                        placeholder = { Text(stringResource(R.string.msg_edit_chat_name_hint)) },
                        singleLine = true,
                        isError = showEmptyNameError,
                        supportingText = if (showEmptyNameError) {
                            { Text(stringResource(R.string.msg_edit_chat_name_empty_error)) }
                        } else {
                            null
                        },
                        shape = RoundedCornerShape(16.dp),
                        trailingIcon = if (nameInput.isNotEmpty()) {
                            {
                                IconButton(onClick = { nameInput = "" }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Clear,
                                        contentDescription = "clear",
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { if (canSave) submit() },
                        ),
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Compact action row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = {
                                keyboardController?.hide()
                                onDismiss()
                            },
                        ) {
                            Text(text = stringResource(R.string.cancel))
                        }
                        Button(
                            enabled = canSave,
                            shape = CircleShape,
                            onClick = { submit() },
                        ) {
                            Text(text = stringResource(R.string.save))
                        }
                    }
                }
            }
        }
    }
    }
}
