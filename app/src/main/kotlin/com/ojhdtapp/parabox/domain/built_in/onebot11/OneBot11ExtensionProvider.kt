package com.ojhdtapp.parabox.domain.built_in.onebot11

import android.content.Context
import androidx.annotation.StringRes
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.protocol.v2.ExtensionCapability
import com.ojhdtapp.paraboxdevelopmentkit.model.config_item.ParaboxConfigItem
import com.ojhdtapp.paraboxdevelopmentkit.model.init_actions.ParaboxInitAction
import com.ojhdtapp.paraboxdevelopmentkit.model.init_actions.ParaboxInitActionResult
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxExtensionDescriptor
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxExtensionProvider
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxInitStepResult
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxSession
import org.json.JSONObject

class OneBot11ExtensionProvider : ParaboxExtensionProvider {

    override val descriptor: ParaboxExtensionDescriptor
        get() = ParaboxExtensionDescriptor(
            key = OneBot11.KEY,
            name = "OneBot 11",
            description = resolveString(R.string.core_onebot_desc, "Universal chatbot application interface standard (v11)"),
            capabilities = setOf(ExtensionCapability.CAPABILITY_FORWARD_NODE),
        )

    private fun buildInitSteps(): List<ParaboxInitAction> = listOf(
        ParaboxInitAction.TextInputAction(
            key = "host",
            title = resolveString(R.string.core_onebot_init_host_title, "Enter Forward WebSocket Host"),
            description = resolveString(R.string.core_onebot_init_host_desc, "Please enter the OneBot forward WebSocket server address"),
            label = resolveString(R.string.core_onebot_label_ip, "IP Address"),
            type = ParaboxInitAction.KeyboardType.NUMBER,
        ),
        ParaboxInitAction.TextInputAction(
            key = "port",
            title = resolveString(R.string.core_onebot_init_port_title, "Enter OneBot Port"),
            description = resolveString(R.string.core_onebot_init_port_desc, "Please enter the OneBot forward WebSocket server port"),
            label = resolveString(R.string.core_onebot_label_port, "Port"),
            type = ParaboxInitAction.KeyboardType.NUMBER,
        ),
        ParaboxInitAction.TextInputAction(
            key = "token",
            title = resolveString(R.string.core_onebot_init_token_title, "Enter Access Token"),
            description = resolveString(R.string.core_onebot_init_token_desc, "Please enter the Access Token (optional)"),
            label = "Access Token",
            type = ParaboxInitAction.KeyboardType.TEXT,
        ),
    )

    override suspend fun onInitStep(
        wizardSessionId: String,
        currentStepIndex: Int,
        submittedKey: String?,
        submittedValue: Any?,
        accumulatedExtra: JSONObject,
    ): ParaboxInitStepResult {
        val initSteps = buildInitSteps()
        if (!accumulatedExtra.has("compatibility_mode")) {
            accumulatedExtra.put("compatibility_mode", false)
        }
        if (currentStepIndex < 0) {
            return ParaboxInitStepResult(
                steps = initSteps,
                nextStepIndex = 0,
                updatedExtra = accumulatedExtra,
            )
        }

        val key = submittedKey ?: initSteps.getOrNull(currentStepIndex)?.key.orEmpty()
        val validation = validateConfig(key, submittedValue, accumulatedExtra)
        if (validation is ParaboxInitActionResult.Error) {
            return ParaboxInitStepResult(
                steps = initSteps,
                nextStepIndex = currentStepIndex,
                validationError = validation.message,
                updatedExtra = accumulatedExtra,
            )
        }

        accumulatedExtra.put(key, submittedValue?.toString().orEmpty())
        val nextIndex = currentStepIndex + 1
        return ParaboxInitStepResult(
            steps = initSteps,
            nextStepIndex = nextIndex,
            completed = nextIndex >= initSteps.size,
            updatedExtra = accumulatedExtra,
        )
    }

