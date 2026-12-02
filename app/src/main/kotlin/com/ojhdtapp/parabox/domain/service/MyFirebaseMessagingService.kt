package com.ojhdtapp.parabox.domain.service

import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.ojhdtapp.parabox.domain.service.extension.ExtensionManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import javax.inject.Inject

@AndroidEntryPoint
class MyFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var extensionManager: ExtensionManager

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i(TAG, "FCM token refreshed")
        extensionManager.updateFcmToken(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.i(
            TAG,
            "onMessageReceived from=${remoteMessage.from} msgId=${remoteMessage.messageId} dataKeys=${remoteMessage.data.keys} sentTime=${remoteMessage.sentTime}"
        )
        if (remoteMessage.data.isEmpty()) return

        val payloadJson = JSONObject().apply {
            remoteMessage.data.forEach { (key, value) -> put(key, value) }
            if (remoteMessage.sentTime > 0L) {
                put("google.sentTime", remoteMessage.sentTime)
            }
            remoteMessage.notification?.sound?.takeIf { it.isNotBlank() }?.let { sound ->
                put("google.notification.sound", sound)
            }
        }.toString()

        if (extensionManager.connectionFlow.value.isEmpty()) {
            runCatching {
                ContextCompat.startForegroundService(this, Intent(this, ExtensionService::class.java))
            }.onFailure { err ->
                Log.w(TAG, "Unable to start ExtensionService from FCM wakeup: ${err.message}")
            }
        }

        // Keep FCM wake lock alive until extension finishes processing and emitting the message
        runBlocking {
            withTimeoutOrNull(FCM_PROCESS_TIMEOUT_MS) {
                extensionManager.dispatchPushPayload(payloadJson)
            }
        }
    }

    companion object {
        private const val TAG = "ParaboxFCM"
        private const val FCM_PROCESS_TIMEOUT_MS = 20_000L
    }
}
