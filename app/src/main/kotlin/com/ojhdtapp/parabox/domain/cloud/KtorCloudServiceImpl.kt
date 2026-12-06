package com.ojhdtapp.parabox.domain.cloud

import android.content.Context
import android.util.Log
import androidx.compose.runtime.staticCompositionLocalOf
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxCloudService
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxCloudStatus
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.jvm.javaio.toInputStream
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.minutes

// Parts of this file are copied from https://github.com/whitechi73/OpenShamrock/blob/master/xposed/src/main/java/moe/fuqiuluo/shamrock/utils/DownloadUtils.kt
class KtorCloudServiceImpl(
    val context: Context,
    val fileUtil: FileUtil,
    val ktorClient: HttpClient
) : ParaboxCloudService {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val downloadChannel = Channel<MutableStateFlow<ParaboxCloudStatus>>(Channel.UNLIMITED)
    private val workerStarted = AtomicBoolean(false)

    private fun ensureWorkerStarted() {
        if (!workerStarted.compareAndSet(false, true)) return
        serviceScope.launch {
            Log.d("KtorCloudServiceImpl", "KtorCloudServiceImpl worker started")
            for (stateFlow in downloadChannel) {
                val waiting = stateFlow.value as? ParaboxCloudStatus.Waiting ?: continue
                when (val resourceInfo = waiting.resourceInfo) {
                    is ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo -> {
                        val destFile = FileUtil.createTempFile(
                            context,
                            FileUtil.DEFAULT_AUDIO_NAME,
                            FileUtil.DEFAULT_AUDIO_EXTENSION
                        )
                        val res = runCatching {
                            download(resourceInfo.url, destFile, stateFlow)
                        }.onFailure {
                            Log.e("KtorCloudServiceImpl", "Download failed: ${resourceInfo.url}", it)
                        }.getOrDefault(false)
                        if (res) {
                            val localUri = fileUtil.getUriForFile(destFile)
                            if (localUri != null) {
                                stateFlow.value = ParaboxCloudStatus.Synced(
                                    localUri = localUri,
                                    remoteUrl = resourceInfo.url
                                )
                            } else {
                                stateFlow.value = ParaboxCloudStatus.Failed
                            }
                        } else {
                            stateFlow.value = ParaboxCloudStatus.Failed
                        }
                    }
                    else -> continue
                }
            }
        }
    }

    override suspend fun upload(localResource: ParaboxResourceInfo.ParaboxLocalInfo): Flow<ParaboxCloudStatus> {
        return MutableStateFlow(ParaboxCloudStatus.Waiting(localResource))
    }

    override suspend fun download(remoteResource: ParaboxResourceInfo.ParaboxRemoteInfo): Flow<ParaboxCloudStatus> {
        ensureWorkerStarted()
        val stateFlow = MutableStateFlow<ParaboxCloudStatus>(ParaboxCloudStatus.Waiting(remoteResource))
        downloadChannel.trySend(stateFlow)
        return stateFlow
    }

    suspend fun download(
        urlAdr: String,
        dest: File,
        stateFlow: MutableStateFlow<ParaboxCloudStatus>,
        threadCount: Int = MAX_THREAD,
        headers: Map<String, String> = mapOf()
    ): Boolean {
        return coroutineScope {
            var threadCnt = if (threadCount <= 0) MAX_THREAD else threadCount
            val url = URL(urlAdr)
            val connection = withContext(Dispatchers.IO) { url.openConnection() } as HttpURLConnection
            headers.forEach { (k, v) ->
                connection.setRequestProperty(k, v)
            }
            connection.requestMethod = "GET"
            connection.connectTimeout = 5000
            val responseCode = withContext(Dispatchers.IO) { connection.responseCode }
            if (responseCode == 200) {
                val contentLength = connection.contentLength
                connection.disconnect()
                if (contentLength <= 0) {
                    return@coroutineScope downloadByKtor(url, dest)
                }
                withContext(Dispatchers.IO) {
                    RandomAccessFile(dest, "rw").use { raf ->
                        raf.setLength(contentLength.toLong())
                    }
                }
                if (contentLength <= 1024 * 1024) {
                    threadCnt = 1
                }
                var blockSize = (contentLength * (1.0 / threadCnt)).roundToInt().coerceAtLeast(1)
                val progress = atomic(0)
                val channel = Channel<Int>(Channel.BUFFERED)
                var processed = 0
                val jobs = List(threadCnt) { index ->
                    if (processed + blockSize != contentLength && index == threadCnt - 1) {
                        blockSize = contentLength - processed
                    }
                    val start = processed
                    val end = processed + blockSize - 1
                    processed += blockSize
                    launch(Dispatchers.IO) {
                        reallyDownload(url, start, end, dest, channel)
                    }
                }
                val completed = withTimeoutOrNull(1.minutes) {
                    while (progress.value < contentLength) {
                        stateFlow.value = ParaboxCloudStatus.Downloading(
                            remotePath = urlAdr,
                            progress = progress.value.toFloat() / contentLength,
                            total = contentLength.toLong(),
                            speed = 0
                        )
                        if (progress.addAndGet(channel.receive()) >= contentLength) {
                            break
                        }
                    }
                    true
                } == true
                jobs.forEach { if (it.isActive) it.cancel() }
                channel.close()
                if (!completed) {
                    dest.delete()
                }
                completed
            } else {
                connection.disconnect()
                false
            }
        }
    }

    private suspend fun downloadByKtor(url: URL, dest: File): Boolean {
        val respond = ktorClient.get(url)
        if (respond.status == HttpStatusCode.OK) {
            val channel = respond.bodyAsChannel()
            withContext(Dispatchers.IO) {
                dest.outputStream().use {
                    channel.toInputStream().use { input ->
                        input.copyTo(it)
                    }
                }
            }
            return true
        } else {
            Log.e("KtorCloudServiceImpl", "文件下载失败: ${respond.status}")
        }
        return false
    }

    private suspend fun reallyDownload(url: URL, start: Int, end: Int, dest: File, channel: Channel<Int>) {
        withContext(Dispatchers.IO) {
            val openConnection = url.openConnection() as HttpURLConnection
            try {
                openConnection.requestMethod = "GET"
                openConnection.connectTimeout = 5000
                openConnection.setRequestProperty("range", "bytes=$start-$end")
                val responseCode = openConnection.responseCode
                if (responseCode == 206) {
                    openConnection.inputStream.use { inputStream ->
                        RandomAccessFile(dest, "rw").use { raf ->
                            raf.seek(start.toLong())
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val len = inputStream.read(buf)
                                if (len == -1) break
                                raf.write(buf, 0, len)
                                channel.send(len)
                            }
                        }
                    }
                }
            } finally {
                openConnection.disconnect()
            }
        }
    }

    companion object {
        private const val MAX_THREAD = 4
    }
}

val LocalCloudService = staticCompositionLocalOf<ParaboxCloudService> {
    error("No cloud service provided")
}