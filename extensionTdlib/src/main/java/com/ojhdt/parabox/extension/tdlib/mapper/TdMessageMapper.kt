package com.ojhdt.parabox.extension.tdlib.mapper

import android.content.Context
import androidx.annotation.StringRes
import com.ojhdt.parabox.extension.tdlib.R
import com.ojhdt.parabox.extension.tdlib.core.TdClientApi
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
import com.ojhdtapp.paraboxdevelopmentkit.model.SendMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.chat.ParaboxChat
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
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
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxUnsupported
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.drinkless.tdlib.TdApi
import java.io.File

data class OutboundTdPayload(
    val contents: List<TdApi.InputMessageContent>,
    val replyToMessageId: Long? = null,
    val stagedFiles: List<File> = emptyList(),
    val failedMediaCount: Int = 0,
    val errorReason: String? = null,
) {
    val canSendAsAlbum: Boolean
        get() = contents.size in 2..10 && contents.all {
            it is TdApi.InputMessagePhoto || it is TdApi.InputMessageVideo
        }
}

object TdMessageMapper {

    private fun str(context: Context?, @StringRes resId: Int, fallback: String, vararg args: Any): String {
        return context?.getString(resId, *args)
            ?: if (args.isEmpty()) fallback else String.format(fallback, *args)
    }

    fun formatMessageUuid(chatId: Long, messageId: Long): String = "$chatId:$messageId"

    fun parseMessageUuid(uuid: String): Pair<Long, Long>? {
        val parts = uuid.split(":")
        if (parts.size != 2) return null
        val chatId = parts[0].toLongOrNull() ?: return null
        val msgId = parts[1].toLongOrNull() ?: return null
        return chatId to msgId
    }

    fun formatUserDisplayName(user: TdApi.User): String {
        val full = buildString {
            append(user.firstName.orEmpty().trim())
            val last = user.lastName.orEmpty().trim()
            if (last.isNotEmpty()) {
                if (isNotEmpty()) append(' ')
                append(last)
            }
        }
        return full.ifBlank { user.phoneNumber?.ifBlank { null } ?: "User ${user.id}" }
    }

    fun mapChatType(type: TdApi.ChatType?): Int = when (type) {
        is TdApi.ChatTypePrivate, is TdApi.ChatTypeSecret -> ParaboxChat.TYPE_PRIVATE
        is TdApi.ChatTypeBasicGroup, is TdApi.ChatTypeSupergroup -> ParaboxChat.TYPE_GROUP
        else -> ParaboxChat.TYPE_OTHER
    }

