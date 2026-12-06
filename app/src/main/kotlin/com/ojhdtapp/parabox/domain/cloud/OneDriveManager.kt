package com.ojhdtapp.parabox.domain.cloud

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import com.microsoft.identity.client.AcquireTokenSilentParameters
import com.microsoft.identity.client.AuthenticationCallback
import com.microsoft.identity.client.IAccount
import com.microsoft.identity.client.IAuthenticationResult
import com.microsoft.identity.client.IPublicClientApplication
import com.microsoft.identity.client.ISingleAccountPublicClientApplication
import com.microsoft.identity.client.PublicClientApplication
import com.microsoft.identity.client.SignInParameters
import com.microsoft.identity.client.SilentAuthenticationCallback
import com.microsoft.identity.client.exception.MsalException
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.dataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

data class OneDriveAccountState(
    val isSignedIn: Boolean = false,
    val displayName: String? = null,
    val email: String? = null,
    val totalSpace: Long = 0L,
    val usedSpace: Long = 0L,
    val appUsedSpace: Long = 0L,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
) {
    val remainingSpace: Long
        get() = (totalSpace - usedSpace).coerceAtLeast(0L)
}

/**
 * Manages Microsoft OneDrive MSAL authentication and Microsoft Graph storage quota queries
 * (derived from `origin/develop`'s OnedriveUtil + MsalApi).
 */
