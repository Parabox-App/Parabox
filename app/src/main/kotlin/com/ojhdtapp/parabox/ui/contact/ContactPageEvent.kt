package com.ojhdtapp.parabox.ui.contact

import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.parabox.ui.base.UiEvent

sealed interface ContactPageEvent : UiEvent {
    data class LoadContactDetail(val contactWithExtensionInfo: ContactWithExtensionInfo) : ContactPageEvent
    data object ToggleFriendOnly : ContactPageEvent
    data class SetFriendOnly(val friendOnly: Boolean) : ContactPageEvent
    data class SelectConnectionFilter(val connectionId: Long?) : ContactPageEvent
    data object ResetFilters : ContactPageEvent
    data object RefreshContacts : ContactPageEvent
    data class SetRefreshing(val isRefreshing: Boolean) : ContactPageEvent
    data class UpdateContactRelativeChatList(val chatList: List<Chat>, val loadState: LoadState) : ContactPageEvent
}