    fun mapContentToQuotePreviewElements(
        content: TdApi.MessageContent?,
        messageDateSeconds: Int = 0,
        context: Context? = null,
    ): List<ParaboxMessageElement> {
        if (content == null) return emptyList()
        val elements = mutableListOf<ParaboxMessageElement>()
        when (content) {
            is TdApi.MessageText -> {
                val text = content.text?.text.orEmpty()
                if (text.isNotEmpty()) {
                    elements.add(ParaboxPlainText(text))
                }
            }

            is TdApi.MessagePhoto -> {
                val bestSize = content.photo?.sizes?.maxByOrNull { it.width * it.height }
                elements.add(
                    ParaboxImage(
                        width = bestSize?.width ?: 0,
                        height = bestSize?.height ?: 0,
                        fileName = bestSize?.photo?.id?.let { "tg_photo_$it.jpg" },
                        resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo,
                    )
                )
                val caption = content.caption?.text.orEmpty()
                if (caption.isNotBlank()) {
                    elements.add(ParaboxPlainText(caption))
                }
            }

            is TdApi.MessageVoiceNote -> {
                val voice = content.voiceNote
                elements.add(
                    ParaboxAudio(
                        length = (voice?.duration ?: 0).toLong(),
                        fileName = voice?.voice?.id?.let { "tg_voice_$it.ogg" },
                        fileSize = voice?.voice?.expectedSize ?: 0L,
                        resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo,
                    )
                )
                val caption = content.caption?.text.orEmpty()
                if (caption.isNotBlank()) elements.add(ParaboxPlainText(caption))
            }

            is TdApi.MessageAudio -> {
                val audio = content.audio
                elements.add(
                    ParaboxAudio(
                        length = (audio?.duration ?: 0).toLong(),
                        fileName = audio?.fileName?.ifBlank { null },
                        fileSize = audio?.audio?.expectedSize ?: 0L,
                        resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo,
                    )
                )
                val caption = content.caption?.text.orEmpty()
                if (caption.isNotBlank()) elements.add(ParaboxPlainText(caption))
            }

            is TdApi.MessageVideo -> {
                val video = content.video
                elements.add(
                    ParaboxVideo(
                        length = (video?.duration ?: 0).toLong(),
                        fileName = video?.fileName?.ifBlank { null },
                        fileSize = video?.video?.expectedSize ?: 0L,
                        resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo,
                    )
                )
                val caption = content.caption?.text.orEmpty()
                if (caption.isNotBlank()) elements.add(ParaboxPlainText(caption))
            }

            is TdApi.MessageVideoNote -> {
                val note = content.videoNote
                elements.add(
                    ParaboxVideo(
                        length = (note?.duration ?: 0).toLong(),
                        fileName = note?.video?.id?.let { "tg_videonote_$it.mp4" },
                        fileSize = note?.video?.expectedSize ?: 0L,
                        resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo,
                    )
                )
            }

            is TdApi.MessageDocument -> {
                val doc = content.document
                val fileName = doc?.fileName?.ifBlank { "document" } ?: "document"
                val ext = fileName.substringAfterLast('.', "")
                elements.add(
                    ParaboxFile(
                        name = fileName,
                        extension = ext,
                        size = doc?.document?.expectedSize ?: 0L,
                        lastModifiedTime = messageDateSeconds.takeIf { it > 0 }?.toLong()?.times(1000L) ?: 0L,
                        resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo,
                    )
                )
                val caption = content.caption?.text.orEmpty()
                if (caption.isNotBlank()) elements.add(ParaboxPlainText(caption))
            }

            is TdApi.MessageLocation -> {
                val loc = content.location
                if (loc != null) {
                    elements.add(
                        ParaboxLocation(
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            name = null,
                            description = null,
                        )
                    )
                } else {
                    elements.add(ParaboxUnsupported)
                }
            }

            is TdApi.MessageVenue -> {
                val venue = content.venue
                val loc = venue?.location
                if (loc != null) {
                    elements.add(
                        ParaboxLocation(
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            name = venue.title?.takeIf { it.isNotBlank() },
                            description = venue.address?.takeIf { it.isNotBlank() },
                        )
                    )
                } else {
                    elements.add(ParaboxUnsupported)
                }
            }

            is TdApi.MessageSticker -> {
                val emoji = content.sticker?.emoji.orEmpty()
                val text = if (emoji.isNotEmpty()) {
                    str(context, R.string.tdlib_placeholder_sticker_emoji, "[贴纸 %1\$s]", emoji)
                } else {
                    str(context, R.string.tdlib_placeholder_sticker, "[贴纸]")
                }
                elements.add(ParaboxPlainText(text))
            }

            is TdApi.MessageAnimation -> {
                val caption = content.caption?.text.orEmpty()
                val label = if (caption.isNotBlank()) {
                    str(context, R.string.tdlib_placeholder_animation_caption, "[动图] %1\$s", caption)
                } else {
                    str(context, R.string.tdlib_placeholder_animation, "[动图]")
                }
                elements.add(ParaboxPlainText(label))
            }

            else -> {
                elements.add(ParaboxUnsupported)
            }
        }
        return elements
    }

