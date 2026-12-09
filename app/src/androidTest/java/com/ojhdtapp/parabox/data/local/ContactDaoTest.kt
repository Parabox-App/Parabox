package com.ojhdtapp.parabox.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ojhdtapp.parabox.data.local.entity.ConnectionInfoEntity
import com.ojhdtapp.parabox.data.local.entity.ContactEntity
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContactDaoTest {
    @Test
    fun contactDetailsStillLoadAfterConnectionIsDeleted() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val connectionId = db.connectionInfoDao.insertConnectionInfo(
                ConnectionInfoEntity(
                    alias = "Account",
                    name = "Extension",
                    type = ConnectionInfoType.Extend.ordinal,
                    extra = JSONObject(),
                    pkg = "example.extension",
                )
            )
            val contactId = db.contactDao.insertContact(
                ContactEntity(
                    name = "Alice",
                    avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
                    pkg = "example.extension",
                    uid = "alice",
                    connectionId = connectionId,
                )
            )

            val linked = checkNotNull(db.contactDao.getContactWithExtensionInfoById(contactId))
                .toContactWithExtensionInfo()
            assertEquals("Account", linked.connectionInfo?.alias)

            assertEquals(1, db.connectionInfoDao.deleteConnectionInfoById(connectionId))

            val unlinked = checkNotNull(db.contactDao.getContactWithExtensionInfoById(contactId))
                .toContactWithExtensionInfo()
            assertEquals(contactId, unlinked.contact.contactId)
            assertEquals("Alice", unlinked.contact.name)
            assertEquals("alice", unlinked.contact.uid)
            assertNull(unlinked.connectionInfo)
            assertNull(db.contactDao.getContactWithExtensionInfoById(-1))
        } finally {
            db.close()
        }
    }
}
