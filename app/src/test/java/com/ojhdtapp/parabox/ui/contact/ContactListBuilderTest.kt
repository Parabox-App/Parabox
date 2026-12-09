package com.ojhdtapp.parabox.ui.contact

import com.ojhdtapp.parabox.data.local.ConnectionInfo
import com.ojhdtapp.parabox.data.local.ConnectionInfoType
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactListBuilderTest {

    private fun connection(id: Long, alias: String) = ConnectionInfo(
        alias = alias,
        name = alias,
        type = ConnectionInfoType.Extend,
        extra = JSONObject(),
        pkg = "com.example.ext",
        connectionId = id,
    )

    private fun contact(
        id: Long,
        name: String,
        isFriend: Boolean,
        conn: ConnectionInfo,
    ) = ContactWithExtensionInfo(
        contact = Contact(
            name = name,
            avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
            pkg = conn.pkg,
            uid = "u_$id",
            connectionId = conn.connectionId,
            isFriend = isFriend,
            contactId = id,
        ),
        connectionInfo = conn,
    )

    @Test
    fun `filters by isFriend by default and tracks total counts`() {
        val qq = connection(1L, "QQ")
        val contacts = listOf(
            contact(1L, "Alice", isFriend = true, conn = qq),
            contact(2L, "Bob", isFriend = false, conn = qq),
            contact(3L, "张三", isFriend = true, conn = qq),
        )

        val friendOnlyData = ContactListBuilder.build(
            allContacts = contacts,
            friendOnly = true,
            selectedConnectionId = null,
        )

        assertTrue(friendOnlyData.isLoaded)
        assertEquals(3, friendOnlyData.totalContactsCount)
        assertEquals(2, friendOnlyData.totalFriendsCount)
        assertEquals(2, friendOnlyData.displayedCount)
        assertEquals(listOf("A", "A", "Z", "Z"), friendOnlyData.entryIndexToLetter)
        assertEquals(4, friendOnlyData.entries.size)
    }

    @Test
    fun `sorts A-Z before hash and marks section first and last rows accurately`() {
        val qq = connection(1L, "QQ")
        val contacts = listOf(
            contact(1L, "123", isFriend = true, conn = qq),
            contact(2L, "阿明", isFriend = true, conn = qq),
            contact(3L, "Alice", isFriend = true, conn = qq),
            contact(4L, "Bob", isFriend = true, conn = qq),
        )

        val data = ContactListBuilder.build(
            allContacts = contacts,
            friendOnly = true,
            selectedConnectionId = null,
        )

        // Expected sections: A (Alice, 阿明), B (Bob), # (123)
        assertEquals(listOf("A", "A", "A", "B", "B", "#", "#"), data.entryIndexToLetter)

        val sectionAHeader = data.entries[0] as ContactListEntry.SectionHeader
        assertEquals("A", sectionAHeader.letter)

        val firstA = data.entries[1] as ContactListEntry.ContactRow
        assertTrue(firstA.isFirstInSection)
        assertFalse(firstA.isLastInSection)

        val secondA = data.entries[2] as ContactListEntry.ContactRow
        assertFalse(secondA.isFirstInSection)
        assertTrue(secondA.isLastInSection)

        val onlyB = data.entries[4] as ContactListEntry.ContactRow
        assertTrue(onlyB.isFirstInSection)
        assertTrue(onlyB.isLastInSection)

        val hashHeader = data.entries[5] as ContactListEntry.SectionHeader
        assertEquals("#", hashHeader.letter)
    }

    @Test
    fun `filters by selectedConnectionId`() {
        val qq = connection(1L, "QQ")
        val tg = connection(2L, "Telegram")
        val contacts = listOf(
            contact(1L, "Alice", isFriend = true, conn = qq),
            contact(2L, "Bob", isFriend = true, conn = tg),
            contact(3L, "Charlie", isFriend = false, conn = tg),
        )

        val tgFriends = ContactListBuilder.build(
            allContacts = contacts,
            friendOnly = true,
            selectedConnectionId = 2L,
        )
        assertEquals(2, tgFriends.totalContactsCount)
        assertEquals(1, tgFriends.totalFriendsCount)
        assertEquals(1, tgFriends.displayedCount)
        val row = tgFriends.entries[1] as ContactListEntry.ContactRow
        assertEquals("Bob", row.item.contact.name)
    }

    @Test
    fun `empty friend list still reports non-friend total count for empty state guidance`() {
        val qq = connection(1L, "QQ")
        val contacts = listOf(
            contact(1L, "GroupMember", isFriend = false, conn = qq),
        )

        val data = ContactListBuilder.build(
            allContacts = contacts,
            friendOnly = true,
            selectedConnectionId = null,
        )
        assertTrue(data.isLoaded)
        assertEquals(1, data.totalContactsCount)
        assertEquals(0, data.totalFriendsCount)
        assertEquals(0, data.displayedCount)
        assertTrue(data.entries.isEmpty())
        assertTrue(data.entryIndexToLetter.isEmpty())
    }
}
