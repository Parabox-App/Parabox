package com.ojhdtapp.parabox.ui.message

import android.net.Uri
import com.google.android.gms.maps.model.LatLng
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.core.util.PlaceCandidate
import com.ojhdtapp.parabox.data.local.entity.ChatTagsUpdate
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.domain.model.filter.ChatFilter
import com.ojhdtapp.parabox.domain.model.filter.MessageFilter
import com.ojhdtapp.parabox.ui.base.UiEvent
import com.ojhdtapp.parabox.ui.message.chat.AudioRecorderState
import com.ojhdtapp.parabox.ui.message.chat.EditAreaMode
import com.ojhdtapp.parabox.ui.message.chat.ToolbarState
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxLocation
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import java.io.File

sealed interface MessagePageEvent : UiEvent {
    data class AddOrRemoveSelectedChatFilter(val filter: ChatFilter) : MessagePageEvent
    data class UpdateSelectedChatFilter(val list: List<ChatFilter>) : MessagePageEvent
    data class OpenEnabledChatFilterDialog(val open: Boolean) : MessagePageEvent
    sealed interface ChatUpdate : MessagePageEvent
    data class UpdateChatUnreadMessagesNum(val chatId: Long, val value: Int, val oldValue: Int) : ChatUpdate
    data class UpdateChatHide(val chatId: Long, val value: Boolean, val oldValue: Boolean) : ChatUpdate
    data class UpdateChatPin(val chatId: Long, val value: Boolean, val oldValue: Boolean) : ChatUpdate
    data class UpdateChatArchive(val chatId: Long, val value: Boolean, val oldValue: Boolean) : ChatUpdate
    data class UpdateChatTags(val chatId: Long, val value: List<String>, val oldValue: List<String>) : ChatUpdate
    data class UpdateChatNotificationEnabled(val chatId: Long, val value: Boolean, val oldValue: Boolean) : ChatUpdate
    data class UpdateChatBasicInfo(
        val chatId: Long,
        val name: String,
        val avatar: ParaboxResourceInfo,
        val oldName: String?,
        val oldAvatar: ParaboxResourceInfo,
        val customAvatarSourceUri: Uri? = null,
    ) : MessagePageEvent
    data class DeleteCompiledChat(
        val chatId: Long,
        val onSuccess: () -> Unit = {},
    ) : MessagePageEvent
    data class ShowChatDetail(val chatId: Long, val detail: Chat): MessagePageEvent
    data class UpdateEditingChatTags(val obj: ChatTagsUpdate?): MessagePageEvent
    data class LoadMessage(val chat: Chat, val scrollToMessageId: Long? = null): MessagePageEvent
    data object ClearEntryUnreadCount : MessagePageEvent
    data class ApplyRestoredDraft(
        val chatId: Long,
        val text: String,
        val quoteReply: ChatPageUiModel.MessageWithSender?,
        val atMentions: List<Contact>,
    ) : MessagePageEvent
    data class OpenEditArea(val open: Boolean): MessagePageEvent
    data class OpenInfoArea(val open: Boolean) : MessagePageEvent
    data class UpdateInfoAreaRealTimeChat(val chat: Chat?, val loadState: LoadState): MessagePageEvent
    data class AppendEditAreaInput(val input: String): MessagePageEvent
    data class InsertAtMention(val contact: Contact): MessagePageEvent
    @Deprecated("Use AppendEditAreaInput instead")
    data class UpdateEditAreaInput(val input: String): MessagePageEvent
    data class ToggleToolbar(val toolbar: ToolbarState): MessagePageEvent
    data class SetMemePanelExpanded(val expanded: Boolean): MessagePageEvent
    data class UpdateEditAreaMode(val mode: EditAreaMode): MessagePageEvent
    data class UpdateAudioRecorderState(val state: AudioRecorderState): MessagePageEvent
    data object ConsumeAudioPlayButtonAnimation : MessagePageEvent
    data class ExpandImagePreviewerMenu(val expand: Boolean): MessagePageEvent
    data class ExpandImagePreviewerToolbar(val expand: Boolean): MessagePageEvent
    data class UpdateImagePreviewerSnapshotList(val list: List<MessagePageState.ImagePreviewerState.ImagePreviewerItem>, val targetElementIndex: Int) : MessagePageEvent
    data class UpdateInfoMediaSnapshotList(val list: List<MessagePageState.InfoAreaState.InfoMediaItem>) : MessagePageEvent
    data class UpdateInfoFileSnapshotList(val list: List<MessagePageState.InfoAreaState.InfoFileItem>) : MessagePageEvent
    data class DownloadFile(val file: com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile, val messageId: Long? = null) : MessagePageEvent
    data class DownloadVideo(val video: com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo, val messageId: Long? = null) : MessagePageEvent
    data class UploadFileToGoogleDrive(val file: com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile, val messageId: Long? = null) : MessagePageEvent
    data class PauseTransfer(val taskId: String) : MessagePageEvent
    data class ResumeTransfer(val taskId: String) : MessagePageEvent
    data class OpenDownloadedFile(val uri: String, val mimeType: String) : MessagePageEvent
    data class UpdateTransferTaskMap(val map: Map<String, com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity>) : MessagePageEvent
    data class AddMeme(val meme: Uri, val onSuccess: (path: File) -> Unit, val onFailure: () -> Unit): MessagePageEvent
    data class AddImagesToMeme(val images: List<ParaboxImage>) : MessagePageEvent
    data class UpdateMemeList(val list: List<Uri>) : MessagePageEvent
    data class RemoveMeme(val meme: Uri, val onSuccess: () -> Unit, val onFailure: () -> Unit): MessagePageEvent
    data class SaveImageToLocal(
        val image: ParaboxImage,
        val onSuccess: (path: File) -> Unit = {},
        val onFailure: () -> Unit = {},
    ) : MessagePageEvent
    data class SaveImagesToLocal(val images: List<ParaboxImage>) : MessagePageEvent
    data class CopyTextToClipboard(val text: String) : MessagePageEvent
    data class CopyImageToClipboard(val image: ParaboxImage) : MessagePageEvent
    data class ChooseImageUri(val imageUri: Uri): MessagePageEvent
    data class ChooseQuoteReply(val model: ChatPageUiModel.MessageWithSender?): MessagePageEvent
    data class ShowVoicePermissionDeniedDialog(val open: Boolean): MessagePageEvent
    data class ShowLocationPermissionDeniedDialog(val open: Boolean): MessagePageEvent
    data class UpdateAvailableSubChats(
        val subChats: List<Chat>,
        val extensionNames: Map<Long, String>,
        val defaultSelected: Chat?,
    ) : MessagePageEvent
    data class SelectSubChatRole(val subChat: Chat) : MessagePageEvent
    data class ShowSubChatRoleDialog(val show: Boolean) : MessagePageEvent
    data class UpdateIconShrink(val shouldShrink: Boolean): MessagePageEvent
    data object SendMessage: MessagePageEvent
    data class SendAudioMessage(val audioFile: File, val durationMs: Long = 0L): MessagePageEvent
    data class SendMemeMessage(val imageUri: Uri): MessagePageEvent
    data class SendFileMessage(val fileUri: Uri, val size: Long, val name: String): MessagePageEvent
    data class RetrySendMessage(val message: Message): MessagePageEvent
    data class DeleteFailedMessage(val messageId: Long): MessagePageEvent
    data class UpdateRecordedAudio(val file: File?, val durationMs: Long): MessagePageEvent
    data class UpdateMessageSendStatus(
        val messageId: Long,
        val status: MessagePageState.MessageSendStatus?,
    ): MessagePageEvent
    data class UpdateHistorySyncState(
        val chatId: Long,
        val status: com.ojhdtapp.parabox.ui.message.chat.HistorySyncStatus,
    ): MessagePageEvent
    data class ShowSendErrorNotice(val message: String): MessagePageEvent
    data class AddOrRemoveSelectedMessage(val msg: Message) : MessagePageEvent
    data object ClearSelectedMessage : MessagePageEvent
    data class UpdateLocation(val location: LatLng): MessagePageEvent
    data class UpdateSelectedLocation(val location: LatLng): MessagePageEvent
    data class UpdateSelectedLocationAddress(val address: String, val loadState: LoadState): MessagePageEvent
    data class UpdateLocationSearchQuery(val query: String): MessagePageEvent
    data class UpdateLocationSearchCandidates(
        val candidates: List<PlaceCandidate>,
        val isSearching: Boolean,
        val showDropdown: Boolean,
    ): MessagePageEvent
    data class SelectPlaceCandidate(val candidate: PlaceCandidate): MessagePageEvent
    data class ApplyResolvedPlace(
        val location: LatLng,
        val name: String,
        val address: String,
    ): MessagePageEvent
    data object ClearLocationSearch: MessagePageEvent
    data class OpenLocationPreviewer(val location: ParaboxLocation): MessagePageEvent
    data object CloseLocationPreviewer: MessagePageEvent
    data class OpenImageEditor(val uri: Uri): MessagePageEvent
    data object CloseImageEditor: MessagePageEvent
    data class UpdateTranslationsMap(
        val map: Map<Long, com.ojhdtapp.parabox.domain.service.translation.MessageTranslationUiState>,
    ) : MessagePageEvent
    data class UpdateDetectedLanguagesMap(val map: Map<Long, String>) : MessagePageEvent
    data class TranslateMessage(
        val message: Message,
        val forceCloud: Boolean = false,
        val forceRetranslate: Boolean = false,
    ) : MessagePageEvent
    data class ToggleTranslationVisibility(val messageId: Long) : MessagePageEvent
    data class IgnoreTranslationLanguage(val langCode: String) : MessagePageEvent
    data class MessageEnteredViewport(val message: Message) : MessagePageEvent
    data class ReplaceChosenImageUri(val oldUri: Uri, val newUri: Uri): MessagePageEvent
    data class ExpandLocationPreviewerMenu(val expand: Boolean): MessagePageEvent
    data class LoadForwardMessage(
        val messageId: Long,
        val extensionId: Long,
        val forwardId: String,
    ) : MessagePageEvent
    data class OnForwardMessageLoaded(
        val forwardId: String,
        val loaded: com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward,
    ) : MessagePageEvent
    data class OnForwardMessageLoadFailed(
        val forwardId: String,
        val errorMessage: String,
    ) : MessagePageEvent
    data class OpenForwardViewer(
        val messageId: Long,
        val extensionId: Long,
        val forward: com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward,
    ) : MessagePageEvent
    data object PopForwardViewer : MessagePageEvent
    data object CloseForwardViewer : MessagePageEvent
    data class StartForwardMessages(
        val messages: List<Message>,
        val askModeIfMultiple: Boolean = true,
    ) : MessagePageEvent
    data class SelectForwardMode(val mode: MessagePageState.ForwardMode) : MessagePageEvent
    data class UpdateForwardChatPickerQuery(val query: String) : MessagePageEvent
    data class UpdateForwardChatPickerData(
        val chats: List<Chat>,
        val loadState: LoadState,
    ) : MessagePageEvent
    data class ConfirmForwardToChat(val targetChat: Chat) : MessagePageEvent
    data object DismissForwardFlow : MessagePageEvent
    data class QueryLatestMessageSenderOfChatWithCache(val senderId: Long): MessagePageEvent {
        override val lock: Boolean
            get() = true
    }
    data class QueryAtTargetWithCache(val pkg: String, val uid: String) : MessagePageEvent {
        override val lock: Boolean
            get() = true
    }