    suspend fun mapMessageContentToElements(
        message: TdApi.Message,
        client: TdClientApi,
        mediaBridge: TdMediaBridge,
        hostPackageName: String,
        autoDownloadMedia: Boolean,
        maxDownloadBytes: Long,
        resolvedQuoteReply: ParaboxQuoteReply? = null,
        sessionId: String = "",
        context: Context? = null,
    ): List<ParaboxMessageElement> {
        val elements = mutableListOf<ParaboxMessageElement>()

        // Preserve quote-reply metadata if present
        if (resolvedQuoteReply != null) {
            elements.add(resolvedQuoteReply)
        } else {
            val reply = message.replyTo
            if (reply is TdApi.MessageReplyToMessage) {
                val quoteText = reply.quote?.text?.text?.takeIf { it.isNotBlank() }
                val quoteMessages = if (quoteText != null) {
                    listOf(ParaboxPlainText(quoteText))
                } else {
                    mapContentToQuotePreviewElements(reply.content, reply.originSendDate, context)
                }
                val quoteId = if (reply.chatId != 0L && reply.messageId != 0L) {
                    formatMessageUuid(reply.chatId, reply.messageId)
                } else {
                    null
                }
                elements.add(
                    ParaboxQuoteReply(
                        sender = null,
                        timestamp = reply.originSendDate.takeIf { it > 0 }?.toLong()?.times(1000L),
                        id = quoteId,
                        messages = quoteMessages,
                    )
                )
            }
        }

        when (val content = message.content) {
            is TdApi.MessageText -> {
                val text = content.text?.text.orEmpty()
                if (text.isNotEmpty()) {
                    elements.add(ParaboxPlainText(text))
                }
            }

            is TdApi.MessagePhoto -> {
                val bestSize = content.photo?.sizes?.maxByOrNull { it.width * it.height }
                val resInfo = resolveLazyOrFallback(
                    sessionId = sessionId,
                    tdFile = bestSize?.photo,
                    client = client,
                    mediaBridge = mediaBridge,
                    hostPackageName = hostPackageName,
                    autoDownloadMedia = autoDownloadMedia,
                    maxDownloadBytes = maxDownloadBytes,
                )
                elements.add(
                    ParaboxImage(
                        width = bestSize?.width ?: 0,
                        height = bestSize?.height ?: 0,
                        fileName = bestSize?.photo?.id?.let { "tg_photo_$it.jpg" },
                        resourceInfo = resInfo,
                    )
                )
                val caption = content.caption?.text.orEmpty()
                if (caption.isNotBlank()) {
                    elements.add(ParaboxPlainText(caption))
                }
            }

            is TdApi.MessageVoiceNote -> {
                val voice = content.voiceNote
                val resInfo = resolveLazyOrFallback(
                    sessionId = sessionId,
                    tdFile = voice?.voice,
                    client = client,
                    mediaBridge = mediaBridge,
                    hostPackageName = hostPackageName,
                    autoDownloadMedia = autoDownloadMedia,
                    maxDownloadBytes = maxDownloadBytes,
                )
                elements.add(
                    ParaboxAudio(
                        length = (voice?.duration ?: 0).toLong().coerceAtLeast(0L),
                        fileName = voice?.voice?.id?.let { "tg_voice_$it.ogg" },
                        fileSize = voice?.voice?.expectedSize ?: 0L,
                        resourceInfo = resInfo,
                    )
                )
                val caption = content.caption?.text.orEmpty()
                if (caption.isNotBlank()) elements.add(ParaboxPlainText(caption))
            }

            is TdApi.MessageAudio -> {
                val audio = content.audio
                val resInfo = resolveLazyOrFallback(
                    sessionId = sessionId,
                    tdFile = audio?.audio,
                    client = client,
                    mediaBridge = mediaBridge,
                    hostPackageName = hostPackageName,
                    autoDownloadMedia = autoDownloadMedia,
                    maxDownloadBytes = maxDownloadBytes,
                )
                val ext = when (audio?.mimeType?.lowercase()) {
                    "audio/ogg", "audio/opus" -> "ogg"
                    "audio/mp4", "audio/m4a", "audio/aac", "audio/x-m4a" -> "m4a"
                    "audio/wav", "audio/x-wav" -> "wav"
                    "audio/flac" -> "flac"
                    else -> "mp3"
                }
                val fallbackName = audio?.audio?.id?.takeIf { it != 0 }?.let { "tg_audio_$it.$ext" }
                elements.add(
                    ParaboxAudio(
                        length = (audio?.duration ?: 0).toLong().coerceAtLeast(0L),
                        fileName = audio?.fileName?.ifBlank { null } ?: fallbackName,
                        fileSize = audio?.audio?.expectedSize ?: 0L,
                        resourceInfo = resInfo,
                    )
                )
                val caption = content.caption?.text.orEmpty()
                if (caption.isNotBlank()) elements.add(ParaboxPlainText(caption))
            }

            is TdApi.MessageVideo -> {
                val video = content.video
                val resInfo = resolveLazyOrFallback(
                    sessionId = sessionId,
                    tdFile = video?.video,
                    client = client,
                    mediaBridge = mediaBridge,
                    hostPackageName = hostPackageName,
                    autoDownloadMedia = autoDownloadMedia,
                    maxDownloadBytes = maxDownloadBytes,
                )
                val thumbRes = video?.thumbnail?.file?.let { thumbFile ->
                    resolveLazyOrFallback(
                        sessionId = sessionId,
                        tdFile = thumbFile,
                        client = client,
                        mediaBridge = mediaBridge,
                        hostPackageName = hostPackageName,
                        autoDownloadMedia = autoDownloadMedia,
                        maxDownloadBytes = maxDownloadBytes,
                    )
                }?.takeUnless { it is ParaboxResourceInfo.ParaboxEmptyInfo }
                elements.add(
                    ParaboxVideo(
                        length = (video?.duration ?: 0).toLong() * 1000L,
                        fileName = video?.fileName?.ifBlank { null },
                        fileSize = video?.video?.expectedSize ?: 0L,
                        resourceInfo = resInfo,
                        width = video?.width ?: 0,
                        height = video?.height ?: 0,
                        thumbnailResourceInfo = thumbRes,
                        mimeType = video?.mimeType?.ifBlank { null },
                    )
                )
                val caption = content.caption?.text.orEmpty()
                if (caption.isNotBlank()) elements.add(ParaboxPlainText(caption))
            }

            is TdApi.MessageVideoNote -> {
                val note = content.videoNote
                val resInfo = resolveLazyOrFallback(
                    sessionId = sessionId,
                    tdFile = note?.video,
                    client = client,
                    mediaBridge = mediaBridge,
                    hostPackageName = hostPackageName,
                    autoDownloadMedia = autoDownloadMedia,
                    maxDownloadBytes = maxDownloadBytes,
                )
                val thumbRes = note?.thumbnail?.file?.let { thumbFile ->
                    resolveLazyOrFallback(
                        sessionId = sessionId,
                        tdFile = thumbFile,
                        client = client,
                        mediaBridge = mediaBridge,
                        hostPackageName = hostPackageName,
                        autoDownloadMedia = autoDownloadMedia,
                        maxDownloadBytes = maxDownloadBytes,
                    )
                }?.takeUnless { it is ParaboxResourceInfo.ParaboxEmptyInfo }
                val noteSize = note?.length ?: 0
                elements.add(
                    ParaboxVideo(
                        length = (note?.duration ?: 0).toLong() * 1000L,
                        fileName = note?.video?.id?.let { "tg_videonote_$it.mp4" },
                        fileSize = note?.video?.expectedSize ?: 0L,
                        resourceInfo = resInfo,
                        width = noteSize,
                        height = noteSize,
                        thumbnailResourceInfo = thumbRes,
                        mimeType = "video/mp4",
                    )
                )
            }

            is TdApi.MessageDocument -> {
                val doc = content.document
                val fileName = doc?.fileName?.ifBlank { "document" } ?: "document"
                val ext = fileName.substringAfterLast('.', "")
                val resInfo = resolveLazyOrFallback(
                    sessionId = sessionId,
                    tdFile = doc?.document,
                    client = client,
                    mediaBridge = mediaBridge,
                    hostPackageName = hostPackageName,
                    autoDownloadMedia = autoDownloadMedia,
                    maxDownloadBytes = maxDownloadBytes,
                )
                elements.add(
                    ParaboxFile(
                        name = fileName,
                        extension = ext,
                        size = doc?.document?.expectedSize ?: 0L,
                        lastModifiedTime = message.date.toLong() * 1000L,
                        resourceInfo = resInfo,
                    )
                )
                val caption = content.caption?.text.orEmpty()
                if (caption.isNotBlank()) elements.add(ParaboxPlainText(caption))
            }

            is TdApi.MessageLocation -> {
                val loc = content.location
                if (loc != null) {
                    elements.add(
                        ParaboxLocation(
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            name = null,
                            description = null,
                        )
                    )
                } else {
                    elements.add(ParaboxUnsupported)
                }
            }

            is TdApi.MessageVenue -> {
                val venue = content.venue
                val loc = venue?.location
                if (loc != null) {
                    elements.add(
                        ParaboxLocation(
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            name = venue.title?.takeIf { it.isNotBlank() },
                            description = venue.address?.takeIf { it.isNotBlank() },
                        )
                    )
                } else {
                    elements.add(ParaboxUnsupported)
                }
            }

            is TdApi.MessageSticker -> {
                val sticker = content.sticker
                val (targetFile, ext) = when (sticker?.format) {
                    is TdApi.StickerFormatTgs -> (sticker.sticker ?: sticker.thumbnail?.file) to
                        if (sticker.sticker != null) "tgs" else "webp"
                    is TdApi.StickerFormatWebm -> (sticker.sticker ?: sticker.thumbnail?.file) to
                        if (sticker.sticker != null) "webm" else "webp"
                    else -> (sticker?.sticker ?: sticker?.thumbnail?.file) to "webp"
                }
                val resInfo = resolveLazyOrFallback(
                    sessionId = sessionId,
                    tdFile = targetFile,
                    client = client,
                    mediaBridge = mediaBridge,
                    hostPackageName = hostPackageName,
                    autoDownloadMedia = autoDownloadMedia,
                    maxDownloadBytes = maxDownloadBytes,
                )
                if (resInfo !is ParaboxResourceInfo.ParaboxEmptyInfo) {
                    elements.add(
                        ParaboxImage(
                            width = sticker?.width ?: 128,
                            height = sticker?.height ?: 128,
                            fileName = targetFile?.id?.let { "tg_sticker_$it.$ext" } ?: "tg_sticker.$ext",
                            resourceInfo = resInfo,
                        )
                    )
                } else {
                    val emoji = sticker?.emoji.orEmpty()
                    val text = if (emoji.isNotEmpty()) {
                        str(context, R.string.tdlib_placeholder_sticker_emoji, "[贴纸 %1\$s]", emoji)
                    } else {
                        str(context, R.string.tdlib_placeholder_sticker, "[贴纸]")
                    }
                    elements.add(ParaboxPlainText(text))
                }
            }

            is TdApi.MessageAnimation -> {
                val anim = content.animation
                val mime = anim?.mimeType.orEmpty().lowercase()
                val rawName = anim?.fileName?.ifBlank { null }
                val targetFile = anim?.animation ?: anim?.thumbnail?.file
                val defaultExt = when {
                    mime == "image/gif" -> "gif"
                    mime == "image/webp" -> "webp"
                    mime == "video/webm" -> "webm"
                    anim?.animation != null -> "mp4"
                    else -> "jpg"
                }
                val resolvedFileName = when {
                    rawName != null && rawName.contains('.') -> rawName
                    targetFile?.id != null -> "tg_anim_${targetFile.id}.$defaultExt"
                    else -> "tg_anim.$defaultExt"
                }
                val resInfo = resolveLazyOrFallback(
                    sessionId = sessionId,
                    tdFile = targetFile,
                    client = client,
                    mediaBridge = mediaBridge,
                    hostPackageName = hostPackageName,
                    autoDownloadMedia = autoDownloadMedia,
                    maxDownloadBytes = maxDownloadBytes,
                )
                val caption = content.caption?.text.orEmpty()
                if (resInfo !is ParaboxResourceInfo.ParaboxEmptyInfo) {
                    elements.add(
                        ParaboxImage(
                            width = anim?.width ?: 0,
                            height = anim?.height ?: 0,
                            fileName = resolvedFileName,
                            resourceInfo = resInfo,
                        )
                    )
                    if (caption.isNotBlank()) elements.add(ParaboxPlainText(caption))
                } else {
                    val label = if (caption.isNotBlank()) {
                        str(context, R.string.tdlib_placeholder_animation_caption, "[动图] %1\$s", caption)
                    } else {
                        str(context, R.string.tdlib_placeholder_animation, "[动图]")
                    }
                    elements.add(ParaboxPlainText(label))
                }
            }

            else -> {
                elements.add(ParaboxUnsupported)
            }
        }

        if (elements.isEmpty()) {
            elements.add(ParaboxUnsupported)
        }
        return elements
    }