    override suspend fun getConfigItems(currentExtra: JSONObject): List<ParaboxConfigItem> = listOf(
        ParaboxConfigItem.Category(
            key = "category_general",
            title = resolveString(R.string.core_onebot_cat_general_title, "General"),
            description = resolveString(R.string.core_onebot_cat_general_desc, "General settings"),
        ),
        ParaboxConfigItem.SwitchConfigItem(
            key = "auto_reconnect",
            title = resolveString(R.string.core_onebot_cfg_auto_reconnect_title, "Auto Reconnect"),
            description = resolveString(R.string.core_onebot_cfg_auto_reconnect_desc, "Automatically reconnect after disconnection"),
            defaultValue = true,
        ),
        ParaboxConfigItem.TextInputConfigItem(
            key = "host",
            title = resolveString(R.string.core_onebot_cfg_host_title, "OneBot Server Address"),
            description = resolveString(R.string.core_onebot_cfg_host_desc, "OneBot forward WebSocket server address"),
            label = resolveString(R.string.core_onebot_label_ip, "IP Address"),
            type = ParaboxInitAction.KeyboardType.NUMBER,
            defaultValue = null,
        ),
        ParaboxConfigItem.TextInputConfigItem(
            key = "port",
            title = resolveString(R.string.core_onebot_cfg_port_title, "OneBot Server Port"),
            description = resolveString(R.string.core_onebot_cfg_port_desc, "OneBot forward WebSocket server port"),
            label = resolveString(R.string.core_onebot_label_port, "Port"),
            type = ParaboxInitAction.KeyboardType.NUMBER,
            defaultValue = null,
        ),
        ParaboxConfigItem.TextInputConfigItem(
            key = "token",
            title = "AccessToken",
            description = resolveString(R.string.core_onebot_cfg_token_desc, "Access Token (optional)"),
            label = "Token",
            defaultValue = null,
        ),
        ParaboxConfigItem.TextInputConfigItem(
            key = "heart_interval",
            title = resolveString(R.string.core_onebot_cfg_heartbeat_title, "Heartbeat Interval"),
            description = resolveString(R.string.core_onebot_cfg_heartbeat_desc, "Interval between heartbeat packets in seconds"),
            label = resolveString(R.string.core_onebot_label_time, "Seconds"),
            type = ParaboxInitAction.KeyboardType.NUMBER,
            defaultValue = "10",
        ),
        ParaboxConfigItem.Category(
            key = "category_advanced",
            title = resolveString(R.string.core_onebot_cat_advanced_title, "Advanced"),
            description = resolveString(R.string.core_onebot_cat_advanced_desc, "Advanced settings"),
        ),
        ParaboxConfigItem.SwitchConfigItem(
            key = "compatibility_mode",
            title = resolveString(R.string.core_onebot_cfg_compat_title, "Compatibility Mode"),
            description = resolveString(R.string.core_onebot_cfg_compat_desc, "Enable compatibility behavior outside the standard protocol"),
            defaultValue = false,
        ),
    )

    override suspend fun validateConfig(
        configKey: String,
        value: Any?,
        currentExtra: JSONObject,
    ): ParaboxInitActionResult {
        val str = value?.toString().orEmpty()
        return when (configKey) {
            "host" -> {
                if (str.matches(IPV4_REGEX) || str.equals("localhost", ignoreCase = true)) {
                    ParaboxInitActionResult.Done
                } else {
                    ParaboxInitActionResult.Error(resolveString(R.string.core_onebot_val_invalid_ip, "Please enter a valid IP address"))
                }
            }
            "port" -> {
                val port = str.toIntOrNull()
                if (port != null && port in 1..65535) {
                    ParaboxInitActionResult.Done
                } else {
                    ParaboxInitActionResult.Error(resolveString(R.string.core_onebot_val_invalid_port, "Please enter a valid port (1-65535)"))
                }
            }
            "heart_interval" -> {
                val sec = str.toIntOrNull()
                if (sec != null && sec in 1..60) {
                    ParaboxInitActionResult.Done
                } else {
                    ParaboxInitActionResult.Error(resolveString(R.string.core_onebot_val_invalid_heartbeat, "Interval out of range (1-60)"))
                }
            }
            else -> ParaboxInitActionResult.Done
        }
    }

    override fun createSession(
        sessionId: String,
        extra: JSONObject,
        hostPackageName: String,
    ): ParaboxSession = OneBot11Connection(
        sessionId = sessionId,
        extra = extra,
        hostPackageName = hostPackageName,
    )

    companion object {
        private val IPV4_REGEX = Regex("^(?:[0-9]{1,3}\\.){3}[0-9]{1,3}$")

        @Volatile
        internal var appContext: Context? = null

        internal fun resolveString(@StringRes resId: Int, fallback: String): String =
            appContext?.getString(resId) ?: fallback
    }
}
