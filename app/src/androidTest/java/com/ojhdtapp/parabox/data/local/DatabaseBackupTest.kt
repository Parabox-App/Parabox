package com.ojhdtapp.parabox.data.local

import android.content.Context
import android.content.ContextWrapper
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ojhdtapp.parabox.data.local.entity.ChatEntity
import com.ojhdtapp.paraboxdevelopmentkit.model.chat.ParaboxChat
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseBackupTest {
    @Test
    fun exportsLiveWalAndAppliesRestoreOnNextOpen() = runBlocking {
        withIsolatedDatabase { context, directory, db ->
            val dao = db.chatDao
            val savedId = dao.insertChat(chat("saved"))
            val file = File(directory, "backup.sqlite3")
            DatabaseBackup.export(context, db, Uri.fromFile(file))
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { backup ->
                backup.rawQuery("SELECT uid FROM chat_entity", null).use {
                    check(it.moveToFirst())
                    assertEquals("saved", it.getString(0))
                }
            }

            val newerId = dao.insertChat(chat("newer"))
            DatabaseBackup.stageRestore(context, Uri.fromFile(file))
            assertEquals("newer", dao.getChatByIdWithoutObserve(newerId)?.uid)
            db.close()

            val restored = DatabaseBackup.openDatabase(context)
            try {
                assertEquals("saved", restored.chatDao.getChatByIdWithoutObserve(savedId)?.uid)
                assertNull(restored.chatDao.getChatByIdWithoutObserve(newerId))
            } finally {
                restored.close()
            }
        }
    }

    @Test
    fun rejectsAnUnrelatedSqliteFileAndKeepsLiveDatabase() = runBlocking {
        withIsolatedDatabase { context, directory, db ->
            val chatId = db.chatDao.insertChat(chat("keep"))
            val unrelated = File(directory, "unrelated.sqlite3")
            SQLiteDatabase.openOrCreateDatabase(unrelated, null).use {
                it.execSQL("CREATE TABLE unrelated (id INTEGER PRIMARY KEY)")
            }

            try {
                DatabaseBackup.stageRestore(context, Uri.fromFile(unrelated))
                error("An unrelated database was accepted")
            } catch (_: android.database.sqlite.SQLiteException) {
                // The file has no Room identity table.
            }
            db.close()

            val reopened = DatabaseBackup.openDatabase(context)
            try {
                assertEquals("keep", reopened.chatDao.getChatByIdWithoutObserve(chatId)?.uid)
            } finally {
                reopened.close()
            }
        }
    }

    private suspend fun withIsolatedDatabase(
        test: suspend (Context, File, AppDatabase) -> Unit,
    ) {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = kotlin.io.path.createTempDirectory(target.cacheDir.toPath(), "backup-test-").toFile()
        val context = object : ContextWrapper(target) {
            override fun getDatabasePath(name: String): File = File(directory, name)
        }
        val db = DatabaseBackup.openDatabase(context)
        try {
            test(context, directory, db)
        } finally {
            if (db.isOpen) db.close()
            directory.deleteRecursively()
        }
    }

    private fun chat(uid: String) = ChatEntity(
        name = uid,
        avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
        latestMessageId = null,
        tags = emptyList(),
        subChatIds = emptyList(),
        type = ParaboxChat.TYPE_PRIVATE,
        pkg = "test",
        uid = uid,
        extensionId = 1,
    )
}