    private const val MAX_TELEGRAM_PHOTO_BYTES = 10L * 1024L * 1024L
    private val VOICE_NOTE_EXTENSIONS = setOf("ogg", "oga", "opus", "m4a", "mp3", "aac")

    suspend fun mapSendMessageToOutbound(
        sendMessage: SendMessage,
        accountId: String,
        mediaBridge: TdMediaBridge,
        context: Context? = null,
    ): OutboundTdPayload {
        val textBuilder = StringBuilder()
        val textEntities = mutableListOf<TdApi.TextEntity>()
        val mediaContents = mutableListOf<TdApi.InputMessageContent>()
        val stagedFiles = mutableListOf<File>()
        var replyToMessageId: Long? = null
        var failedMediaCount = 0

        fun appendPlainSegment(segment: String) {
            if (segment.isEmpty()) return
            if (textBuilder.isNotEmpty() && !textBuilder.endsWith('\n') && !textBuilder.endsWith(' ')) {
                textBuilder.append(' ')
            }
            textBuilder.append(segment)
        }

        fun appendTextElement(textElement: ParaboxText) {
            when (textElement) {
                is ParaboxPlainText -> {
                    if (textElement.text.isNotEmpty()) {
                        textBuilder.append(textElement.text)
                    }
                }
                is ParaboxAt -> {
                    val label = "@${textElement.target.basicInfo.name?.ifBlank { null } ?: textElement.target.uid}"
                    if (textBuilder.isNotEmpty() && !textBuilder.endsWith(' ') && !textBuilder.endsWith('\n')) {
                        textBuilder.append(' ')
                    }
                    val offset = textBuilder.length
                    textBuilder.append(label)
                    val userId = textElement.target.uid.toLongOrNull()
                    if (userId != null && userId > 0L) {
                        textEntities.add(
                            TdApi.TextEntity(
                                offset,
                                label.length,
                                TdApi.TextEntityTypeMentionName(userId),
                            )
                        )
                    }
                    textBuilder.append(' ')
                }
                is ParaboxAtAll -> {
                    appendPlainSegment("@all")
                }
            }
        }

        for (element in sendMessage.contents) {
            when (element) {
                is ParaboxText -> appendTextElement(element)
                is ParaboxAnnotatedText -> {
                    element.list.forEach { appendTextElement(it) }
                }
                is ParaboxQuoteReply -> {
                    val parsed = element.id?.let { parseMessageUuid(it) }
                    if (parsed != null) {
                        replyToMessageId = parsed.second
                    }
                }
                is ParaboxImage -> {
                    val file = stageResource(accountId, element.resourceInfo, element.fileName, mediaBridge)
                    if (file != null) {
                        stagedFiles.add(file)
                        val meta = if (element.width <= 0 || element.height <= 0) {
                            mediaBridge.probeImageMetadata(file)
                        } else {
                            MediaMetadata(element.width, element.height, 0, file.length())
                        }
                        if (meta.sizeBytes > MAX_TELEGRAM_PHOTO_BYTES) {
                            mediaContents.add(
                                TdApi.InputMessageDocument(
                                    TdApi.InputFileLocal(file.absolutePath),
                                    null,
                                    false,
                                    null,
                                )
                            )
                        } else {
                            mediaContents.add(
                                TdApi.InputMessagePhoto(
                                    TdApi.InputFileLocal(file.absolutePath),
                                    null,
                                    intArrayOf(),
                                    meta.width,
                                    meta.height,
                                    null,
                                    false,
                                    null,
                                    false,
                                )
                            )
                        }
                    } else {
                        failedMediaCount++
                    }
                }
                is ParaboxAudio -> {
                    val file = stageResource(accountId, element.resourceInfo, element.fileName ?: "voice.m4a", mediaBridge)
                    if (file != null) {
                        stagedFiles.add(file)
                        val durationSec = element.length.toInt().takeIf { it > 0 }
                            ?: mediaBridge.probeAudioDurationSeconds(file)
                        val ext = file.extension.lowercase()
                        if (ext.isEmpty() || ext in VOICE_NOTE_EXTENSIONS) {
                            mediaContents.add(
                                TdApi.InputMessageVoiceNote(
                                    TdApi.InputFileLocal(file.absolutePath),
                                    durationSec,
                                    byteArrayOf(),
                                    null,
                                    null,
                                )
                            )
                        } else {
                            mediaContents.add(
                                TdApi.InputMessageAudio(
                                    TdApi.InputFileLocal(file.absolutePath),
                                    null,
                                    durationSec,
                                    file.nameWithoutExtension,
                                    "",
                                    null,
                                )
                            )
                        }
                    } else {
                        failedMediaCount++
                    }
                }
                is ParaboxVideo -> {
                    val file = stageResource(accountId, element.resourceInfo, element.fileName ?: "video.mp4", mediaBridge)
                    if (file != null) {
                        stagedFiles.add(file)
                        val meta = mediaBridge.probeVideoMetadata(file)
                        meta.thumbnailFile?.let { stagedFiles.add(it) }
                        val durationSec = if (element.length > 0L) {
                            ((element.length + 500L) / 1000L).toInt().coerceAtLeast(1)
                        } else {
                            meta.durationSeconds
                        }
                        val width = element.width.takeIf { it > 0 } ?: meta.width
                        val height = element.height.takeIf { it > 0 } ?: meta.height
                        val inputThumbnail = meta.thumbnailFile?.let { thumb ->
                            TdApi.InputThumbnail(
                                TdApi.InputFileLocal(thumb.absolutePath),
                                meta.thumbnailWidth,
                                meta.thumbnailHeight,
                            )
                        }
                        mediaContents.add(
                            TdApi.InputMessageVideo(
                                TdApi.InputFileLocal(file.absolutePath),
                                inputThumbnail,
                                intArrayOf(),
                                durationSec,
                                width,
                                height,
                                true,
                                null,
                                false,
                                null,
                                false,
                            )
                        )
                    } else {
                        failedMediaCount++
                    }
                }
                is ParaboxFile -> {
                    val file = stageResource(accountId, element.resourceInfo, element.name, mediaBridge)
                    if (file != null) {
                        stagedFiles.add(file)
                        mediaContents.add(
                            TdApi.InputMessageDocument(
                                TdApi.InputFileLocal(file.absolutePath),
                                null,
                                false,
                                null,
                            )
                        )
                    } else {
                        failedMediaCount++
                    }
                }
                is ParaboxLocation -> {
                    val venueTitle = element.name?.trim().orEmpty()
                    val venueAddress = element.description?.trim().orEmpty()
                    if (venueTitle.isNotEmpty() || venueAddress.isNotEmpty()) {
                        mediaContents.add(
                            TdApi.InputMessageVenue(
                                TdApi.Venue(
                                    TdApi.Location(element.latitude, element.longitude, 0.0),
                                    venueTitle.ifEmpty { venueAddress },
                                    venueAddress,
                                    "",
                                    "",
                                    "",
                                )
                            )
                        )
                    } else {
                        mediaContents.add(
                            TdApi.InputMessageLocation(
                                TdApi.Location(element.latitude, element.longitude, 0.0),
                                0,
                                0,
                                0,
                            )
                        )
                    }
                }
                is ParaboxForward -> {
                    val formatted = element.formatAsSummaryText()
                    if (formatted.isNotBlank()) appendPlainSegment(formatted)
                }
                else -> {
                    val fallback = element.contentToString()
                    if (fallback.isNotBlank()) appendPlainSegment(fallback)
                }
            }
        }

        val rawText = textBuilder.toString()
        val trimmedStart = rawText.length - rawText.trimStart().length
        val finalText = rawText.trim()
        val adjustedEntities = if (finalText.isNotEmpty() && textEntities.isNotEmpty()) {
            textEntities.mapNotNull { entity ->
                val newOffset = entity.offset - trimmedStart
                if (newOffset >= 0 && newOffset + entity.length <= finalText.length) {
                    TdApi.TextEntity(newOffset, entity.length, entity.type)
                } else {
                    null
                }
            }.toTypedArray()
        } else {
            emptyArray()
        }
        val formattedText = if (finalText.isNotEmpty()) {
            TdApi.FormattedText(finalText, adjustedEntities)
        } else {
            null
        }

        val resultContents = mutableListOf<TdApi.InputMessageContent>()
        val isAlbum = mediaContents.size in 2..10 && mediaContents.all {
            it is TdApi.InputMessagePhoto || it is TdApi.InputMessageVideo
        }
        if (formattedText != null && mediaContents.size == 1 && attachCaption(mediaContents[0], formattedText)) {
            resultContents.add(mediaContents[0])
        } else if (formattedText != null && isAlbum && attachCaption(mediaContents[0], formattedText)) {
            resultContents.addAll(mediaContents)
        } else {
            if (formattedText != null) {
                resultContents.add(
                    TdApi.InputMessageText(
                        formattedText,
                        null,
                        true,
                    )
                )
            }
            resultContents.addAll(mediaContents)
        }

        val errorReason = when {
            resultContents.isEmpty() && failedMediaCount > 0 ->
                str(context, R.string.tdlib_error_media_unreadable, "媒体文件不可读或已被删除")
            resultContents.isEmpty() ->
                str(context, R.string.tdlib_error_message_empty, "消息内容为空")
            else -> null
        }

        return OutboundTdPayload(
            contents = resultContents,
            replyToMessageId = replyToMessageId,
            stagedFiles = stagedFiles,
            failedMediaCount = failedMediaCount,
            errorReason = errorReason,
        )
    }

