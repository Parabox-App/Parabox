package com.ojhdt.parabox.extension.whatsapp

import android.content.Context
import androidx.annotation.StringRes
import com.ojhdt.parabox.extension.whatsapp.auth.WaAuthActivity
import com.ojhdt.parabox.extension.whatsapp.core.WaClientCoordinator
import com.ojhdt.parabox.extension.whatsapp.mapper.WaMediaBridge
import com.ojhdtapp.parabox.protocol.v2.ExtensionCapability
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxResult
import com.ojhdtapp.paraboxdevelopmentkit.model.config_item.ParaboxConfigItem
import com.ojhdtapp.paraboxdevelopmentkit.model.init_actions.ParaboxInitAction
import com.ojhdtapp.paraboxdevelopmentkit.model.init_actions.ParaboxInitActionResult
import com.ojhdtapp.paraboxdevelopmentkit.model.init_actions.ParaboxSavedAccount
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxExtensionDescriptor
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxExtensionProvider
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxInitStepResult
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxSession
import org.json.JSONObject

class WaExtensionProvider(
    private val coordinator: WaClientCoordinator,
    private val mediaBridge: WaMediaBridge,
    private val packageName: String = DEFAULT_PACKAGE_NAME,
    private val context: Context? = null,
) : ParaboxExtensionProvider {

    private fun str(@StringRes resId: Int, fallback: String): String =
        context?.getString(resId) ?: fallback

    private fun str(@StringRes resId: Int, fallback: String, vararg args: Any): String =
        context?.getString(resId, *args) ?: fallback

    override val descriptor: ParaboxExtensionDescriptor
        get() = ParaboxExtensionDescriptor(
            key = EXTENSION_KEY,
            name = str(R.string.wa_extension_name, "WhatsApp (Native)"),
            description = str(
                R.string.wa_extension_description,
                "Standalone local WhatsApp Multi-Device extension built on Rust protocol",
            ),
            capabilities = setOf(
                ExtensionCapability.CAPABILITY_RECALL_MESSAGE,
                ExtensionCapability.CAPABILITY_QUERY_HISTORY,
                ExtensionCapability.CAPABILITY_EXTERNAL_AUTH,
                ExtensionCapability.CAPABILITY_STREAM_RESOURCE,
                ExtensionCapability.CAPABILITY_SEARCH_MESSAGES,
                ExtensionCapability.CAPABILITY_FORWARD_MESSAGES,
            ),
        )

    override suspend fun listSavedAccounts(): List<ParaboxSavedAccount> {
        return coordinator.storage.listAccounts()
            .filter { meta ->
                meta.accountId.isNotBlank() &&
                    meta.jid.isNotBlank() &&
                    coordinator.storage.hasSessionDb(meta.accountId)
            }
            .map { meta ->
                val name = meta.pushName.ifBlank { meta.phone.ifBlank { meta.jid } }
                val subtitle = if (meta.phone.isNotBlank()) "+${meta.phone}" else meta.jid
                val extra = JSONObject().apply {
                    put(KEY_ACCOUNT_ID, meta.accountId)
                    put(KEY_ACCOUNT_JID, meta.jid)
                    put(KEY_ACCOUNT_PHONE, meta.phone)
                    put(KEY_ACCOUNT_PUSH_NAME, name)
                    put(KEY_AUTO_DOWNLOAD_MEDIA, true)
                    put(KEY_MAX_DOWNLOAD_MB, DEFAULT_MAX_DOWNLOAD_MB.toString())
                    put(KEY_MARK_READ_ON_OPEN, true)
                }
                ParaboxSavedAccount(
                    accountId = meta.accountId,
                    displayName = name,
                    subtitle = subtitle,
                    extra = extra,
                    suggestedAlias = name,
                )
            }
    }

    override suspend fun onInitStep(
        wizardSessionId: String,
        currentStepIndex: Int,
        submittedKey: String?,
        submittedValue: Any?,
        accumulatedExtra: JSONObject,
    ): ParaboxInitStepResult {
        if (!accumulatedExtra.has(KEY_AUTO_DOWNLOAD_MEDIA)) {
            accumulatedExtra.put(KEY_AUTO_DOWNLOAD_MEDIA, true)
        }
        if (!accumulatedExtra.has(KEY_MAX_DOWNLOAD_MB)) {
            accumulatedExtra.put(KEY_MAX_DOWNLOAD_MB, DEFAULT_MAX_DOWNLOAD_MB.toString())
        }
        if (!accumulatedExtra.has(KEY_MARK_READ_ON_OPEN)) {
            accumulatedExtra.put(KEY_MARK_READ_ON_OPEN, true)
        }

        val steps = buildSteps()
        if (currentStepIndex < 0) {
            return ParaboxInitStepResult(
                steps = steps,
                nextStepIndex = 0,
                updatedExtra = accumulatedExtra,
            )
        }

        val stepKey = submittedKey ?: steps.getOrNull(currentStepIndex)?.key.orEmpty()
        if (stepKey != KEY_EXTERNAL_AUTH) {
            return ParaboxInitStepResult(
                steps = steps,
                nextStepIndex = currentStepIndex + 1,
                completed = currentStepIndex + 1 >= steps.size,
                updatedExtra = accumulatedExtra,
            )
        }

        val rawPayload = submittedValue?.toString().orEmpty().trim()
        val parsed = runCatching { JSONObject(rawPayload) }.getOrNull()
            ?: return ParaboxInitStepResult(
                steps = steps,
                nextStepIndex = currentStepIndex,
                validationError = str(
                    R.string.provider_error_invalid_credentials,
                    "Failed to obtain valid WhatsApp credentials. Please link again.",
                ),
                updatedExtra = accumulatedExtra,
            )

        val accountId = parsed.optString(KEY_ACCOUNT_ID).trim()
        val jid = parsed.optString(KEY_ACCOUNT_JID).trim()
        val phone = parsed.optString(KEY_ACCOUNT_PHONE).trim()
        val pushName = parsed.optString(KEY_ACCOUNT_PUSH_NAME).trim().ifBlank { phone.ifBlank { jid } }

        if (accountId.isBlank() || jid.isBlank() || !coordinator.storage.hasSessionDb(accountId)) {
            return ParaboxInitStepResult(
                steps = steps,
                nextStepIndex = currentStepIndex,
                validationError = str(
                    R.string.provider_error_session_not_persisted,
                    "WhatsApp session database was not saved properly. Please link again.",
                ),
                updatedExtra = accumulatedExtra,
            )
        }

        accumulatedExtra.put(KEY_ACCOUNT_ID, accountId)
        accumulatedExtra.put(KEY_ACCOUNT_JID, jid)
        accumulatedExtra.put(KEY_ACCOUNT_PHONE, phone)
        accumulatedExtra.put(KEY_ACCOUNT_PUSH_NAME, pushName)

        return ParaboxInitStepResult(
            steps = steps,
            nextStepIndex = steps.size,
            completed = true,
            updatedExtra = accumulatedExtra,
        )
    }

    private fun buildSteps(): List<ParaboxInitAction> = listOf(
        ParaboxInitAction.ExternalAuthAction(
            key = KEY_EXTERNAL_AUTH,
            title = str(R.string.provider_init_auth_title, "Link WhatsApp"),
            description = str(
                R.string.provider_init_auth_desc,
                "Tap below to link this device as a WhatsApp companion via QR code or 8-digit phone pairing code.",
            ),
            activityAction = WaAuthActivity.ACTION_AUTH,
            targetPackage = packageName,
            buttonLabel = str(R.string.provider_init_auth_button, "Link WhatsApp Account"),
        )
    )

    override suspend fun getConfigItems(currentExtra: JSONObject): List<ParaboxConfigItem> {
        val accountId = currentExtra.optString(KEY_ACCOUNT_ID)
        val meta = accountId.takeIf { it.isNotBlank() }?.let { coordinator.storage.readMeta(it) }
        val pushName = currentExtra.optString(KEY_ACCOUNT_PUSH_NAME).ifBlank { meta?.pushName.orEmpty() }
        val phone = currentExtra.optString(KEY_ACCOUNT_PHONE).ifBlank { meta?.phone.orEmpty() }
        val accountSummary = buildString {
            if (pushName.isNotBlank()) append(pushName)
            if (phone.isNotBlank() && phone != pushName) {
                if (isNotEmpty()) append(" · ")
                append("+$phone")
            }
        }.ifBlank { str(R.string.provider_default_account_label, "WhatsApp Account") }

        return listOf(
            ParaboxConfigItem.Category(
                "cat_account",
                str(R.string.provider_config_cat_account_media, "Account & Media"),
                accountSummary,
            ),
            ParaboxConfigItem.SwitchConfigItem(
                key = KEY_AUTO_DOWNLOAD_MEDIA,
                title = str(R.string.provider_config_auto_download_title, "Auto-download Message Media"),
                description = str(
                    R.string.provider_config_auto_download_desc,
                    "Automatically decrypt and download incoming media and share with host via FileProvider",
                ),
                defaultValue = true,
            ),
            ParaboxConfigItem.TextInputConfigItem(
                key = KEY_MAX_DOWNLOAD_MB,
                title = str(R.string.provider_config_max_download_title, "Auto-download Size Limit (MB)"),
                description = str(
                    R.string.provider_config_max_download_desc,
                    "Media larger than this limit will be streamed on demand (1–500)",
                ),
                label = str(R.string.provider_config_max_download_label, "Limit (MB)"),
                type = ParaboxInitAction.KeyboardType.NUMBER,
                defaultValue = DEFAULT_MAX_DOWNLOAD_MB.toString(),
            ),
            ParaboxConfigItem.SwitchConfigItem(
                key = KEY_MARK_READ_ON_OPEN,
                title = str(R.string.provider_config_mark_read_title, "Mark Chat Read on Open"),
                description = str(
                    R.string.provider_config_mark_read_desc,
                    "Send read receipts to WhatsApp when opening a conversation in Parabox",
                ),
                defaultValue = true,
            ),
            ParaboxConfigItem.Category(
                "cat_actions",
                str(R.string.provider_config_cat_actions, "Account Actions"),
                accountSummary,
            ),
            ParaboxConfigItem.ActionConfigItem(
                key = ACTION_CLEAR_CACHE,
                title = str(R.string.provider_config_clear_cache_title, "Clear Media Cache"),
                description = str(
                    R.string.provider_config_clear_cache_desc,
                    "Free cached media files for this WhatsApp account without unlinking",
                ),
                confirmModel = ParaboxConfigItem.ActionConfigItem.ConfirmModel(
                    title = str(R.string.provider_config_clear_cache_confirm_title, "Clear Media Cache"),
                    description = str(
                        R.string.provider_config_clear_cache_confirm_desc,
                        "Clear local media cache for $accountSummary?",
                        accountSummary,
                    ),
                    confirmText = str(R.string.action_clear, "Clear"),
                    cancelText = str(R.string.action_cancel, "Cancel"),
                ),
            ),
            ParaboxConfigItem.ActionConfigItem(
                key = ACTION_LOGOUT,
                title = str(R.string.provider_config_logout_title, "Unlink & Sign Out"),
                description = str(
                    R.string.provider_config_logout_desc,
                    "Log out this companion device from WhatsApp and delete local session database",
                ),
                confirmModel = ParaboxConfigItem.ActionConfigItem.ConfirmModel(
                    title = str(R.string.provider_config_logout_confirm_title, "Sign Out of WhatsApp"),
                    description = str(
                        R.string.provider_config_logout_confirm_desc,
                        "Are you sure you want to unlink $accountSummary? You will need to pair again.",
                        accountSummary,
                    ),
                    confirmText = str(R.string.provider_config_logout_confirm_button, "Sign Out"),
                    cancelText = str(R.string.action_cancel, "Cancel"),
                ),
            ),
        )
    }

    override suspend fun validateConfig(
        configKey: String,
        value: Any?,
        currentExtra: JSONObject,
    ): ParaboxInitActionResult {
        val strVal = value?.toString().orEmpty().trim()
        return when (configKey) {
            KEY_MAX_DOWNLOAD_MB -> {
                val mb = strVal.toIntOrNull()
                if (mb != null && mb in 1..500) {
                    ParaboxInitActionResult.Done
                } else {
                    ParaboxInitActionResult.Error(
                        str(R.string.provider_error_max_download_range, "Please enter a number between 1 and 500")
                    )
                }
            }
            else -> ParaboxInitActionResult.Done
        }
    }

    override suspend fun onConfigAction(
        actionKey: String,
        sessionId: String,
        currentExtra: JSONObject,
    ): ParaboxResult {
        val accountId = currentExtra.optString(KEY_ACCOUNT_ID)
        if (accountId.isBlank()) {
            return ParaboxResult(
                ParaboxResult.ERROR_UNKNOWN,
                str(R.string.provider_error_missing_account_id, "Missing account identifier (account_id)"),
            )
        }
        return when (actionKey) {
            ACTION_CLEAR_CACHE -> {
                val freedBytes = coordinator.storage.clearMediaCache(accountId)
                val mb = String.format("%.2f", freedBytes / (1024.0 * 1024.0))
                ParaboxResult(
                    ParaboxResult.SUCCESS,
                    str(R.string.provider_result_cache_cleared, "Cleared $mb MB of media cache", mb),
                )
            }
            ACTION_LOGOUT -> {
                coordinator.logoutAndPurgeAccount(accountId)
                ParaboxResult(
                    ParaboxResult.SUCCESS,
                    str(R.string.provider_result_logged_out, "Signed out and unlinked WhatsApp account"),
                )
            }
            else -> ParaboxResult(
                ParaboxResult.ERROR_UNKNOWN,
                str(R.string.provider_error_unsupported_action, "Unsupported action: $actionKey", actionKey),
            )
        }
    }

    override fun createSession(
        sessionId: String,
        extra: JSONObject,
        hostPackageName: String,
    ): ParaboxSession = WaSession(
        sessionId = sessionId,
        extra = extra,
        hostPackageName = hostPackageName,
        coordinator = coordinator,
        mediaBridge = mediaBridge,
        context = context,
    )

    companion object {
        const val EXTENSION_KEY = "whatsapp_native"
        const val DEFAULT_PACKAGE_NAME = "com.ojhdt.parabox.extension.whatsapp"
        const val KEY_EXTERNAL_AUTH = "wa_external_auth"
        const val KEY_ACCOUNT_ID = "account_id"
        const val KEY_ACCOUNT_JID = "jid"
        const val KEY_ACCOUNT_PHONE = "phone"
        const val KEY_ACCOUNT_PUSH_NAME = "push_name"
        const val KEY_AUTO_DOWNLOAD_MEDIA = "auto_download_media"
        const val KEY_MAX_DOWNLOAD_MB = "max_download_mb"
        const val KEY_MARK_READ_ON_OPEN = "mark_read_on_open"
        const val DEFAULT_MAX_DOWNLOAD_MB = 20

        const val ACTION_CLEAR_CACHE = "clear_cache"
        const val ACTION_LOGOUT = "logout"
    }
}
