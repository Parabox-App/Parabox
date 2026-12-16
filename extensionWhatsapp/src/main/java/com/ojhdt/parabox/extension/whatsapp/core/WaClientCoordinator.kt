package com.ojhdt.parabox.extension.whatsapp.core

import android.content.Context
import kotlinx.coroutines.flow.SharedFlow
import java.util.concurrent.ConcurrentHashMap

class WaClientCoordinator(
    val storage: WaAccountStorage,
    val clientApi: WaClientApi,
    private val context: Context? = null,
    private val indexStoreFactory: (String) -> WaIndexStore = { accountId ->
        if (context != null) {
            SqliteWaIndexStore(context, storage.getIndexDbFile(accountId))
        } else {
            InMemoryWaIndexStore()
        }
    },
) {
    private val activeAccounts = ConcurrentHashMap.newKeySet<String>()
    private val indexStores = ConcurrentHashMap<String, WaIndexStore>()

    fun eventsFor(accountId: String): SharedFlow<WaEvent> = clientApi.eventsFor(accountId)

    fun indexStoreFor(accountId: String): WaIndexStore =
        indexStores.computeIfAbsent(accountId) { indexStoreFactory(it) }

    suspend fun startLoginQr(accountId: String): Boolean {
        val dataDir = storage.getAccountDir(accountId).absolutePath
        return clientApi.startLoginQr(accountId, dataDir)
    }

    suspend fun startLoginPairCode(accountId: String, phoneNumber: String): Boolean {
        val dataDir = storage.getAccountDir(accountId).absolutePath
        return clientApi.startLoginPairCode(accountId, dataDir, phoneNumber)
    }

    suspend fun startSession(accountId: String): Boolean {
        val dataDir = storage.getAccountDir(accountId).absolutePath
        activeAccounts.add(accountId)
        return clientApi.startSession(accountId, dataDir)
    }

    suspend fun stopSession(accountId: String) {
        activeAccounts.remove(accountId)
        clientApi.stopSession(accountId)
    }

    suspend fun onNetworkAvailable() {
        for (accountId in activeAccounts.toList()) {
            if (storage.hasSessionDb(accountId)) {
                runCatching { startSession(accountId) }
            }
        }
    }

    suspend fun logoutAndPurgeAccount(accountId: String) {
        activeAccounts.remove(accountId)
        runCatching { clientApi.logout(accountId) }
        runCatching { clientApi.stopSession(accountId) }
        indexStores.remove(accountId)?.close()
        storage.deleteAccount(accountId)
    }

    suspend fun shutdownAll() {
        for (accountId in activeAccounts.toList()) {
            runCatching { clientApi.stopSession(accountId) }
        }
        activeAccounts.clear()
        indexStores.values.forEach { runCatching { it.close() } }
        indexStores.clear()
    }
}
