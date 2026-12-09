package com.ojhdtapp.parabox.ui.contact

import androidx.compose.runtime.Immutable
import com.ojhdtapp.parabox.core.util.FormUtil
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.parabox.ui.base.UiState

data class ContactPageState(
    val friendOnly: Boolean = true,
    val selectedConnectionId: Long? = null,
    val isRefreshing: Boolean = false,
    val contactDetail: ContactDetail = ContactDetail(),
) : UiState {
    data class ContactDetail(
        val contactWithExtensionInfo: ContactWithExtensionInfo? = null,
        val relativeChatState: ChatState = ChatState(),
    )

    data class ChatState(
        val chatList: List<Chat> = emptyList(),
        val loadState: LoadState = LoadState.LOADING,
    )
}

@Immutable
sealed interface ContactListEntry {
    val stableKey: String
    val letter: String

    @Immutable
    data class SectionHeader(
        override val letter: String,
    ) : ContactListEntry {
        override val stableKey: String get() = "header_$letter"
    }

    @Immutable
    data class ContactRow(
        val item: ContactWithExtensionInfo,
        override val letter: String,
        val isFirstInSection: Boolean,
        val isLastInSection: Boolean,
    ) : ContactListEntry {
        override val stableKey: String get() = "contact_${item.contact.contactId}"
    }
}

@Immutable
data class ContactListData(
    val isLoaded: Boolean = false,
    val totalContactsCount: Int = 0,
    val totalFriendsCount: Int = 0,
    val displayedCount: Int = 0,
    val entries: List<ContactListEntry> = emptyList(),
    val entryIndexToLetter: List<String> = emptyList(),
)

object ContactListBuilder {
    private data class SortableContact(
        val item: ContactWithExtensionInfo,
        val firstLetter: String,
        val isHashBucket: Boolean,
        val sortKey: String,
    )

    fun build(
        allContacts: List<ContactWithExtensionInfo>,
        friendOnly: Boolean,
        selectedConnectionId: Long?,
    ): ContactListData {
        val connectionScoped = if (selectedConnectionId == null) {
            allContacts
        } else {
            allContacts.filter { it.contact.connectionId == selectedConnectionId }
        }

        val totalContactsCount = connectionScoped.size
        val totalFriendsCount = connectionScoped.count { it.contact.isFriend }

        val filtered = if (friendOnly) {
            connectionScoped.filter { it.contact.isFriend }
        } else {
            connectionScoped
        }

        if (filtered.isEmpty()) {
            return ContactListData(
                isLoaded = true,
                totalContactsCount = totalContactsCount,
                totalFriendsCount = totalFriendsCount,
                displayedCount = 0,
                entries = emptyList(),
                entryIndexToLetter = emptyList(),
            )
        }

        val sorted = filtered.map { item ->
            val letter = FormUtil.getFirstLetter(item.contact.name)
            SortableContact(
                item = item,
                firstLetter = letter,
                isHashBucket = letter == "#",
                sortKey = FormUtil.getPinyinSortKey(item.contact.name),
            )
        }.sortedWith(
            compareBy<SortableContact>(
                { it.isHashBucket },
                { it.firstLetter },
                { it.sortKey },
                { it.item.contact.contactId },
            )
        )

        val entries = ArrayList<ContactListEntry>(sorted.size + 27)
        val entryIndexToLetter = ArrayList<String>(sorted.size + 27)

        var i = 0
        while (i < sorted.size) {
            val sectionLetter = sorted[i].firstLetter
            var sectionEnd = i + 1
            while (sectionEnd < sorted.size && sorted[sectionEnd].firstLetter == sectionLetter) {
                sectionEnd++
            }
            entries.add(ContactListEntry.SectionHeader(sectionLetter))
            entryIndexToLetter.add(sectionLetter)
            for (j in i until sectionEnd) {
                entries.add(
                    ContactListEntry.ContactRow(
                        item = sorted[j].item,
                        letter = sectionLetter,
                        isFirstInSection = j == i,
                        isLastInSection = j == sectionEnd - 1,
                    )
                )
                entryIndexToLetter.add(sectionLetter)
            }
            i = sectionEnd
        }

        return ContactListData(
            isLoaded = true,
            totalContactsCount = totalContactsCount,
            totalFriendsCount = totalFriendsCount,
            displayedCount = sorted.size,
            entries = entries,
            entryIndexToLetter = entryIndexToLetter,
        )
    }
}
