package com.ojhdtapp.parabox.ui.message

import androidx.compose.material3.SnackbarHostState
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.Converters
import com.ojhdtapp.parabox.data.local.entity.ChatEntity
import com.ojhdtapp.parabox.data.repository.ChatRepositoryImpl
import com.ojhdtapp.parabox.domain.use_case.UpdateChat
import com.ojhdtapp.parabox.domain.util.GsonParser
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatUndoTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val original = ChatEntity(
        name = "Test", avatar = ParaboxResourceInfo.ParaboxEmptyInfo, latestMessageId = null,
        tags = emptyList(), subChatIds = emptyList(), type = 1, pkg = "test", uid = "chat",
        extensionId = null, chatId = 42L,
    )

    private fun checkUpdate(
        event: MessagePageEvent.ChatUpdate,
        changed: ChatEntity,
        initial: ChatEntity = original,
        undo: Boolean = true,
    ) {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .addTypeConverter(Converters(GsonParser()))
            .build()
        try {
            db.chatDao.insertChat(initial)
            val update = UpdateChat(ChatRepositoryImpl(context, db))
            runBlocking {
                coroutineScope {
                    lateinit var effect: MessagePageEffect.ShowSnackBar
                    val handler = ChatUpdateHandler(context, update, this) { effect = it }
                    // The original event must have finished before the user taps Undo.
                    launch { handler.handle(event) }.join()
                    assertEquals(changed, db.chatDao.getChatByIdWithoutObserve(initial.chatId))
                    val host = SnackbarHostState()
                    val display = launch(start = CoroutineStart.UNDISPATCHED) { host.showMessage(effect) }
                    val snackbar = checkNotNull(host.currentSnackbarData)
                    assertEquals(context.getString(R.string.cancel), snackbar.visuals.actionLabel)
                    if (undo) snackbar.performAction() else snackbar.dismiss()
                    display.join()
                    assertNull(host.currentSnackbarData)
                }
                assertEquals(if (undo) initial else changed, db.chatDao.getChatByIdWithoutObserve(initial.chatId))
            }
        } finally {
            db.close()
        }
    }

    @Test fun undoSwipeArchive() = checkUpdate(
        MessagePageEvent.UpdateChatArchive(42, true, false), original.copy(isArchived = true),
    )

    @Test fun undoSwipeUnarchive() = checkUpdate(
        MessagePageEvent.UpdateChatArchive(42, false, true), original, original.copy(isArchived = true),
    )

    @Test fun undoSwipeMarkDone() = checkUpdate(
        MessagePageEvent.UpdateChatHide(42, true, false), original.copy(isHidden = true),
    )

    @Test fun dismissKeepsAction() = checkUpdate(
        MessagePageEvent.UpdateChatHide(42, true, false), original.copy(isHidden = true), undo = false,
    )

    @Test fun undoMuteDoesNotArchive() = checkUpdate(
        MessagePageEvent.UpdateChatNotificationEnabled(42, false, true), original.copy(isNotificationEnabled = false),
    )

    @Test fun undoOtherChatActions() {
        checkUpdate(MessagePageEvent.UpdateChatPin(42, true, false), original.copy(isPinned = true))
        checkUpdate(MessagePageEvent.UpdateChatUnreadMessagesNum(42, 0, 3), original, original.copy(unreadMessageNum = 3))
        checkUpdate(MessagePageEvent.UpdateChatTags(42, listOf("tag"), emptyList()), original.copy(tags = listOf("tag")))
    }
}
