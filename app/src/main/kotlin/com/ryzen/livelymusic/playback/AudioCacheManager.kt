/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

@OptIn(UnstableApi::class)
class AudioCacheManager(
    context: Context,
    initialMaxSizeMb: Int,
) {
    private val cacheDir = File(context.cacheDir, "lively_audio_cache").apply { mkdirs() }
    private val dbProvider = StandaloneDatabaseProvider(context)
    private var maxBytes: Long = initialMaxSizeMb.toLong() * 1024L * 1024L
    private var cacheInstance: SimpleCache = createCache(maxBytes)

    private val httpFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36")
        .setAllowCrossProtocolRedirects(true)
        .setConnectTimeoutMs(15_000)
        .setReadTimeoutMs(25_000)

    private val upstreamFactory = DefaultDataSource.Factory(context, httpFactory)

    private val _usedBytes = MutableStateFlow(computeDirBytes())
    val usedBytes: StateFlow<Long> = _usedBytes.asStateFlow()

    private fun createCache(limitBytes: Long): SimpleCache =
        SimpleCache(cacheDir, LeastRecentlyUsedCacheEvictor(limitBytes), dbProvider)

    @Synchronized
    fun dataSourceFactory(): CacheDataSource.Factory =
        CacheDataSource.Factory()
            .setCache(cacheInstance)
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    @Synchronized
    fun updateMaxSizeMb(sizeMb: Int) {
        val nextBytes = sizeMb.toLong() * 1024L * 1024L
        if (nextBytes == maxBytes) return
        runCatching { cacheInstance.release() }
        maxBytes = nextBytes
        cacheInstance = createCache(maxBytes)
        refreshUsage()
    }

    @Synchronized
    fun clearCache() {
        runCatching { cacheInstance.release() }
        runCatching {
            cacheDir.deleteRecursively()
            cacheDir.mkdirs()
        }
        cacheInstance = createCache(maxBytes)
        _usedBytes.value = 0L
    }

    fun refreshUsage() {
        _usedBytes.value = runCatching { cacheInstance.cacheSpace.coerceAtLeast(computeDirBytes()) }
            .getOrDefault(computeDirBytes())
    }

    private fun computeDirBytes(): Long =
        cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}
