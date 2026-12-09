package com.ojhdtapp.parabox.ui.setting.detail

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveAccountState
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveManager
import com.ojhdtapp.parabox.domain.cloud.OneDriveAccountState
import com.ojhdtapp.parabox.domain.cloud.OneDriveManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CloudSettingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val googleDriveManager: GoogleDriveManager,
    private val oneDriveManager: OneDriveManager,
) : ViewModel() {

    val googleDriveState: StateFlow<GoogleDriveAccountState> = googleDriveManager.state
    val oneDriveState: StateFlow<OneDriveAccountState> = oneDriveManager.state

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    fun buildGoogleSignInClient(context: Context): GoogleSignInClient =
        googleDriveManager.buildSignInClient(context)

    fun onGoogleSignInResult(account: GoogleSignInAccount?, errorMessage: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            if (account != null) {
                googleDriveManager.handleSignInAccount(account)
                _snackbarMessage.emit(context.getString(R.string.setting_cloud_gdrive_sign_in_success))
            } else {
                _snackbarMessage.emit(errorMessage ?: context.getString(R.string.setting_cloud_gdrive_sign_in_incomplete))
            }
        }
    }

    fun refreshGoogleDrive() {
        viewModelScope.launch(Dispatchers.IO) {
            googleDriveManager.refreshDriveInfo()
        }
    }

    fun signOutGoogleDrive(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            googleDriveManager.signOut(context)
            _snackbarMessage.emit(this@CloudSettingViewModel.context.getString(R.string.setting_cloud_gdrive_sign_out_success))
        }
    }

    fun signInOneDrive(activity: Activity) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = oneDriveManager.signIn(activity)
            if (res.isSuccess) {
                _snackbarMessage.emit(context.getString(R.string.setting_cloud_onedrive_sign_in_success))
            } else {
                _snackbarMessage.emit(res.exceptionOrNull()?.localizedMessage ?: context.getString(R.string.setting_cloud_onedrive_sign_in_failed))
            }
        }
    }

    fun refreshOneDrive() {
        viewModelScope.launch(Dispatchers.IO) {
            oneDriveManager.refreshDriveInfo()
        }
    }

    fun signOutOneDrive() {
        viewModelScope.launch(Dispatchers.IO) {
            oneDriveManager.signOut()
            _snackbarMessage.emit(context.getString(R.string.setting_cloud_onedrive_sign_out_success))
        }
    }
}
