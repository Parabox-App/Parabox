package com.ojhdtapp.parabox.ui.message

import android.content.Context
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.use_case.UpdateChat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ChatUpdateHandler(
    private val context: Context,
    private val update: UpdateChat,
    private val viewModelScope: CoroutineScope,
    private val show: (MessagePageEffect.ShowSnackBar) -> Unit,
) {
    suspend fun handle(event: MessagePageEvent.ChatUpdate) = when (event) {
        is MessagePageEvent.UpdateChatArchive -> apply(event.chatId, event.value, event.oldValue, update::archive)
        is MessagePageEvent.UpdateChatHide -> apply(event.chatId, event.value, event.oldValue, update::hide)
        is MessagePageEvent.UpdateChatPin -> apply(event.chatId, event.value, event.oldValue, update::pin)
        is MessagePageEvent.UpdateChatTags -> apply(event.chatId, event.value, event.oldValue, update::tags)
        is MessagePageEvent.UpdateChatNotificationEnabled ->
            apply(event.chatId, event.value, event.oldValue, update::notificationEnabled)
        is MessagePageEvent.UpdateChatUnreadMessagesNum ->
            apply(event.chatId, event.value, event.oldValue, update::unreadMessagesNum)
    }

    private suspend fun <T> apply(chatId: Long, value: T, oldValue: T, write: (Long, T) -> Boolean) {
        if (!withContext(Dispatchers.IO) { write(chatId, value) }) {
            reportFailure()
            return
        }
        show(
            MessagePageEffect.ShowSnackBar(
                message = context.getString(R.string.msg_action_succeeded),
                label = context.getString(R.string.cancel),
                callback = {
                    // The event coroutine has already completed when the user taps Undo.
                    viewModelScope.launch(Dispatchers.IO) {
                        if (!write(chatId, oldValue)) reportFailure()
                    }
                },
            )
        )
    }

    private fun reportFailure() {
        show(MessagePageEffect.ShowSnackBar(context.getString(R.string.msg_action_failed)))
    }
}
