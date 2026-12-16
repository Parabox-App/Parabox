package com.ojhdt.parabox.extension.whatsapp

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import com.google.protobuf.ByteString
import com.ojhdt.parabox.extension.whatsapp.core.WaAccountMeta
import com.ojhdt.parabox.extension.whatsapp.core.WaChatRecord
import com.ojhdt.parabox.extension.whatsapp.core.WaClientCoordinator
import com.ojhdt.parabox.extension.whatsapp.core.WaContactRecord
import com.ojhdt.parabox.extension.whatsapp.core.WaEvent
import com.ojhdt.parabox.extension.whatsapp.core.WaIndexStore
import com.ojhdt.parabox.extension.whatsapp.core.WaLocationMeta
import com.ojhdt.parabox.extension.whatsapp.core.WaSendRequest
import com.ojhdt.parabox.extension.whatsapp.core.WaSyncStateStore
import com.ojhdt.parabox.extension.whatsapp.core.WaWireMessage
import com.ojhdt.parabox.extension.whatsapp.mapper.WaMediaBridge
import com.ojhdt.parabox.extension.whatsapp.mapper.WaMessageMapper
import com.ojhdt.parabox.extension.whatsapp.mapper.WaResourceUri
import com.ojhdtapp.parabox.protocol.v2.LifecycleEventProto
import com.ojhdtapp.parabox.protocol.v2.ResourceChunk
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxResult
import com.ojhdtapp.paraboxdevelopmentkit.model.ReceiveMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.SendMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.chat.ParaboxChat
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAnnotatedText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAtAll
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAudio
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxLocation
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxQuoteReply
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxConnectionStatus
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap

