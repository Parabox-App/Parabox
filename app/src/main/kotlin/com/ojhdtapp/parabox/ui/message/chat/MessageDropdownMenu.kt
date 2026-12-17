package com.ojhdtapp.parabox.ui.message.chat

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Forward
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.domain.service.translation.MessageTextPreprocessor
import com.ojhdtapp.parabox.domain.service.translation.MessageTranslationUiState
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAnnotatedText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import me.saket.cascade.CascadeDropdownMenu

@Composable
fun MessageDropdownMenu(
    modifier: Modifier = Modifier,
    message: Message,
    isVerified: Boolean = message.verified,
    isFavorited: Boolean = false,
    isMenuVisible: Boolean,
    readOnly: Boolean = false,
    enableTranslation: Boolean = false,
    detectedSourceLang: String? = null,
    targetLang: String = "en",
    ignoredLangs: Set<String> = emptySet(),
    translationState: MessageTranslationUiState = MessageTranslationUiState.None,
    onEvent: (event: MessagePageEvent) -> Unit,
    onReply: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    CascadeDropdownMenu(
        expanded = isMenuVisible,
        onDismissRequest = onDismiss,
        offset = DpOffset(0.dp, 0.dp),
        properties = PopupProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            focusable = true
        ),
        shape = MaterialTheme.shapes.medium,
    ) {
        if (!readOnly && message.sentByMe && !isVerified) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(text = stringResource(R.string.refresh)) },
                onClick = {
                    onEvent(MessagePageEvent.RetrySendMessage(message))
                    onDismiss()
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = null
                    )
                })
        }
        if (!readOnly) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(text = stringResource(R.string.reply)) },
                onClick = {
                    onReply()
                    onDismiss()
                },
                leadingIcon = {
                    Icon(
                        Icons.AutoMirrored.Outlined.Reply,
                        contentDescription = null
                    )
                })
        }
        androidx.compose.material3.DropdownMenuItem(
            text = { Text(text = stringResource(R.string.forward)) },
            onClick = {
                onEvent(MessagePageEvent.StartForwardMessages(listOf(message), askModeIfMultiple = false))
                onDismiss()
            },
            leadingIcon = {
                Icon(
                    Icons.AutoMirrored.Outlined.Forward,
                    contentDescription = null
                )
            })
        androidx.compose.material3.DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(
                        if (isFavorited) R.string.favorite_action_unsave else R.string.favorite_action_save
                    )
                )
            },
            onClick = {
                onEvent(MessagePageEvent.ToggleFavoriteMessage(message))
                onDismiss()
            },
            leadingIcon = {
                Icon(
                    if (isFavorited) Icons.Outlined.BookmarkRemove else Icons.Outlined.BookmarkAdd,
                    contentDescription = null
                )
            })
        if (!readOnly) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(text = stringResource(R.string.multiple_select)) },
                onClick = {
                    onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(message))
                    onDismiss()
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Checklist,
                        contentDescription = null
                    )
                })
        }
        val messageImages = message.contents.filterIsInstance<ParaboxImage>()
        val messageVideos = message.contents.filterIsInstance<com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo>()
        val messageFiles = message.contents.filterIsInstance<com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile>()
        val copyableText = com.ojhdtapp.parabox.core.util.MessageClipboardHelper.extractCopyableText(message.contents)
        val hasTextContent = copyableText.isNotBlank()
        if (messageImages.isNotEmpty()) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(text = stringResource(R.string.add_meme)) },
                onClick = {
                    onEvent(MessagePageEvent.AddImagesToMeme(messageImages))
                    onDismiss()
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.FavoriteBorder,
                        contentDescription = null
                    )
                })
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(text = stringResource(R.string.save_to_local)) },
                onClick = {
                    onEvent(MessagePageEvent.SaveImagesToLocal(messageImages))
                    onDismiss()
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.FileDownload,
                        contentDescription = null
                    )
                })
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(text = stringResource(R.string.msg_copy_image)) },
                onClick = {
                    onEvent(MessagePageEvent.CopyImageToClipboard(messageImages.first()))
                    onDismiss()
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.ContentCopy,
                        contentDescription = null
                    )
                })
        }
        if (messageVideos.isNotEmpty()) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(text = stringResource(R.string.msg_download_video)) },
                onClick = {
                    messageVideos.forEach { vid ->
                        onEvent(MessagePageEvent.DownloadVideo(vid, message.messageId))
                    }
                    onDismiss()
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.FileDownload,
                        contentDescription = null
                    )
                })
        }
        if (messageFiles.isNotEmpty()) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(text = stringResource(R.string.msg_download_file)) },
                onClick = {
                    messageFiles.forEach { file ->
                        onEvent(MessagePageEvent.DownloadFile(file, message.messageId))
                    }
                    onDismiss()
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.FileDownload,
                        contentDescription = null
                    )
                })
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(text = stringResource(R.string.msg_upload_to_gdrive)) },
                onClick = {
                    messageFiles.forEach { file ->
                        onEvent(MessagePageEvent.UploadFileToGoogleDrive(file, message.messageId))
                    }
                    onDismiss()
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.CloudUpload,
                        contentDescription = null
                    )
                })
        }
        if (!readOnly) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(text = stringResource(R.string.try_to_recall)) },
                onClick = {
                    onDismiss()
                },
                leadingIcon = {
                    Icon(
                        Icons.AutoMirrored.Outlined.Undo,
                        contentDescription = null
                    )
                })
        }
        if (hasTextContent) {
            val isForeign = enableTranslation && MessageTextPreprocessor.isForeignLanguage(
                detectedLang = detectedSourceLang,
                targetLang = targetLang,
                ignoredLangs = ignoredLangs,
            )
            val existingTranslatedText = when (translationState) {
                is MessageTranslationUiState.Success -> translationState.translatedText
                is MessageTranslationUiState.Collapsed -> translationState.translatedText
                else -> null
            }
            if (isForeign || existingTranslatedText != null) {
                if (existingTranslatedText != null) {
                    val isCurrentlyVisible = translationState is MessageTranslationUiState.Success
                    androidx.compose.material3.DropdownMenuItem(
                        text = {
                            Text(
                                text = if (isCurrentlyVisible) {
                                    stringResource(R.string.msg_translation_hide)
                                } else {
                                    stringResource(R.string.msg_translation_show)
                                }
                            )
                        },
                        onClick = {
                            onEvent(MessagePageEvent.ToggleTranslationVisibility(message.messageId))
                            onDismiss()
                        },
                        leadingIcon = {
                            Icon(
                                if (isCurrentlyVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = null,
                            )
                        },
                    )
                } else {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(text = stringResource(R.string.msg_translate)) },
                        onClick = {
                            onEvent(MessagePageEvent.TranslateMessage(message = message))
                            onDismiss()
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.Translate,
                                contentDescription = null,
                            )
                        },
                    )
                }
            }
            androidx.compose.material3.DropdownMenuItem(
                text = {
                    Text(
                        text = if (messageImages.isNotEmpty()) stringResource(R.string.msg_copy_text) else stringResource(R.string.copy_to_clipboard)
                    )
                },
                onClick = {
                    onEvent(MessagePageEvent.CopyTextToClipboard(copyableText))
                    onDismiss()
                },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.ContentCopy,
                        contentDescription = null
                    )
                })
        }
    }
}