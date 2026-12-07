package com.ojhdtapp.parabox.domain.service.forward

import android.net.Uri
import android.util.Log
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.MediaResourceResolver
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.domain.model.Connection
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.domain.service.extension.ExtensionManager
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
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
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxUnsupported
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Prepares any supported [ParaboxMessageElement] for forwarding (same-extension fallback
 * or cross-extension re-upload) and constructs merged [ParaboxForward] bundles from
 * multi-selected messages.
 */
@Singleton
class MessageForwardHelper @Inject constructor(
    private val database: AppDatabase,
    private val fileUtil: FileUtil,
    private val mediaResourceResolver: MediaResourceResolver,
    private val extensionManager: ExtensionManager,
) {

    suspend fun prepareElementsForForward(
        elements: List<ParaboxMessageElement>,
        sourceConnectionId: Long?,
        isCrossExtension: Boolean,
    ): List<ParaboxMessageElement> = withContext(Dispatchers.IO) {
        val out = mutableListOf<ParaboxMessageElement>()
        for (elem in elements) {
            when (elem) {
                is ParaboxQuoteReply, ParaboxUnsupported -> Unit
                is ParaboxPlainText, is ParaboxAnnotatedText, is ParaboxLocation -> out.add(elem)
                is ParaboxAt -> {
                    out.add(transformMentionElement(elem, isCrossExtension))
                }
                is ParaboxAtAll -> {
                    out.add(transformMentionElement(elem, isCrossExtension))
                }
                is ParaboxImage -> {
                    val stagedUri = resolveAndStageResource(
                        resourceInfo = elem.resourceInfo,
                        suggestedName = elem.fileName ?: "forward_image_${System.currentTimeMillis()}.jpg",
                    )
                    if (stagedUri != null) {
                        out.add(
                            elem.copy(
                                resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(stagedUri),
                            )
                        )
                    } else {
                        Log.w(TAG, "Failed to resolve image resource for forward: ${elem.fileName}")
                    }
                }
                is ParaboxVideo -> {
                    val stagedUri = resolveAndStageResource(
                        resourceInfo = elem.resourceInfo,
                        suggestedName = elem.fileName ?: "forward_video_${System.currentTimeMillis()}.mp4",
                    )
                    if (stagedUri != null) {
                        out.add(
                            elem.copy(
                                resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(stagedUri),
                                thumbnailResourceInfo = null,
                            )
                        )
                    } else {
                        Log.w(TAG, "Failed to resolve video resource for forward: ${elem.fileName}")
                    }
                }
                is ParaboxAudio -> {
                    val stagedUri = resolveAndStageResource(
                        resourceInfo = elem.resourceInfo,
                        suggestedName = elem.fileName ?: "forward_audio_${System.currentTimeMillis()}.m4a",
                    )
                    if (stagedUri != null) {
                        out.add(
                            elem.copy(
                                resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(stagedUri),
                            )
                        )
                    } else {
                        Log.w(TAG, "Failed to resolve audio resource for forward: ${elem.fileName}")
                    }
                }
                is ParaboxFile -> {
                    val stagedUri = resolveAndStageResource(
                        resourceInfo = elem.resourceInfo,
                        suggestedName = elem.name.ifBlank { "forward_file_${System.currentTimeMillis()}" },
                    )
                    if (stagedUri != null) {
                        out.add(
                            elem.copy(
                                resourceInfo = ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(stagedUri),
                            )
                        )
                    } else {
                        Log.w(TAG, "Failed to resolve file resource for forward: ${elem.name}")
                    }
                }
                is ParaboxForward -> {
                    val resolved = resolveForwardBundle(elem, sourceConnectionId)
                    out.add(resolved.copy(id = null, isLoaded = true))
                }
            }
        }
        out
    }

    suspend fun buildMergedForwardForMessages(
        messages: List<Message>,
        sourceChatName: String,
        sourceConnectionId: Long?,
        isCrossExtension: Boolean,
    ): ParaboxForward = withContext(Dispatchers.IO) {
        val sorted = messages.sortedWith(compareBy<Message> { it.timestamp }.thenBy { it.messageId })
        val senderMap = mutableMapOf<Long, ParaboxContact>()
        for (msg in sorted) {
            if (!senderMap.containsKey(msg.senderId)) {
                val contactEntity = database.contactDao.getContactById(msg.senderId)
                val senderName = contactEntity?.name?.takeIf { it.isNotBlank() }
                    ?: if (msg.sentByMe) "我" else "用户"
                senderMap[msg.senderId] = ParaboxContact(
                    basicInfo = ParaboxBasicInfo(
                        name = senderName,
                        avatar = contactEntity?.avatar ?: ParaboxResourceInfo.ParaboxEmptyInfo,
                    ),
                    uid = contactEntity?.uid.orEmpty(),
                )
            }
        }
        val preparedMessages = sorted.map { msg ->
            val sanitized = msg.contents.mapNotNull { elem ->
                when (elem) {
                    is ParaboxQuoteReply, ParaboxUnsupported -> null
                    is ParaboxAt -> transformMentionElement(elem, isCrossExtension)
                    is ParaboxAtAll -> transformMentionElement(elem, isCrossExtension)
                    is ParaboxForward -> resolveForwardBundle(elem, sourceConnectionId).copy(id = null, isLoaded = true)
                    else -> elem
                }
            }
            msg.copy(contents = sanitized)
        }
        buildMergedForward(
            messages = preparedMessages,
            senderLookup = senderMap,
            sourceChatName = sourceChatName,
        )
    }

    private suspend fun resolveForwardBundle(
        forward: ParaboxForward,
        sourceConnectionId: Long?,
    ): ParaboxForward {
        if (forward.hasLoadedNodes()) return forward
        val forwardId = forward.resolveForwardId() ?: return forward
        val conn = extensionManager.connectionFlow.value
            .filterIsInstance<Connection.ConnectionSuccess>()
            .firstOrNull { it.connectionId == sourceConnectionId }
            ?: return forward
        return runCatching {
            conn.queryForwardBundle(forwardId) ?: forward
        }.getOrDefault(forward)
    }

    private suspend fun resolveAndStageResource(
        resourceInfo: ParaboxResourceInfo,
        suggestedName: String,
    ): Uri? {
        val resolvedUri = mediaResourceResolver.resolveAudioUri(
            resourceInfo = resourceInfo,
            suggestedFileName = suggestedName,
        ).getOrNull() ?: return null

        // Always persist into app's own FileProvider storage so target extensions can reliably read it
        val stagedFile: File = when (resolvedUri.scheme?.lowercase()) {
            "file" -> {
                val src = resolvedUri.path?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
                    ?: return null
                fileUtil.stageUriForPersistentUpload(Uri.fromFile(src), suggestedName) ?: src
            }
            "content" -> {
                if (resolvedUri.authority.orEmpty().endsWith(".provider")) {
                    return resolvedUri
                }
                fileUtil.stageUriForPersistentUpload(resolvedUri, suggestedName) ?: return resolvedUri
            }
            else -> return null
        }
        return fileUtil.getUriForFile(stagedFile)
    }

    companion object {
        private const val TAG = "MessageForwardHelper"

        fun transformMentionElement(
            element: ParaboxMessageElement,
            isCrossExtension: Boolean,
        ): ParaboxMessageElement {
            if (!isCrossExtension) return element
            return when (element) {
                is ParaboxAt -> ParaboxPlainText("@${element.target.basicInfo.name?.ifBlank { null } ?: element.target.uid}")
                is ParaboxAtAll -> ParaboxPlainText("@全体成员")
                else -> element
            }
        }

        fun buildMergedForward(
            messages: List<Message>,
            senderLookup: Map<Long, ParaboxContact>,
            sourceChatName: String,
        ): ParaboxForward {
            val sorted = messages.sortedWith(compareBy<Message> { it.timestamp }.thenBy { it.messageId })
            val nodes = sorted.map { msg ->
                val sender = senderLookup[msg.senderId] ?: ParaboxContact(
                    basicInfo = ParaboxBasicInfo(
                        name = if (msg.sentByMe) "我" else "用户",
                        avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
                    ),
                    uid = "",
                )
                ParaboxForward.ForwardNode(
                    sender = sender,
                    timestamp = msg.timestamp,
                    id = null,
                    messages = msg.contents.filter { it !is ParaboxQuoteReply && it !is ParaboxUnsupported },
                )
            }
            val safeChatName = sourceChatName.ifBlank { "会话" }
            val title = "${safeChatName}的聊天记录"
            val summary = "查看${nodes.size}条转发消息"
            val previews = nodes.take(4).map { node ->
                val senderLabel = node.sender?.basicInfo?.name?.takeIf { it.isNotBlank() } ?: "用户"
                val contentPreview = node.messages.joinToString(" ") { it.contentToString() }.trim()
                    .ifBlank { "[消息]" }
                "$senderLabel: $contentPreview"
            }
            return ParaboxForward(
                list = nodes,
                id = null,
                title = title,
                summary = summary,
                preview = previews,
                isLoaded = true,
            )
        }
    }
}
