package com.ojhdt.parabox.extension.whatsapp

import com.ojhdt.parabox.extension.whatsapp.core.InMemoryWaIndexStore
import com.ojhdt.parabox.extension.whatsapp.core.WaAccountStorage
import com.ojhdt.parabox.extension.whatsapp.core.WaClientApi
import com.ojhdt.parabox.extension.whatsapp.core.WaClientCoordinator
import com.ojhdt.parabox.extension.whatsapp.core.WaContactRecord
import com.ojhdt.parabox.extension.whatsapp.core.WaEvent
import com.ojhdt.parabox.extension.whatsapp.core.WaGroupMetadata
import com.ojhdt.parabox.extension.whatsapp.core.WaMediaMeta
import com.ojhdt.parabox.extension.whatsapp.core.WaSendRequest
import com.ojhdt.parabox.extension.whatsapp.core.WaSendResult
import com.ojhdt.parabox.extension.whatsapp.mapper.WaLocalMediaProbe
import com.ojhdt.parabox.extension.whatsapp.mapper.WaMediaBridge
import com.ojhdt.parabox.extension.whatsapp.mapper.WaResourceUri
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.io.File
import java.nio.file.Files
import java.util.concurrent.ConcurrentHashMap

class FakeWaClientApi : WaClientApi {
    private val flows = ConcurrentHashMap<String, MutableSharedFlow<WaEvent>>()
    val sentRequests = mutableListOf<WaSendRequest>()
    val revokedCalls = mutableListOf<Triple<String, String, Boolean>>()
    val readCalls = mutableListOf<Pair<String, List<String>>>()
    val groupsByJid = mutableMapOf<String, WaGroupMetadata>()
    val usersByJid = mutableMapOf<String, WaContactRecord>()
    val avatarsByJid = mutableMapOf<String, String>()
    var autoConnectOnStart: Boolean = true
    var selfJid: String = "8613800138000@s.whatsapp.net"
    var selfPushName: String = "TestMe"
    var loggedOutAccounts = mutableListOf<String>()
    private var nextMsgSeq = 1

    private fun flow(accountId: String): MutableSharedFlow<WaEvent> =
        flows.computeIfAbsent(accountId) {
            MutableSharedFlow(replay = 0, extraBufferCapacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
        }

    fun emit(accountId: String, event: WaEvent) {
        flow(accountId).tryEmit(event)
    }

    override fun eventsFor(accountId: String): SharedFlow<WaEvent> = flow(accountId).asSharedFlow()

    override suspend fun startLoginQr(accountId: String, dataDir: String): Boolean = true

    override suspend fun startLoginPairCode(accountId: String, dataDir: String, phoneNumber: String): Boolean = true

    override suspend fun startSession(accountId: String, dataDir: String): Boolean {
        if (autoConnectOnStart) {
            emit(accountId, WaEvent.Connected(selfJid, selfPushName))
        }
        return true
    }

    override suspend fun stopSession(accountId: String) = Unit

    override suspend fun logout(accountId: String): Boolean {
        loggedOutAccounts.add(accountId)
        return true
    }

    override suspend fun sendMessage(accountId: String, request: WaSendRequest): WaSendResult {
        sentRequests.add(request)
        val id = "SENT_${nextMsgSeq++}"
        return WaSendResult(ok = true, messageId = id, timestampMs = 1700000000000L + nextMsgSeq)
    }

    override suspend fun revokeMessage(
        accountId: String,
        chatJid: String,
        messageId: String,
        senderJid: String?,
        fromMe: Boolean,
    ): Boolean {
        revokedCalls.add(Triple(chatJid, messageId, fromMe))
        return true
    }

    override suspend fun downloadMedia(accountId: String, media: WaMediaMeta, destPath: String): Boolean {
        val f = File(destPath)
        f.parentFile?.mkdirs()
        f.writeBytes("fake-media-bytes".toByteArray())
        return true
    }

    override suspend fun listParticipatingGroups(accountId: String): List<WaGroupMetadata> =
        groupsByJid.values.toList()

    override suspend fun fetchGroupMetadata(accountId: String, groupJid: String): WaGroupMetadata? =
        groupsByJid[groupJid]

    override suspend fun fetchUserInfo(accountId: String, userJid: String): WaContactRecord? =
        usersByJid[userJid]

    override suspend fun fetchProfilePictureUrl(accountId: String, jid: String): String? =
        avatarsByJid[jid]

    override suspend fun isOnWhatsApp(accountId: String, phoneNumber: String): String? =
        "$phoneNumber@s.whatsapp.net"

    override suspend fun createGroup(
        accountId: String,
        subject: String,
        participantJids: List<String>,
    ): WaGroupMetadata? {
        val g = WaGroupMetadata(
            jid = "120363000000000001@g.us",
            subject = subject,
            participantJids = participantJids,
        )
        groupsByJid[g.jid] = g
        return g
    }

    override suspend fun markChatRead(
        accountId: String,
        chatJid: String,
        messageIds: List<String>,
        senderJid: String?,
    ): Boolean {
        readCalls.add(chatJid to messageIds)
        return true
    }
}

class FakeWaMediaBridge(
    private val cacheRoot: File,
) : WaMediaBridge {
    var stagedFile: File? = null

    override suspend fun resolveIncomingMedia(
        accountId: String,
        chatJid: String,
        messageId: String,
        media: WaMediaMeta,
        hostPackageName: String,
        autoDownload: Boolean,
        maxDownloadBytes: Long,
    ): ParaboxResourceInfo =
        ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo(WaResourceUri.encode(chatJid, messageId))

    override suspend fun downloadMediaToCache(
        accountId: String,
        chatJid: String,
        messageId: String,
        media: WaMediaMeta,
    ): File {
        val f = File(cacheRoot, "${messageId}.bin")
        f.parentFile?.mkdirs()
        f.writeBytes("hello-stream-payload".toByteArray())
        return f
    }

    override suspend fun stageResourceForUpload(
        accountId: String,
        resourceInfo: ParaboxResourceInfo,
        suggestedName: String?,
    ): Pair<File, WaLocalMediaProbe>? {
        val isGif = suggestedName?.endsWith(".gif", ignoreCase = true) == true
        val f = stagedFile ?: File(cacheRoot, if (isGif) "anim.mp4" else (suggestedName ?: "upload.jpg")).apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }
        return f to WaLocalMediaProbe(
            width = 100,
            height = 100,
            durationSeconds = 2,
            mimetype = if (isGif) "video/mp4" else "image/jpeg",
            fileName = f.name,
            isGif = isGif,
            jpegThumbnailB64 = if (isGif) "AQID" else null,
        )
    }
}

fun createTestHarness(): Triple<WaClientCoordinator, FakeWaClientApi, FakeWaMediaBridge> {
    val tmpDir = Files.createTempDirectory("parabox_wa_test_").toFile()
    val storage = WaAccountStorage(tmpDir)
    val api = FakeWaClientApi()
    val coordinator = WaClientCoordinator(
        storage = storage,
        clientApi = api,
        context = null,
        indexStoreFactory = { InMemoryWaIndexStore() },
    )
    val mediaBridge = FakeWaMediaBridge(File(tmpDir, "fake_media"))
    return Triple(coordinator, api, mediaBridge)
}