    data class ToggleChatSearch(val active: Boolean) : MessagePageEvent
    data class UpdateChatSearchQuery(val query: String) : MessagePageEvent
    data object SubmitChatSearch : MessagePageEvent
    data class UpdateChatSearchSenderFilter(val filter: MessageFilter.SenderFilter) : MessagePageEvent
    data class UpdateChatSearchDateFilter(val filter: MessageFilter.DateFilter) : MessagePageEvent
    data class UpdateChatSearchContentTypeFilter(val filter: MessageFilter.ContentTypeFilter) : MessagePageEvent
    data class UpdateChatSearchExtensionFilter(val filter: MessageFilter.ExtensionFilter) : MessagePageEvent
    data class UpdateChatSearchAvailableExtensions(val extensions: List<Pair<Long, String>>) : MessagePageEvent
    data class UpdateChatSearchLocalResult(
        val results: List<ChatPageUiModel.MessageWithSender>,
        val loadState: LoadState,
    ) : MessagePageEvent
    data class UpdateChatSearchRemoteResult(
        val results: List<ChatPageUiModel.MessageWithSender>,
        val loadState: LoadState,
        val errorMessage: String? = null,
    ) : MessagePageEvent
    data class JumpToMessage(
        val messageId: Long,
        val uid: String,
        val timestamp: Long,
    ) : MessagePageEvent
    data class ToggleFavoriteMessage(val message: Message) : MessagePageEvent
    data class BatchFavoriteMessages(val messages: List<Message>) : MessagePageEvent
    data class UpdateFavoritedMessageIds(val messageIds: Set<Long>) : MessagePageEvent
}
