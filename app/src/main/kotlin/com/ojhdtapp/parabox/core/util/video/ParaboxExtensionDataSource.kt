package com.ojhdtapp.parabox.core.util.video

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import com.ojhdtapp.parabox.core.util.ExtensionResourceUri
import com.ojhdtapp.parabox.domain.model.Connection
import com.ojhdtapp.parabox.domain.service.extension.ExtensionManager
import com.ojhdtapp.parabox.protocol.v2.ResourceChunk
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxConnectionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

/**
 * Media3 [DataSource] that streams `parabox-ext://<sessionId>/<resourceId>` media chunks
 * directly from PEP v2 extensions via `StreamResource(offset, length)` with backpressure.
 */
@UnstableApi
class ParaboxExtensionDataSource(
    private val streamProvider: StreamProvider,
) : BaseDataSource(/* isNetwork = */ true) {

    fun interface StreamProvider {
        suspend fun openStream(
            parsed: ExtensionResourceUri.Parsed,
            offset: Long,
            length: Long,
        ): Flow<ResourceChunk>?
    }

    private sealed interface ChunkEvent {
        data class Data(val bytes: ByteArray, val totalSize: Long, val eof: Boolean) : ChunkEvent
        data object EndOfStream : ChunkEvent
        data class Failure(val cause: Throwable) : ChunkEvent
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var currentUri: Uri? = null
    private var opened = false
    private var producerJob: Job? = null
    private var channel: Channel<ChunkEvent>? = null

    private var currentBuffer: ByteArray? = null
    private var currentBufferOffset = 0
    private var bytesRemaining: Long = C.LENGTH_UNSET.toLong()
    private var streamEnded = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        val uri = dataSpec.uri
        currentUri = uri
        val requestedOffset = dataSpec.position.coerceAtLeast(0L)
        val requestedLength = if (dataSpec.length != C.LENGTH_UNSET.toLong() && dataSpec.length > 0L) {
            dataSpec.length
        } else {
            0L
        }
        val resolvedLength = openInternal(uri.toString(), requestedOffset, requestedLength)
        transferStarted(dataSpec)
        return resolvedLength
    }

    internal fun openInternal(uriString: String, requestedOffset: Long, requestedLength: Long): Long {
        val parsed = ExtensionResourceUri.parse(uriString)
            ?: throw IOException("Invalid parabox-ext URI: $uriString")

        val flow = runBlocking(Dispatchers.IO) {
            streamProvider.openStream(parsed, requestedOffset, requestedLength)
        } ?: throw IOException("Extension connection unavailable for $uriString")

        val ch = Channel<ChunkEvent>(capacity = CHANNEL_CAPACITY)
        channel = ch
        streamEnded = false
        currentBuffer = null
        currentBufferOffset = 0

        producerJob = scope.launch {
            try {
                flow.collect { chunk ->
                    val bytes = chunk.data.toByteArray()
                    if (bytes.isNotEmpty() || chunk.totalSize > 0L) {
                        ch.send(ChunkEvent.Data(bytes, chunk.totalSize, chunk.eof))
                    }
                    if (chunk.eof) {
                        ch.send(ChunkEvent.EndOfStream)
                    }
                }
                ch.send(ChunkEvent.EndOfStream)
            } catch (t: Throwable) {
                ch.trySend(ChunkEvent.Failure(t))
            } finally {
                ch.close()
            }
        }

        // Wait for the first chunk to determine totalSize / content length for ExoPlayer seeking.
        val firstEvent = runBlocking(Dispatchers.IO) {
            ch.receiveCatching().getOrNull()
        }

        val resolvedLength: Long = when (firstEvent) {
            is ChunkEvent.Data -> {
                if (firstEvent.bytes.isNotEmpty()) {
                    currentBuffer = firstEvent.bytes
                    currentBufferOffset = 0
                }
                if (firstEvent.eof && firstEvent.bytes.isEmpty()) {
                    streamEnded = true
                }
                val totalFromServer = firstEvent.totalSize
                when {
                    requestedLength > 0L && totalFromServer > 0L ->
                        minOf(requestedLength, (totalFromServer - requestedOffset).coerceAtLeast(0L))
                    requestedLength > 0L -> requestedLength
                    totalFromServer > 0L -> (totalFromServer - requestedOffset).coerceAtLeast(0L)
                    else -> C.LENGTH_UNSET.toLong()
                }
            }
            is ChunkEvent.EndOfStream, null -> {
                streamEnded = true
                0L
            }
            is ChunkEvent.Failure -> {
                closeInternal()
                throw IOException("Failed to stream $uriString", firstEvent.cause)
            }
        }

        bytesRemaining = resolvedLength
        opened = true
        return resolvedLength
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT

        val activeBuf = ensureBuffer() ?: return C.RESULT_END_OF_INPUT
        val available = activeBuf.size - currentBufferOffset
        val maxToRead = if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
            minOf(length.toLong(), available.toLong(), bytesRemaining).toInt()
        } else {
            minOf(length, available)
        }
        if (maxToRead <= 0) return C.RESULT_END_OF_INPUT

        System.arraycopy(activeBuf, currentBufferOffset, buffer, offset, maxToRead)
        currentBufferOffset += maxToRead
        if (currentBufferOffset >= activeBuf.size) {
            currentBuffer = null
            currentBufferOffset = 0
        }
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
            bytesRemaining -= maxToRead
        }
        bytesTransferred(maxToRead)
        return maxToRead
    }

    private fun ensureBuffer(): ByteArray? {
        currentBuffer?.let { buf ->
            if (currentBufferOffset < buf.size) return buf
        }
        if (streamEnded) return null
        val ch = channel ?: return null

        while (true) {
            val event = runBlocking(Dispatchers.IO) {
                ch.receiveCatching().getOrNull()
            }
            when (event) {
                is ChunkEvent.Data -> {
                    if (event.bytes.isNotEmpty()) {
                        currentBuffer = event.bytes
                        currentBufferOffset = 0
                        return event.bytes
                    }
                    if (event.eof) {
                        streamEnded = true
                        return null
                    }
                }
                is ChunkEvent.EndOfStream, null -> {
                    streamEnded = true
                    return null
                }
                is ChunkEvent.Failure -> {
                    streamEnded = true
                    throw IOException("Stream read failed for $currentUri", event.cause)
                }
            }
        }
    }

    override fun getUri(): Uri? = currentUri

    override fun close() {
        val wasOpened = opened
        closeInternal()
        if (wasOpened) {
            transferEnded()
        }
    }

    private fun closeInternal() {
        opened = false
        streamEnded = true
        currentUri = null
        currentBuffer = null
        currentBufferOffset = 0
        bytesRemaining = C.LENGTH_UNSET.toLong()
        producerJob?.cancel()
        producerJob = null
        channel?.close()
        channel = null
    }

    class Factory(
        private val extensionManager: ExtensionManager,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource {
            return ParaboxExtensionDataSource { parsed, offset, length ->
                val connection = awaitConnectionSuccess(extensionManager, parsed.connectionId)
                    ?: return@ParaboxExtensionDataSource null
                connection.streamResource(
                    resourceId = parsed.resourceId,
                    offset = offset,
                    length = length,
                    timeoutSeconds = VIDEO_STREAM_TIMEOUT_SECONDS,
                )
            }
        }

        private suspend fun awaitConnectionSuccess(
            extensionManager: ExtensionManager,
            connectionId: Long,
        ): Connection.ConnectionSuccess? {
            val immediate = extensionManager.connectionFlow.value
                .filterIsInstance<Connection.ConnectionSuccess>()
                .firstOrNull { it.connectionId == connectionId }
            if (immediate != null) {
                return immediate
            }
            return withTimeoutOrNull(CONNECTION_WAIT_MS) {
                extensionManager.connectionFlow
                    .first { list ->
                        list.filterIsInstance<Connection.ConnectionSuccess>()
                            .any { it.connectionId == connectionId }
                    }
                    .filterIsInstance<Connection.ConnectionSuccess>()
                    .firstOrNull { it.connectionId == connectionId }
            }
        }
    }

    companion object {
        private const val CHANNEL_CAPACITY = 16
        private const val CONNECTION_WAIT_MS = 8_000L
        private const val VIDEO_STREAM_TIMEOUT_SECONDS = 300L
    }
}
