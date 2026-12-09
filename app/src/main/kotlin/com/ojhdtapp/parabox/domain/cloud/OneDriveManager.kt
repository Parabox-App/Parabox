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
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.URLEncoder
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
            ?: return Result.failure(IllegalStateException(context.getString(R.string.core_onedrive_msal_init_failed)))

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
                            cont.resume(Result.failure(IllegalStateException(context.getString(R.string.core_onedrive_signin_cancelled))))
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
            return@withContext Result.failure(IllegalStateException(context.getString(R.string.core_onedrive_not_authenticated)))
        }
        _state.update { it.copy(isRefreshing = true, errorMessage = null) }
        runCatching {
            val driveJson = fetchGraphJson(token, "${GRAPH_BASE_URL}me/drive")
                ?: throw IllegalStateException(context.getString(R.string.core_onedrive_info_fetch_failed))
            val quota = driveJson.optJSONObject("quota")
            val totalSpace = quota?.optLong("total", 0L) ?: 0L
            val usedSpace = quota?.optLong("used", 0L) ?: 0L

            val appFolderJson = runCatching {
                fetchGraphJson(token, "${GRAPH_BASE_URL}me/drive/root:/Parabox")
            }.getOrNull() ?: runCatching {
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
                    errorMessage = err.localizedMessage ?: context.getString(R.string.core_onedrive_quota_fetch_failed),
                )
            }
        }
    }

    fun isSignedIn(): Boolean = _state.value.isSignedIn && !authResult?.accessToken.isNullOrBlank()

    /**
     * Uploads [file] to OneDrive under `/Parabox/<fileName>` using Microsoft Graph:
     * - Simple `PUT` for files <= 4 MiB
     * - Resumable upload session (`createUploadSession`) with 1.28 MiB chunks for larger files
     */
    suspend fun uploadFileResumable(
        file: File,
        fileName: String,
        mimeType: String,
        onProgress: (uploadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!file.exists()) {
            return@withContext Result.failure(IllegalStateException(context.getString(R.string.core_drive_upload_file_missing)))
        }
        val token = authResult?.accessToken?.takeIf { it.isNotBlank() }
            ?: return@withContext Result.failure(IllegalStateException(context.getString(R.string.core_onedrive_sign_in_required)))

        runCatching {
            val totalBytes = file.length().coerceAtLeast(1L)
            val safeName = fileName.ifBlank { file.name }.replace('/', '_')
            val encodedName = URLEncoder.encode(safeName, "UTF-8").replace("+", "%20")
            val resolvedMime = mimeType.ifBlank { "application/octet-stream" }

            if (totalBytes <= SIMPLE_UPLOAD_MAX_BYTES) {
                val url = "${GRAPH_BASE_URL}me/drive/root:/Parabox/$encodedName:/content"
                val req = Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer $token")
                    .put(file.asRequestBody(resolvedMime.toMediaTypeOrNull()))
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException(context.getString(R.string.core_onedrive_upload_http_failed, resp.code))
                    }
                    onProgress(totalBytes, totalBytes)
                    val json = resp.body?.string()?.takeIf { it.isNotBlank() }?.let { JSONObject(it) }
                    val itemId = json?.optString("id")?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException(context.getString(R.string.core_onedrive_missing_file_id))
                    scope.launch { refreshDriveInfo() }
                    return@runCatching itemId
                }
            }

            // Resumable upload session for files > 4 MiB
            val sessionUrlEndpoint = "${GRAPH_BASE_URL}me/drive/root:/Parabox/$encodedName:/createUploadSession"
            val sessionBody = JSONObject()
                .put(
                    "item",
                    JSONObject().put("@microsoft.graph.conflictBehavior", "rename")
                )
                .toString()
                .toRequestBody("application/json; charset=utf-8".toMediaTypeOrNull())
            val sessionReq = Request.Builder()
                .url(sessionUrlEndpoint)
                .addHeader("Authorization", "Bearer $token")
                .post(sessionBody)
                .build()
            val uploadUrl = httpClient.newCall(sessionReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException(context.getString(R.string.core_onedrive_create_session_failed, resp.code))
                }
                val json = JSONObject(resp.body?.string().orEmpty())
                json.optString("uploadUrl").takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException(context.getString(R.string.core_onedrive_missing_upload_url))
            }

            var offset = 0L
            var remoteItemId: String? = null
            val buffer = ByteArray(UPLOAD_CHUNK_SIZE)
            RandomAccessFile(file, "r").use { raf ->
                while (offset < totalBytes) {
                    val toRead = minOf(UPLOAD_CHUNK_SIZE.toLong(), totalBytes - offset).toInt()
                    raf.seek(offset)
                    raf.readFully(buffer, 0, toRead)
                    val endByte = offset + toRead - 1L
                    val chunkReq = Request.Builder()
                        .url(uploadUrl)
                        .addHeader("Content-Length", toRead.toString())
                        .addHeader("Content-Range", "bytes $offset-$endByte/$totalBytes")
                        .put(buffer.toRequestBody("application/octet-stream".toMediaTypeOrNull(), 0, toRead))
                        .build()
                    httpClient.newCall(chunkReq).execute().use { resp ->
                        if (!resp.isSuccessful && resp.code != 202) {
                            throw IllegalStateException(context.getString(R.string.core_onedrive_chunk_upload_failed, resp.code))
                        }
                        offset += toRead
                        onProgress(offset, totalBytes)
                        if (resp.code == 200 || resp.code == 201) {
                            val json = resp.body?.string()?.takeIf { it.isNotBlank() }?.let { JSONObject(it) }
                            remoteItemId = json?.optString("id")?.takeIf { it.isNotBlank() }
                        }
                    }
                }
            }
            scope.launch { refreshDriveInfo() }
            remoteItemId ?: throw IllegalStateException(context.getString(R.string.core_onedrive_upload_complete_no_id))
        }
    }

    /**
     * Lists all files uploaded by Parabox inside `/Parabox` on Microsoft OneDrive.
     */
    suspend fun listUploadedFiles(): Result<List<CloudFileItem>> = withContext(Dispatchers.IO) {
        val token = authResult?.accessToken?.takeIf { it.isNotBlank() }
            ?: return@withContext Result.failure(IllegalStateException(context.getString(R.string.core_onedrive_sign_in_required)))

        runCatching {
            val items = mutableListOf<CloudFileItem>()
            var nextUrl: String? =
                "${GRAPH_BASE_URL}me/drive/root:/Parabox:/children?\$select=id,name,size,file,lastModifiedDateTime&\$orderby=lastModifiedDateTime%20desc&\$top=200"

            while (!nextUrl.isNullOrBlank()) {
                val req = Request.Builder()
                    .url(nextUrl)
                    .addHeader("Authorization", "Bearer $token")
                    .get()
                    .build()
                val json = httpClient.newCall(req).execute().use { resp ->
                    if (resp.code == 404) {
                        return@runCatching emptyList()
                    }
                    if (!resp.isSuccessful) {
                        throw IllegalStateException(context.getString(R.string.core_onedrive_list_files_failed, resp.code))
                    }
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) null else JSONObject(body)
                } ?: break

                val values = json.optJSONArray("value")
                if (values != null) {
                    for (i in 0 until values.length()) {
                        val obj = values.optJSONObject(i) ?: continue
                        val fileObj = obj.optJSONObject("file") ?: continue // skip folders
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val name = obj.optString("name").ifBlank { id }
                        val size = obj.optLong("size", 0L)
                        val mime = fileObj.optString("mimeType").ifBlank { "application/octet-stream" }
                        val modifiedMs = CloudFileFilterHelper.parseIso8601ToEpochMillis(
                            obj.optString("lastModifiedDateTime"),
                        )
                        items += CloudFileItem(
                            id = id,
                            name = name,
                            sizeBytes = size,
                            mimeType = mime,
                            modifiedTimeMillis = modifiedMs,
                            provider = CloudProviderType.ONEDRIVE,
                        )
                    }
                }
                nextUrl = json.optString("@odata.nextLink").takeIf { it.isNotBlank() }
            }
            items
        }
    }

    /**
     * Downloads a OneDrive file by [fileId] to [destFile] with streaming progress callbacks.
     */
    suspend fun downloadFile(
        fileId: String,
        destFile: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): Result<File> = withContext(Dispatchers.IO) {
        val token = authResult?.accessToken?.takeIf { it.isNotBlank() }
            ?: return@withContext Result.failure(IllegalStateException(context.getString(R.string.core_onedrive_sign_in_required)))

        runCatching {
            destFile.parentFile?.mkdirs()
            val req = Request.Builder()
                .url("${GRAPH_BASE_URL}me/drive/items/$fileId/content")
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException(context.getString(R.string.core_onedrive_download_failed, resp.code))
                }
                val body = resp.body ?: throw IllegalStateException(context.getString(R.string.core_onedrive_empty_response))
                val totalBytes = body.contentLength().coerceAtLeast(0L)
                var downloaded = 0L
                val buffer = ByteArray(64 * 1024)
                body.byteStream().use { input ->
                    FileOutputStream(destFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            onProgress(downloaded, maxOf(totalBytes, downloaded))
                        }
                    }
                }
                val finalSize = destFile.length()
                onProgress(finalSize, maxOf(totalBytes, finalSize))
            }
            destFile
        }
    }

    /**
     * Deletes a OneDrive file by [fileId] and refreshes quota statistics.
     */
    suspend fun deleteFile(fileId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val token = authResult?.accessToken?.takeIf { it.isNotBlank() }
            ?: return@withContext Result.failure(IllegalStateException(context.getString(R.string.core_onedrive_sign_in_required)))

        runCatching {
            val req = Request.Builder()
                .url("${GRAPH_BASE_URL}me/drive/items/$fileId")
                .addHeader("Authorization", "Bearer $token")
                .delete()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 404) {
                    throw IllegalStateException(context.getString(R.string.core_onedrive_delete_failed, resp.code))
                }
            }
            scope.launch { refreshDriveInfo() }
            Unit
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
        private const val SIMPLE_UPLOAD_MAX_BYTES = 4L * 1024L * 1024L
        private const val UPLOAD_CHUNK_SIZE = 320 * 1024 * 4 // 1.28 MiB (multiple of 320 KiB per Graph API)
        private val SCOPES = listOf("User.Read", "Files.ReadWrite.All")
    }
}
