package com.ojhdtapp.parabox.data.repository

import MainRepositoryImpl
import com.ojhdtapp.parabox.data.local.entity.ContactEntity
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainRepositoryFriendSyncTest {

    @Test
    fun `inserts new friends, upgrades existing non-friends, preserves unchanged, and demotes removed friends`() {
        val avatarA = ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("https://q1.qlogo.cn/g?b=qq&nk=1001&s=640")
        val avatarB = ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("https://q1.qlogo.cn/g?b=qq&nk=1002&s=640")
        val avatarC = ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("https://q1.qlogo.cn/g?b=qq&nk=1003&s=640")

        val existing = listOf(
            // Already a friend with identical info -> no update needed
            ContactEntity(
                name = "Alice",
                avatar = avatarA,
                pkg = "com.ojhdt.parabox.extension.qq",
                uid = "1001",
                connectionId = 3L,
                isFriend = true,
                contactId = 10L,
            ),
            // Seen in group chat (isFriend=false) -> should be upgraded to isFriend=true
            ContactEntity(
                name = "Bob Old",
                avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
                pkg = "com.ojhdt.parabox.extension.qq",
                uid = "1002",
                connectionId = 3L,
                isFriend = false,
                contactId = 11L,
            ),
            // Removed friend -> should be demoted to isFriend=false
            ContactEntity(
                name = "Removed",
                avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
                pkg = "com.ojhdt.parabox.extension.qq",
                uid = "1009",
                connectionId = 3L,
                isFriend = true,
                contactId = 12L,
            ),
        )

        val incoming = listOf(
            ParaboxContact(ParaboxBasicInfo("Alice", avatarA), uid = "1001"),
            ParaboxContact(ParaboxBasicInfo("Bob Remark", avatarB), uid = "1002"),
            ParaboxContact(ParaboxBasicInfo("Charlie", avatarC), uid = "1003"),
            // Duplicate uid & self sentinel should be ignored
            ParaboxContact(ParaboxBasicInfo("Charlie Dup", avatarC), uid = "1003"),
            ParaboxContact(ParaboxBasicInfo("Self", ParaboxResourceInfo.ParaboxEmptyInfo), uid = "__parabox_self__"),
        )

        val plan = MainRepositoryImpl.planFriendContactSync(
            pkg = "com.ojhdt.parabox.extension.qq",
            connectionId = 3L,
            existingContacts = existing,
            incomingFriends = incoming,
        )

        assertEquals(1, plan.toInsert.size)
        assertEquals("1003", plan.toInsert.first().uid)
        assertEquals("Charlie", plan.toInsert.first().name)
        assertTrue(plan.toInsert.first().isFriend)

        assertEquals(1, plan.toUpdate.size)
        assertEquals(11L, plan.toUpdate.first().contactId)
        assertEquals("Bob Remark", plan.toUpdate.first().name)
        assertEquals(avatarB, plan.toUpdate.first().avatar)
        assertTrue(plan.toUpdate.first().isFriend)

        assertEquals(1, plan.toDemote.size)
        assertEquals(12L, plan.toDemote.first().contactId)
        assertFalse(plan.toDemote.first().isFriend)
    }

    @Test
    fun `empty incoming list produces no changes and never demotes existing friends`() {
        val existing = listOf(
            ContactEntity(
                name = "Alice",
                avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
                pkg = "com.ojhdt.parabox.extension.qq",
                uid = "1001",
                connectionId = 3L,
                isFriend = true,
                contactId = 10L,
            )
        )
        val plan = MainRepositoryImpl.planFriendContactSync(
            pkg = "com.ojhdt.parabox.extension.qq",
            connectionId = 3L,
            existingContacts = existing,
            incomingFriends = emptyList(),
        )
        assertEquals(0, plan.totalChanges)
    }
}
