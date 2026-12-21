package com.ojhdtapp.parabox.ui.setting

import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.Connection
import com.ojhdtapp.parabox.domain.model.Extension
import com.ojhdtapp.parabox.domain.model.filter.ChatFilter
import com.ojhdtapp.parabox.ui.base.UiEvent
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxResult
import com.ojhdtapp.paraboxdevelopmentkit.model.config_item.ParaboxConfigItem
import com.ojhdtapp.paraboxdevelopmentkit.model.init_actions.ParaboxInitActionResult
import com.ojhdtapp.paraboxdevelopmentkit.model.init_actions.ParaboxSavedAccount

sealed interface SettingPageEvent : UiEvent{
    @Deprecated("using decompose")
    data class SelectSetting(val setting: Setting) : SettingPageEvent
    data class UpdateConnection(val list: List<Connection>): SettingPageEvent
    data class UpdateExtension(val list: List<Extension>): SettingPageEvent
    data class DeleteConnection(val extensionId: Long): SettingPageEvent
    data class UpdateExtensionInitActionState(val state: SettingPageState.InitActionState): SettingPageEvent
    data class InitNewConnection(val extension: Extension.Success): SettingPageEvent
    data class EditConnectionConfig(val connection: Connection): SettingPageEvent
    data class LoadConnectionConfig(val configList: List<ParaboxConfigItem>, val loadState: LoadState): SettingPageEvent
    data class WriteConnectionConfigCache(val configItem: ParaboxConfigItem, val value: Any): SettingPageEvent
    data object SubmitConnectionConfig: SettingPageEvent
    data class SubmitExtensionInitActionResult(val result: Any): SettingPageEvent
    object RevertExtensionInitAction: SettingPageEvent
    data class InitNewExtensionConnectionDone(val isDone: Boolean) : SettingPageEvent
    data class AddSavedExtensionAccounts(
        val selections: List<Pair<ParaboxSavedAccount, String>>,
    ) : SettingPageEvent
    data object SwitchToNewAccountWizard : SettingPageEvent
    data object SwitchToSavedAccountsPicker : SettingPageEvent
    data class RestartExtensionConnection(val extensionId: Long, val needReloadExtra: Boolean): SettingPageEvent
    data class UpdateSelectedTagLabel(val tagLabel: ChatFilter.Tag): SettingPageEvent
    data class TagLabelChatsLoadDone(val chats: List<Chat>, val loadState: LoadState) : SettingPageEvent
    data class UpdateChatTags(val chatId: Long, val tags: List<String>): SettingPageEvent
    data class NotificationDisabledChatLoadDone(val chats: List<Chat>, val loadState: LoadState) : SettingPageEvent
    data class UpdateChatNotificationEnabled(val chatId: Long, val value: Boolean): SettingPageEvent
    data object ReloadExtension: SettingPageEvent
    data class TrustExtension(val pkg: String, val signatureSha256: String): SettingPageEvent
    data class ValidateConnectionConfigItem(
        val configItem: ParaboxConfigItem,
        val value: Any,
        val onResult: (ParaboxInitActionResult) -> Unit,
    ): SettingPageEvent
    data class ExecuteConnectionConfigAction(
        val configItem: ParaboxConfigItem.ActionConfigItem,
        val onResult: (ParaboxResult) -> Unit,
    ): SettingPageEvent
}