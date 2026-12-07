package com.ojhdtapp.parabox.ui.setting.detail

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveAccountState
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveManager
import com.ojhdtapp.parabox.domain.cloud.OneDriveAccountState
import com.ojhdtapp.parabox.domain.cloud.OneDriveManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CloudSettingViewModel @Inject constructor(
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
                _snackbarMessage.emit("Google Drive 登录成功")
            } else {
                _snackbarMessage.emit(errorMessage ?: "Google Drive 登录未完成")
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
            _snackbarMessage.emit("已退出 Google Drive")
        }
    }

    fun signInOneDrive(activity: Activity) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = oneDriveManager.signIn(activity)
            if (res.isSuccess) {
                _snackbarMessage.emit("Microsoft OneDrive 登录成功")
            } else {
                _snackbarMessage.emit(res.exceptionOrNull()?.localizedMessage ?: "Microsoft OneDrive 登录失败")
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
            _snackbarMessage.emit("已退出 Microsoft OneDrive")
        }
    }
}
