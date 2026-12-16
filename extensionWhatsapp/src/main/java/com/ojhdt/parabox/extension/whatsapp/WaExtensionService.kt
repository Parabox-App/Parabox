package com.ojhdt.parabox.extension.whatsapp

import com.ojhdt.parabox.extension.whatsapp.core.WaExtensionContainer
import com.ojhdt.parabox.extension.whatsapp.core.WaNetworkMonitor
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxExtensionProvider
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxExtensionService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class WaExtensionService : ParaboxExtensionService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var networkMonitor: WaNetworkMonitor? = null

    override fun onCreate() {
        super.onCreate()
        val coordinator = WaExtensionContainer.getCoordinator(applicationContext)
        networkMonitor = WaNetworkMonitor(applicationContext).also { monitor ->
            monitor.start {
                serviceScope.launch {
                    coordinator.onNetworkAvailable()
                }
            }
        }
    }

    override fun provideExtensions(): List<ParaboxExtensionProvider> {
        val coordinator = WaExtensionContainer.getCoordinator(applicationContext)
        val mediaBridge = WaExtensionContainer.getMediaBridge(applicationContext)
        return listOf(
            WaExtensionProvider(
                coordinator = coordinator,
                mediaBridge = mediaBridge,
                packageName = packageName,
                context = applicationContext,
            )
        )
    }

    override fun onDestroy() {
        networkMonitor?.stop()
        networkMonitor = null
        serviceScope.cancel()
        runBlocking {
            WaExtensionContainer.getCoordinator(applicationContext).shutdownAll()
        }
        super.onDestroy()
    }
}
