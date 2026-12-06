package com.ojhdtapp.parabox.core.util.video

import android.content.Context
import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import com.ojhdtapp.parabox.core.util.ExtensionResourceUri
import com.ojhdtapp.parabox.domain.service.extension.ExtensionManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Provides a unified Media3 [DataSource.Factory] supporting:
 * - `parabox-ext://` extension streaming via [ParaboxExtensionDataSource] (cached in [SimpleCache])
 * - `http://` / `https://` progressive streaming via [DefaultHttpDataSource] (cached in [SimpleCache])
 * - `content://` / `file://` local playback via [DefaultDataSource]
 */
@UnstableApi
@Singleton
class VideoPlayerDataSourceFactory @Inject constructor(
    @ApplicationContext private val context: Context,
    private val extensionManager: ExtensionManager,
) : DataSource.Factory {

    private val videoCache: SimpleCache by lazy {
        val cacheDir = File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
        val evictor = LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES)
        val dbProvider = StandaloneDatabaseProvider(context)
        SimpleCache(cacheDir, evictor, dbProvider)
    }

    private val httpDataSourceFactory: DefaultHttpDataSource.Factory by lazy {
        DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(30_000)
    }

    private val extensionDataSourceFactory: ParaboxExtensionDataSource.Factory by lazy {
        ParaboxExtensionDataSource.Factory(extensionManager)
    }

    private val localDataSourceFactory: DefaultDataSource.Factory by lazy {
        DefaultDataSource.Factory(context, httpDataSourceFactory)
    }

    private val cachedHttpFactory: CacheDataSource.Factory by lazy {
        CacheDataSource.Factory()
            .setCache(videoCache)
            .setUpstreamDataSourceFactory(httpDataSourceFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    private val cachedExtensionFactory: CacheDataSource.Factory by lazy {
        CacheDataSource.Factory()
            .setCache(videoCache)
            .setUpstreamDataSourceFactory(extensionDataSourceFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    override fun createDataSource(): DataSource {
        return RoutingDataSource(
            extensionFactory = cachedExtensionFactory,
            httpFactory = cachedHttpFactory,
            localFactory = localDataSourceFactory,
        )
    }

    private class RoutingDataSource(
        private val extensionFactory: DataSource.Factory,
        private val httpFactory: DataSource.Factory,
        private val localFactory: DataSource.Factory,
    ) : DataSource {
        private var activeDataSource: DataSource? = null
        private val transferListeners = mutableListOf<TransferListener>()

        override fun addTransferListener(transferListener: TransferListener) {
            transferListeners.add(transferListener)
            activeDataSource?.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            val scheme = dataSpec.uri.scheme?.lowercase()
            val delegate = when (scheme) {
                ExtensionResourceUri.SCHEME -> extensionFactory.createDataSource()
                "http", "https" -> httpFactory.createDataSource()
                else -> localFactory.createDataSource()
            }
            transferListeners.forEach { delegate.addTransferListener(it) }
            activeDataSource = delegate
            return delegate.open(dataSpec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            return activeDataSource?.read(buffer, offset, length) ?: -1
        }

        override fun getUri(): Uri? = activeDataSource?.uri

        override fun getResponseHeaders(): Map<String, List<String>> =
            activeDataSource?.responseHeaders ?: emptyMap()

        override fun close() {
            activeDataSource?.close()
            activeDataSource = null
        }
    }

    companion object {
        private const val CACHE_DIR_NAME = "video_exo_cache"
        private const val MAX_CACHE_BYTES = 256L * 1024L * 1024L
    }
}
