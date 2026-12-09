package com.ojhdtapp.parabox.domain.cloud

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.datastore.preferences.core.edit
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.api.client.extensions.android.http.AndroidHttp
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.googleapis.media.MediaHttpDownloader
import com.google.api.client.googleapis.media.MediaHttpUploader
import com.google.api.client.http.FileContent
import com.google.api.client.json.jackson2.JacksonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.dataStore
import dagger.hilt.android.qualifiers.ApplicationContext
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
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

data class GoogleDriveAccountState(
    val isSignedIn: Boolean = false,
    val displayName: String? = null,
    val email: String? = null,
    val avatarUrl: String? = null,
    val workFolderId: String? = null,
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
 * Manages Google Drive authentication, storage quota inspection, and resumable
 * chunked file upload/download (derived from `origin/develop`'s GoogleDriveUtil).
 */
@Singleton
class GoogleDriveManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(GoogleDriveAccountState())
    val state: StateFlow<GoogleDriveAccountState> = _state.asStateFlow()

    init {
        appContext = context.applicationContext
        scope.launch {
            restoreCachedState()
        }
    }

    fun buildSignInClient(activityContext: Context = context): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
            .requestScopes(
                Scope(DriveScopes.DRIVE_METADATA),
                Scope(DriveScopes.DRIVE_APPDATA),
                Scope(DriveScopes.DRIVE_FILE),
            )
            .build()
        return GoogleSignIn.getClient(activityContext, gso)
    }

    fun isSignedIn(): Boolean = GoogleSignIn.getLastSignedInAccount(context) != null

    suspend fun handleSignInAccount(account: GoogleSignInAccount?) {
        if (account == null) {
            clearAccountData()
            return
        }
        val name = account.displayName.orEmpty()
        val email = account.email.orEmpty()
        val avatar = account.photoUrl?.toString().orEmpty()
        context.dataStore.edit { prefs ->
            prefs[DataStoreKeys.GOOGLE_NAME] = name
            prefs[DataStoreKeys.GOOGLE_MAIL] = email
            prefs[DataStoreKeys.GOOGLE_AVATAR] = avatar
            prefs[DataStoreKeys.SETTINGS_CLOUD_SERVICE] = SERVICE_CODE
        }
        _state.update {
            it.copy(
                isSignedIn = true,
                displayName = name.ifBlank { null },
                email = email.ifBlank { null },
                avatarUrl = avatar.ifBlank { null },
                errorMessage = null,
            )
        }
        refreshDriveInfo()
    }

    suspend fun signOut(activityContext: Context = context) {
        withContext(Dispatchers.Main) {
            runCatching { buildSignInClient(activityContext).signOut() }
        }
        clearAccountData()
    }

    private suspend fun clearAccountData() {
        context.dataStore.edit { prefs ->
            prefs.remove(DataStoreKeys.GOOGLE_NAME)
            prefs.remove(DataStoreKeys.GOOGLE_MAIL)
            prefs.remove(DataStoreKeys.GOOGLE_AVATAR)
            prefs.remove(DataStoreKeys.GOOGLE_WORK_FOLDER_ID)
            prefs.remove(DataStoreKeys.CLOUD_TOTAL_SPACE)
            prefs.remove(DataStoreKeys.CLOUD_USED_SPACE)
            prefs.remove(DataStoreKeys.CLOUD_APP_USED_SPACE)
            if (prefs[DataStoreKeys.SETTINGS_CLOUD_SERVICE] == SERVICE_CODE) {
                prefs[DataStoreKeys.SETTINGS_CLOUD_SERVICE] = 0
            }
        }
        _state.value = GoogleDriveAccountState(isSignedIn = false)
    }

    private suspend fun restoreCachedState() {
        val lastAccount = runCatching { GoogleSignIn.getLastSignedInAccount(context) }.getOrNull()
        val prefs = runCatching { context.dataStore.data.first() }.getOrNull()
        if (lastAccount == null) {
            _state.value = GoogleDriveAccountState(isSignedIn = false)
            return
        }
        _state.value = GoogleDriveAccountState(
            isSignedIn = true,
            displayName = prefs?.get(DataStoreKeys.GOOGLE_NAME)?.ifBlank { null } ?: lastAccount.displayName,
            email = prefs?.get(DataStoreKeys.GOOGLE_MAIL)?.ifBlank { null } ?: lastAccount.email,
            avatarUrl = prefs?.get(DataStoreKeys.GOOGLE_AVATAR)?.ifBlank { null } ?: lastAccount.photoUrl?.toString(),
            workFolderId = prefs?.get(DataStoreKeys.GOOGLE_WORK_FOLDER_ID)?.ifBlank { null },
            totalSpace = prefs?.get(DataStoreKeys.CLOUD_TOTAL_SPACE) ?: 0L,
            usedSpace = prefs?.get(DataStoreKeys.CLOUD_USED_SPACE) ?: 0L,
            appUsedSpace = prefs?.get(DataStoreKeys.CLOUD_APP_USED_SPACE) ?: 0L,
        )
        refreshDriveInfo()
    }

    suspend fun refreshDriveInfo(): Result<GoogleDriveAccountState> = withContext(Dispatchers.IO) {
        val drive = getDriveService() ?: run {
            _state.update { it.copy(isSignedIn = false, isRefreshing = false) }
            return@withContext Result.failure(IllegalStateException(context.getString(R.string.core_gdrive_not_signed_in)))
        }
        _state.update { it.copy(isRefreshing = true, errorMessage = null) }
        runCatching {
            val about = drive.about().get().setFields("storageQuota").execute()
            val quota = about.storageQuota
            val totalSpace = quota?.limit ?: 0L
            val usedSpace = quota?.usage ?: 0L

            val folderId = ensureWorkFolderId(drive)
            val appUsedSpace = if (folderId != null) {
                computeFolderSize(drive, folderId)
            } else {
                0L
            }

            context.dataStore.edit { prefs ->
                if (folderId != null) {
                    prefs[DataStoreKeys.GOOGLE_WORK_FOLDER_ID] = folderId
                }
                prefs[DataStoreKeys.CLOUD_TOTAL_SPACE] = totalSpace
                prefs[DataStoreKeys.CLOUD_USED_SPACE] = usedSpace
                prefs[DataStoreKeys.CLOUD_APP_USED_SPACE] = appUsedSpace
            }

            val updated = _state.value.copy(
                isSignedIn = true,
                workFolderId = folderId,
                totalSpace = totalSpace,
                usedSpace = usedSpace,
                appUsedSpace = appUsedSpace,
                isRefreshing = false,
                errorMessage = null,
            )
            _state.value = updated
            updated
        }.onFailure { err ->
            Log.w(TAG, "Failed to refresh Google Drive info", err)
            _state.update {
                it.copy(
                    isRefreshing = false,
                    errorMessage = err.localizedMessage ?: context.getString(R.string.core_gdrive_quota_fetch_failed),
                )
            }
        }
    }

    /**
     * Uploads [file] into the `"Parabox"` folder on Google Drive using Google's
     * chunked Resumable Upload protocol (`MediaHttpUploader`) with progress callbacks.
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
        val drive = getDriveService()
            ?: return@withContext Result.failure(IllegalStateException(context.getString(R.string.core_gdrive_sign_in_required)))

        runCatching {
            val folderId = _state.value.workFolderId?.takeIf { it.isNotBlank() }
                ?: ensureWorkFolderId(drive)
                ?: throw IllegalStateException(context.getString(R.string.core_gdrive_folder_create_failed))

            val totalBytes = file.length().coerceAtLeast(1L)
            val metadata = com.google.api.services.drive.model.File().apply {
                name = fileName.ifBlank { file.name }
                parents = listOf(folderId)
            }
            val mediaContent = FileContent(mimeType.ifBlank { "application/octet-stream" }, file)
            val request = drive.files().create(metadata, mediaContent).apply {
                fields = "id, name, size"
            }
            request.mediaHttpUploader?.apply {
                isDirectUploadEnabled = false
                chunkSize = MediaHttpUploader.MINIMUM_CHUNK_SIZE * 4 // 1 MiB resumable chunks
                setProgressListener { uploader ->
                    val uploaded = uploader.numBytesUploaded.coerceIn(0L, totalBytes)
                    onProgress(uploaded, totalBytes)
                }
            }
            val created = request.execute()
            onProgress(totalBytes, totalBytes)
            val fileId = created?.id?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException(context.getString(R.string.core_gdrive_missing_file_id))
            scope.launch { refreshDriveInfo() }
            fileId
        }
    }

    /**
     * Downloads a Google Drive file by [fileId] to [destFile] with chunked progress updates.
     */
    suspend fun downloadFile(
        fileId: String,
        destFile: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): Result<File> = withContext(Dispatchers.IO) {
        val drive = getDriveService()
            ?: return@withContext Result.failure(IllegalStateException(context.getString(R.string.core_gdrive_sign_in_required)))

        runCatching {
            destFile.parentFile?.mkdirs()
            val meta = drive.files().get(fileId).setFields("size").execute()
            val totalBytes = meta?.getSize() ?: 0L
            val request = drive.files().get(fileId)
            request.mediaHttpDownloader?.apply {
                isDirectDownloadEnabled = false
                chunkSize = MediaHttpDownloader.MAXIMUM_CHUNK_SIZE.coerceAtMost(MediaHttpUploader.MINIMUM_CHUNK_SIZE * 4)
                setProgressListener { downloader ->
                    val downloaded = downloader.numBytesDownloaded
                    onProgress(downloaded, totalBytes.coerceAtLeast(downloaded))
                }
            }
            FileOutputStream(destFile).use { fos ->
                request.executeMediaAndDownloadTo(fos)
            }
            val finalSize = destFile.length()
            onProgress(finalSize, maxOf(totalBytes, finalSize))
            destFile
        }
    }

    /**
     * Lists all non-folder files uploaded by Parabox inside the `"Parabox"` folder on Google Drive.
     */
    suspend fun listUploadedFiles(): Result<List<CloudFileItem>> = withContext(Dispatchers.IO) {
        val drive = getDriveService()
            ?: return@withContext Result.failure(IllegalStateException(context.getString(R.string.core_gdrive_sign_in_required)))

        runCatching {
            val folderId = _state.value.workFolderId?.takeIf { it.isNotBlank() }
                ?: ensureWorkFolderId(drive)
                ?: return@runCatching emptyList()

            val items = mutableListOf<CloudFileItem>()
            var pageToken: String? = null
            do {
                val result = drive.files().list()
                    .setQ("'$folderId' in parents and trashed=false and mimeType!='application/vnd.google-apps.folder'")
                    .setSpaces("drive")
                    .setOrderBy("modifiedTime desc")
                    .setPageSize(100)
                    .setFields("nextPageToken, files(id, name, mimeType, size, modifiedTime, thumbnailLink)")
                    .setPageToken(pageToken)
                    .execute()
                result.files?.forEach { f ->
                    val id = f.id?.takeIf { it.isNotBlank() } ?: return@forEach
                    items += CloudFileItem(
                        id = id,
                        name = f.name.orEmpty().ifBlank { id },
                        sizeBytes = f.getSize() ?: 0L,
                        mimeType = f.mimeType.orEmpty().ifBlank { "application/octet-stream" },
                        modifiedTimeMillis = f.modifiedTime?.value ?: 0L,
                        provider = CloudProviderType.GOOGLE_DRIVE,
                        thumbnailUrl = f.thumbnailLink?.takeIf { it.isNotBlank() },
                    )
                }
                pageToken = result.nextPageToken
            } while (!pageToken.isNullOrBlank())
            items
        }
    }

    /**
     * Permanently deletes a file from Google Drive by [fileId] and refreshes quota statistics.
     */
    suspend fun deleteFile(fileId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val drive = getDriveService()
            ?: return@withContext Result.failure(IllegalStateException(context.getString(R.string.core_gdrive_sign_in_required)))

        runCatching {
            drive.files().delete(fileId).execute()
            scope.launch { refreshDriveInfo() }
            Unit
        }
    }

    private fun getDriveService(): Drive? {
        val account = runCatching { GoogleSignIn.getLastSignedInAccount(context) }.getOrNull() ?: return null
        val credential = GoogleAccountCredential.usingOAuth2(
            context,
            listOf(DriveScopes.DRIVE_FILE, DriveScopes.DRIVE_METADATA),
        ).apply {
            if (account.account != null) {
                selectedAccount = account.account
            } else if (!account.email.isNullOrBlank()) {
                selectedAccountName = account.email
            } else {
                return null
            }
        }
        return Drive.Builder(
            AndroidHttp.newCompatibleTransport(),
            JacksonFactory.getDefaultInstance(),
            credential,
        )
            .setApplicationName(context.getString(R.string.app_name))
            .build()
    }

    private fun ensureWorkFolderId(drive: Drive): String? {
        val existing = drive.files().list()
            .setQ("mimeType='application/vnd.google-apps.folder' and name='$WORK_FOLDER_NAME' and trashed=false")
            .setSpaces("drive")
            .setFields("files(id, name)")
            .execute()
            .files
            ?.firstOrNull()
            ?.id
        if (!existing.isNullOrBlank()) return existing

        val folderMeta = com.google.api.services.drive.model.File().apply {
            name = WORK_FOLDER_NAME
            mimeType = "application/vnd.google-apps.folder"
        }
        return drive.files().create(folderMeta).setFields("id").execute()?.id
    }

    private fun computeFolderSize(drive: Drive, folderId: String): Long {
        var total = 0L
        var pageToken: String? = null
        do {
            val result = drive.files().list()
                .setQ("'$folderId' in parents and trashed=false")
                .setSpaces("drive")
                .setFields("nextPageToken, files(id, size)")
                .setPageToken(pageToken)
                .execute()
            result.files?.forEach { f ->
                total += (f.getSize() ?: 0L)
            }
            pageToken = result.nextPageToken
        } while (!pageToken.isNullOrBlank())
        return total
    }

    companion object {
        private const val TAG = "GoogleDriveManager"
        const val SERVICE_CODE = 1001
        private const val WORK_FOLDER_NAME = "Parabox"

        @Volatile
        private var appContext: Context? = null

        /**
         * Parses the Activity result [Intent] from [GoogleSignInClient.getSignInIntent],
         * preserving exact [ApiException] status codes even when resultCode != RESULT_OK.
         */
        fun parseSignInIntentResult(data: Intent?): Result<GoogleSignInAccount> {
            if (data == null) {
                return Result.failure(
                    IllegalStateException(
                        appContext?.getString(R.string.core_gdrive_signin_cancelled_no_result)
                            ?: "Google sign-in was cancelled or returned no result"
                    )
                )
            }
            return try {
                val account = GoogleSignIn.getSignedInAccountFromIntent(data)
                    .getResult(ApiException::class.java)
                if (account != null) {
                    Result.success(account)
                } else {
                    Result.failure(
                        IllegalStateException(
                            appContext?.getString(R.string.core_gdrive_signin_no_account)
                                ?: "Google sign-in did not return account information"
                        )
                    )
                }
            } catch (e: ApiException) {
                Log.e(TAG, "Google Sign-In failed: statusCode=${e.statusCode}, message=${e.statusMessage}", e)
                Result.failure(e)
            } catch (t: Throwable) {
                Log.e(TAG, "Google Sign-In unexpected error", t)
                Result.failure(t)
            }
        }

        fun formatSignInError(error: Throwable?): String {
            val ctx = appContext
            if (error is ApiException) {
                return when (error.statusCode) {
                    CommonStatusCodes.DEVELOPER_ERROR ->
                        ctx?.getString(R.string.core_gdrive_signin_err_dev)
                            ?: "Google sign-in config error (10): current APK SHA-1 is not registered in Google Cloud / Firebase Console"
                    GoogleSignInStatusCodes.SIGN_IN_CANCELLED,
                    CommonStatusCodes.CANCELED ->
                        ctx?.getString(R.string.core_gdrive_signin_err_cancelled)
                            ?: "Google Drive sign-in cancelled"
                    GoogleSignInStatusCodes.SIGN_IN_FAILED ->
                        ctx?.getString(R.string.core_gdrive_signin_err_failed)
                            ?: "Google Drive sign-in failed (12500); please check network or OAuth settings"
                    CommonStatusCodes.NETWORK_ERROR ->
                        ctx?.getString(R.string.core_gdrive_signin_err_network)
                            ?: "Network error (7); unable to connect to Google services"
                    CommonStatusCodes.SIGN_IN_REQUIRED ->
                        ctx?.getString(R.string.core_gdrive_signin_err_reauth)
                            ?: "Google account re-authorization required (4)"
                    else -> {
                        val detail = error.statusMessage ?: error.localizedMessage.orEmpty()
                        ctx?.getString(R.string.core_gdrive_signin_err_code, error.statusCode, detail)
                            ?: "Google Drive sign-in failed (${error.statusCode}): $detail"
                    }
                }
            }
            return error?.localizedMessage
                ?: ctx?.getString(R.string.core_gdrive_signin_err_incomplete)
                ?: "Google Drive sign-in was not completed"
        }
    }
}
