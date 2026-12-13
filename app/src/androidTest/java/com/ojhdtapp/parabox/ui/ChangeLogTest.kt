package com.ojhdtapp.parabox.ui

import android.os.SystemClock
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.core.view.allViews
import androidx.lifecycle.ViewModelProvider
import androidx.test.filters.SdkSuppress
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.ojhdtapp.parabox.MainActivity
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.model.ChangeLog
import com.ojhdtapp.parabox.ui.common.ChangeLogBottomSheet
import com.ojhdtapp.parabox.core.util.LoadState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

class ChangeLogTest {
    // Opt in on a configured device. This performs the same Firestore read as the settings row.
    @Test fun openDismissAndReopen() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveChangelog") == "true")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var model: MainSharedViewModel
            scenario.onActivity { model = ViewModelProvider(it)[MainSharedViewModel::class.java] }
            repeat(2) {
                scenario.onActivity { model.sendEvent(MainSharedEvent.ShowChangeLog(true)) }
                val result = runBlocking {
                    withTimeout(30000) {
                        model.uiState.first {
                            it.changeLogBottomSheetState.run { showBottomSheet && loadState != LoadState.LOADING }
                        }.changeLogBottomSheetState
                    }
                }
                InstrumentationRegistry.getInstrumentation().waitForIdleSync()
                assertEquals(LoadState.SUCCESS, result.loadState)
                android.util.Log.i("ParaboxChangeLogTest", "Changelog result: ${result.loadState}")
                scenario.onActivity { model.sendEvent(MainSharedEvent.ShowChangeLog(false)) }
                runBlocking {
                    withTimeout(5000) { model.uiState.first { !it.changeLogBottomSheetState.showBottomSheet } }
                }
            }
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 29)
    fun refreshAfterErrorRendersVersionAndMarkdown() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val sheet = mutableStateOf(MainSharedState.ChangeLogBottomSheetState(
            showBottomSheet = true, loadState = LoadState.ERROR,
        ))
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setShowWhenLocked(true)
                activity.setTurnScreenOn(true)
                activity.setContent {
                    MaterialTheme {
                        ChangeLogBottomSheet(changeLogBottomSheetState = sheet.value) { event ->
                            if (event == MainSharedEvent.ShowChangeLog(true)) {
                                sheet.value = sheet.value.copy(
                                    loadState = LoadState.SUCCESS,
                                    data = listOf(ChangeLog("vTest", 0, "**Release**", "**Release**")),
                                )
                            }
                        }
                    }
                }
            }
            fun awaitText(text: String, click: Boolean = false) {
                val deadline = SystemClock.uptimeMillis() + 8000
                do {
                    var found = false
                    instrumentation.runOnMainSync {
                        val node = WindowInspector.getGlobalWindowViews().asSequence()
                            .flatMap { it.allViews }.filterIsInstance<ViewRootForTest>()
                            .flatMap { it.semanticsOwner.getAllSemanticsNodes(mergingEnabled = true).asSequence() }
                            .firstOrNull { node ->
                                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true
                            }
                        if (node != null) {
                            found = !click || node.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true
                        }
                    }
                    if (found) return
                    SystemClock.sleep(30)
                } while (SystemClock.uptimeMillis() < deadline)
                error("Missing changelog content: $text")
            }
            awaitText(instrumentation.targetContext.getString(R.string.refresh), click = true)
            awaitText("vTest")
            awaitText("Release")
        }
    }
}
