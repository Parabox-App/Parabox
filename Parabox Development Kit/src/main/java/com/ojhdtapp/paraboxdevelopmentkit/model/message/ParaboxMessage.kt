package com.ojhdtapp.paraboxdevelopmentkit.model.message

import android.os.Parcelable
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Parcelize
@Serializable
data class ParaboxAnnotatedText(val list: List<ParaboxText>, override val size: Int = list.size) : ParaboxMessageElement, AbstractList<ParaboxText>() {
    override fun contentToString(): String {
        return list.joinToString(" ")
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.ANNOTATED_TEXT.ordinal
    }

    override fun get(index: Int): ParaboxText {
        return list[index]
    }
}

sealed interface ParaboxText: ParaboxMessageElement

@Parcelize
@Serializable
data class ParaboxAt(val target: ParaboxContact) : ParaboxText {
    override fun contentToString(): String {
        return "[@${target.basicInfo.name ?: target.uid}]"
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.AT.ordinal
    }
}

@Parcelize
@Serializable
object ParaboxAtAll : ParaboxText {
    override fun contentToString(): String {
        return "[@全体成员]"
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.AT_ALL.ordinal }
}

@Parcelize
@Serializable
data class ParaboxAudio(
    val length: Long = 0L,
    val fileName: String? = null,
    val fileSize: Long = 0L,
    val resourceInfo: ParaboxResourceInfo
) : ParaboxMessageElement {
    override fun contentToString(): String {
        return "[语音]"
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.AUDIO.ordinal
    }
}

@Parcelize
@Serializable
data class ParaboxVideo(
    val length: Long = 0L,
    val fileName: String? = null,
    val fileSize: Long = 0L,
    val resourceInfo: ParaboxResourceInfo,
    val width: Int = 0,
    val height: Int = 0,
    val thumbnailResourceInfo: ParaboxResourceInfo? = null,
    val mimeType: String? = null,
) : ParaboxMessageElement {
    override fun contentToString(): String {
        return "[视频]"
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.VIDEO.ordinal
    }
}

@Parcelize
@Serializable
data class ParaboxFile(
    val name: String,
    val extension: String,
    val size: Long,
    val lastModifiedTime: Long,
    val resourceInfo: ParaboxResourceInfo
) : ParaboxMessageElement {
    override fun contentToString(): String {
        return "[文件]${name}"
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.FILE.ordinal
    }
}

@Parcelize
@Serializable
data class ParaboxImage(
    val width: Int = 0,
    val height: Int = 0,
    val fileName: String? = null,
    val resourceInfo: ParaboxResourceInfo
) : ParaboxMessageElement {
    override fun contentToString(): String {
        return "[图片]"
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.IMAGE.ordinal
    }
}

@Parcelize
@Serializable
data class ParaboxLocation(
    val latitude: Double,
    val longitude: Double,
    val name: String?,
    val description: String?
) : ParaboxMessageElement {
    override fun contentToString(): String {
        return "[位置]"
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.LOCATION.ordinal
    }
}

@Parcelize
@Serializable
data class ParaboxPlainText(
    val text: String
) : ParaboxText {
    override fun contentToString(): String {
        return text
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.PLAIN_TEXT.ordinal
    }
}

@Serializable
@Parcelize
data class ParaboxQuoteReply(
    val sender: ParaboxContact?,
    val timestamp: Long?,
    val id: String?,
    val messages: List<ParaboxMessageElement>
) : ParaboxMessageElement {
    override fun contentToString(): String {
        return "[引用回复]"
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.QUOTE_REPLY.ordinal
    }
}

@Parcelize
@Serializable
data class ParaboxForward(
    val list: List<ForwardNode> = emptyList(),
    val id: String? = null,
    val title: String? = null,
    val summary: String? = null,
    val preview: List<String> = emptyList(),
    val isLoaded: Boolean = false,
): ParaboxMessageElement {
    @Parcelize
    @Serializable
    data class ForwardNode(
        val sender: ParaboxContact?,
        val timestamp: Long?,
        val id: String?,
        val messages: List<ParaboxMessageElement>
    ) : Parcelable

    fun resolveForwardId(): String? =
        id?.takeIf { it.isNotBlank() } ?: list.singleOrNull()?.id?.takeIf { it.isNotBlank() }

    fun hasLoadedNodes(): Boolean =
        isLoaded || list.size > 1 || list.any { it.sender != null || it.id.isNullOrBlank() }

    override fun contentToString(): String {
        val label = title?.takeIf { it.isNotBlank() }
        return if (label != null) "[合并转发] $label" else "[合并转发]"
    }

    fun formatAsSummaryText(): String = buildString {
        val header = title?.takeIf { it.isNotBlank() } ?: "聊天记录"
        append("[合并转发] ").append(header)
        if (list.isNotEmpty()) {
            list.forEach { node ->
                val senderName = node.sender?.basicInfo?.name?.takeIf { it.isNotBlank() }
                    ?: node.sender?.uid?.takeIf { it.isNotBlank() }
                val body = node.messages.joinToString(" ") { elem ->
                    when (elem) {
                        is ParaboxPlainText -> elem.text
                        is ParaboxAnnotatedText -> elem.contentToString()
                        is ParaboxAt -> "@${elem.target.basicInfo.name ?: elem.target.uid}"
                        is ParaboxAtAll -> "@全体成员"
                        else -> elem.contentToString()
                    }
                }.trim()
                if (body.isNotBlank() || senderName != null) {
                    append('\n')
                    if (senderName != null) {
                        append(senderName).append(": ")
                    }
                    append(body.ifBlank { "[消息]" })
                }
            }
        } else if (preview.isNotEmpty()) {
            preview.forEach { line ->
                if (line.isNotBlank()) {
                    append('\n').append(line)
                }
            }
        } else if (!summary.isNullOrBlank()) {
            append('\n').append(summary)
        }
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.FORWARD.ordinal
    }
}

@Serializable
@Parcelize
data object ParaboxUnsupported : ParaboxMessageElement {
    override fun contentToString(): String {
        return "[不支持的类型]"
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.UNSUPPORTED.ordinal
    }
}