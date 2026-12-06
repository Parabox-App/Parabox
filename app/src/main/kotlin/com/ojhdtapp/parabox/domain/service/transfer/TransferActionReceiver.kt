package com.ojhdtapp.parabox.domain.service.transfer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TransferActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var transferManager: TransferManager

    override fun onReceive(context: Context, intent: Intent?) {
        val taskId = intent?.getStringExtra(EXTRA_TASK_ID)?.takeIf { it.isNotBlank() } ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_PAUSE -> transferManager.pauseTransfer(taskId)
                    ACTION_CANCEL -> transferManager.cancelTransfer(taskId)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_PAUSE = "com.ojhdtapp.parabox.action.TRANSFER_PAUSE"
        const val ACTION_CANCEL = "com.ojhdtapp.parabox.action.TRANSFER_CANCEL"
        const val EXTRA_TASK_ID = "extra_transfer_task_id"
    }
}
