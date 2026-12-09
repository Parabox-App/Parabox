package com.ojhdtapp.parabox.domain.model.filter

import android.content.Context
import com.google.common.math.IntMath.pow
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.toFormattedDate
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import kotlin.math.abs

sealed class MessageFilter(
    open val label: String? = null,
    open val labelResId: Int,
    open val check: (message: Message) -> Boolean
) {
    open fun getLabel(context: Context): String? = label

    sealed class SenderFilter(
        override val labelResId: Int,
        override val check: (message: Message) -> Boolean
    ) : MessageFilter(labelResId = labelResId, check = check) {
        object All : SenderFilter(
            R.string.message_filter_sender_all,
            check = { true }
        )

        data class Custom(
            val senderName: String,
            val senderId: Long,
            val senderUid: String? = null,
            val sentByMeOnly: Boolean = false,
        ) : SenderFilter(
            labelResId = -1,
            check = { message: Message ->
                if (sentByMeOnly) message.sentByMe else message.senderId == senderId
            }
        ) {
            override fun getLabel(context: Context): String =
                if (sentByMeOnly) context.getString(R.string.msg_filter_from_me)
                else context.getString(R.string.msg_filter_from_sender, senderName)
        }
    }

    sealed class ChatFilter(
        override val labelResId: Int,
        override val check: (message: Message) -> Boolean
    ) : MessageFilter(labelResId = labelResId, check = check) {
        object All : ChatFilter(
            R.string.message_filter_chat_all,
            check = { true }
        )

        data class Custom(
            val chatName: String,
            val chatId: Long
        ) : ChatFilter(
            labelResId = -1,
            check = { message: Message ->
                message.chatId == chatId
            }
        ) {
            override fun getLabel(context: Context): String =
                context.getString(R.string.msg_filter_in_chat, chatName)
        }
    }

    sealed class DateFilter(
        override val labelResId: Int,
        override val check: (message: Message) -> Boolean,
        override val label: String? = null,
    ) : MessageFilter(labelResId = labelResId, check = check) {
        object All : DateFilter(R.string.time_filter_all_label, { message: Message -> true })
        object WithinThreeDays : DateFilter(
            R.string.time_filter_within_three_days_label,
            { message: Message -> abs(System.currentTimeMillis() - message.timestamp) < 259200000 })

        object WithinThisWeek : DateFilter(
            R.string.time_filter_within_this_week_label,
            { message: Message -> abs(System.currentTimeMillis() - message.timestamp) < 604800000 }
        )

        object WithinThisMonth : DateFilter(
            R.string.time_filter_within_this_month_label,
            { message: Message -> abs(System.currentTimeMillis() - message.timestamp) < 2592000000 }
        )

        object MoreThanAMonth : DateFilter(
            R.string.time_filter_more_than_a_month_label,
            { message: Message -> abs(System.currentTimeMillis() - message.timestamp) >= 2592000000 }
        )

        data class Custom(
            val timestampStart: Long? = null,
            val timestampEnd: Long? = null
        ) :
            DateFilter(
                R.string.time_filter_custom_label,
                check = { message: Message ->
                    message.timestamp in (timestampStart ?: System.currentTimeMillis()) until (timestampEnd
                        ?: System.currentTimeMillis())
                }
            ) {
            override fun getLabel(context: Context): String? {
                return context.getString(
                    R.string.time_filter_custom_label,
                    timestampStart?.toFormattedDate(context)
                        ?: context.getString(R.string.time_filter_custom_not_set_label),
                    timestampEnd?.toFormattedDate(context)
                        ?: context.getString(R.string.time_filter_custom_not_set_label)
                )
            }

        }

        fun timeRangeMillis(nowMs: Long = System.currentTimeMillis()): Pair<Long?, Long?> = when (this) {
            is All -> null to null
            is WithinThreeDays -> (nowMs - 259_200_000L) to null
            is WithinThisWeek -> (nowMs - 604_800_000L) to null
            is WithinThisMonth -> (nowMs - 2_592_000_000L) to null
            is MoreThanAMonth -> null to (nowMs - 2_592_000_000L)
            is Custom -> timestampStart to timestampEnd
        }

        companion object {
            val allFilterList = listOf<DateFilter>(
                WithinThreeDays,
                WithinThisWeek,
                WithinThisMonth,
                MoreThanAMonth
            )
        }
    }

    sealed class ContentTypeFilter(
        override val labelResId: Int,
        override val check: (message: Message) -> Boolean,
        val andValue: Int,
        val elementTypeOrdinal: Int? = null,
    ) : MessageFilter(labelResId = labelResId, check = check) {
        object All : ContentTypeFilter(
            R.string.message_filter_type_all,
            check = { true },
            andValue = 0,
            elementTypeOrdinal = null,
        )

        object PlainText : ContentTypeFilter(
            R.string.msg_type_plain_text,
            check = { it.contentTypes and (1 shl ParaboxMessageElement.Companion.TYPE.PLAIN_TEXT.ordinal) > 0 },
            andValue = 1 shl ParaboxMessageElement.Companion.TYPE.PLAIN_TEXT.ordinal,
            elementTypeOrdinal = ParaboxMessageElement.Companion.TYPE.PLAIN_TEXT.ordinal,
        )

        object Image : ContentTypeFilter(
            R.string.msg_type_image,
            check = { it.contentTypes and (1 shl ParaboxMessageElement.Companion.TYPE.IMAGE.ordinal) > 0 },
            andValue = 1 shl ParaboxMessageElement.Companion.TYPE.IMAGE.ordinal,
            elementTypeOrdinal = ParaboxMessageElement.Companion.TYPE.IMAGE.ordinal,
        )

        object Video : ContentTypeFilter(
            R.string.msg_type_video,
            check = { it.contentTypes and (1 shl ParaboxMessageElement.Companion.TYPE.VIDEO.ordinal) > 0 },
            andValue = 1 shl ParaboxMessageElement.Companion.TYPE.VIDEO.ordinal,
            elementTypeOrdinal = ParaboxMessageElement.Companion.TYPE.VIDEO.ordinal,
        )

        object Audio : ContentTypeFilter(
            R.string.msg_type_audio,
            check = { it.contentTypes and (1 shl ParaboxMessageElement.Companion.TYPE.AUDIO.ordinal) > 0 },
            andValue = 1 shl ParaboxMessageElement.Companion.TYPE.AUDIO.ordinal,
            elementTypeOrdinal = ParaboxMessageElement.Companion.TYPE.AUDIO.ordinal,
        )

        object File : ContentTypeFilter(
            R.string.msg_type_file,
            check = { it.contentTypes and (1 shl ParaboxMessageElement.Companion.TYPE.FILE.ordinal) > 0 },
            andValue = 1 shl ParaboxMessageElement.Companion.TYPE.FILE.ordinal,
            elementTypeOrdinal = ParaboxMessageElement.Companion.TYPE.FILE.ordinal,
        )

        object Location : ContentTypeFilter(
            R.string.msg_type_location,
            check = { it.contentTypes and (1 shl ParaboxMessageElement.Companion.TYPE.LOCATION.ordinal) > 0 },
            andValue = 1 shl ParaboxMessageElement.Companion.TYPE.LOCATION.ordinal,
            elementTypeOrdinal = ParaboxMessageElement.Companion.TYPE.LOCATION.ordinal,
        )

        object Forward : ContentTypeFilter(
            R.string.msg_type_forward,
            check = { it.contentTypes and (1 shl ParaboxMessageElement.Companion.TYPE.FORWARD.ordinal) > 0 },
            andValue = 1 shl ParaboxMessageElement.Companion.TYPE.FORWARD.ordinal,
            elementTypeOrdinal = ParaboxMessageElement.Companion.TYPE.FORWARD.ordinal,
        )

        companion object {
            val allFilterList = listOf<ContentTypeFilter>(
                PlainText,
                Image,
                Video,
                Audio,
                File,
                Location,
                Forward,
            )
        }
    }

    sealed class ExtensionFilter(
        override val labelResId: Int,
        override val check: (message: Message) -> Boolean,
    ) : MessageFilter(labelResId = labelResId, check = check) {
        object All : ExtensionFilter(
            R.string.message_filter_extension_all,
            check = { true },
        )

        data class Custom(
            val extensionName: String,
            val extensionId: Long,
        ) : ExtensionFilter(
            labelResId = -1,
            check = { it.extensionId == extensionId },
        ) {
            override val label: String = extensionName
        }
    }

    data class ContentFilter(
        val queryString: String
    ) : MessageFilter(
        labelResId = -1,
        check = { it.contentString.contains(queryString) }
    )
}
