package com.ojhdtapp.parabox.ui.message.chat

import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText

object MentionTextParser {

    /**
     * Parses [text] into a sequence of [ParaboxAt] and [ParaboxPlainText] elements using
     * [pendingMentions] (matched longest-name-first against "@<name>").
     * If a mention token was manually deleted or altered by the user, it is not emitted as [ParaboxAt].
     */
    fun parse(
        text: String,
        pendingMentions: List<Contact>,
    ): List<ParaboxMessageElement> {
        if (text.isEmpty()) return emptyList()
        val validMentions = pendingMentions
            .filter { it.name.isNotBlank() }
            .distinctBy { it.name }
            .sortedByDescending { it.name.length }

        if (validMentions.isEmpty()) {
            return listOf(ParaboxPlainText(text))
        }

        val result = mutableListOf<ParaboxMessageElement>()
        val plainBuffer = StringBuilder()
        var index = 0

        while (index < text.length) {
            if (text[index] == '@') {
                val matched = validMentions.firstOrNull { contact ->
                    val token = "@${contact.name}"
                    text.startsWith(token, startIndex = index)
                }
                if (matched != null) {
                    if (plainBuffer.isNotEmpty()) {
                        result += ParaboxPlainText(plainBuffer.toString())
                        plainBuffer.clear()
                    }
                    result += ParaboxAt(
                        target = ParaboxContact(
                            basicInfo = ParaboxBasicInfo(
                                name = matched.name,
                                avatar = matched.avatar,
                            ),
                            uid = matched.uid,
                        )
                    )
                    index += 1 + matched.name.length
                    // Keep a trailing space in plain text if there is more text after it so extensions
                    // that concatenate At + PlainText don't glue the mention to the following word.
                    continue
                }
            }
            plainBuffer.append(text[index])
            index++
        }

        if (plainBuffer.isNotEmpty()) {
            result += ParaboxPlainText(plainBuffer.toString())
        }

        return result
    }
}
