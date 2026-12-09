package com.ojhdtapp.parabox.domain.service.extension

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.service.extension.transport.ExtensionEndpoint
import com.ojhdtapp.parabox.domain.service.extension.transport.ExtensionTransport
import com.ojhdtapp.parabox.protocol.v2.BasicInfoRequest
import com.ojhdtapp.parabox.protocol.v2.ChatFocusFrame
import com.ojhdtapp.parabox.protocol.v2.ExtensionSessionFrame
import com.ojhdtapp.parabox.protocol.v2.ForwardMessagesRequest
import com.ojhdtapp.parabox.protocol.v2.ForwardNodeRequest
import com.ojhdtapp.parabox.protocol.v2.HeartbeatFrame
import com.ojhdtapp.parabox.protocol.v2.HostSessionFrame
import com.ojhdtapp.parabox.protocol.v2.LifecycleEventProto
import com.ojhdtapp.parabox.protocol.v2.MessageAckFrame
import com.ojhdtapp.parabox.protocol.v2.ParaboxExtensionServiceGrpcKt
import com.ojhdtapp.parabox.protocol.v2.QueryHistoryRequest
import com.ojhdtapp.parabox.protocol.v2.RecallMessageRequest
import com.ojhdtapp.parabox.protocol.v2.ResourceChunk
import com.ojhdtapp.parabox.protocol.v2.ResourceStreamRequest
import com.ojhdtapp.parabox.protocol.v2.SearchMessagesRequest
import com.ojhdtapp.parabox.protocol.v2.SendMessageRequest
import com.ojhdtapp.parabox.protocol.v2.SessionInitFrame
import com.ojhdtapp.parabox.protocol.v2.SessionScopedRequest
import com.ojhdtapp.parabox.protocol.v2.SyncChatLatestRequest
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxResult
import com.ojhdtapp.paraboxdevelopmentkit.model.ReceiveMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.SendMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.chat.ParaboxChat
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAudio
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxQuoteReply
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import com.ojhdtapp.paraboxdevelopmentkit.protocol.ParaboxProtoMapper.toDomain
import com.ojhdtapp.paraboxdevelopmentkit.protocol.ParaboxProtoMapper.toProto
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxConnectionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.min

interface SessionInboundHandler {
    suspend fun onReceiveMessage(message: ReceiveMessage, isBackfill: Boolean = false): ParaboxResult
    suspend fun onRecallMessage(messageUuid: String): ParaboxResult
}