class WaSession(
    sessionId: String,
    extra: JSONObject,
    hostPackageName: String,
    private val coordinator: WaClientCoordinator,
    private val mediaBridge: WaMediaBridge,
    private val loginTimeoutMs: Long = 25_000L,
    private val context: Context? = null,
) : ParaboxSession(sessionId, extra, hostPackageName) {

    private fun str(@StringRes resId: Int, fallback: String): String =
        context?.getString(resId) ?: fallback

    private fun str(@StringRes resId: Int, fallback: String, vararg args: Any): String =
        context?.getString(resId, *args) ?: fallback

    private val accountId: String = extra.optString(WaExtensionProvider.KEY_ACCOUNT_ID)
    private val autoDownloadMedia: Boolean =
        extra.optBoolean(WaExtensionProvider.KEY_AUTO_DOWNLOAD_MEDIA, true)
    private val markReadOnOpen: Boolean =
        extra.optBoolean(WaExtensionProvider.KEY_MARK_READ_ON_OPEN, true)
    private val maxDownloadBytes: Long = (extra.optString(WaExtensionProvider.KEY_MAX_DOWNLOAD_MB)
        .toLongOrNull() ?: WaExtensionProvider.DEFAULT_MAX_DOWNLOAD_MB.toLong())
        .coerceIn(1L, 500L) * 1024L * 1024L

    @Volatile
    private var selfJid: String = extra.optString(WaExtensionProvider.KEY_ACCOUNT_JID)

    @Volatile
    private var selfPhone: String = extra.optString(WaExtensionProvider.KEY_ACCOUNT_PHONE)

    @Volatile
    private var selfPushName: String = extra.optString(WaExtensionProvider.KEY_ACCOUNT_PUSH_NAME)

    @Volatile
    private var syncState: WaSyncStateStore? = null

    @Volatile
    private var indexStore: WaIndexStore? = null

    private val avatarCache = ConcurrentHashMap<String, String>()
    private val recentlyEmittedUuids = ConcurrentHashMap<String, Long>()
    private var eventCollectorJob: Job? = null

    @Volatile
    private var pendingInitOutcome: CompletableDeferred<WaEvent>? = null

    override suspend fun onInitialize(): Boolean {
        if (accountId.isBlank()) {
            updateStatus(
                ParaboxConnectionStatus.Error(
                    str(
                        R.string.session_error_missing_account_id,
                        "Missing WhatsApp account identifier (account_id). Please remove and re-link.",
                    )
                )
            )
            return false
        }
        if (!coordinator.storage.hasSessionDb(accountId)) {
            updateStatus(
                ParaboxConnectionStatus.Error(
                    str(
                        R.string.session_error_invalid_session,
                        "WhatsApp session database is missing. Please link your device again.",
                    )
                )
            )
            return false
        }

        syncState = WaSyncStateStore(coordinator.storage.getSyncStateFile(accountId))
        indexStore = coordinator.indexStoreFor(accountId)
        updateStatus(ParaboxConnectionStatus.Initializing)

        val initDeferred = CompletableDeferred<WaEvent>()
        pendingInitOutcome = initDeferred
        startEventObserver()

        val started = runCatching { coordinator.startSession(accountId) }.getOrDefault(false)
        if (!started) {
            pendingInitOutcome = null
            updateStatus(
                ParaboxConnectionStatus.Error(
                    str(R.string.session_error_start_failed, "Unable to start native WhatsApp client")
                )
            )
            return false
        }

        val outcome = withTimeoutOrNull(loginTimeoutMs) { initDeferred.await() }
        pendingInitOutcome = null

        return when (outcome) {
            is WaEvent.Connected -> {
                applySelfIdentity(outcome.jid, outcome.pushName)
                updateStatus(ParaboxConnectionStatus.Active)
                sessionScope.launch { refreshParticipatingGroups() }
                true
            }
            is WaEvent.LoggedOut -> {
                updateStatus(
                    ParaboxConnectionStatus.Error(
                        str(
                            R.string.session_error_logged_out,
                            "WhatsApp device was unlinked or logged out. Please remove this connection and link again.",
                        )
                    )
                )
                false
            }
            is WaEvent.RestrictionError -> {
                updateStatus(
                    ParaboxConnectionStatus.Error(
                        str(
                            R.string.session_error_banned,
                            "WhatsApp reported a restriction or outdated client: ${outcome.reason}",
                            outcome.reason,
                        )
                    )
                )
                false
            }
            else -> {
                updateStatus(
                    ParaboxConnectionStatus.Reconnecting(
                        1,
                        str(R.string.session_status_timeout_retrying, "WhatsApp connection timed out, retrying…"),
                    )
                )
                false
            }
        }
    }

    private fun startEventObserver() {
        eventCollectorJob?.cancel()
        eventCollectorJob = sessionScope.launch(start = CoroutineStart.UNDISPATCHED) {
            coordinator.eventsFor(accountId).collect { event ->
                try {
                    if (event is WaEvent.Connected || event is WaEvent.LoggedOut || event is WaEvent.RestrictionError) {
                        pendingInitOutcome?.complete(event)
                    }
                    when (event) {
                        is WaEvent.Connected -> {
                            applySelfIdentity(event.jid, event.pushName)
                            updateStatus(ParaboxConnectionStatus.Active)
                        }
                        is WaEvent.Disconnected -> {
                            updateStatus(
                                ParaboxConnectionStatus.Reconnecting(
                                    1,
                                    str(R.string.session_status_reconnecting, "Reconnecting to WhatsApp…"),
                                )
                            )
                        }
                        is WaEvent.LoggedOut -> {
                            updateStatus(
                                ParaboxConnectionStatus.Error(
                                    str(
                                        R.string.session_error_logged_out,
                                        "WhatsApp device was unlinked or logged out. Please remove this connection and link again.",
                                    )
                                )
                            )
                        }
                        is WaEvent.RestrictionError -> {
                            updateStatus(
                                ParaboxConnectionStatus.Error(
                                    str(
                                        R.string.session_error_banned,
                                        "WhatsApp reported a restriction or outdated client: ${event.reason}",
                                        event.reason,
                                    )
                                )
                            )
                        }
                        is WaEvent.MessageReceived -> handleIncomingMessage(event)
                        is WaEvent.MessageRevoked -> handleRevokedMessage(event)
                        is WaEvent.HistoryChatsSynced -> {
                            val store = indexStore
                            event.chats.forEach { chat ->
                                if (chat.jid != STATUS_BROADCAST_JID) {
                                    store?.upsertChat(chat)
                                }
                            }
                            event.contacts.forEach { contact ->
                                store?.upsertContact(contact)
                            }
                        }
                        is WaEvent.GroupUpdated -> {
                            indexStore?.upsertChat(
                                WaChatRecord(
                                    jid = event.group.jid,
                                    name = event.group.subject,
                                    isGroup = true,
                                    avatarUrl = event.group.avatarUrl,
                                )
                            )
                        }
                        is WaEvent.ContactUpdated -> {
                            indexStore?.upsertContact(event.contact)
                        }
                        is WaEvent.Error -> {
                            Log.w(TAG, "[$accountId] Native error: ${event.message}")
                        }
                        else -> Unit
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "[$accountId] Failed to process WaEvent: $event", e)
                }
            }
        }
    }

    private fun applySelfIdentity(jid: String, pushName: String) {
        val cleanJid = WaMessageMapper.stripDeviceFromJid(jid)
        if (cleanJid.isNotBlank()) {
            selfJid = cleanJid
            selfPhone = WaMessageMapper.phoneFromJid(cleanJid)
        }
        if (pushName.isNotBlank()) {
            selfPushName = pushName
        }
        coordinator.storage.saveMeta(
            WaAccountMeta(
                accountId = accountId,
                jid = selfJid,
                phone = selfPhone,
                pushName = selfPushName,
            )
        )
    }

    private suspend fun refreshParticipatingGroups() {
        val store = indexStore ?: return
        val groups = runCatching { coordinator.clientApi.listParticipatingGroups(accountId) }.getOrDefault(emptyList())
        for (g in groups) {
            store.upsertChat(
                WaChatRecord(
                    jid = g.jid,
                    name = g.subject,
                    isGroup = true,
                    avatarUrl = g.avatarUrl,
                )
            )
        }
    }

    private suspend fun handleIncomingMessage(event: WaEvent.MessageReceived) {
        val wire = event.message
        if (wire.chatJid == STATUS_BROADCAST_JID || wire.chatJid.isBlank() || wire.id.isBlank()) {
            return
        }
        indexStore?.upsertMessage(wire)
        if (wire.senderName.isNotBlank() && !wire.fromMe && wire.senderJid.isNotBlank()) {
            indexStore?.upsertContact(
                WaContactRecord(
                    jid = WaMessageMapper.stripDeviceFromJid(wire.senderJid),
                    name = "",
                    pushName = wire.senderName,
                    phone = WaMessageMapper.phoneFromJid(wire.senderJid),
                )
            )
        }

        val uuid = WaMessageMapper.encodeUuid(wire.chatJid, wire.id)
        if (markRecentlyEmitted(uuid)) {
            return
        }
        syncState?.recordMessageTimestamp(wire.chatJid, wire.timestampMs)

        val receiveMessage = mapWireToReceiveMessage(wire)
        emitMessage(receiveMessage, isBackfill = event.isHistorySync)
    }

    private suspend fun handleRevokedMessage(event: WaEvent.MessageRevoked) {
        if (event.chatJid.isBlank() || event.messageId.isBlank()) return
        indexStore?.deleteMessage(event.chatJid, event.messageId)
        val uuid = WaMessageMapper.encodeUuid(event.chatJid, event.messageId)
        emitRecall(uuid)
    }

    override suspend fun onSendMessage(message: SendMessage): ParaboxResult {
        val chatJid = message.chat.uid.trim()
        if (chatJid.isBlank()) {
            return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, "Missing target chat JID")
        }

        val textBuilder = StringBuilder()
        val mentionedJids = linkedSetOf<String>()
        var quotedMsgId: String? = null
        var quotedParticipant: String? = null
        var quotedText: String? = null
        val mediaElements = mutableListOf<ParaboxMessageElement>()
        var locationElement: ParaboxLocation? = null

        fun appendElement(element: ParaboxMessageElement) {
            when (element) {
                is ParaboxPlainText -> textBuilder.append(element.text)
                is ParaboxAt -> {
                    val targetJid = WaMessageMapper.stripDeviceFromJid(element.target.uid)
                    if (targetJid.isNotBlank()) {
                        mentionedJids.add(targetJid)
                        textBuilder.append("@${WaMessageMapper.phoneFromJid(targetJid)} ")
                    }
                }
                is ParaboxAtAll -> {
                    textBuilder.append("@all ")
                }
                is ParaboxAnnotatedText -> element.list.forEach(::appendElement)
                is ParaboxQuoteReply -> {
                    val parsed = element.id?.let { WaMessageMapper.decodeUuid(it) }
                    quotedMsgId = parsed?.messageId ?: element.id
                    quotedParticipant = element.sender?.uid?.takeIf { it.isNotBlank() }
                    quotedText = element.messages.joinToString("") { it.contentToString() }
                }
                is ParaboxImage, is ParaboxVideo, is ParaboxAudio, is ParaboxFile -> {
                    mediaElements.add(element)
                }
                is ParaboxLocation -> {
                    locationElement = element
                }
                else -> Unit
            }
        }

        val hasAtAll = containsAtAll(message.contents)
        message.contents.forEach(::appendElement)

        // Best-effort @all expansion in groups using participant JIDs (capped at 50)
        if (hasAtAll && chatJid.endsWith("@g.us")) {
            val group = runCatching { coordinator.clientApi.fetchGroupMetadata(accountId, chatJid) }.getOrNull()
            if (group != null && group.participantJids.isNotEmpty() && group.participantJids.size <= MAX_AT_ALL_MENTIONS) {
                group.participantJids.forEach { mentionedJids.add(WaMessageMapper.stripDeviceFromJid(it)) }
            }
        }

        val captionOrText = textBuilder.toString().trim()
        var firstMessageUuid = ""
        var quoteConsumed = false

        // 1. Send location if present
        locationElement?.let { loc ->
            val req = WaSendRequest(
                chatJid = chatJid,
                kind = "location",
                latitude = loc.latitude,
                longitude = loc.longitude,
                locationName = loc.name,
                locationAddress = loc.description,
                quotedMessageId = quotedMsgId,
                quotedParticipantJid = quotedParticipant,
                quotedText = quotedText,
            )
            val res = coordinator.clientApi.sendMessage(accountId, req)
            if (!res.ok) {
                return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, res.error.ifBlank { "Failed to send location" })
            }
            quoteConsumed = true
            firstMessageUuid = recordLocalSent(chatJid, res.messageId, res.timestampMs, "location", captionOrText, loc = WaLocationMeta(loc.latitude, loc.longitude, loc.name.orEmpty(), loc.description.orEmpty()))
        }

        // 2. Send media elements (first carries text caption; remaining split sequentially)
        if (mediaElements.isNotEmpty()) {
            mediaElements.forEachIndexed { idx, mediaEl ->
                val caption = if (idx == 0) captionOrText else ""
                val mentions = if (idx == 0) mentionedJids.toList() else emptyList()
                val req = buildMediaSendRequest(
                    chatJid = chatJid,
                    element = mediaEl,
                    caption = caption,
                    mentions = mentions,
                    quotedMsgId = if (!quoteConsumed) quotedMsgId else null,
                    quotedParticipant = if (!quoteConsumed) quotedParticipant else null,
                    quotedText = if (!quoteConsumed) quotedText else null,
                ) ?: return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, "Failed to read local media for upload")

                val res = coordinator.clientApi.sendMessage(accountId, req)
                if (!res.ok) {
                    return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, res.error.ifBlank { "Failed to send media" })
                }
                quoteConsumed = true
                val uuid = recordLocalSent(chatJid, res.messageId, res.timestampMs, req.kind, caption)
                if (firstMessageUuid.isBlank()) firstMessageUuid = uuid
            }
            return ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG, firstMessageUuid)
        }

        // 3. Send plain/annotated text if no media consumed it
        if (captionOrText.isNotBlank()) {
            val req = WaSendRequest(
                chatJid = chatJid,
                kind = "text",
                text = captionOrText,
                mentionedJids = mentionedJids.toList(),
                quotedMessageId = if (!quoteConsumed) quotedMsgId else null,
                quotedParticipantJid = if (!quoteConsumed) quotedParticipant else null,
                quotedText = if (!quoteConsumed) quotedText else null,
            )
            val res = coordinator.clientApi.sendMessage(accountId, req)
            if (!res.ok) {
                return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, res.error.ifBlank { "Failed to send message" })
            }
            val uuid = recordLocalSent(chatJid, res.messageId, res.timestampMs, "text", captionOrText)
            if (firstMessageUuid.isBlank()) firstMessageUuid = uuid
            return ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG, firstMessageUuid)
        }

        if (firstMessageUuid.isNotBlank()) {
            return ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG, firstMessageUuid)
        }
        return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, "Empty message content")
    }

    private suspend fun buildMediaSendRequest(
        chatJid: String,
        element: ParaboxMessageElement,
        caption: String,
        mentions: List<String>,
        quotedMsgId: String?,
        quotedParticipant: String?,
        quotedText: String?,
    ): WaSendRequest? {
        val (kind, resourceInfo, suggestedName, isPtt) = when (element) {
            is ParaboxImage -> Quad("image", element.resourceInfo, element.fileName, false)
            is ParaboxVideo -> Quad("video", element.resourceInfo, element.fileName, false)
            is ParaboxAudio -> Quad("audio", element.resourceInfo, element.fileName, true)
            is ParaboxFile -> Quad("document", element.resourceInfo, element.name, false)
            else -> return null
        }
        val (file, probe) = mediaBridge.stageResourceForUpload(accountId, resourceInfo, suggestedName) ?: return null
        val effectiveKind = if (kind == "image" && probe.isGif) "video" else kind
        return WaSendRequest(
            chatJid = chatJid,
            kind = effectiveKind,
            text = caption,
            mentionedJids = mentions,
            quotedMessageId = quotedMsgId,
            quotedParticipantJid = quotedParticipant,
            quotedText = quotedText,
            filePath = file.absolutePath,
            mimetype = probe.mimetype,
            fileName = probe.fileName,
            ptt = isPtt,
            durationSeconds = probe.durationSeconds,
            width = probe.width,
            height = probe.height,
            gifPlayback = probe.isGif,
            jpegThumbnailB64 = probe.jpegThumbnailB64,
        )
    }

    private fun recordLocalSent(
        chatJid: String,
        messageId: String,
        timestampMs: Long,
        kind: String,
        text: String,
        loc: WaLocationMeta? = null,
    ): String {
        val effectiveId = messageId.ifBlank { "local_${System.currentTimeMillis()}" }
        val uuid = WaMessageMapper.encodeUuid(chatJid, effectiveId)
        markRecentlyEmitted(uuid)
        indexStore?.upsertMessage(
            WaWireMessage(
                id = effectiveId,
                chatJid = chatJid,
                senderJid = selfJid,
                senderName = selfPushName,
                isGroup = chatJid.endsWith("@g.us"),
                fromMe = true,
                timestampMs = WaMessageMapper.normalizeTimestampMs(timestampMs),
                kind = kind,
                text = text,
                location = loc,
            )
        )
        return uuid
    }

    override suspend fun onRecallMessage(messageUuid: String): ParaboxResult {
        val parsed = WaMessageMapper.decodeUuid(messageUuid)
            ?: return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, "Invalid WhatsApp message UUID")
        val stored = indexStore?.getMessage(parsed.chatJid, parsed.messageId)
        val ok = coordinator.clientApi.revokeMessage(
            accountId = accountId,
            chatJid = parsed.chatJid,
            messageId = parsed.messageId,
            senderJid = stored?.senderJid?.ifBlank { null },
            fromMe = stored?.fromMe ?: true,
        )
        return if (ok) {
            indexStore?.deleteMessage(parsed.chatJid, parsed.messageId)
            ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG, messageUuid)
        } else {
            ParaboxResult(ParaboxResult.ERROR_UNKNOWN, "Failed to revoke WhatsApp message")
        }
    }

    override suspend fun onForwardMessages(
        targetChat: ParaboxChat,
        sourceChatUid: String,
        messageUids: List<String>,
        asMergedForward: Boolean,
    ): ParaboxResult {
        // WhatsApp has no native merged-forward bundle; degrade gracefully to sequential forwarded messages.
        val targetJid = targetChat.uid.trim()
        if (targetJid.isBlank() || messageUids.isEmpty()) {
            return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, "Invalid forward target or empty message list")
        }
        val store = indexStore ?: return ParaboxResult(ParaboxResult.ERROR_UNINITIALIZED, "Store not ready")
        var lastUuid = ""
        for (uid in messageUids) {
            val parsed = WaMessageMapper.decodeUuid(uid) ?: continue
            val orig = store.getMessage(parsed.chatJid, parsed.messageId) ?: continue
            val req = when (orig.kind) {
                "location" -> {
                    val loc = orig.location ?: continue
                    WaSendRequest(
                        chatJid = targetJid,
                        kind = "location",
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        locationName = loc.name,
                        locationAddress = loc.address,
                        isForwarded = true,
                    )
                }
                "image", "video", "audio", "document", "sticker" -> {
                    val media = orig.media ?: continue
                    val cached = mediaBridge.downloadMediaToCache(accountId, orig.chatJid, orig.id, media)
                        ?: continue
                    WaSendRequest(
                        chatJid = targetJid,
                        kind = if (orig.kind == "sticker") "image" else orig.kind,
                        text = orig.text,
                        filePath = cached.absolutePath,
                        mimetype = media.mimetype,
                        fileName = media.fileName,
                        ptt = media.ptt,
                        durationSeconds = media.durationSeconds.toInt(),
                        width = media.width,
                        height = media.height,
                        isForwarded = true,
                    )
                }
                else -> {
                    if (orig.text.isBlank()) continue
                    WaSendRequest(
                        chatJid = targetJid,
                        kind = "text",
                        text = orig.text,
                        isForwarded = true,
                    )
                }
            }
            val res = coordinator.clientApi.sendMessage(accountId, req)
            if (!res.ok) {
                return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, res.error.ifBlank { "Forward failed" })
            }
            lastUuid = recordLocalSent(targetJid, res.messageId, res.timestampMs, req.kind, req.text)
        }
        return if (lastUuid.isNotBlank()) {
            ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG, lastUuid)
        } else {
            ParaboxResult(ParaboxResult.ERROR_UNKNOWN, "No forwardable messages found in local index")
        }
    }

    override suspend fun onGetChats(): List<ParaboxChat> {
        refreshParticipatingGroups()
        val chats = indexStore?.listChats().orEmpty()
            .filter { it.jid != STATUS_BROADCAST_JID }
        return chats.map { chat ->
            val displayName = chat.name.ifBlank { resolveDisplayName(chat.jid) }
            val avatar = chat.avatarUrl.takeIf { it.isNotBlank() }
                ?.let { ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo(it) }
                ?: ParaboxResourceInfo.ParaboxEmptyInfo
            ParaboxChat(
                basicInfo = ParaboxBasicInfo(name = displayName, avatar = avatar),
                type = WaMessageMapper.chatTypeForJid(chat.jid),
                uid = chat.jid,
            )
        }
    }

    override suspend fun onGetContacts(): List<ParaboxContact> {
        return indexStore?.listContacts().orEmpty().map { c ->
            val displayName = c.name.ifBlank { c.pushName.ifBlank { c.phone.ifBlank { WaMessageMapper.phoneFromJid(c.jid) } } }
            val avatar = c.avatarUrl.takeIf { it.isNotBlank() }
                ?.let { ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo(it) }
                ?: ParaboxResourceInfo.ParaboxEmptyInfo
            ParaboxContact(
                basicInfo = ParaboxBasicInfo(name = displayName, avatar = avatar),
                uid = c.jid,
            )
        }
    }

    override suspend fun onSyncChatLatestMessages(chatUid: String, limit: Int): List<ReceiveMessage> {
        val wires = indexStore?.getLatestMessages(chatUid, limit.coerceIn(1, 100)).orEmpty()
        return wires.map { mapWireToReceiveMessage(it) }
    }

    override suspend fun onQueryMessageHistory(uuid: String): List<ReceiveMessage> {
        val parsed = WaMessageMapper.decodeUuid(uuid) ?: return emptyList()
        val wires = indexStore?.getMessagesBefore(parsed.chatJid, parsed.messageId, DEFAULT_HISTORY_PAGE_SIZE).orEmpty()
        return wires.map { mapWireToReceiveMessage(it) }
    }

    override suspend fun onSearchMessages(
        chatUid: String,
        query: String,
        senderUid: String?,
        minTimestamp: Long,
        maxTimestamp: Long,
        contentType: Int,
        limit: Int,
    ): List<ReceiveMessage> {
        val kind = if (contentType >= 0) WaMessageMapper.mapContentTypeToKind(contentType) else null
        val wires = indexStore?.searchMessages(
            chatJid = chatUid.takeIf { it.isNotBlank() },
            query = query,
            senderJid = senderUid?.takeIf { it.isNotBlank() },
            minTimestampMs = minTimestamp,
            maxTimestampMs = maxTimestamp,
            kind = kind,
            limit = limit.coerceIn(1, 100),
        ).orEmpty()
        return wires.map { mapWireToReceiveMessage(it) }
    }

    override suspend fun onGetUserBasicInfo(userId: String): ParaboxBasicInfo? {
        if (userId == SELF_USER_ID) {
            val avatarUrl = selfJid.takeIf { it.isNotBlank() }?.let { lookupAvatarUrl(it) }
            val name = selfPushName.ifBlank { selfPhone.ifBlank { WaMessageMapper.phoneFromJid(selfJid) } }
            return ParaboxBasicInfo(
                name = name.ifBlank { "WhatsApp" },
                avatar = avatarUrl?.let { ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo(it) }
                    ?: ParaboxResourceInfo.ParaboxEmptyInfo,
            )
        }
        val cleanJid = WaMessageMapper.stripDeviceFromJid(userId)
        val local = indexStore?.getContact(cleanJid)
        val remote = if (local == null || (local.name.isBlank() && local.pushName.isBlank())) {
            runCatching { coordinator.clientApi.fetchUserInfo(accountId, cleanJid) }.getOrNull()?.also {
                indexStore?.upsertContact(it)
            }
        } else null
        val merged = remote ?: local
        val name = merged?.name?.ifBlank { merged.pushName }?.ifBlank { merged.phone }
            ?: WaMessageMapper.phoneFromJid(cleanJid)
        val avatarUrl = merged?.avatarUrl?.ifBlank { null } ?: lookupAvatarUrl(cleanJid)
        return ParaboxBasicInfo(
            name = name,
            avatar = avatarUrl?.let { ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo(it) }
                ?: ParaboxResourceInfo.ParaboxEmptyInfo,
        )
    }

    override suspend fun onGetGroupBasicInfo(groupId: String): ParaboxBasicInfo? {
        val local = indexStore?.getChat(groupId)
        val remote = runCatching { coordinator.clientApi.fetchGroupMetadata(accountId, groupId) }.getOrNull()
        if (remote != null) {
            indexStore?.upsertChat(
                WaChatRecord(
                    jid = remote.jid,
                    name = remote.subject,
                    isGroup = true,
                    avatarUrl = remote.avatarUrl,
                )
            )
        }
        val name = remote?.subject?.ifBlank { null }
            ?: local?.name?.ifBlank { null }
            ?: WaMessageMapper.phoneFromJid(groupId)
        val avatarUrl = remote?.avatarUrl?.ifBlank { null }
            ?: local?.avatarUrl?.ifBlank { null }
            ?: lookupAvatarUrl(groupId)
        return ParaboxBasicInfo(
            name = name,
            avatar = avatarUrl?.let { ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo(it) }
                ?: ParaboxResourceInfo.ParaboxEmptyInfo,
        )
    }

    override suspend fun onCreateChat(
        memberUids: List<String>,
        groupName: String?,
    ): Pair<ParaboxResult, ParaboxChat?> {
        val cleaned = memberUids.map { it.trim() }.filter { it.isNotBlank() }
        if (cleaned.isEmpty()) {
            return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, "No members specified") to null
        }

        if (cleaned.size == 1 && groupName.isNullOrBlank()) {
            val raw = cleaned.first()
            val jid = if (raw.contains("@")) {
                WaMessageMapper.stripDeviceFromJid(raw)
            } else {
                val digits = raw.filter { it.isDigit() }
                coordinator.clientApi.isOnWhatsApp(accountId, digits) ?: "$digits@s.whatsapp.net"
            }
            val displayName = resolveDisplayName(jid)
            val chat = ParaboxChat(
                basicInfo = ParaboxBasicInfo(name = displayName, avatar = ParaboxResourceInfo.ParaboxEmptyInfo),
                type = ParaboxChat.TYPE_PRIVATE,
                uid = jid,
            )
            indexStore?.upsertChat(WaChatRecord(jid = jid, name = displayName, isGroup = false))
            return ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG) to chat
        }

        val subject = groupName?.trim()?.ifBlank { null } ?: "WhatsApp Group"
        val participantJids = cleaned.map { raw ->
            if (raw.contains("@")) WaMessageMapper.stripDeviceFromJid(raw)
            else "${raw.filter { it.isDigit() }}@s.whatsapp.net"
        }
        val created = coordinator.clientApi.createGroup(accountId, subject, participantJids)
            ?: return ParaboxResult(ParaboxResult.ERROR_UNKNOWN, "Failed to create WhatsApp group") to null
        indexStore?.upsertChat(
            WaChatRecord(jid = created.jid, name = created.subject, isGroup = true, avatarUrl = created.avatarUrl)
        )
        val chat = ParaboxChat(
            basicInfo = ParaboxBasicInfo(name = created.subject, avatar = ParaboxResourceInfo.ParaboxEmptyInfo),
            type = ParaboxChat.TYPE_GROUP,
            uid = created.jid,
        )
        return ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG) to chat
    }

    override suspend fun onChatFocusChanged(chatUid: String, opened: Boolean) {
        if (!opened || !markReadOnOpen || chatUid.isBlank()) return
        val recentIncoming = indexStore?.getLatestMessages(chatUid, 5)
            ?.filter { !it.fromMe }
            .orEmpty()
        if (recentIncoming.isEmpty()) return
        val ids = recentIncoming.map { it.id }
        val sender = if (chatUid.endsWith("@g.us")) recentIncoming.last().senderJid else null
        runCatching {
            coordinator.clientApi.markChatRead(accountId, chatUid, ids, sender)
        }
    }

    override fun onStreamResource(resourceId: String, offset: Long, length: Long): Flow<ResourceChunk> = flow {
        val parsed = WaResourceUri.decode(resourceId) ?: return@flow
        val wire = indexStore?.getMessage(parsed.chatJid, parsed.messageId) ?: return@flow
        val media = wire.media ?: return@flow
        val file = mediaBridge.downloadMediaToCache(accountId, parsed.chatJid, parsed.messageId, media)
            ?: return@flow

        val totalSize = file.length()
        val mime = media.mimetype.ifBlank { "application/octet-stream" }
        val startOffset = offset.coerceIn(0L, totalSize)
        val remainingTarget = if (length > 0L) minOf(length, totalSize - startOffset) else (totalSize - startOffset)

        RandomAccessFile(file, "r").use { raf ->
            raf.seek(startOffset)
            val buffer = ByteArray(STREAM_CHUNK_SIZE)
            var sent = 0L
            while (sent < remainingTarget) {
                val toRead = minOf(buffer.size.toLong(), remainingTarget - sent).toInt()
                val read = raf.read(buffer, 0, toRead)
                if (read <= 0) break
                sent += read
                val isEof = sent >= remainingTarget || (startOffset + sent) >= totalSize
                emit(
                    ResourceChunk.newBuilder()
                        .setData(ByteString.copyFrom(buffer, 0, read))
                        .setTotalSize(totalSize)
                        .setMimeType(mime)
                        .setEof(isEof)
                        .build()
                )
            }
            if (remainingTarget == 0L) {
                emit(
                    ResourceChunk.newBuilder()
                        .setData(ByteString.EMPTY)
                        .setTotalSize(totalSize)
                        .setMimeType(mime)
                        .setEof(true)
                        .build()
                )
            }
        }
    }

    override suspend fun onLifecycleEvent(event: LifecycleEventProto) {
        if (event == LifecycleEventProto.LIFECYCLE_RESUME && status.value !is ParaboxConnectionStatus.Active) {
            if (coordinator.storage.hasSessionDb(accountId)) {
                runCatching { coordinator.startSession(accountId) }
            }
        }
    }

    override suspend fun onClose() {
        eventCollectorJob?.cancel()
        eventCollectorJob = null
        runCatching { coordinator.stopSession(accountId) }
    }

    private suspend fun mapWireToReceiveMessage(wire: WaWireMessage): ReceiveMessage {
        val chatName = wire.chatName.ifBlank { resolveDisplayName(wire.chatJid) }
        val senderJid = if (wire.fromMe && selfJid.isNotBlank()) selfJid else wire.senderJid
        val senderName = wire.senderName.ifBlank {
            if (wire.fromMe) selfPushName.ifBlank { selfPhone } else resolveDisplayName(senderJid)
        }
        return WaMessageMapper.toReceiveMessage(
            wire = wire,
            chatName = chatName,
            senderName = senderName,
            resolveName = ::resolveDisplayName,
            resolveMedia = { w ->
                val m = w.media ?: return@toReceiveMessage ParaboxResourceInfo.ParaboxEmptyInfo
                mediaBridge.resolveIncomingMedia(
                    accountId = accountId,
                    chatJid = w.chatJid,
                    messageId = w.id,
                    media = m,
                    hostPackageName = hostPackageName,
                    autoDownload = autoDownloadMedia,
                    maxDownloadBytes = maxDownloadBytes,
                )
            },
        )
    }

    private fun resolveDisplayName(jid: String): String {
        val clean = WaMessageMapper.stripDeviceFromJid(jid)
        val chat = indexStore?.getChat(clean)
        if (!chat?.name.isNullOrBlank()) return chat!!.name
        val contact = indexStore?.getContact(clean)
        if (!contact?.name.isNullOrBlank()) return contact!!.name
        if (!contact?.pushName.isNullOrBlank()) return contact!!.pushName
        return WaMessageMapper.phoneFromJid(clean)
    }

    private suspend fun lookupAvatarUrl(jid: String): String? {
        avatarCache[jid]?.let { return it.ifBlank { null } }
        val fetched = runCatching { coordinator.clientApi.fetchProfilePictureUrl(accountId, jid) }.getOrNull().orEmpty()
        avatarCache[jid] = fetched
        return fetched.ifBlank { null }
    }

    private fun markRecentlyEmitted(uuid: String): Boolean {
        val now = System.currentTimeMillis()
        val prev = recentlyEmittedUuids.put(uuid, now)
        if (recentlyEmittedUuids.size > 512) {
            val cutoff = now - DEDUP_WINDOW_MS
            recentlyEmittedUuids.entries.removeIf { it.value < cutoff }
        }
        return prev != null && (now - prev) < DEDUP_WINDOW_MS
    }

    private fun containsAtAll(elements: List<ParaboxMessageElement>): Boolean =
        elements.any { el ->
            el is ParaboxAtAll || (el is ParaboxAnnotatedText && containsAtAll(el.list))
        }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    companion object {
        private const val TAG = "WaSession"
        private const val STATUS_BROADCAST_JID = "status@broadcast"
        private const val DEFAULT_HISTORY_PAGE_SIZE = 30
        private const val STREAM_CHUNK_SIZE = 64 * 1024
        private const val DEDUP_WINDOW_MS = 120_000L
        private const val MAX_AT_ALL_MENTIONS = 50
    }
}
