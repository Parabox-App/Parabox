package com.ojhdtapp.parabox.ui.message

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.text.input.TextFieldValue
import com.google.android.gms.maps.model.LatLng
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.core.util.PlaceCandidate
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.data.local.entity.ChatTagsUpdate
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.domain.model.filter.ChatFilter
import com.ojhdtapp.parabox.domain.model.filter.MessageFilter
import com.ojhdtapp.parabox.ui.base.UiState
import com.ojhdtapp.parabox.ui.message.chat.AudioRecorderState
import com.ojhdtapp.parabox.ui.message.chat.EditAreaMode
import com.ojhdtapp.parabox.ui.message.chat.ToolbarState
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxLocation
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class MessagePageState(
    val chatDetail: ChatDetail = ChatDetail(),
    val openEnabledChatFilterDialog: Boolean = false,
    val editingChatTags: ChatTagsUpdate? = null,
    val chatLatestMessageSenderCache: Map<Long, Resource<Contact>> = emptyMap(),
    val selectedChatFilterLists: List<ChatFilter> = listOf(ChatFilter.Normal),
): UiState{

    sealed interface MessageSendStatus {
        data object Sending : MessageSendStatus
        data object Sent : MessageSendStatus
        data class Failed(val errorMessage: String) : MessageSendStatus
    }

    data class ChatDetail(
        // the chat that is currently being viewed, but will not follow the latest database update
        val chat: Chat? = null,
        val entryUnreadCount: Int = 0,
        val selectedMessageList: List<Message> = emptyList(),
        val openDeleteMessageConfirmDialog: Boolean = false,
        val imagePreviewerState: ImagePreviewerState = ImagePreviewerState(),
        val imageEditorState: ImageEditorOverlayState = ImageEditorOverlayState(),
        val locationPreviewerState: LocationPreviewerState = LocationPreviewerState(),
        val forwardViewerState: ForwardViewerState = ForwardViewerState(),
        val loadingForwardIds: Set<String> = emptySet(),
        val forwardErrors: Map<String, String> = emptyMap(),
        val editAreaState: EditAreaState = EditAreaState(),
        val infoAreaState: InfoAreaState = InfoAreaState(),
        val chatSearchState: ChatSearchState = ChatSearchState(),
        val atCache: Map<String, Resource<Contact>> = emptyMap(),
        val sendingStates: Map<Long, MessageSendStatus> = emptyMap(),
        val transferTasksByResourceKey: Map<String, com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity> = emptyMap(),
        val historySyncState: com.ojhdtapp.parabox.ui.message.chat.HistorySyncStatus = com.ojhdtapp.parabox.ui.message.chat.HistorySyncStatus.IDLE,
        val animateAudioPlayButtonUri: String? = null,
        val forwardState: ForwardState = ForwardState(),
        val translationsByMessageId: Map<Long, com.ojhdtapp.parabox.domain.service.translation.MessageTranslationUiState> = emptyMap(),
        val detectedLanguagesByMessageId: Map<Long, String> = emptyMap(),
        val favoritedMessageIds: Set<Long> = emptySet(),
    )

    data class EditAreaState @OptIn(ExperimentalFoundationApi::class) constructor(
        val expanded: Boolean = false,
        val input: TextFieldState = TextFieldState(""),
        val memeList: List<Uri> = emptyList(),
        val chosenImageList: List<Uri> = emptyList(),
        val chosenAtId: Long? = null,
        val pendingAtMentions: List<Contact> = emptyList(),
        val chosenQuoteReply: ChatPageUiModel.MessageWithSender? = null,
        val showVoicePermissionDeniedDialog: Boolean = false,
        val showLocationPermissionDeniedDialog: Boolean = false,
        val audioRecorderState: AudioRecorderState = AudioRecorderState.Ready,
        val recordedAudioFile: File? = null,
        val recordedAudioDurationMs: Long = 0L,
        val locationPickerState: LocationPickerState = LocationPickerState(),
        val toolbarState: ToolbarState = ToolbarState.Tools,
        val memePanelExpanded: Boolean = false,
        val iconShrink: Boolean = false,
        val mode: EditAreaMode = EditAreaMode.NORMAL,
        val availableSubChats: List<Chat> = emptyList(),
        val selectedSubChat: Chat? = null,
        val showSubChatRoleDialog: Boolean = false,
        val subChatExtensionNames: Map<Long, String> = emptyMap(),
    )

    data class ImageEditorOverlayState(
        val visible: Boolean = false,
        val targetUri: Uri? = null,
    )

    data class InfoAreaState(
        val expanded: Boolean = false,
        val realTimeChat: Chat? = null,
        val loadState: LoadState = LoadState.LOADING,
        val mediaSnapshotList: List<InfoMediaItem> = emptyList(),
        val fileSnapshotList: List<InfoFileItem> = emptyList(),
    ) {
        data class InfoFileItem(
            val file: ParaboxFile,
            val elementId: Long,
            val indexInPaging: Int,
            val timestamp: Long = 0L,
            val senderName: String = "",
        )

        sealed interface InfoMediaItem {
            val elementId: Long
            val indexInPaging: Int

            data class Image(
                val image: ParaboxImage,
                override val elementId: Long,
                override val indexInPaging: Int,
            ) : InfoMediaItem

            data class Video(
                val video: ParaboxVideo,
                override val elementId: Long,
                override val indexInPaging: Int,
            ) : InfoMediaItem
        }
    }

    data class ChatSearchState(
        val isActive: Boolean = false,
        val query: String = "",
        val senderFilter: MessageFilter.SenderFilter = MessageFilter.SenderFilter.All,
        val dateFilter: MessageFilter.DateFilter = MessageFilter.DateFilter.All,
        val contentTypeFilter: MessageFilter.ContentTypeFilter = MessageFilter.ContentTypeFilter.All,
        val extensionFilter: MessageFilter.ExtensionFilter = MessageFilter.ExtensionFilter.All,
        val availableExtensions: List<Pair<Long, String>> = emptyList(),
        val localLoadState: LoadState = LoadState.SUCCESS,
        val localResults: List<ChatPageUiModel.MessageWithSender> = emptyList(),
        val remoteLoadState: LoadState = LoadState.SUCCESS,
        val remoteResults: List<ChatPageUiModel.MessageWithSender> = emptyList(),
        val remoteErrorMessage: String? = null,
    ) {
        val hasActiveCriteria: Boolean
            get() = query.isNotBlank() ||
                senderFilter !is MessageFilter.SenderFilter.All ||
                dateFilter !is MessageFilter.DateFilter.All ||
                contentTypeFilter !is MessageFilter.ContentTypeFilter.All ||
                extensionFilter !is MessageFilter.ExtensionFilter.All
    }

    data class ImagePreviewerState(
        val showToolbar: Boolean = true,
        val expandMenu: Boolean = false,
        val imageSnapshotList: List<ImagePreviewerItem> = emptyList(),
        @Deprecated("use effect instead")
        val targetElementIndex: Int = -1,
    ) {
        data class ImagePreviewerItem(
            val image: ParaboxImage,
            val elementId: Long,
            val indexInPaging: Int,
        )
    }

    data class LocationPreviewerState(
        val visible: Boolean = false,
        val location: ParaboxLocation? = null,
        val expandMenu: Boolean = false,
    )

    data class ForwardViewerState(
        val visible: Boolean = false,
        val rootMessageId: Long = -1L,
        val extensionId: Long = -1L,
        val stack: List<com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward> = emptyList(),
    )

    enum class ForwardMode {
        INDIVIDUAL,
        MERGED,
    }

    data class ForwardState(
        val pendingMessages: List<Message> = emptyList(),
        val showModeDialog: Boolean = false,
        val mode: ForwardMode = ForwardMode.INDIVIDUAL,
        val showChatPickerDialog: Boolean = false,
        val chatPickerQuery: String = "",
        val chatPickerLoadState: LoadState = LoadState.LOADING,
        val allChats: List<Chat> = emptyList(),
        val isForwarding: Boolean = false,
    ) {
        val filteredChats: List<Chat>
            get() {
                val q = chatPickerQuery.trim()
                return if (q.isEmpty()) {
                    allChats
                } else {
                    allChats.filter {
                        it.name.contains(q, ignoreCase = true) ||
                            it.uid.contains(q, ignoreCase = true)
                    }
                }
            }
    }

    data class LocationPickerState(
        val currentLocation: LatLng = LatLng(0.0, 0.0),
        val selectedLocation: LatLng = LatLng(0.0, 0.0),
        val firstLocationGotten: Boolean = false,
        val selectedLocationName: String = "",
        val selectedLocationAddress: String = "",
        val selectedLocationAddressLoadState: LoadState = LoadState.LOADING,
        val searchQuery: String = "",
        val searchCandidates: List<PlaceCandidate> = emptyList(),
        val isSearching: Boolean = false,
        val showSearchDropdown: Boolean = false,
        val cameraMoveNonce: Int = 0,
    )
}