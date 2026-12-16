package com.ojhdtapp.parabox.domain.model

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class DraftAtMention(
    val contactId: Long,
    val uid: String,
    val pkg: String,
    val connectionId: Long,
    val name: String,
    val isFriend: Boolean = false,
)

data class ChatDraft(
    val chatId: Long,
    val text: String,
    val quoteReplyMessageId: Long? = null,
    val quoteReplySenderName: String? = null,
    val quoteReplyPreview: String? = null,
    val atMentions: List<DraftAtMention> = emptyList(),
    val updatedAt: Long = 0L,
) {
    val isEmpty: Boolean
        get() = ChatDraftHelper.isEmptyDraft(text, quoteReplyMessageId)
}

object ChatDraftHelper {
    private val gson = Gson()
    private val mentionListType = object : TypeToken<List<DraftAtMention>>() {}.type

    fun isEmptyDraft(text: String, quoteReplyMessageId: Long?): Boolean {
        return text.isBlank() && quoteReplyMessageId == null
    }

    /**
     * Keeps only [Contact] mentions whose "@<name>" token still appears in [text],
     * matching [com.ojhdtapp.parabox.ui.message.chat.MentionTextParser] semantics.
     */
    fun pruneMentions(text: String, mentions: List<Contact>): List<Contact> {
        if (text.isEmpty() || mentions.isEmpty()) return emptyList()
        return mentions
            .filter { contact ->
                val name = contact.name
                name.isNotBlank() && text.contains("@$name")
            }
            .distinctBy { it.uid }
    }

    fun toDraftAtMentions(text: String, mentions: List<Contact>): List<DraftAtMention> {
        return pruneMentions(text, mentions).map { contact ->
            DraftAtMention(
                contactId = contact.contactId,
                uid = contact.uid,
                pkg = contact.pkg,
                connectionId = contact.connectionId,
                name = contact.name,
                isFriend = contact.isFriend,
            )
        }
    }

    fun formatPreviewText(text: String): String {
        return text
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun encodeMentions(mentions: List<DraftAtMention>): String {
        if (mentions.isEmpty()) return "[]"
        return runCatching { gson.toJson(mentions, mentionListType) }.getOrDefault("[]")
    }

    fun decodeMentions(json: String?): List<DraftAtMention> {
        if (json.isNullOrBlank() || json == "[]") return emptyList()
        return runCatching {
            gson.fromJson<List<DraftAtMention>>(json, mentionListType).orEmpty()
        }.getOrDefault(emptyList())
    }
}
