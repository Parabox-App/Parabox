package com.ojhdtapp.parabox.ui

import android.net.Uri
import androidx.datastore.preferences.core.Preferences
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.domain.model.ChangeLog
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.parabox.domain.model.QueryMessage
import com.ojhdtapp.parabox.domain.model.RecentQuery
import com.ojhdtapp.parabox.domain.model.filter.ChatFilter
import com.ojhdtapp.parabox.domain.model.filter.MessageFilter
import com.ojhdtapp.parabox.ui.base.UiEvent

sealed interface MainSharedEvent : UiEvent {

    data class UpdateDataStore(val value: MainSharedState.DataStore) : MainSharedEvent
    data class QueryInput(val input: String) : MainSharedEvent
    data class SearchConfirm(val input: String) : MainSharedEvent
    data object GetRecentQuery : MainSharedEvent
    data class GetRecentQueryDone(val res: List<RecentQuery>, val isSuccess: Boolean) : MainSharedEvent
    data class DeleteRecentQuery(val id: Long) : MainSharedEvent
    data class MessageSearchDone(val res: List<QueryMessage>, val isSuccess: Boolean) : MainSharedEvent
    data class ContactSearchDone(val res: List<Contact>, val isSuccess: Boolean) : MainSharedEvent
    data class ChatSearchDone(val res: List<Chat>, val isSuccess: Boolean) : MainSharedEvent
    data class TriggerSearchBar(val isActive: Boolean) : MainSharedEvent
    data class OpenDrawer(val open: Boolean, val snap: Boolean = false) : MainSharedEvent
    data class OpenBottomSheet(val open: Boolean, val snap: Boolean = false) : MainSharedEvent
    data object SearchAvatarClicked : MainSharedEvent
    data object DismissAccountPanel : MainSharedEvent
    data object RefreshAccountPanel : MainSharedEvent
    data class UpdateAccountPanelConnections(val connections: List<MainSharedState.ConnectionAccountItem>) : MainSharedEvent
    data class SelectAvatarUri(val uriString: String) : MainSharedEvent
    data class ApplyConnectionProfile(val name: String?, val avatarUri: String?) : MainSharedEvent
    data class PickCustomAvatar(val sourceUri: Uri) : MainSharedEvent
    data class UpdateLocalName(val name: String) : MainSharedEvent
    data class OpenNewChatSheet(
        val initialTab: MainSharedState.NewChatSheetTab = MainSharedState.NewChatSheetTab.START_CHAT,
        val editingChat: Chat? = null,
    ) : MainSharedEvent
    data object DismissNewChatSheet : MainSharedEvent
    data class UpdateNewChatSheetData(
        val contacts: List<Contact>,
        val chats: List<Chat>,
        val extensionNameMap: Map<Long, String>,
    ) : MainSharedEvent
    data class SubmitStartChat(
        val contacts: List<Contact>,
        val groupName: String?,
        val onSuccess: (Chat) -> Unit,
        val onError: ((String) -> Unit)? = null,
    ) : MainSharedEvent
    data class SubmitCompiledChat(
        val name: String,
        val customAvatarSourceUri: Uri?,
        val existingAvatar: com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo?,
        val subChatIds: List<Long>,
        val editingChatId: Long?,
        val onSuccess: (Chat) -> Unit,
    ) : MainSharedEvent
    data class UpdateNewChatSheetSubmission(
        val isSubmitting: Boolean,
        val errorMessage: String? = null,
        val dismiss: Boolean = false,
    ) : MainSharedEvent
    data class UpdateSearchDoneChatFilter(val filter: ChatFilter) : MainSharedEvent
    data class UpdateSearchDoneMessageFilter(val filter: MessageFilter) : MainSharedEvent
    data class PickChat(val onDone: (Chat?) -> Unit) : MainSharedEvent
    data class PickChatDone(val res: Chat?) : MainSharedEvent
    data class PickChatQueryInput(val input: String) : MainSharedEvent
    data class GetPickChatDone(val res: List<Chat>, val isSuccess: Boolean) : MainSharedEvent
    data class PickContact(val onDone: (Contact?) -> Unit) : MainSharedEvent
    data class PickContactDone(val res: Contact?) : MainSharedEvent
    data class PickContactQueryInput(val input: String) : MainSharedEvent
    data class GetPickContactDone(val res: List<Contact>, val isSuccess: Boolean) : MainSharedEvent
    data class PickDateRange(val onDone: (Pair<Long, Long>?) -> Unit) : MainSharedEvent
    data class PickDateRangeDone(val res: Pair<Long, Long>?) : MainSharedEvent
    data object PageListScrollBy : MainSharedEvent
    data class UpdateEnabledChatFilterList(val list: List<ChatFilter>) : MainSharedEvent
    data class OnChatFilterAdded(val filter: ChatFilter) : MainSharedEvent
    data class OnChatFilterRemoved(val filter: ChatFilter) : MainSharedEvent
    data class OnChatFilterListReordered(val fromIndex: Int, val toIndex: Int) : MainSharedEvent
    data class UpdateSettingSwitch(val key: Preferences.Key<Boolean>, val value: Boolean) : MainSharedEvent
    data class UpdateSettingMenu(val key: Preferences.Key<Int>, val value: Int) : MainSharedEvent
    data class UpdateSettingString(val key: Preferences.Key<String>, val value: String) : MainSharedEvent
    data class UpdateSettingStringSet(val key: Preferences.Key<Set<String>>, val value: Set<String>) : MainSharedEvent
    data class SaveChatBackground(val sourceUri: Uri) : MainSharedEvent
    data object ClearChatBackground : MainSharedEvent
    data class UpdateChatViewportAspectRatio(val aspectRatio: Float) : MainSharedEvent
    data class LoadContactDetailDialog(val contactId: Long) : MainSharedEvent
    data class LoadContactDetailDialogByPlatformInfo(
        val pkg: String,
        val uid: String,
        val fallbackName: String? = null,
        val chatId: Long? = null,
        val onNotFound: () -> Unit = {},
    ) : MainSharedEvent
    data class ShowContactDetailDialog(val contactWithExtensionInfo: ContactWithExtensionInfo) : MainSharedEvent
    data object DismissContactDetailDialog : MainSharedEvent
    data class UpdateContactRelativeChatList(val list: List<Chat>, val loadState: LoadState) : MainSharedEvent
    data class LoadMessage(val chat: Chat, val scrollToMessageId: Long? = null) : MainSharedEvent
    data class MenuNavigate(val target: MenuNavigateTarget) : MainSharedEvent
    data class SettingNavigate(val target: SettingNavigateTarget) : MainSharedEvent
    data class RootNavigate(val target: RootNavigateTarget) : MainSharedEvent
    data class ShowChangeLog(val show: Boolean): MainSharedEvent
    data class GetChangeLogDone(val res: List<ChangeLog>, val isSuccess: Boolean) : MainSharedEvent

}

enum class MenuNavigateTarget {
    Message, File, Contact
}

enum class SettingNavigateTarget {
    GENERAL, ADDONS, LABELS, APPEARANCE, NOTIFICATION, STORAGE, CLOUD, EXPERIMENTAL, HELP
}

enum class RootNavigateTarget {
    Menu, Setting
}