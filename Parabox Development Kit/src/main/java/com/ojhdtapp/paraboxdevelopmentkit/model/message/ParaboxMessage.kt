package com.ojhdtapp.paraboxdevelopmentkit.model.message

import android.content.Context
import android.os.Parcelable
import com.ojhdtapp.paraboxdevelopmentkit.R
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Parcelize
@Serializable
data class ParaboxAnnotatedText(val list: List<ParaboxText>, override val size: Int = list.size) : ParaboxMessageElement, AbstractList<ParaboxText>() {
    override fun contentToString(): String {
        return list.joinToString(" ") { it.contentToString() }
    }

    override fun contentToString(context: Context): String {
        return list.joinToString(" ") { it.contentToString(context) }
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
        return "[@All]"
    }

    override fun contentToString(context: Context): String {
        return context.getString(R.string.pdk_msg_at_all_bracket)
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
        return "[Audio]"
    }

    override fun contentToString(context: Context): String {
        return context.getString(R.string.pdk_msg_audio)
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
        return "[Video]"
    }

    override fun contentToString(context: Context): String {
        return context.getString(R.string.pdk_msg_video)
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
        return "[File]${name}"
    }

    override fun contentToString(context: Context): String {
        return context.getString(R.string.pdk_msg_file, name)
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
        return "[Image]"
    }

    override fun contentToString(context: Context): String {
        return context.getString(R.string.pdk_msg_image)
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
        return "[Location]"
    }

    override fun contentToString(context: Context): String {
        return context.getString(R.string.pdk_msg_location)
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
        return "[Quote Reply]"
    }

    override fun contentToString(context: Context): String {
        return context.getString(R.string.pdk_msg_quote_reply)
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
        return if (label != null) "[Merged Forward] $label" else "[Merged Forward]"
    }

    override fun contentToString(context: Context): String {
        val label = title?.takeIf { it.isNotBlank() }
        return if (label != null) {
            context.getString(R.string.pdk_msg_forward_with_label, label)
        } else {
            context.getString(R.string.pdk_msg_forward)
        }
    }

    fun formatAsSummaryText(): String = buildString {
        val header = title?.takeIf { it.isNotBlank() } ?: "Chat History"
        append("[Merged Forward] ").append(header)
        if (list.isNotEmpty()) {
            list.forEach { node ->
                val senderName = node.sender?.basicInfo?.name?.takeIf { it.isNotBlank() }
                    ?: node.sender?.uid?.takeIf { it.isNotBlank() }
                val body = node.messages.joinToString(" ") { elem ->
                    when (elem) {
                        is ParaboxPlainText -> elem.text
                        is ParaboxAnnotatedText -> elem.contentToString()
                        is ParaboxAt -> "@${elem.target.basicInfo.name ?: elem.target.uid}"
                        is ParaboxAtAll -> "@All"
                        else -> elem.contentToString()
                    }
                }.trim()
                if (body.isNotBlank() || senderName != null) {
                    append('\n')
                    if (senderName != null) {
                        append(senderName).append(": ")
                    }
                    append(body.ifBlank { "[Message]" })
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

    fun formatAsSummaryText(context: Context): String = buildString {
        val header = title?.takeIf { it.isNotBlank() } ?: context.getString(R.string.pdk_msg_chat_history)
        append(context.getString(R.string.pdk_msg_forward_with_label, header))
        if (list.isNotEmpty()) {
            list.forEach { node ->
                val senderName = node.sender?.basicInfo?.name?.takeIf { it.isNotBlank() }
                    ?: node.sender?.uid?.takeIf { it.isNotBlank() }
                val body = node.messages.joinToString(" ") { elem ->
                    when (elem) {
                        is ParaboxPlainText -> elem.text
                        is ParaboxAnnotatedText -> elem.contentToString(context)
                        is ParaboxAt -> "@${elem.target.basicInfo.name ?: elem.target.uid}"
                        is ParaboxAtAll -> context.getString(R.string.pdk_msg_at_all)
                        else -> elem.contentToString(context)
                    }
                }.trim()
                if (body.isNotBlank() || senderName != null) {
                    append('\n')
                    if (senderName != null) {
                        append(senderName).append(": ")
                    }
                    append(body.ifBlank { context.getString(R.string.pdk_msg_generic) })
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
        return "[Unsupported]"
    }

    override fun contentToString(context: Context): String {
        return context.getString(R.string.pdk_msg_unsupported)
    }

    override fun getType(): Int {
        return ParaboxMessageElement.Companion.TYPE.UNSUPPORTED.ordinal
    }
}