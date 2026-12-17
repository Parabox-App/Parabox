package com.ojhdtapp.parabox.ui

import android.net.Uri
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.domain.model.ChangeLog
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.parabox.domain.model.QueryMessage
import com.ojhdtapp.parabox.domain.model.RecentQuery
import com.ojhdtapp.parabox.domain.model.filter.ChatFilter
import com.ojhdtapp.parabox.domain.model.filter.MessageFilter
import com.ojhdtapp.parabox.ui.base.UiState
import com.ojhdtapp.parabox.ui.theme.AppFont
import com.ojhdtapp.parabox.ui.theme.AvatarShape
import com.ojhdtapp.parabox.ui.theme.ChineseFont
import com.ojhdtapp.parabox.ui.theme.Theme

data class MainSharedState(
    val datastore: DataStore = DataStore(),
    val search: Search = Search(),
    val openDrawer:OpenDrawer = OpenDrawer(),
    val openBottomSheet: OpenBottomSheet = OpenBottomSheet(),
    val openMainDialog: Boolean = false,
    val accountPanel: AccountPanelState = AccountPanelState(),
    val newChatSheet: NewChatSheetState = NewChatSheetState(),
    val contactPicker: ContactPicker = ContactPicker(),
    val chatPicker: ChatPicker = ChatPicker(),
    val openDateRangePicker: Boolean = false,
    val contactDetailDialogState: ContactDetailDialogState = ContactDetailDialogState(),
    val changeLogBottomSheetState: ChangeLogBottomSheetState = ChangeLogBottomSheetState(),
    val chatViewportAspectRatio: Float? = null,
): UiState{
    data class DataStore(
        val messageBadgeNum: Int = 0,
        val localName: String = "User",
        val localAvatarUri: Uri = Uri.EMPTY,
        val enabledChatFilterList: List<ChatFilter> = emptyList(),

        val enableMarqueeEffectOnChatName: Boolean = false,
        val enableSwipeToDismiss: Boolean = true,
        val displayAvatarOnTopAppBar: Boolean = true,
        val displayTimeOnEachMsg: Boolean = false,
        val enableInnerBrowser: Boolean = true,
        val enableEntityExtraction: Boolean = true,
        val enableTranslation: Boolean = false,
        val autoTranslateIncoming: Boolean = false,
        val translationDisplayMode: DataStoreKeys.TranslationDisplayMode = DataStoreKeys.TranslationDisplayMode.INLINE_BILINGUAL,
        val translationEngineMode: DataStoreKeys.TranslationEngineMode = DataStoreKeys.TranslationEngineMode.HYBRID_ON_DEVICE_FIRST,
        val translationTargetLang: String = "",
        val translationIgnoredLangs: Set<String> = emptySet(),
        val translationWifiOnlyDownload: Boolean = true,
        val sendViaEnter: Boolean = false,
        val enableHistoryGapHeal: Boolean = true,
        val enableImageStack: Boolean = true,
        val displayVideoFileAsVideo: Boolean = true,
        val enableDynamicColor: Boolean = true,
        val useFloatingNavigation: Boolean = true,
        val disableCompactDrawer: Boolean = false,
        val enableStatusBarBlur: Boolean = true,
        val chatBackgroundUri: String = "",
        val chatBackgroundSeedColor: Int? = null,
        val chatBackgroundTopLuminance: Float? = null,
        val chatBackgroundBottomLuminance: Float? = null,
        val enableChatBackgroundMonet: Boolean = false,
        val enableChatBackgroundBlur: Boolean = true,
        val enableForegroundNotification: Boolean = false,
        val theme: Theme = Theme.WILLOW,
        val darkMode: DataStoreKeys.DarkMode = DataStoreKeys.DarkMode.FOLLOW_SYSTEM,
        val appFont: AppFont = AppFont.GOOGLE_SANS,
        val chineseFont: ChineseFont = ChineseFont.SYSTEM_DEFAULT,
        val avatarShape: AvatarShape = AvatarShape.CIRCLE,
    )
    data class Search(
        val query: String = "",
        val recentQuery: List<RecentQuery> = emptyList(),
        val recentQueryState: LoadState = LoadState.LOADING,
        val isActive: Boolean = false,
        val showRecent: Boolean = true,
        val message: MessageSearch = MessageSearch(),
        val contact: ContactSearch = ContactSearch(),
        val chat: ChatSearch = ChatSearch(),
    ){
        data class MessageSearch(
            val loadState: LoadState = LoadState.LOADING,
            val result: List<QueryMessage> = emptyList(),
            val filterList: List<MessageFilter> = listOf(MessageFilter.SenderFilter.All, MessageFilter.ChatFilter.All, MessageFilter.DateFilter.All),
            val filterResult: List<QueryMessage> = emptyList()
        )
        data class ContactSearch(
            val loadState: LoadState = LoadState.LOADING,
            val result: List<Contact> = emptyList(),
        )

        data class ChatSearch(
            val loadState: LoadState = LoadState.LOADING,
            val result: List<Chat> = emptyList(),
            val enabledFilterList: List<ChatFilter> = emptyList(),
            val filterResult: List<Chat> = emptyList()
        )
    }

    data class OpenDrawer(
        val open: Boolean = false,
        val snap: Boolean = false,
    )

    data class OpenBottomSheet(
        val open: Boolean = false,
        val snap: Boolean = false,
    )

    data class ContactPicker(
        val showDialog: Boolean = false,
        val loadState: LoadState = LoadState.LOADING,
        val query: String = "",
        val result: List<Contact> = emptyList(),
    )

    data class ChatPicker(
        val showDialog: Boolean = false,
        val loadState: LoadState = LoadState.LOADING,
        val query: String = "",
        val result: List<Chat> = emptyList(),
    )

    data class ContactDetailDialogState(
        val contactWithExtensionInfo: ContactWithExtensionInfo? = null,
        val relativeChatList: List<Chat> = emptyList(),
        val loadState: LoadState = LoadState.LOADING,
    )

    data class ChangeLogBottomSheetState(
        val showBottomSheet: Boolean = false,
        val loadState: LoadState = LoadState.LOADING,
        val data: List<ChangeLog> = emptyList()
    )

    enum class ConnectionStatusKind {
        ACTIVE,
        STANDBY,
        CONNECTING,
        RECONNECTING,
        ERROR,
        STOPPED,
    }

    data class ConnectionAccountItem(
        val connectionId: Long,
        val alias: String,
        val extensionName: String,
        val pkg: String,
        val status: ConnectionStatusKind,
        val statusMessage: String = "",
        val accountName: String? = null,
        val accountAvatarUri: String? = null,
        val isLoadingAccount: Boolean = false,
    )

    data class AccountPanelState(
        val connections: List<ConnectionAccountItem> = emptyList(),
    )

    enum class NewChatSheetTab {
        START_CHAT,
        COMPILE_CHAT,
    }

    data class NewChatSheetState(
        val visible: Boolean = false,
        val initialTab: NewChatSheetTab = NewChatSheetTab.START_CHAT,
        val editingChat: Chat? = null,
        val contacts: List<Contact> = emptyList(),
        val chats: List<Chat> = emptyList(),
        val extensionNameMap: Map<Long, String> = emptyMap(),
        val isSubmitting: Boolean = false,
        val errorMessage: String? = null,
    )
}
