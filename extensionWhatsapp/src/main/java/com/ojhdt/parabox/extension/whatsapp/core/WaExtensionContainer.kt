package com.ojhdt.parabox.extension.whatsapp.core

import android.content.Context
import com.ojhdt.parabox.extension.whatsapp.mapper.AndroidWaMediaBridge
import com.ojhdt.parabox.extension.whatsapp.mapper.WaMediaBridge

object WaExtensionContainer {
    @Volatile
    private var coordinator: WaClientCoordinator? = null

    @Volatile
    private var mediaBridge: WaMediaBridge? = null

    fun getCoordinator(context: Context): WaClientCoordinator {
        return coordinator ?: synchronized(this) {
            coordinator ?: WaClientCoordinator(
                storage = WaAccountStorage(context.applicationContext.filesDir),
                clientApi = JniWaClient(),
                context = context.applicationContext,
            ).also { coordinator = it }
        }
    }

    fun getMediaBridge(context: Context): WaMediaBridge {
        return mediaBridge ?: synchronized(this) {
            mediaBridge ?: AndroidWaMediaBridge(
                context = context.applicationContext,
                coordinator = getCoordinator(context.applicationContext),
            ).also { mediaBridge = it }
        }
    }
}