@Singleton
class OneDriveManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(OneDriveAccountState())
    val state: StateFlow<OneDriveAccountState> = _state.asStateFlow()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    private val msalAppDeferred = CompletableDeferred<ISingleAccountPublicClientApplication?>()

    @Volatile
    private var authResult: IAuthenticationResult? = null

    init {
        scope.launch {
            restoreCachedState()
            initMsalApp()
        }
    }

    private suspend fun restoreCachedState() {
        val prefs = runCatching { context.dataStore.data.first() }.getOrNull() ?: return
        val email = prefs[DataStoreKeys.ONEDRIVE_MAIL]?.ifBlank { null }
        val name = prefs[DataStoreKeys.ONEDRIVE_NAME]?.ifBlank { null }
        val total = prefs[DataStoreKeys.ONEDRIVE_TOTAL_SPACE] ?: 0L
        val used = prefs[DataStoreKeys.ONEDRIVE_USED_SPACE] ?: 0L
        val appUsed = prefs[DataStoreKeys.ONEDRIVE_APP_USED_SPACE] ?: 0L
        if (email != null || name != null || total > 0L) {
            _state.value = OneDriveAccountState(
                isSignedIn = true,
                displayName = name,
                email = email,
                totalSpace = total,
                usedSpace = used,
                appUsedSpace = appUsed,
            )
        }
    }

    private fun initMsalApp() {
        PublicClientApplication.createSingleAccountPublicClientApplication(
            context,
            R.raw.auth_config,
            object : IPublicClientApplication.ISingleAccountApplicationCreatedListener {
                override fun onCreated(application: ISingleAccountPublicClientApplication) {
                    msalAppDeferred.complete(application)
                    loadExistingAccount(application)
                }

                override fun onError(exception: MsalException) {
                    Log.e(TAG, "MSAL initialization failed", exception)
                    msalAppDeferred.complete(null)
                }
            },
        )
    }

    private fun loadExistingAccount(app: ISingleAccountPublicClientApplication) {
        app.getCurrentAccountAsync(object : ISingleAccountPublicClientApplication.CurrentAccountCallback {
            override fun onAccountLoaded(activeAccount: IAccount?) {
                if (activeAccount == null) {
                    scope.launch { clearLocalAccount() }
                    return
                }
                acquireTokenSilently(app, activeAccount)
            }

            override fun onAccountChanged(priorAccount: IAccount?, currentAccount: IAccount?) {
                if (currentAccount == null) {
                    scope.launch { clearLocalAccount() }
                } else {
                    acquireTokenSilently(app, currentAccount)
                }
            }

            override fun onError(exception: MsalException) {
                Log.w(TAG, "MSAL getCurrentAccountAsync failed", exception)
            }
        })
    }

    private fun acquireTokenSilently(
        app: ISingleAccountPublicClientApplication,
        account: IAccount,
    ) {
        val params = AcquireTokenSilentParameters.Builder()
            .forAccount(account)
            .fromAuthority(account.authority)
            .withScopes(SCOPES)
            .withCallback(object : SilentAuthenticationCallback {
                override fun onSuccess(authenticationResult: IAuthenticationResult) {
                    authResult = authenticationResult
                    scope.launch {
                        persistAccountMetadata(authenticationResult.account)
                        refreshDriveInfo()
                    }
                }

                override fun onError(exception: MsalException) {
                    Log.w(TAG, "MSAL silent token acquisition failed", exception)
                }
            })
            .build()
        app.acquireTokenSilentAsync(params)
    }

    suspend fun signIn(activity: Activity): Result<Unit> {
        val app = msalAppDeferred.await()
            ?: return Result.failure(IllegalStateException("OneDrive MSAL 初始化失败"))

        val signInResult = withContext(Dispatchers.Main) {
            suspendCoroutine<Result<IAuthenticationResult>> { cont ->
                val params = SignInParameters.builder()
                    .withActivity(activity)
                    .withScopes(SCOPES)
                    .withCallback(object : AuthenticationCallback {
                        override fun onSuccess(authenticationResult: IAuthenticationResult) {
                            cont.resume(Result.success(authenticationResult))
                        }

                        override fun onError(exception: MsalException) {
                            cont.resume(Result.failure(exception))
                        }

                        override fun onCancel() {
                            cont.resume(Result.failure(IllegalStateException("已取消登录")))
                        }
                    })
                    .build()
                app.signIn(params)
            }
        }

        return signInResult.fold(
            onSuccess = { res ->
                authResult = res
                persistAccountMetadata(res.account)
                refreshDriveInfo()
                Result.success(Unit)
            },
            onFailure = { err ->
                Log.w(TAG, "OneDrive sign-in failed", err)
                Result.failure(err)
            },
        )
    }

    suspend fun signOut(): Result<Unit> {
        val app = msalAppDeferred.await()
        if (app != null) {
            withContext(Dispatchers.Main) {
                suspendCoroutine<Unit> { cont ->
                    app.signOut(object : ISingleAccountPublicClientApplication.SignOutCallback {
                        override fun onSignOut() {
                            cont.resume(Unit)
                        }

                        override fun onError(exception: MsalException) {
                            Log.w(TAG, "OneDrive sign-out error", exception)
                            cont.resume(Unit)
                        }
                    })
                }
            }
        }
        clearLocalAccount()
        return Result.success(Unit)
    }

    private suspend fun persistAccountMetadata(account: IAccount?) {
        val email = account?.username.orEmpty()
        val displayName = (account?.claims?.get("name") as? String)?.ifBlank { null }
            ?: email.substringBefore('@').ifBlank { "Microsoft OneDrive" }
        context.dataStore.edit { prefs ->
            prefs[DataStoreKeys.ONEDRIVE_NAME] = displayName
            prefs[DataStoreKeys.ONEDRIVE_MAIL] = email
            prefs[DataStoreKeys.SETTINGS_CLOUD_SERVICE] = SERVICE_CODE
        }
        _state.update {
            it.copy(
                isSignedIn = true,
                displayName = displayName,
                email = email.ifBlank { null },
                errorMessage = null,
            )
        }
    }

    private suspend fun clearLocalAccount() {
        authResult = null
        context.dataStore.edit { prefs ->
            prefs.remove(DataStoreKeys.ONEDRIVE_NAME)
            prefs.remove(DataStoreKeys.ONEDRIVE_MAIL)
            prefs.remove(DataStoreKeys.ONEDRIVE_TOTAL_SPACE)
            prefs.remove(DataStoreKeys.ONEDRIVE_USED_SPACE)
            prefs.remove(DataStoreKeys.ONEDRIVE_APP_USED_SPACE)
            if (prefs[DataStoreKeys.SETTINGS_CLOUD_SERVICE] == SERVICE_CODE) {
                prefs[DataStoreKeys.SETTINGS_CLOUD_SERVICE] = 0
            }
        }
        _state.value = OneDriveAccountState(isSignedIn = false)
    }

    suspend fun refreshDriveInfo(): Result<OneDriveAccountState> = withContext(Dispatchers.IO) {
        val token = authResult?.accessToken?.takeIf { it.isNotBlank() } ?: run {
            return@withContext Result.failure(IllegalStateException("OneDrive 尚未完成登录认证"))
        }
        _state.update { it.copy(isRefreshing = true, errorMessage = null) }
        runCatching {
            val driveJson = fetchGraphJson(token, "${GRAPH_BASE_URL}me/drive")
                ?: throw IllegalStateException("获取 OneDrive 信息失败")
            val quota = driveJson.optJSONObject("quota")
            val totalSpace = quota?.optLong("total", 0L) ?: 0L
            val usedSpace = quota?.optLong("used", 0L) ?: 0L

            val appFolderJson = runCatching {
                fetchGraphJson(token, "${GRAPH_BASE_URL}me/drive/special/approot")
            }.getOrNull()
            val appUsedSpace = appFolderJson?.optLong("size", 0L) ?: 0L

            context.dataStore.edit { prefs ->
                prefs[DataStoreKeys.ONEDRIVE_TOTAL_SPACE] = totalSpace
                prefs[DataStoreKeys.ONEDRIVE_USED_SPACE] = usedSpace
                prefs[DataStoreKeys.ONEDRIVE_APP_USED_SPACE] = appUsedSpace
            }

            val updated = _state.value.copy(
                isSignedIn = true,
                totalSpace = totalSpace,
                usedSpace = usedSpace,
                appUsedSpace = appUsedSpace,
                isRefreshing = false,
                errorMessage = null,
            )
            _state.value = updated
            updated
        }.onFailure { err ->
            Log.w(TAG, "Failed to refresh OneDrive quota", err)
            _state.update {
                it.copy(
                    isRefreshing = false,
                    errorMessage = err.localizedMessage ?: "获取 OneDrive 空间信息失败",
                )
            }
        }
    }

    private fun fetchGraphJson(accessToken: String, url: String): JSONObject? {
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Graph API HTTP ${resp.code}")
            }
            val body = resp.body?.string().orEmpty()
            return if (body.isNotBlank()) JSONObject(body) else null
        }
    }

    companion object {
        private const val TAG = "OneDriveManager"
        const val SERVICE_CODE = 1002
        private const val GRAPH_BASE_URL = "https://graph.microsoft.com/v1.0/"
        private val SCOPES = listOf("User.Read", "Files.ReadWrite.All")
    }
}
