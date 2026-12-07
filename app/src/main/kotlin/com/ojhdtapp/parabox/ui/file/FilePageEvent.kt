package com.ojhdtapp.parabox.ui.file

import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.ojhdtapp.parabox.data.local.entity.AutomationRuleEntity
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity
import com.ojhdtapp.parabox.domain.model.Chat

sealed interface FilePageEvent {
    data class UpdateSearchQuery(val query: String) : FilePageEvent
    data class SetSearchActive(val active: Boolean) : FilePageEvent
    data class SelectSearchCategory(val category: WorkFileCategory) : FilePageEvent
    data class SelectSearchConnection(val connectionId: Long?) : FilePageEvent
    data class SelectSearchChat(val chat: Chat?) : FilePageEvent
    data class OpenChatPickerDialog(
        val open: Boolean,
        val target: ChatPickerTarget = ChatPickerTarget.SEARCH,
    ) : FilePageEvent
    data class UpdateChatPickerQuery(val query: String) : FilePageEvent

    data class SelectTransferFilter(val filter: TransferFilterTab) : FilePageEvent
    data class SetTransferBlockExpanded(val expanded: Boolean) : FilePageEvent
    data class SelectRecentCategory(val category: WorkFileCategory) : FilePageEvent
    data class SelectRecentChat(val chat: Chat?) : FilePageEvent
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

    data class OnGoogleSignInResult(
        val account: GoogleSignInAccount?,
        val errorMessage: String? = null,
    ) : FilePageEvent
    data object RefreshGoogleDrive : FilePageEvent
    data object SignOutGoogleDrive : FilePageEvent
    data object RefreshOneDrive : FilePageEvent
    data object SignOutOneDrive : FilePageEvent

    // Automation rules & logs
    data object OpenCreateAutomationRule : FilePageEvent
    data class OpenEditAutomationRule(val rule: AutomationRuleEntity) : FilePageEvent
    data object DismissAutomationRuleEditor : FilePageEvent
    data class UpdateAutomationRuleDraft(val draft: AutomationRuleDraft) : FilePageEvent
    data class AddAutomationRuleChat(val chat: Chat) : FilePageEvent
    data class RemoveAutomationRuleChat(val chatId: Long) : FilePageEvent
    data object SaveAutomationRule : FilePageEvent
    data class ToggleAutomationRule(val ruleId: String, val enabled: Boolean) : FilePageEvent
    data class DeleteAutomationRule(val ruleId: String) : FilePageEvent
    data class ShowAutomationRuleDetail(val rule: AutomationRuleEntity?) : FilePageEvent
    data class OpenAutomationLogs(val open: Boolean) : FilePageEvent
    data class SelectAutomationLogFilter(val filter: AutomationLogFilterTab) : FilePageEvent
    data object ClearAutomationLogs : FilePageEvent
}

sealed class FilePageUiEvent {
    data class ShowSnackBar(val message: String) : FilePageUiEvent()
}