class ExtensionSessionClient(
    val sessionId: String,
    val endpoint: ExtensionEndpoint,
    val extra: JSONObject,
    private val hostPackageName: String,
    private val transport: ExtensionTransport,
    private val inboundHandler: SessionInboundHandler,
    private val uriPermissionGranter: ((targetPackage: String, uri: Uri) -> Unit)? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val initialBackoffMs: Long = 1_000L,
    private val maxBackoffMs: Long = 30_000L,
    private val rpcTimeoutSeconds: Long = 15L,
    private val heartbeatIntervalMs: Long = 25_000L,
    private val backgroundHeartbeatIntervalMs: Long = 0L,
    private val heartbeatTimeoutMs: Long = 10_000L,
    private val recoverTimeoutMs: Long = 10_000L,
    private val context: Context? = null,
) {
    private fun str(@StringRes resId: Int, fallback: String): String =
        context?.getString(resId) ?: fallback
    private val _status = MutableStateFlow<ParaboxConnectionStatus>(ParaboxConnectionStatus.Pending)
    val status: StateFlow<ParaboxConnectionStatus> = _status.asStateFlow()

    private val hostForegroundFlow = MutableStateFlow(true)

    private val clientScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private var streamSupervisorJob: Job? = null

    @Volatile
    private var activeOutboundChannel: Channel<HostSessionFrame>? = null

    @Volatile
    private var activeStreamJob: Job? = null

    @Volatile
    private var activeFocusedChatUid: String? = null

    private val reconnectSignal = Channel<Unit>(Channel.CONFLATED)

    fun start() {
        if (streamSupervisorJob?.isActive == true) return
        streamSupervisorJob = clientScope.launch {
            var attempt = 0
            while (isActive) {
                val outbound = Channel<HostSessionFrame>(Channel.UNLIMITED)
                val pongChannel = Channel<Long>(Channel.CONFLATED)
                activeOutboundChannel = outbound
                var forceImmediateReconnect = false
                try {
                    if (attempt == 0) {
                        _status.value = ParaboxConnectionStatus.Initializing
                    } else {
                        _status.value = ParaboxConnectionStatus.Reconnecting(
                            attempt,
                            str(R.string.core_ext_session_reconnecting, "Reconnecting to extension service"),
                        )
                    }
                    val channel = transport.acquireChannel(endpoint)
                    val stub = ParaboxExtensionServiceGrpcKt.ParaboxExtensionServiceCoroutineStub(channel)

                    outbound.send(
                        HostSessionFrame.newBuilder()
                            .setInit(
                                SessionInitFrame.newBuilder()
                                    .setSessionId(sessionId)
                                    .setExtensionKey(endpoint.extensionKey)
                                    .setExtraJson(extra.toString())
                                    .setHostPackageName(hostPackageName)
                                    .build()
                            )
                            .build()
                    )

                    coroutineScope {
                        val streamJob = launch {
                            val heartbeatJob = if (heartbeatIntervalMs > 0L || backgroundHeartbeatIntervalMs > 0L) {
                                launch {
                                    while (isActive) {
                                        val isForeground = hostForegroundFlow.value
                                        val intervalMs = if (isForeground) {
                                            heartbeatIntervalMs
                                        } else {
                                            backgroundHeartbeatIntervalMs
                                        }
                                        if (intervalMs <= 0L) {
                                            if (!isForeground) {
                                                hostForegroundFlow.first { it }
                                                continue
                                            } else {
                                                break
                                            }
                                        }
                                        val switchedToBackground = if (isForeground && backgroundHeartbeatIntervalMs <= 0L) {
                                            withTimeoutOrNull(intervalMs) {
                                                hostForegroundFlow.first { !it }
                                                true
                                            } == true
                                        } else {
                                            delay(intervalMs)
                                            false
                                        }
                                        if (switchedToBackground) continue
                                        val sent = outbound.trySend(
                                            HostSessionFrame.newBuilder()
                                                .setPing(
                                                    HeartbeatFrame.newBuilder()
                                                        .setTimestampMs(System.currentTimeMillis())
                                                        .build()
                                                )
                                                .build()
                                        ).isSuccess
                                        if (!sent) break
                                        val pong = withTimeoutOrNull(heartbeatTimeoutMs) {
                                            pongChannel.receive()
                                        }
                                        if (pong == null) {
                                            throw IllegalStateException(
                                                str(R.string.core_ext_session_heartbeat_timeout, "Extension heartbeat timed out; reconnecting")
                                            )
                                        }
                                    }
                                }
                            } else {
                                null
                            }

                            val inboundEventQueue = Channel<ExtensionSessionFrame>(Channel.UNLIMITED)
                            val inboundWorkerJob = launch {
                                for (queuedFrame in inboundEventQueue) {
                                    when (queuedFrame.payloadCase) {
                                        ExtensionSessionFrame.PayloadCase.RECEIVE_MESSAGE -> {
                                            val event = queuedFrame.receiveMessage
                                            val result = try {
                                                inboundHandler.onReceiveMessage(
                                                    message = event.message.toDomain(),
                                                    isBackfill = event.isBackfill,
                                                )
                                            } catch (e: Exception) {
                                                ParaboxResult(
                                                    ParaboxResult.ERROR_UNKNOWN,
                                                    e.message ?: ParaboxResult.ERROR_UNKNOWN_MSG,
                                                )
                                            }
                                            outbound.trySend(
                                                HostSessionFrame.newBuilder()
                                                    .setAck(
                                                        MessageAckFrame.newBuilder()
                                                            .setAckId(event.ackId)
                                                            .setResult(result.toProto())
                                                            .build()
                                                    )
                                                    .build()
                                            )
                                        }

                                        ExtensionSessionFrame.PayloadCase.RECALL_MESSAGE -> {
                                            val event = queuedFrame.recallMessage
                                            val result = try {
                                                inboundHandler.onRecallMessage(event.messageUuid)
                                            } catch (e: Exception) {
                                                ParaboxResult(
                                                    ParaboxResult.ERROR_UNKNOWN,
                                                    e.message ?: ParaboxResult.ERROR_UNKNOWN_MSG,
                                                )
                                            }
                                            outbound.trySend(
                                                HostSessionFrame.newBuilder()
                                                    .setAck(
                                                        MessageAckFrame.newBuilder()
                                                            .setAckId(event.ackId)
                                                            .setResult(result.toProto())
                                                            .build()
                                                    )
                                                    .build()
                                            )
                                        }

                                        else -> Unit
                                    }
                                }
                            }

                            try {
                                stub.openSession(outbound.consumeAsFlow()).collect { frame ->
                                    when (frame.payloadCase) {
                                        ExtensionSessionFrame.PayloadCase.STATUS_CHANGED -> {
                                            val nextStatus = frame.statusChanged.toDomain()
                                            if (nextStatus is ParaboxConnectionStatus.Active ||
                                                nextStatus is ParaboxConnectionStatus.Standby
                                            ) {
                                                attempt = 0
                                            }
                                            if (nextStatus is ParaboxConnectionStatus.Active) {
                                                activeFocusedChatUid?.let { focusedUid ->
                                                    outbound.trySend(
                                                        HostSessionFrame.newBuilder()
                                                            .setChatFocus(
                                                                ChatFocusFrame.newBuilder()
                                                                    .setChatUid(focusedUid)
                                                                    .setOpened(true)
                                                                    .build()
                                                            )
                                                            .build()
                                                    )
                                                }
                                            }
                                            _status.value = nextStatus
                                        }

                                        ExtensionSessionFrame.PayloadCase.RECEIVE_MESSAGE,
                                        ExtensionSessionFrame.PayloadCase.RECALL_MESSAGE -> {
                                            inboundEventQueue.trySend(frame)
                                        }

                                        ExtensionSessionFrame.PayloadCase.PONG -> {
                                            pongChannel.trySend(frame.pong.timestampMs)
                                        }

                                        ExtensionSessionFrame.PayloadCase.PAYLOAD_NOT_SET,
                                        null -> Unit
                                    }
                                }
                            } finally {
                                inboundEventQueue.close()
                                inboundWorkerJob.cancel()
                                heartbeatJob?.cancel()
                            }
                        }
                        activeStreamJob = streamJob
                        streamJob.join()
                    }

                    // Stream completed cleanly without cancellation: reconnect unless closed
                    if (!isActive) break
                    attempt += 1
                    _status.value = ParaboxConnectionStatus.Reconnecting(
                        attempt,
                        str(R.string.core_ext_session_stream_disconnected, "Session stream disconnected; preparing to reconnect"),
                    )
                } catch (e: ForceReconnectException) {
                    if (!isActive) break
                    attempt = 0
                    forceImmediateReconnect = true
                    _status.value = ParaboxConnectionStatus.Reconnecting(
                        1,
                        str(R.string.core_ext_session_rebuilding, "Rebuilding extension session"),
                    )
                    transport.invalidateChannel(endpoint)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isActive) break
                    attempt += 1
                    val reason = e.message ?: str(R.string.core_ext_session_unavailable, "Extension service unavailable")
                    _status.value = ParaboxConnectionStatus.Reconnecting(attempt, reason)
                    transport.invalidateChannel(endpoint)
                } finally {
                    activeStreamJob = null
                    pongChannel.close()
                    outbound.close()
                    if (activeOutboundChannel === outbound) {
                        activeOutboundChannel = null
                    }
                }

                if (!forceImmediateReconnect) {
                    val shift = (attempt - 1).coerceIn(0, 6)
                    val backoff = min(maxBackoffMs, initialBackoffMs * (1L shl shift))
                    withTimeoutOrNull(backoff) {
                        reconnectSignal.receive()
                    }
                }
            }
        }
    }

    fun forceReconnect() {
        _status.value = ParaboxConnectionStatus.Reconnecting(
            1,
            str(R.string.core_ext_session_rebuilding, "Rebuilding extension session"),
        )
        val current = activeStreamJob
        if (current != null && current.isActive) {
            current.cancel(ForceReconnectException())
        }
        reconnectSignal.trySend(Unit)
    }

    private class ForceReconnectException : CancellationException("Force reconnect requested")

    fun sendLifecycleEvent(event: LifecycleEventProto) {
        when (event) {
            LifecycleEventProto.LIFECYCLE_RESUME -> hostForegroundFlow.value = true
            LifecycleEventProto.LIFECYCLE_PAUSE,
            LifecycleEventProto.LIFECYCLE_STOP,
            -> hostForegroundFlow.value = false
            else -> Unit
        }
        if (event == LifecycleEventProto.LIFECYCLE_RESUME &&
            (_status.value is ParaboxConnectionStatus.Reconnecting || _status.value is ParaboxConnectionStatus.Error)
        ) {
            reconnectSignal.trySend(Unit)
        }
        activeOutboundChannel?.trySend(
            HostSessionFrame.newBuilder()
                .setLifecycle(event)
                .build()
        )
    }

    fun notifyChatFocus(chatUid: String, opened: Boolean) {
        if (chatUid.isBlank()) return
        if (opened) {
            activeFocusedChatUid = chatUid
        } else if (activeFocusedChatUid == chatUid) {
            activeFocusedChatUid = null
        }
        activeOutboundChannel?.trySend(
            HostSessionFrame.newBuilder()
                .setChatFocus(
                    ChatFocusFrame.newBuilder()
                        .setChatUid(chatUid)
                        .setOpened(opened)
                        .build()
                )
                .build()
        )
    }

    fun updateLocalStatus(newStatus: ParaboxConnectionStatus) {
        _status.value = newStatus
    }

    fun close() {
        activeOutboundChannel?.close()
        activeOutboundChannel = null
        streamSupervisorJob?.cancel()
        clientScope.cancel()
    }

    private fun unaryStub(timeoutSeconds: Long = rpcTimeoutSeconds): ParaboxExtensionServiceGrpcKt.ParaboxExtensionServiceCoroutineStub {
        val channel = transport.acquireChannel(endpoint)
        return ParaboxExtensionServiceGrpcKt.ParaboxExtensionServiceCoroutineStub(channel)
            .withDeadlineAfter(timeoutSeconds, TimeUnit.SECONDS)
    }

    suspend fun sendMessage(message: SendMessage): ParaboxResult {
        val firstResult = executeSendMessage(message)
        if (firstResult.code == ParaboxResult.ERROR_UNINITIALIZED ||
            firstResult.code == ParaboxResult.ERROR_DISCONNECTED
        ) {
            forceReconnect()
            val recovered = withTimeoutOrNull(recoverTimeoutMs) {
                _status.first { it is ParaboxConnectionStatus.Active }
            } != null
            if (recovered) {
                return executeSendMessage(message)
            }
            return ParaboxResult(
                ParaboxResult.ERROR_DISCONNECTED,
                str(R.string.core_ext_session_interrupted_retry, "Extension session interrupted and rebuilding; please try again later"),
            )
        }
        return firstResult
    }

    private suspend fun executeSendMessage(message: SendMessage): ParaboxResult {
        return try {
            if (endpoint is ExtensionEndpoint.BinderService && uriPermissionGranter != null) {
                grantUrisForElements(endpoint.packageName, message.contents)
            }
            val hasLargeMedia = message.contents.any { it is ParaboxFile || it is ParaboxVideo }
            val timeoutSec = if (hasLargeMedia) MEDIA_SEND_MESSAGE_TIMEOUT_SECONDS else SEND_MESSAGE_TIMEOUT_SECONDS
            unaryStub(timeoutSeconds = timeoutSec).sendMessage(
                SendMessageRequest.newBuilder()
                    .setSessionId(sessionId)
                    .setMessage(message.toProto())
                    .build()
            ).toDomain()
        } catch (e: io.grpc.StatusException) {
            when (e.status.code) {
                io.grpc.Status.Code.DEADLINE_EXCEEDED ->
                    ParaboxResult(ParaboxResult.ERROR_TIMEOUT, str(R.string.core_ext_session_send_timeout, "Send timed out; please check network or extension status"))
                io.grpc.Status.Code.UNAVAILABLE ->
                    ParaboxResult(ParaboxResult.ERROR_DISCONNECTED, str(R.string.core_ext_session_disconnected, "Extension service disconnected"))
                else ->
                    ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.status.description ?: e.message ?: ParaboxResult.ERROR_UNKNOWN_MSG)
            }
        } catch (e: Exception) {
            ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.message ?: ParaboxResult.ERROR_UNKNOWN_MSG)
        }
    }

    companion object {
        private const val SEND_MESSAGE_TIMEOUT_SECONDS = 60L
        private const val MEDIA_SEND_MESSAGE_TIMEOUT_SECONDS = 300L
        private const val STREAM_RESOURCE_TIMEOUT_SECONDS = 30L
        private const val PUSH_PROCESS_TIMEOUT_SECONDS = 25L
        private const val SYNC_CHAT_TIMEOUT_SECONDS = 20L
    }

    private fun grantUrisForElements(targetPackage: String, elements: List<ParaboxMessageElement>) {
        elements.forEach { elem ->
            when (elem) {
                is ParaboxImage -> grantResourceUri(targetPackage, elem.resourceInfo)
                is ParaboxAudio -> grantResourceUri(targetPackage, elem.resourceInfo)
                is ParaboxVideo -> {
                    grantResourceUri(targetPackage, elem.resourceInfo)
                    elem.thumbnailResourceInfo?.let { grantResourceUri(targetPackage, it) }
                }
                is ParaboxFile -> grantResourceUri(targetPackage, elem.resourceInfo)
                is ParaboxQuoteReply -> grantUrisForElements(targetPackage, elem.messages)
                is ParaboxForward -> elem.list.forEach { node -> grantUrisForElements(targetPackage, node.messages) }
                else -> Unit
            }
        }
    }

    private fun grantResourceUri(targetPackage: String, resourceInfo: ParaboxResourceInfo) {
        when (resourceInfo) {
            is ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo -> {
                runCatching { uriPermissionGranter?.invoke(targetPackage, resourceInfo.uri) }
            }
            is ParaboxResourceInfo.ParaboxSyncedInfo -> {
                grantResourceUri(targetPackage, resourceInfo.local)
            }
            else -> Unit
        }
    }

    suspend fun forwardMessages(
        targetChat: ParaboxChat,
        sourceChatUid: String,
        messageUids: List<String>,
        asMergedForward: Boolean = false,
    ): ParaboxResult {
        return try {
            unaryStub(timeoutSeconds = SEND_MESSAGE_TIMEOUT_SECONDS).forwardMessages(
                ForwardMessagesRequest.newBuilder()
                    .setSessionId(sessionId)
                    .setTargetChat(targetChat.toProto())
                    .setSourceChatUid(sourceChatUid)
                    .addAllMessageUids(messageUids)
                    .setAsMergedForward(asMergedForward)
                    .build()
            ).toDomain()
        } catch (e: io.grpc.StatusException) {
            when (e.status.code) {
                io.grpc.Status.Code.UNIMPLEMENTED ->
                    ParaboxResult(ParaboxResult.ERROR_UNSUPPORTED, str(R.string.core_ext_session_forward_by_id_unsupported, "Extension does not support forwarding by ID"))
                io.grpc.Status.Code.DEADLINE_EXCEEDED ->
                    ParaboxResult(ParaboxResult.ERROR_TIMEOUT, str(R.string.core_ext_session_forward_timeout, "Forward timed out; please check network or extension status"))
                io.grpc.Status.Code.UNAVAILABLE ->
                    ParaboxResult(ParaboxResult.ERROR_DISCONNECTED, str(R.string.core_ext_session_disconnected, "Extension service disconnected"))
                else ->
                    ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.status.description ?: e.message ?: ParaboxResult.ERROR_UNKNOWN_MSG)
            }
        } catch (e: Exception) {
            ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.message ?: ParaboxResult.ERROR_UNKNOWN_MSG)
        }
    }

    suspend fun recallMessage(messageUuid: String): ParaboxResult {
        return try {
            unaryStub().recallMessage(
                RecallMessageRequest.newBuilder()
                    .setSessionId(sessionId)
                    .setMessageUuid(messageUuid)
                    .build()
            ).toDomain()
        } catch (e: Exception) {
            ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.message ?: ParaboxResult.ERROR_UNKNOWN_MSG)
        }
    }

    suspend fun getContacts(): List<ParaboxContact> {
        return runCatching {
            unaryStub(timeoutSeconds = SYNC_CHAT_TIMEOUT_SECONDS).getContacts(
                SessionScopedRequest.newBuilder().setSessionId(sessionId).build()
            ).contactsList.map { it.toDomain() }
        }.getOrDefault(emptyList())
    }

    suspend fun getChats(): List<ParaboxChat> {
        return runCatching {
            unaryStub().getChats(
                SessionScopedRequest.newBuilder().setSessionId(sessionId).build()
            ).chatsList.map { it.toDomain() }
        }.getOrDefault(emptyList())
    }

    suspend fun queryMessageHistory(uuid: String): List<ReceiveMessage> {
        return runCatching { queryMessageHistoryOrThrow(uuid) }.getOrDefault(emptyList())
    }

    suspend fun queryMessageHistoryOrThrow(uuid: String): List<ReceiveMessage> {
        return unaryStub(timeoutSeconds = SYNC_CHAT_TIMEOUT_SECONDS).queryMessageHistory(
            QueryHistoryRequest.newBuilder()
                .setSessionId(sessionId)
                .setMessageUuid(uuid)
                .build()
        ).messagesList.map { it.toDomain() }
    }

    suspend fun syncChatLatestMessages(chatUid: String, limit: Int = 30): List<ReceiveMessage> {
        if (chatUid.isBlank()) return emptyList()
        return runCatching {
            unaryStub(timeoutSeconds = SYNC_CHAT_TIMEOUT_SECONDS).syncChatLatestMessages(
                SyncChatLatestRequest.newBuilder()
                    .setSessionId(sessionId)
                    .setChatUid(chatUid)
                    .setLimit(limit.coerceIn(1, 100))
                    .build()
            ).messagesList.map { it.toDomain() }
        }.getOrDefault(emptyList())
    }

    suspend fun searchMessages(
        chatUid: String,
        query: String,
        senderUid: String? = null,
        minTimestamp: Long = 0L,
        maxTimestamp: Long = 0L,
        contentType: Int = -1,
        limit: Int = 50,
    ): List<ReceiveMessage> {
        if (chatUid.isBlank()) return emptyList()
        return runCatching {
            unaryStub(timeoutSeconds = SYNC_CHAT_TIMEOUT_SECONDS).searchMessages(
                SearchMessagesRequest.newBuilder()
                    .setSessionId(sessionId)
                    .setChatUid(chatUid)
                    .setQuery(query)
                    .setSenderUid(senderUid.orEmpty())
                    .setMinTimestamp(minTimestamp)
                    .setMaxTimestamp(maxTimestamp)
                    .setContentType(contentType)
                    .setLimit(limit.coerceIn(1, 100))
                    .build()
            ).messagesList.map { it.toDomain() }
        }.getOrDefault(emptyList())
    }

    suspend fun getGroupBasicInfo(groupId: String): ParaboxBasicInfo? {
        return runCatching {
            val resp = unaryStub().getGroupBasicInfo(
                BasicInfoRequest.newBuilder()
                    .setSessionId(sessionId)
                    .setTargetId(groupId)
                    .build()
            )
            if (resp.found && resp.hasBasicInfo()) resp.basicInfo.toDomain() else null
        }.getOrNull()
    }

    suspend fun getUserBasicInfo(userId: String): ParaboxBasicInfo? {
        return runCatching {
            val resp = unaryStub().getUserBasicInfo(
                BasicInfoRequest.newBuilder()
                    .setSessionId(sessionId)
                    .setTargetId(userId)
                    .build()
            )
            if (resp.found && resp.hasBasicInfo()) resp.basicInfo.toDomain() else null
        }.getOrNull()
    }

    suspend fun queryForwardNode(nodeId: String): ParaboxForward.ForwardNode? {
        return runCatching {
            val resp = unaryStub().queryForwardNode(
                ForwardNodeRequest.newBuilder()
                    .setSessionId(sessionId)
                    .setNodeId(nodeId)
                    .build()
            )
            if (resp.found && resp.hasNode()) resp.node.toDomain() else null
        }.getOrNull()
    }

    suspend fun queryForwardBundle(nodeId: String): ParaboxForward? {
        return runCatching {
            val resp = unaryStub().queryForwardNode(
                ForwardNodeRequest.newBuilder()
                    .setSessionId(sessionId)
                    .setNodeId(nodeId)
                    .build()
            )
            if (!resp.found) return@runCatching null
            val nodes = when {
                resp.nodesCount > 0 -> resp.nodesList.map { it.toDomain() }
                resp.hasNode() -> listOf(resp.node.toDomain())
                else -> emptyList()
            }
            if (nodes.isEmpty()) return@runCatching null
            ParaboxForward(
                list = nodes,
                id = nodeId,
                title = resp.title.takeIf { it.isNotBlank() },
                summary = resp.summary.takeIf { it.isNotBlank() },
                preview = resp.previewList.toList(),
                isLoaded = true,
            )
        }.getOrNull()
    }

    suspend fun registerPushToken(fcmToken: String): ParaboxResult {
        return try {
            unaryStub().registerPushToken(
                com.ojhdtapp.parabox.protocol.v2.RegisterPushTokenRequest.newBuilder()
                    .setSessionId(sessionId)
                    .setFcmToken(fcmToken)
                    .build()
            ).toDomain()
        } catch (e: Exception) {
            ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.message ?: ParaboxResult.ERROR_UNKNOWN_MSG)
        }
    }

    suspend fun processPushPayload(payloadJson: String): ParaboxResult {
        return try {
            unaryStub(timeoutSeconds = PUSH_PROCESS_TIMEOUT_SECONDS).processPushPayload(
                com.ojhdtapp.parabox.protocol.v2.ProcessPushPayloadRequest.newBuilder()
                    .setSessionId(sessionId)
                    .setPayloadJson(payloadJson)
                    .build()
            ).toDomain()
        } catch (e: Exception) {
            ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.message ?: ParaboxResult.ERROR_UNKNOWN_MSG)
        }
    }

    suspend fun createChat(
        memberUids: List<String>,
        groupName: String? = null,
    ): Pair<ParaboxResult, ParaboxChat?> {
        return try {
            val resp = unaryStub().createChat(
                com.ojhdtapp.parabox.protocol.v2.CreateChatRequest.newBuilder()
                    .setSessionId(sessionId)
                    .addAllMemberUids(memberUids)
                    .setGroupName(groupName.orEmpty())
                    .build()
            )
            val result = if (resp.hasResult()) {
                resp.result.toDomain()
            } else {
                ParaboxResult(ParaboxResult.ERROR_UNKNOWN, ParaboxResult.ERROR_UNKNOWN_MSG)
            }
            val chat = if (resp.hasChat()) resp.chat.toDomain() else null
            result to chat
        } catch (e: io.grpc.StatusException) {
            when (e.status.code) {
                io.grpc.Status.Code.UNIMPLEMENTED ->
                    ParaboxResult(ParaboxResult.ERROR_UNSUPPORTED, str(R.string.core_ext_session_create_chat_unsupported, "This extension does not support creating direct chats or groups")) to null
                io.grpc.Status.Code.UNAVAILABLE ->
                    ParaboxResult(ParaboxResult.ERROR_DISCONNECTED, str(R.string.core_ext_session_disconnected, "Extension service disconnected")) to null
                io.grpc.Status.Code.DEADLINE_EXCEEDED ->
                    ParaboxResult(ParaboxResult.ERROR_TIMEOUT, str(R.string.core_ext_session_create_chat_timeout, "Creating chat timed out")) to null
                else ->
                    ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.status.description ?: e.message ?: ParaboxResult.ERROR_UNKNOWN_MSG) to null
            }
        } catch (e: Exception) {
            ParaboxResult(ParaboxResult.ERROR_UNKNOWN, e.message ?: ParaboxResult.ERROR_UNKNOWN_MSG) to null
        }
    }

    fun streamResource(
        resourceId: String,
        offset: Long = 0L,
        length: Long = 0L,
        timeoutSeconds: Long = STREAM_RESOURCE_TIMEOUT_SECONDS,
    ): Flow<ResourceChunk> {
        return unaryStub(timeoutSeconds = timeoutSeconds).streamResource(
            ResourceStreamRequest.newBuilder()
                .setSessionId(sessionId)
                .setResourceId(resourceId)
                .setOffset(offset)
                .setLength(length.coerceAtLeast(0L))
                .build()
        )
    }
}
