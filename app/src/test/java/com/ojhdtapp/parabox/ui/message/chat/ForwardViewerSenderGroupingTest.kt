package com.ojhdtapp.parabox.ui.message.chat

import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForwardViewerSenderGroupingTest {

    private fun contact(
        name: String,
        uid: String,
        pkg: String = "com.ojhdt.parabox.extension.qq",
        contactId: Long = -1L,
    ) = Contact(
        name = name,
        avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
        pkg = pkg,
        uid = uid,
        connectionId = 5L,
        isFriend = false,
        contactId = contactId,
    )

    @Test
    fun distinctNamesSharingMaskedUidAreNotGroupedAsSameSender() {
        val alice = contact(name = "MC666", uid = "1094950020", contactId = -1L)
        val bob = contact(name = "枫叶", uid = "1094950020", contactId = -2L)
        assertFalse(isSameForwardSender(alice, bob))
    }

    @Test
    fun sameNameAndSameUidAreGroupedAsSameSender() {
        val first = contact(name = "枫叶", uid = "1094950020", contactId = -1L)
        val second = contact(name = "枫叶", uid = "1094950020", contactId = -2L)
        assertTrue(isSameForwardSender(first, second))
    }

    @Test
    fun sameNameWithDifferentRealUidsAreNotGroupedAsSameSender() {
        val user1 = contact(name = "Alice", uid = "10001", contactId = -1L)
        val user2 = contact(name = "Alice", uid = "10002", contactId = -2L)
        assertFalse(isSameForwardSender(user1, user2))
    }

    @Test
    fun nullContactReturnsFalse() {
        val user = contact(name = "Alice", uid = "10001")
        assertFalse(isSameForwardSender(null, user))
        assertFalse(isSameForwardSender(user, null))
    }
}
