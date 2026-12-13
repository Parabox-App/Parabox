package com.ojhdtapp.parabox.ui.guide

import android.os.SystemClock
import android.view.MotionEvent
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.setting.detail.GeneralSettingPage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import com.ojhdtapp.parabox.domain.model.Extension
import com.ojhdtapp.parabox.domain.service.extension.transport.ExtensionEndpoint
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.*
import androidx.core.view.allViews
import androidx.test.core.app.ActivityScenario
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import org.junit.Assert.*
import org.junit.Test

// Exercise Compose semantics directly. Espresso 3.6 cannot initialize input injection on API 37.
@SdkSuppress(minSdkVersion = 29)
class GuidePageTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    private fun render(content: @Composable () -> Unit, test: () -> Unit) {
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity {
                // Only this isolated test activity renders sample data. Navigation transitions
                // need a running frame clock even when a wireless test device is dozing.
                it.setShowWhenLocked(true)
                it.setTurnScreenOn(true)
                it.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                it.setContent { MaterialTheme { content() } }
            }
            test()
        }
    }

    private fun find(id: Int, click: Boolean = false, absent: Boolean = false) {
        val text = instrumentation.targetContext.getString(id)
        val deadline = SystemClock.uptimeMillis() + 10000
        do {
            var found = false
            instrumentation.runOnMainSync {
                val node = WindowInspector.getGlobalWindowViews().asReversed().asSequence()
                    .flatMap { it.allViews }
                    .filterIsInstance<ViewRootForTest>()
                    .flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = true).asSequence() }
                    .firstOrNull { node ->
                        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true ||
                            node.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(text) == true
                    }
                if (absent) {
                    found = node == null
                } else if (node != null) {
                    found = !click || node.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true
                }
            }
            if (found) return
            SystemClock.sleep(30)
        } while (SystemClock.uptimeMillis() < deadline)
        fail(if (absent) "Page still visible: $text" else "Missing guide action: $text")
    }

    // A page stops intersecting the viewport before the pager finishes its spring.
    // Wait for the committed step before dispatching a click on the new page.
    private fun awaitStep(stack: androidx.compose.runtime.State<List<GuideRoute>>, page: GuideRoute) {
        val deadline = SystemClock.uptimeMillis() + 4000
        while (stack.value.last() != page && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(16)
        assertEquals(page, stack.value.last())
        instrumentation.waitForIdleSync()
    }

    @Test fun fullNavigationWithCancelledLoginAndRetry() {
        val steps = guideSteps
        val stack = mutableStateOf(steps.take(1))
        var finished = false
        val actions = object : GuideActions {
            override fun refresh() = Unit
            override fun login() { stack.value += GuideRoute.Login }
            override fun settle(page: GuideRoute) { stack.value = steps.take(page.stepIndex + 1) }
            override fun back() { stack.value = stack.value.dropLast(1) }
            override fun finish() { finished = true }
        }
        val events = mutableListOf<SettingPageEvent>()
        val sample = Extension.Success.BuiltIn(instrumentation.targetContext.getString(R.string.message),
            null, null, "test", ExtensionEndpoint.InProcess("sample", "test"))
        val settings = SettingPageState(extensionList = listOf(sample),
            initActionState = SettingPageState.InitActionState(failed = true))
        render({
            GuideHost(actions, GuideUiState(false, stack.value), settings, MainSharedState(),
                { events.add(it) }, {})
        }) {
            find(R.string.setup_start, true)
            awaitStep(stack, GuideRoute.Extensions)
            find(R.string.setup_welcome, absent = true)
            repeat(2) {
                find(R.string.setup_extensions)
                find(R.string.message, true)
                find(R.string.setup_login_error)
                find(R.string.setup_extensions, absent = true)
                find(R.string.back, true)
                // Wait for Navigation 3 to remove the outgoing entry before selecting it again.
                find(R.string.setup_login_error, absent = true)
            }
            assertEquals(2, events.filterIsInstance<SettingPageEvent.InitNewConnection>().size)
            assertEquals(2, events.count { it == SettingPageEvent.InitNewExtensionConnectionDone(false) })
            find(R.string.setup_later, true)
            awaitStep(stack, GuideRoute.Notifications)
            find(R.string.setup_notify)
            find(R.string.setup_extensions, absent = true)
            find(R.string.setup_later, true)
            awaitStep(stack, GuideRoute.Battery)
            find(R.string.setup_battery)
            find(R.string.setup_notify, absent = true)
            find(R.string.setup_later, true)
            awaitStep(stack, GuideRoute.Appearance)
            find(R.string.setup_appearance)
            find(R.string.setup_battery, absent = true)
            find(R.string.next_step, true)
            awaitStep(stack, GuideRoute.Finish)
            find(R.string.setup_appearance, absent = true)
            find(R.string.setup_enter, true)
            assertTrue(finished)
        }
    }

    @Test fun settingsEntryOpensGuideAndReturnsWithoutSkipConfirmation() {
        val showing = mutableStateOf(false)
        render({
            if (showing.value) {
                GuidePage(GuideRoute.Welcome, 0, false, false, MainSharedState.DataStore(),
                    { showing.value = false }, {}, {}, replaying = true) {}
            } else {
                GeneralSettingPage(
                    modifier = Modifier.requiredHeight(1500.dp),
                    layoutType = LayoutType.NORMAL,
                    state = SettingPageState(),
                    mainSharedState = MainSharedState(),
                    onEvent = {},
                    onMainSharedEvent = {},
                    onNavigateBack = {},
                    onOpenGuide = { showing.value = true },
                )
            }
        }) {
            repeat(2) {
                find(R.string.setup_replay, true)
                find(R.string.setup_welcome)
                find(R.string.setup_return, true)
                find(R.string.setup_replay)
            }
        }
    }

    @Test fun skippingNeedsConfirmation() {
        var finished = false
        render({
            GuidePage(GuideRoute.Welcome, 0, false, false, MainSharedState.DataStore(),
                { finished = true }, {}, {}) {}
        }) {
            find(R.string.setup_skip, true)
            find(R.string.cancel, true)
            assertFalse(finished)
            find(R.string.setup_skip, true)
            find(R.string.confirm, true)
            assertTrue(finished)
        }
    }

    @Test fun grantedPermissionsStillShowBothPages() {
        val stack = mutableStateOf(guideSteps.take(3))
        val actions = object : GuideActions {
            override fun refresh() = Unit
            override fun login() = Unit
            override fun settle(page: GuideRoute) { stack.value = guideSteps.take(page.stepIndex + 1) }
            override fun back() { stack.value = stack.value.dropLast(1) }
            override fun finish() = Unit
        }
        render({
            GuideHost(actions, GuideUiState(false, stack.value, notificationsEnabled = true, unrestricted = true),
                SettingPageState(), MainSharedState(), {}, {})
        }) {
            find(R.string.setup_notify_on)
            find(R.string.next_step, true)
            awaitStep(stack, GuideRoute.Battery)
            find(R.string.setup_notify_on, absent = true)
            find(R.string.setup_power_on)
            find(R.string.back, true)
            awaitStep(stack, GuideRoute.Notifications)
            find(R.string.setup_power_on, absent = true)
            find(R.string.setup_notify_on)
        }
    }

    @Test fun dragAcrossMidpointAndReverseBeforeRelease() {
        val stack = mutableStateOf(guideSteps.take(1))
        val actions = object : GuideActions {
            override fun refresh() = Unit
            override fun login() = Unit
            override fun settle(page: GuideRoute) { stack.value = guideSteps.take(page.stepIndex + 1) }
            override fun back() = Unit
            override fun finish() = Unit
        }
        render({
            GuideHost(actions, GuideUiState(false, stack.value), SettingPageState(), MainSharedState(), {}, {})
        }) {
            find(R.string.setup_start)
            lateinit var root: ViewRootForTest
            instrumentation.runOnMainSync {
                root = WindowInspector.getGlobalWindowViews().flatMap { it.allViews.toList() }
                    .filterIsInstance<ViewRootForTest>().first { it.view.isAttachedToWindow }
            }
            instrumentation.runOnMainSync {
                val nodes = root.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false)
                fun bounds(tag: String) = nodes.single {
                    it.config.getOrNull(SemanticsProperties.TestTag) == tag
                }.boundsInRoot
                assertTrue(bounds("welcomeBackdrop").contains(bounds("guideProgress").center))
            }
            var down = SystemClock.uptimeMillis()
            fun touch(action: Int, x: Float) {
                instrumentation.runOnMainSync {
                    val view = root.view
                    if (action == MotionEvent.ACTION_DOWN) down = SystemClock.uptimeMillis()
                    val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action,
                        view.width * x, view.height * .36f, 0)
                    view.dispatchTouchEvent(event)
                    event.recycle()
                }
                SystemClock.sleep(32)
            }
            fun expectProgress(value: Float) {
                var actual = 0f
                val deadline = SystemClock.uptimeMillis() + 3000
                do {
                    instrumentation.runOnMainSync {
                        val indicator = root.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false)
                            .single { it.config.getOrNull(SemanticsProperties.TestTag) == "guideProgress" }
                        actual = indicator.config[SemanticsProperties.ProgressBarRangeInfo].current
                    }
                    if (kotlin.math.abs(value - actual) < .06f) return
                    SystemClock.sleep(24)
                } while (SystemClock.uptimeMillis() < deadline)
                assertEquals(value, actual, .06f)
            }
            touch(MotionEvent.ACTION_DOWN, .9f)
            touch(MotionEvent.ACTION_MOVE, .8f)
            touch(MotionEvent.ACTION_MOVE, .38f)
            expectProgress(1.5f)
            touch(MotionEvent.ACTION_MOVE, .24f)
            expectProgress(1.64f)
            touch(MotionEvent.ACTION_MOVE, .39f)
            expectProgress(1.51f)
            assertEquals(GuideRoute.Welcome, stack.value.last())
            touch(MotionEvent.ACTION_MOVE, .84f)
            touch(MotionEvent.ACTION_UP, .87f)
            expectProgress(1f)
            touch(MotionEvent.ACTION_DOWN, .9f)
            touch(MotionEvent.ACTION_MOVE, .7f)
            touch(MotionEvent.ACTION_MOVE, .1f)
            touch(MotionEvent.ACTION_UP, .08f)
            awaitStep(stack, GuideRoute.Extensions)
            expectProgress(2f)
            find(R.string.setup_welcome, absent = true)
            find(R.string.setup_extensions)
            touch(MotionEvent.ACTION_DOWN, .1f)
            touch(MotionEvent.ACTION_MOVE, .22f)
            touch(MotionEvent.ACTION_MOVE, .62f)
            expectProgress(1.5f)
            assertEquals(GuideRoute.Extensions, stack.value.last())
            touch(MotionEvent.ACTION_MOVE, .88f)
            touch(MotionEvent.ACTION_UP, .9f)
            awaitStep(stack, GuideRoute.Welcome)
            expectProgress(1f)
        }
    }

    @Test fun deniedNotificationCanBeSkipped() {
        var continued = false
        render({
            GuidePage(GuideRoute.Notifications, 0, true, false, MainSharedState.DataStore(),
                {}, { continued = true }, {}) {}
        }) {
            find(R.string.setup_settings)
            find(R.string.setup_later, true)
            assertTrue(continued)
        }
    }

    @Test fun chatBackgroundSupportsSelectionReplacementEffectsAndReset() {
        val prefs = mutableStateOf(MainSharedState.DataStore())
        val events = mutableListOf<MainSharedEvent>()
        var requests = 0
        render({
            ChatBackgroundOptions(prefs.value, { events.add(it) }) { requests++ }
        }) {
            find(R.string.setting_chat_background_subtitle_unset, true)
            assertEquals(1, requests)
            assertTrue(events.isEmpty())
            val sample = "android.resource://${instrumentation.targetContext.packageName}/drawable/ic_launcher_monochrome"
            instrumentation.runOnMainSync {
                prefs.value = prefs.value.copy(chatBackgroundUri = sample,
                    enableChatBackgroundMonet = false, enableChatBackgroundBlur = false)
            }
            find(R.string.setting_chat_background_change, true)
            assertEquals(2, requests)
            find(R.string.setting_chat_background_monet_title, true)
            find(R.string.setting_chat_background_blur_title, true)
            find(R.string.setting_chat_background_reset, true)
            assertEquals(listOf(
                MainSharedEvent.UpdateSettingSwitch(DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_MONET, true),
                MainSharedEvent.UpdateSettingSwitch(DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_BLUR, true),
                MainSharedEvent.ClearChatBackground,
            ), events)
        }
    }

    @Test fun manualPaletteOverridesBackgroundColors() {
        val events = mutableListOf<MainSharedEvent>()
        render({
            val prefs = MainSharedState.DataStore(chatBackgroundUri = "sample",
                chatBackgroundSeedColor = 123, enableChatBackgroundMonet = true)
            androidx.compose.foundation.layout.Column {
                AppearanceOptions(prefs) { events.add(it) }
            }
        }) {
            find(R.string.color_sakura, true)
            assertEquals(MainSharedEvent.UpdateSettingSwitch(
                DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_MONET, false), events.first())
        }
    }

    @Test fun appearanceSendsNavigationChoice() {
        var event: MainSharedEvent? = null
        render({
            val prefs = MainSharedState.DataStore(useFloatingNavigation = true)
            GuidePage(GuideRoute.Appearance, 0, false, false, prefs, {}, {}, {}) {
                AppearanceOptions(prefs) { event = it }
            }
        }) {
            find(R.string.setup_classic, true)
            assertEquals(false, (event as MainSharedEvent.UpdateSettingSwitch).value)
        }
    }
}
