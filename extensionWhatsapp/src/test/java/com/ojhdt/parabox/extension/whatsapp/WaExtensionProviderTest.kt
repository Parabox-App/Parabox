package com.ojhdt.parabox.extension.whatsapp

import com.ojhdtapp.parabox.protocol.v2.ExtensionCapability
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxResult
import com.ojhdtapp.paraboxdevelopmentkit.model.init_actions.ParaboxInitAction
import com.ojhdtapp.paraboxdevelopmentkit.model.init_actions.ParaboxInitActionResult
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WaExtensionProviderTest {

    @Test
    fun descriptorExposesExpectedCapabilitiesWithoutForwardNode() {
        val (coordinator, _, mediaBridge) = createTestHarness()
        val provider = WaExtensionProvider(coordinator, mediaBridge)
        val caps = provider.descriptor.capabilities

        assertTrue(caps.contains(ExtensionCapability.CAPABILITY_RECALL_MESSAGE))
        assertTrue(caps.contains(ExtensionCapability.CAPABILITY_QUERY_HISTORY))
        assertTrue(caps.contains(ExtensionCapability.CAPABILITY_EXTERNAL_AUTH))
        assertTrue(caps.contains(ExtensionCapability.CAPABILITY_STREAM_RESOURCE))
        assertTrue(caps.contains(ExtensionCapability.CAPABILITY_SEARCH_MESSAGES))
        assertTrue(caps.contains(ExtensionCapability.CAPABILITY_FORWARD_MESSAGES))
        assertFalse(caps.contains(ExtensionCapability.CAPABILITY_FORWARD_NODE))
    }

    @Test
    fun initStepValidatesPersistedSessionDbAndCompletes() = runTest {
        val (coordinator, _, mediaBridge) = createTestHarness()
        val provider = WaExtensionProvider(coordinator, mediaBridge)

        val initial = provider.onInitStep("w1", -1, null, null, JSONObject())
        assertEquals(1, initial.steps.size)
        assertTrue(initial.steps[0] is ParaboxInitAction.ExternalAuthAction)
        assertFalse(initial.completed)

        val accountId = "wa_test01"
        val payload = JSONObject().apply {
            put(WaExtensionProvider.KEY_ACCOUNT_ID, accountId)
            put(WaExtensionProvider.KEY_ACCOUNT_JID, "8613800138000@s.whatsapp.net")
            put(WaExtensionProvider.KEY_ACCOUNT_PHONE, "8613800138000")
            put(WaExtensionProvider.KEY_ACCOUNT_PUSH_NAME, "Alice")
        }

        // Before whatsapp.db exists -> validation error
        val failRes = provider.onInitStep("w1", 0, WaExtensionProvider.KEY_EXTERNAL_AUTH, payload.toString(), initial.updatedExtra)
        assertFalse(failRes.completed)
        assertTrue(failRes.validationError.isNotBlank())

        // Create persisted whatsapp.db -> succeeds
        coordinator.storage.getSessionDbFile(accountId).writeBytes(byteArrayOf(1, 2, 3))
        val okRes = provider.onInitStep("w1", 0, WaExtensionProvider.KEY_EXTERNAL_AUTH, payload.toString(), initial.updatedExtra)
        assertTrue(okRes.completed)
        assertEquals(accountId, okRes.updatedExtra.optString(WaExtensionProvider.KEY_ACCOUNT_ID))
        assertEquals("Alice", okRes.updatedExtra.optString(WaExtensionProvider.KEY_ACCOUNT_PUSH_NAME))
    }

    @Test
    fun validateConfigAndConfigActionsWork() = runTest {
        val (coordinator, api, mediaBridge) = createTestHarness()
        val provider = WaExtensionProvider(coordinator, mediaBridge)

        assertTrue(provider.validateConfig(WaExtensionProvider.KEY_MAX_DOWNLOAD_MB, "50", JSONObject()) is ParaboxInitActionResult.Done)
        assertTrue(provider.validateConfig(WaExtensionProvider.KEY_MAX_DOWNLOAD_MB, "0", JSONObject()) is ParaboxInitActionResult.Error)
        assertTrue(provider.validateConfig(WaExtensionProvider.KEY_MAX_DOWNLOAD_MB, "999", JSONObject()) is ParaboxInitActionResult.Error)

        val accountId = "wa_act01"
        val cacheFile = File(coordinator.storage.getMediaCacheDir(accountId), "img.jpg")
        cacheFile.writeBytes(ByteArray(1024))
        val extra = JSONObject().put(WaExtensionProvider.KEY_ACCOUNT_ID, accountId)

        val clearRes = provider.onConfigAction(WaExtensionProvider.ACTION_CLEAR_CACHE, "s1", extra)
        assertEquals(ParaboxResult.SUCCESS, clearRes.code)
        assertFalse(cacheFile.exists())

        val logoutRes = provider.onConfigAction(WaExtensionProvider.ACTION_LOGOUT, "s1", extra)
        assertEquals(ParaboxResult.SUCCESS, logoutRes.code)
        assertTrue(api.loggedOutAccounts.contains(accountId))
    }
}
