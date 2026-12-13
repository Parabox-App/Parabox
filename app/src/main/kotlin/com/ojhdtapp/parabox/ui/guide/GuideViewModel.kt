package com.ojhdtapp.parabox.ui.guide

import android.app.Application
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.dataStore
import com.ojhdtapp.parabox.data.local.AppDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.IOException
import javax.inject.Inject

@Serializable
enum class GuideRoute : NavKey { Welcome, Extensions, Notifications, Battery, Appearance, Finish, Login }

data class GuideUiState(
    val loading: Boolean = true,
    val stack: List<GuideRoute> = emptyList(),
    val replaying: Boolean = false,
    val notificationsEnabled: Boolean = false,
    val unrestricted: Boolean = false,
    val saving: Boolean = false,
    val writeFailed: Boolean = false,
)

internal fun needsGuide(first: Boolean?, progress: String?, upgraded: Boolean, used: Boolean): Boolean =
    first != false && (progress != null || (!upgraded && !used))

internal val guideSteps = GuideRoute.entries.filterNot { it == GuideRoute.Login }

internal val GuideRoute.stepIndex: Int
    get() = guideSteps.indexOf(if (this == GuideRoute.Login) GuideRoute.Extensions else this)

// A login session cannot be replayed from disk. Return to its parent instead.
internal fun restoreSteps(saved: String?): List<GuideRoute> {
    val target = GuideRoute.entries.find { it.name == saved } ?: GuideRoute.Welcome
    return guideSteps.take(target.stepIndex + 1)
}

interface GuideActions {
    fun refresh()
    fun settle(page: GuideRoute)
    fun login()
    fun back()
    fun finish()
}

@HiltViewModel
class GuideViewModel @Inject constructor(
    private val app: Application,
    private val database: AppDatabase,
) : ViewModel(), GuideActions {
    private val mutableState = MutableStateFlow(GuideUiState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val stack = try {
                withContext(Dispatchers.IO) {
                    val prefs = app.dataStore.data.first()
                    val first = prefs[DataStoreKeys.IS_FIRST_LAUNCH]
                    if (first == false) return@withContext emptyList()
                    val progress = prefs[DataStoreKeys.GUIDE_STEP]
                    val info = app.packageManager.getPackageInfo(app.packageName, 0)
                    val upgraded = info.lastUpdateTime > info.firstInstallTime
                    val used = progress == null && !upgraded && (
                        prefs.asMap().keys.any { it != DataStoreKeys.IS_FIRST_LAUNCH } ||
                            database.connectionInfoDao.hasUserData()
                        )
                    if (needsGuide(first, progress, upgraded, used)) restoreSteps(progress)
                    else emptyList()
                }
            } catch (_: IOException) {
                emptyList()
            }
            mutableState.value = GuideUiState(loading = false, stack = stack)
            if (stack.isNotEmpty()) persist(stack.last())
        }
    }

    fun replay() {
        if (state.value.loading || state.value.stack.isNotEmpty()) return
        mutableState.value = GuideUiState(
            loading = false,
            stack = listOf(GuideRoute.Welcome),
            replaying = true,
        )
    }

    override fun refresh() {
        mutableState.value = state.value.copy(
            notificationsEnabled = NotificationManagerCompat.from(app).areNotificationsEnabled(),
            unrestricted = app.getSystemService(PowerManager::class.java)
                .isIgnoringBatteryOptimizations(app.packageName),
        )
    }

    override fun settle(page: GuideRoute) {
        val current = state.value.stack.lastOrNull() ?: return
        if (current == GuideRoute.Login || current == page || page == GuideRoute.Login) return
        move(guideSteps.take(page.stepIndex + 1))
    }

    override fun login() {
        val stack = state.value.stack
        if (stack.lastOrNull() == GuideRoute.Extensions) move(stack + GuideRoute.Login)
    }

    override fun back() {
        val stack = state.value.stack
        if (stack.size > 1) move(stack.dropLast(1))
    }

    private fun move(stack: List<GuideRoute>) {
        if (state.value.saving) return
        mutableState.value = state.value.copy(stack = stack)
        if (!state.value.replaying && stack.last() != GuideRoute.Login) persist(stack.last())
    }

    private fun persist(page: GuideRoute?) {
        viewModelScope.launch {
            try {
                app.dataStore.edit {
                    if (page == null) {
                        it[DataStoreKeys.IS_FIRST_LAUNCH] = false
                        it.remove(DataStoreKeys.GUIDE_STEP)
                    } else {
                        it[DataStoreKeys.GUIDE_STEP] = page.name
                    }
                }
                if (page == null) mutableState.value = GuideUiState(loading = false)
            } catch (_: IOException) {
                mutableState.value = state.value.copy(saving = false, writeFailed = true)
            }
        }
    }

    override fun finish() {
        if (state.value.replaying) {
            mutableState.value = GuideUiState(loading = false)
            return
        }
        if (state.value.saving) return
        mutableState.value = state.value.copy(saving = true, writeFailed = false)
        persist(null)
    }
}
