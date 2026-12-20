/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic

import android.app.Application
import com.ryzen.livelymusic.data.network.OkHttpDownloader
import com.ryzen.livelymusic.data.source.LocalAudioRepository
import com.ryzen.livelymusic.data.source.LyricsRepository
import com.ryzen.livelymusic.data.source.OnlineMusicSource
import com.ryzen.livelymusic.data.source.SpotifyImportRepository
import com.ryzen.livelymusic.data.source.UpdateChecker
import com.ryzen.livelymusic.data.store.LibraryStore
import com.ryzen.livelymusic.playback.AudioCacheManager
import com.ryzen.livelymusic.playback.AudioEffectsManager
import com.ryzen.livelymusic.playback.PlaybackController
import com.ryzen.livelymusic.playback.TrackDownloadManager
import okhttp3.OkHttpClient
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import java.util.concurrent.TimeUnit

class LivelyMusicApp : Application() {
    lateinit var httpClient: OkHttpClient
        private set
    lateinit var onlineSource: OnlineMusicSource
        private set
    lateinit var spotifyImportRepository: SpotifyImportRepository
        private set
    lateinit var lyricsRepository: LyricsRepository
        private set
    lateinit var localAudioRepository: LocalAudioRepository
        private set
    lateinit var libraryStore: LibraryStore
        private set
    lateinit var audioCacheManager: AudioCacheManager
        private set
    lateinit var audioEffectsManager: AudioEffectsManager
        private set
    lateinit var downloadManager: TrackDownloadManager
        private set
    lateinit var playbackController: PlaybackController
        private set
    lateinit var updateChecker: UpdateChecker
        private set

    override fun onCreate() {
        super.onCreate()
        httpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

        if (NewPipe.getDownloader() == null) {
            NewPipe.init(
                OkHttpDownloader(httpClient),
                Localization("en", "US"),
                ContentCountry("US"),
            )
        }

        libraryStore = LibraryStore(this)
        onlineSource = OnlineMusicSource(httpClient)
        spotifyImportRepository = SpotifyImportRepository(httpClient, onlineSource)
        lyricsRepository = LyricsRepository(httpClient)
        updateChecker = UpdateChecker(httpClient)
        localAudioRepository = LocalAudioRepository(this)
        audioCacheManager = AudioCacheManager(this, libraryStore.cacheSizeMb.value)
        audioEffectsManager = AudioEffectsManager(libraryStore)
        downloadManager = TrackDownloadManager(this, audioCacheManager, onlineSource, libraryStore)
        playbackController = PlaybackController(
            context = this,
            onlineSource = onlineSource,
            lyricsRepo = lyricsRepository,
            libraryStore = libraryStore,
            audioCacheManager = audioCacheManager,
        )
    }
}
