package com.ojhdtapp.parabox.ui.message.chat.contents_layout

import androidx.compose.ui.res.stringResource

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Reply
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.common.rememberExpressiveImageErrorPainter
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel
import com.ojhdtapp.parabox.ui.message.chat.ImagePreviewerState
import com.ojhdtapp.parabox.ui.message.chat.TransformImageView
import kotlinx.coroutines.launch

@Composable
fun ImageSendingLayout(
    modifier: Modifier = Modifier,
    model: Any?,
    previewIndex: Int,
    elementId: Long = 0L,
    previewerState: ImagePreviewerState? = null,
    onClick: () -> Unit,
    onEdit: () -> Unit = {},
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val isVideo = remember(model) {
        val uri = model as? Uri
        uri != null && runCatching { context.contentResolver.getType(uri) }.getOrNull()?.startsWith("video/") == true
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        onClick = onClick
    ) {
        Box(modifier = Modifier.size(80.dp)) {
            val errorPainter = rememberExpressiveImageErrorPainter(compact = true)
            val painter = rememberAsyncImagePainter(
                model = ImageRequest.Builder(context)
                    .data(model)
                    .size(Size.ORIGINAL)
                    .crossfade(true)
                    .build(),
                error = errorPainter,
                fallback = errorPainter,
                contentScale = ContentScale.Crop
            )
            if (!isVideo && previewerState != null && elementId != 0L) {
                TransformImageView(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(elementId, onClick) {
                            detectTapGestures {
                                coroutineScope.launch {
                                    onClick()
                                }
                            }
                        },
                    key = elementId,
                    painter = painter,
                    previewerState = previewerState,
                )
            } else {
                Image(
                    painter = painter,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(model, onClick) {
                            detectTapGestures {
                                coroutineScope.launch {
                                    onClick()
                                }
                            }
                        },
                    contentDescription = if (isVideo) "video" else "image",
                    contentScale = ContentScale.Crop
                )
            }
            if (isVideo) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = "video",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (!isVideo) {
                FilledTonalIconButton(
                    modifier = Modifier
                        .size(30.dp)
                        .padding(3.dp)
                        .align(Alignment.BottomStart),
                    onClick = onEdit,
                ) {
                    Icon(
                        modifier = Modifier.size(14.dp),
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "edit",
                    )
                }
            }
            FilledIconButton(
                modifier = Modifier
                    .size(30.dp)
                    .padding(3.dp)
                    .align(Alignment.TopEnd),
                onClick = onCancel,
            ) {
                Icon(
                    modifier = Modifier.size(14.dp),
                    imageVector = Icons.Outlined.Clear,
                    contentDescription = "delete"
                )
            }
        }
    }
}

@Composable
fun QuoteReplySendingLayout(
    modifier: Modifier = Modifier,
    model: ChatPageUiModel.MessageWithSender?,
    onClick: () -> Unit,
    onCancel: () -> Unit
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.primaryContainer,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(modifier = Modifier.padding(horizontal = 12.dp), imageVector = Icons.AutoMirrored.Outlined.Reply, contentDescription = "quote reply", tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                val replyLabel = stringResource(R.string.reply)
                Text(
                    text = buildAnnotatedString {
                        append(replyLabel)
                        append(" ")
                        withStyle(
                            style = SpanStyle(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            append(model?.sender?.name?:"")
                        }
                    },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = model?.message?.contentString ?: "",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            IconButton(onClick = onCancel) {
                Icon(imageVector = Icons.Outlined.Clear, contentDescription = "cancel")
            }
        }
    }
}