    private fun attachCaption(content: TdApi.InputMessageContent, caption: TdApi.FormattedText): Boolean {
        return when (content) {
            is TdApi.InputMessagePhoto -> {
                content.caption = caption
                true
            }
            is TdApi.InputMessageVideo -> {
                content.caption = caption
                true
            }
            is TdApi.InputMessageDocument -> {
                content.caption = caption
                true
            }
            is TdApi.InputMessageAudio -> {
                content.caption = caption
                true
            }
            is TdApi.InputMessageVoiceNote -> {
                content.caption = caption
                true
            }
            else -> false
        }
    }

    private suspend fun stageResource(
        accountId: String,
        resourceInfo: ParaboxResourceInfo,
        fileName: String?,
        mediaBridge: TdMediaBridge,
    ): java.io.File? {
        return mediaBridge.stageResourceForUpload(accountId, resourceInfo, fileName)
    }

    private suspend fun resolveLazyOrFallback(
        sessionId: String,
        tdFile: TdApi.File?,
        client: TdClientApi,
        mediaBridge: TdMediaBridge,
        hostPackageName: String,
        autoDownloadMedia: Boolean,
        maxDownloadBytes: Long,
    ): ParaboxResourceInfo {
        if (tdFile == null) return ParaboxResourceInfo.ParaboxEmptyInfo
        val remoteId = tdFile.remote?.id
        if (sessionId.isNotBlank() && !remoteId.isNullOrBlank()) {
            return TdResourceUri.remoteFile(sessionId, remoteId)
        }
        return if (autoDownloadMedia) {
            mediaBridge.downloadAndShareFile(
                client = client,
                tdFile = tdFile,
                hostPackageName = hostPackageName,
                maxSizeBytes = maxDownloadBytes,
            )
        } else {
            ParaboxResourceInfo.ParaboxEmptyInfo
        }
    }

    fun buildContact(uid: String, name: String?, avatar: ParaboxResourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo) =
        ParaboxContact(
            basicInfo = ParaboxBasicInfo(name = name, avatar = avatar),
            uid = uid,
        )
}
