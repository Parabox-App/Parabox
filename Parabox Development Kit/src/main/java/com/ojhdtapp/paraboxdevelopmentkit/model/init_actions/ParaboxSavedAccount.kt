package com.ojhdtapp.paraboxdevelopmentkit.model.init_actions

import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.json.JSONObject

/**
 * Represents an account that is already authenticated and persisted inside an extension,
 * allowing the Parabox host to offer one-tap connection creation without re-running onboarding.
 */
data class ParaboxSavedAccount(
    val accountId: String,
    val displayName: String,
    val subtitle: String = "",
    val avatar: ParaboxResourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo,
    val extra: JSONObject = JSONObject(),
    val suggestedAlias: String = displayName,
)
