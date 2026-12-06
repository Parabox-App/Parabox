package com.ojhdtapp.parabox.ui.file

import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity
import com.ojhdtapp.parabox.domain.model.Chat

sealed interface FilePageEvent {
    data class UpdateSearchQuery(val query: String) : FilePageEvent
    data class SetSearchActive(val active: Boolean) : FilePageEvent
    data class SelectSearchCategory(val category: WorkFileCategory) : FilePageEvent
    data class SelectSearchConnection(val connectionId: Long?) : FilePageEvent
    data class SelectSearchChat(val chat: Chat?) : FilePageEvent
    data class OpenChatPickerDialog(val open: Boolean) : FilePageEvent
    data class UpdateChatPickerQuery(val query: String) : FilePageEvent

    data class SelectTransferFilter(val filter: TransferFilterTab) : FilePageEvent
    data class SetTransferBlockExpanded(val expanded: Boolean) : FilePageEvent
    data class SelectRecentCategory(val category: WorkFileCategory) : FilePageEvent
    data class ShowItemDetail(val item: WorkMediaItem?) : FilePageEvent
    data class ShowTaskDetail(val task: TransferTaskEntity?) : FilePageEvent

    data class DownloadItem(val item: WorkMediaItem) : FilePageEvent
    data class UploadItemToGoogleDrive(val item: WorkMediaItem) : FilePageEvent

    data class PauseTransfer(val taskId: String) : FilePageEvent
    data class ResumeTransfer(val taskId: String) : FilePageEvent
    data class CancelTransfer(val taskId: String) : FilePageEvent
    data class DeleteTransfer(val taskId: String) : FilePageEvent
    data object ClearCompletedTransfers : FilePageEvent
    data class OpenCompletedTask(val task: TransferTaskEntity) : FilePageEvent
    data class ShareCompletedTask(val task: TransferTaskEntity) : FilePageEvent

    data class OnGoogleSignInResult(val account: GoogleSignInAccount?) : FilePageEvent
    data object RefreshGoogleDrive : FilePageEvent
    data object SignOutGoogleDrive : FilePageEvent
    data object RefreshOneDrive : FilePageEvent
    data object SignOutOneDrive : FilePageEvent
}

sealed class FilePageUiEvent {
    data class ShowSnackBar(val message: String) : FilePageUiEvent()
}
