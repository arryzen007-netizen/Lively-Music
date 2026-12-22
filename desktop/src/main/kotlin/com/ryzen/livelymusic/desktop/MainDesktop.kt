/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * App created by ryzen.
 */
package com.ryzen.livelymusic.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.ryzen.livelymusic.data.model.AppThemePreset
import com.ryzen.livelymusic.data.model.AudioQualityPref
import com.ryzen.livelymusic.data.model.AudioSourceId
import com.ryzen.livelymusic.data.model.CacheSizeOption
import com.ryzen.livelymusic.data.model.CrossfadeOption
import com.ryzen.livelymusic.data.model.GlassIntensity
import com.ryzen.livelymusic.data.model.HomePersonalizationConfig
import com.ryzen.livelymusic.data.model.HomeSection
import com.ryzen.livelymusic.data.model.LyricsSourceId
import com.ryzen.livelymusic.data.model.PlaybackSpeedOption
import com.ryzen.livelymusic.data.model.PlayerPreferences
import com.ryzen.livelymusic.data.model.RepeatMode
import com.ryzen.livelymusic.data.model.ReplayStats
import com.ryzen.livelymusic.data.model.SleepTimerOption
import com.ryzen.livelymusic.data.model.SourceTestResult
import com.ryzen.livelymusic.data.model.SourcesConfig
import com.ryzen.livelymusic.data.model.Track
import com.ryzen.livelymusic.data.model.TrackSource
import com.ryzen.livelymusic.data.model.UserPlaylist
import com.ryzen.livelymusic.data.model.formatBytes
import com.ryzen.livelymusic.data.model.formatDurationMs
import com.ryzen.livelymusic.data.network.OkHttpDownloader
import com.ryzen.livelymusic.data.source.LyricsRepository
import com.ryzen.livelymusic.data.source.OnlineMusicSource
import com.ryzen.livelymusic.data.source.SpotifyImportProgress
import com.ryzen.livelymusic.data.source.SpotifyImportRepository
import com.ryzen.livelymusic.data.source.UpdateCheckState
import com.ryzen.livelymusic.data.source.UpdateChecker
import com.ryzen.livelymusic.data.source.UpdateInfo
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import org.jetbrains.skia.Image as SkiaImage
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.net.URI
import java.util.concurrent.TimeUnit
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

private enum class PcNavTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    SEARCH("Search", Icons.Rounded.Search),
    LIBRARY("Library", Icons.Rounded.LibraryMusic),
    SETTINGS("Settings", Icons.Rounded.Settings),
}

private enum class PcSettingsCategory(val title: String, val subtitle: String, val icon: ImageVector) {
    THEME("Theme", "Colors, glass depth & cover aura", Icons.Rounded.ColorLens),
    AUDIO("Audio", "320 kbps quality lock, equalizer & cache", Icons.Rounded.GraphicEq),
    SOURCES("Sources", "Audio priority, lyrics & shared server", Icons.Rounded.Dns),
    PLAYBACK("Playback", "Crossfade & home personalization", Icons.Rounded.PlayCircleOutline),
    APP("Storage & App", "Offline songs & info", Icons.Rounded.Info),
}

private enum class PcSettingsSub(val parent: PcSettingsCategory, val title: String, val icon: ImageVector) {
    THEME_PALETTE(PcSettingsCategory.THEME, "Color Themes", Icons.Rounded.ColorLens),
    THEME_DEPTH(PcSettingsCategory.THEME, "Glass Blur Depth", Icons.Rounded.Layers),
    THEME_AURA(PcSettingsCategory.THEME, "Dynamic Cover Aura", Icons.Rounded.AutoAwesome),
    THEME_APPEARANCE(PcSettingsCategory.THEME, "Player Appearance", Icons.Rounded.Visibility),

    AUDIO_QUALITY(PcSettingsCategory.AUDIO, "Quality Lock", Icons.Rounded.HighQuality),
    AUDIO_EQ(PcSettingsCategory.AUDIO, "Studio Equalizer", Icons.Rounded.Equalizer),
    AUDIO_CACHE(PcSettingsCategory.AUDIO, "Music Stream Cache", Icons.Rounded.Cached),
    AUDIO_DSP(PcSettingsCategory.AUDIO, "Playback Audio", Icons.Rounded.GraphicEq),

    SOURCES_AUDIO(PcSettingsCategory.SOURCES, "Audio Sources Order", Icons.Rounded.Dns),
    SOURCES_LYRICS(PcSettingsCategory.SOURCES, "Lyrics Sources", Icons.Rounded.Lyrics),
    SOURCES_SERVER(PcSettingsCategory.SOURCES, "Matching & Custom Server", Icons.Rounded.Tune),

    PLAYBACK_CROSSFADE(PcSettingsCategory.PLAYBACK, "Crossfade", Icons.Rounded.Tune),
    PLAYBACK_SPEED_QUEUE(PcSettingsCategory.PLAYBACK, "Speed & Queue", Icons.Rounded.Speed),
    PLAYBACK_HOME(PcSettingsCategory.PLAYBACK, "Home Personalization", Icons.Rounded.Home),

    APP_OFFLINE(PcSettingsCategory.APP, "Offline App Downloads", Icons.Rounded.DownloadDone),
    APP_BACKUP(PcSettingsCategory.APP, "Backup & Restore", Icons.Rounded.Backup),
    APP_UPDATES(PcSettingsCategory.APP, "App Updates", Icons.Rounded.SystemUpdate),
    APP_ABOUT(PcSettingsCategory.APP, "About", Icons.Rounded.Info),
}

fun main() = application {
    val httpClient = remember {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
    remember {
        if (NewPipe.getDownloader() == null) {
            NewPipe.init(OkHttpDownloader(httpClient), Localization("en", "US"), ContentCountry("US"))
        }
        true
    }

    val store = remember { DesktopStore() }
    val onlineSource = remember { OnlineMusicSource(httpClient) }
    val spotifyRepo = remember { SpotifyImportRepository(httpClient, onlineSource) }
    val lyricsRepo = remember { LyricsRepository(httpClient) }
    val updateChecker = remember { UpdateChecker(httpClient) }
    val downloader = remember { DesktopDownloadManager(httpClient, onlineSource, store) }
    val player = remember { DesktopPlayerController(onlineSource, lyricsRepo, store, downloader) }

    val logoPainter = remember {
        runCatching {
            val bytes = Thread.currentThread().contextClassLoader.getResourceAsStream("lively_logo.png")?.readBytes()
            bytes?.let { BitmapPainter(SkiaImage.makeFromEncoded(it).toComposeImageBitmap()) }
        }.getOrNull()
    }

    DisposableEffect(Unit) {
        onDispose { player.shutdown() }
    }

    Window(
        onCloseRequest = ::exitApplication,
        title = "Lively Music",
        icon = logoPainter,
        state = rememberWindowState(width = 1220.dp, height = 780.dp),
        onPreviewKeyEvent = { ev ->
            if (ev.type == KeyEventType.KeyDown) {
                when {
                    ev.isCtrlPressed && ev.key == Key.DirectionRight -> { player.skipNext(); true }
                    ev.isCtrlPressed && ev.key == Key.DirectionLeft -> { player.skipPrevious(); true }
                    ev.isCtrlPressed && ev.key == Key.M -> { player.toggleMute(); true }
                    ev.key == Key.MediaPlayPause -> { player.togglePlayPause(); true }
                    ev.key == Key.MediaNext -> { player.skipNext(); true }
                    ev.key == Key.MediaPrevious -> { player.skipPrevious(); true }
                    else -> false
                }
            } else false
        },
    ) {
        DesktopAppRoot(httpClient, store, onlineSource, spotifyRepo, updateChecker, downloader, player, logoPainter)
    }
}

@Composable
private fun DesktopAppRoot(
    httpClient: OkHttpClient,
    store: DesktopStore,
    onlineSource: OnlineMusicSource,
    spotifyRepo: SpotifyImportRepository,
    updateChecker: UpdateChecker,
    downloader: DesktopDownloadManager,
    player: DesktopPlayerController,
    logoPainter: BitmapPainter?,
) {
    val scope = rememberCoroutineScope()
    val bgHaze = remember { HazeState() }
    val contentHaze = remember { HazeState() }

    val playerState by player.uiState.collectAsState()
    val likedTracks by store.likedTracks.collectAsState()
    val recentTracks by store.recentTracks.collectAsState()
    val playlists by store.playlists.collectAsState()
    val downloadedTracks by store.downloadedTracks.collectAsState()
    val downloadedIds by store.downloadedIdSet.collectAsState()
    val likedIds by store.likedIdSet.collectAsState()
    val audioQuality by store.audioQuality.collectAsState()
    val glassIntensity by store.glassIntensity.collectAsState()
    val themePreset by store.themePreset.collectAsState()
    val dynamicGlow by store.dynamicArtworkGlow.collectAsState()
    val crossfadeSeconds by store.crossfadeSeconds.collectAsState()
    val cacheSizeMb by store.cacheSizeMb.collectAsState()
    val cacheUsedBytes by store.cacheUsedBytes.collectAsState()
    val eqConfig by store.equalizerConfig.collectAsState()
    val homePersonalization by store.homePersonalization.collectAsState()
    val playerPrefs by store.playerPrefs.collectAsState()
    val sourcesConfig by store.sourcesConfig.collectAsState()
    val replayStats by store.replayStats.collectAsState()
    var sourceTestResults by remember { mutableStateOf<Map<AudioSourceId, SourceTestResult>>(emptyMap()) }
    var updateState by remember { mutableStateOf(UpdateCheckState()) }
    val currentPcVersion = "2.2.1"
    val dlProgress by downloader.activeProgress.collectAsState()
    val dlToast by downloader.statusMessage.collectAsState()

    var currentTab by remember { mutableStateOf(PcNavTab.HOME) }
    var librarySubTab by remember { mutableIntStateOf(0) }
    var activePlaylistId by remember { mutableStateOf<String?>(null) }
    var showFullPlayer by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showReplayDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<UserPlaylist?>(null) }
    var backupStatusMsg by remember { mutableStateOf<String?>(null) }
    var infoToast by remember { mutableStateOf<String?>(null) }
    var showSpotifyDialog by remember { mutableStateOf(false) }
    var spotifyState by remember { mutableStateOf(SpotifyImportProgress()) }
    var playlistTarget by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }

    var homeSections by remember { mutableStateOf<List<HomeSection>>(emptyList()) }
    var homeLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Track>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var pcLocalTracks by remember { mutableStateOf<List<Track>>(emptyList()) }

    fun reloadHome() {
        scope.launch {
            homeLoading = true
            homeSections = runCatching {
                onlineSource.loadDiscoverSections(store.getTopPlayedGenres(3), store.homePersonalization.value)
            }.getOrDefault(emptyList())
            homeLoading = false
        }
    }

    fun runSearch(q: String) {
        searchQuery = q
        if (q.isBlank()) return
        scope.launch {
            isSearching = true
            searchResults = runCatching { onlineSource.searchTracks(q, songsOnly = true, sourcesConfig = store.sourcesConfig.value) }.getOrDefault(emptyList())
            isSearching = false
        }
    }

    fun checkUpdates(manual: Boolean) {
        if (updateState.isChecking || updateState.isDownloading) return
        scope.launch {
            updateState = updateState.copy(isChecking = true, error = null, message = if (manual) "Checking for updates…" else null)
            updateChecker.fetchLatestRelease()
                .onSuccess { info ->
                    val available = UpdateChecker.isNewerVersion(info.version, currentPcVersion)
                    updateState = UpdateCheckState(
                        isChecking = false,
                        hasChecked = true,
                        updateAvailable = available,
                        latest = info,
                        message = if (available) "Update available: v${info.version}" else "You are on the latest version (v$currentPcVersion).",
                        showPromptDialog = available && !manual,
                    )
                }
                .onFailure { err ->
                    updateState = updateState.copy(
                        isChecking = false,
                        hasChecked = true,
                        error = if (manual) err.localizedMessage ?: "Failed to check updates." else null,
                        message = null,
                    )
                }
        }
    }

    fun downloadPcUpdate(info: UpdateInfo) {
        val asset = info.pcZipAsset
        if (asset == null) {
            if (info.htmlUrl.isNotBlank()) runCatching { Desktop.getDesktop().browse(URI(info.htmlUrl)) }
            return
        }
        if (updateState.isDownloading) return
        scope.launch {
            updateState = updateState.copy(isDownloading = true, downloadProgress = 0f, error = null, message = "Downloading v${info.version}…", showPromptDialog = false)
            val updatesDir = File(store.rootDir, "updates").apply { mkdirs() }
            val dest = File(updatesDir, asset.name)
            updateChecker.downloadAsset(asset, dest) { p ->
                updateState = updateState.copy(downloadProgress = p)
            }.onSuccess { file ->
                updateState = updateState.copy(
                    isDownloading = false,
                    downloadProgress = 1f,
                    downloadedPath = file.absolutePath,
                    message = "Downloaded ${file.name} to updates folder.",
                )
                runCatching { Desktop.getDesktop().open(updatesDir) }
            }.onFailure { err ->
                updateState = updateState.copy(isDownloading = false, error = err.localizedMessage ?: "Download failed.", message = null)
            }
        }
    }

    LaunchedEffect(Unit) {
        reloadHome()
        pcLocalTracks = store.scanPcMusicFolder()
        if (store.playerPrefs.value.autoCheckUpdates) {
            checkUpdates(manual = false)
        }
    }

    LaunchedEffect(dlToast) {
        if (dlToast != null) {
            delay(2800L)
            downloader.clearStatusMessage()
        }
    }

    LaunchedEffect(infoToast) {
        if (infoToast != null) {
            delay(2400L)
            infoToast = null
        }
    }

    fun copyToClipboard(text: String, msg: String) {
        runCatching {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
            infoToast = msg
        }
    }

    fun updatePrefs(transform: (PlayerPreferences) -> PlayerPreferences) {
        store.updatePlayerPreferences(transform)
        player.applyPlaybackPreferences()
    }

    DesktopTheme(bgHaze, contentHaze, glassIntensity, themePreset) {
        val colors = LocalDesktopColors.current
        Box(modifier = Modifier.fillMaxSize()) {
            DesktopAmbientBackdrop(httpClient, playerState.currentTrack?.artworkUrl, dynamicGlow, bgHaze, playerPrefs.driftingAmbientGradient)

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = contentHaze)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Left Glass Navigation Rail (No "Lively Music" top header banner)
                DesktopGlassBox(
                    modifier = Modifier
                        .width(210.dp)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(28.dp),
                    accentTint = colors.violetAura,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PcNavTab.entries.forEach { tab ->
                            val selected = tab == currentTab
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) colors.emeraldGlow.copy(alpha = 0.22f) else Color.Transparent)
                                    .desktopBounceClick { currentTab = tab }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(tab.icon, contentDescription = null, tint = if (selected) colors.emeraldGlow else colors.textSecondary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(tab.label, color = if (selected) colors.emeraldGlow else colors.textPrimary, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f))
                        DesktopGlassPillButton(onClick = { showSpotifyDialog = true }, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = colors.emeraldGlow, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import Playlist", color = colors.emeraldGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text("App created by ryzen", color = colors.textMuted, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                    }
                }

                // Right Main Content Area
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val bottomPad = if (playerState.currentTrack != null) 104.dp else 16.dp
                    when (currentTab) {
                        PcNavTab.HOME -> {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = bottomPad),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                item {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text("Home", color = colors.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { reloadHome() }) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = colors.textPrimary)
                                        }
                                    }
                                }
                                item {
                                    val chips = listOf("Haryanvi Hits", "Punjabi Hits", "Masoom Sharma", "Karan Aujla", "Dhanda Nyoliwala", "Diljit Dosanjh", "Chill Lo-Fi")
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(chips) { chip ->
                                            DesktopGlassBox(
                                                shape = RoundedCornerShape(999.dp),
                                                accentTint = colors.cyanPrism,
                                                modifier = Modifier.desktopBounceClick {
                                                    currentTab = PcNavTab.SEARCH
                                                    runSearch(chip)
                                                },
                                            ) {
                                                Text(chip, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                                            }
                                        }
                                    }
                                }
                                if (recentTracks.isNotEmpty()) {
                                    item {
                                        Text("Recently Played", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            items(recentTracks.take(10), key = { "pc_rec_${it.id}" }) { t ->
                                                PcTrackCard(httpClient, t, t.id == playerState.currentTrack?.id, t.id in downloadedIds, dlProgress[t.id], { player.playTrack(t, recentTracks) }, { downloader.downloadTrack(t) })
                                            }
                                        }
                                    }
                                }
                                if (homeLoading && homeSections.isEmpty()) {
                                    item {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(color = colors.emeraldGlow, modifier = Modifier.size(20.dp))
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("Loading 320 kbps catalogs…", color = colors.textSecondary)
                                        }
                                    }
                                }
                                homeSections.forEach { sec ->
                                    item(key = "sec_${sec.id}") {
                                        Text(sec.title, color = colors.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                        Text(sec.subtitle, color = colors.textSecondary, fontSize = 12.sp)
                                        Spacer(modifier = Modifier.height(10.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            items(sec.tracks, key = { "${sec.id}_${it.id}" }) { t ->
                                                PcTrackCard(httpClient, t, t.id == playerState.currentTrack?.id, t.id in downloadedIds, dlProgress[t.id], { player.playTrack(t, sec.tracks) }, { downloader.downloadTrack(t) })
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        PcNavTab.SEARCH -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Text("Search", color = colors.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(10.dp))
                                DesktopGlassBox(shape = RoundedCornerShape(22.dp), accentTint = colors.cyanPrism) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            placeholder = { Text("Search Haryanvi, Punjabi, Pop, Artists…", color = colors.textMuted) },
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary, focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent),
                                            modifier = Modifier.weight(1f),
                                        )
                                        DesktopGlassPillButton(onClick = { runSearch(searchQuery) }) {
                                            Text("Search", color = colors.emeraldGlow, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                if (isSearching) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = colors.emeraldGlow) }
                                } else {
                                    LazyColumn(contentPadding = PaddingValues(bottom = bottomPad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(searchResults, key = { it.id }) { t ->
                                            PcTrackRow(httpClient, t, t.id == playerState.currentTrack?.id, t.id in likedIds, t.id in downloadedIds, dlProgress[t.id], { player.playTrackWithRadio(t) }, { store.toggleLike(t) }, { downloader.downloadTrack(t) }, { playlistTarget = t })
                                        }
                                    }
                                }
                            }
                        }

                        PcNavTab.LIBRARY -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Library", color = colors.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { showReplayDialog = true }) {
                                        Icon(Icons.Rounded.BarChart, contentDescription = "Your Replay", tint = colors.cyanPrism)
                                    }
                                    IconButton(onClick = { showCreatePlaylist = true }) {
                                        Icon(Icons.Rounded.Add, contentDescription = "New Playlist", tint = colors.emeraldGlow)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                DesktopGlassBox(shape = RoundedCornerShape(18.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("Liked (${likedTracks.size})", "Playlists (${playlists.size})", "Offline (${downloadedTracks.size})", "PC Music (${pcLocalTracks.size})").forEachIndexed { idx, title ->
                                            val sel = librarySubTab == idx
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (sel) colors.emeraldGlow.copy(alpha = 0.22f) else Color.Transparent)
                                                    .clickable { librarySubTab = idx; activePlaylistId = null }
                                                    .padding(vertical = 9.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(title, color = if (sel) colors.emeraldGlow else colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                when (librarySubTab) {
                                    0 -> LazyColumn(contentPadding = PaddingValues(bottom = bottomPad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(likedTracks, key = { "lk_${it.id}" }) { t ->
                                            PcTrackRow(httpClient, t, t.id == playerState.currentTrack?.id, true, t.id in downloadedIds, dlProgress[t.id], { player.playTrack(t, likedTracks) }, { store.toggleLike(t) }, { downloader.downloadTrack(t) }, { playlistTarget = t })
                                        }
                                    }
                                    1 -> {
                                        val activePl = playlists.firstOrNull { it.id == activePlaylistId }
                                        if (activePl != null) {
                                            val plTracks = store.resolveTracks(activePl.trackIds)
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                IconButton(onClick = { activePlaylistId = null }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary) }
                                                Text(activePl.name, color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                                DesktopGlassPillButton(onClick = { downloader.downloadAll(plTracks) }) {
                                                    Text("Download All", color = colors.cyanPrism, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            LazyColumn(contentPadding = PaddingValues(bottom = bottomPad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(plTracks, key = { "p_${activePl.id}_${it.id}" }) { t ->
                                                    PcTrackRow(httpClient, t, t.id == playerState.currentTrack?.id, t.id in likedIds, t.id in downloadedIds, dlProgress[t.id], { player.playTrack(t, plTracks) }, { store.toggleLike(t) }, { downloader.downloadTrack(t) }, { playlistTarget = t })
                                                }
                                            }
                                        } else {
                                            LazyColumn(contentPadding = PaddingValues(bottom = bottomPad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(playlists, key = { it.id }) { pl ->
                                                    DesktopGlassBox(modifier = Modifier.fillMaxWidth().desktopBounceClick { activePlaylistId = pl.id }) {
                                                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = colors.cyanPrism)
                                                            Spacer(modifier = Modifier.width(12.dp))
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(pl.name, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                                                Text("${if (pl.pinned) "PINNED • " else ""}${pl.trackIds.size} tracks • ${pl.description}", color = if (pl.pinned) colors.emeraldGlow else colors.textSecondary, fontSize = 12.sp)
                                                            }
                                                            IconButton(onClick = { store.togglePinPlaylist(pl.id) }) { Icon(Icons.Rounded.PushPin, contentDescription = "Pin", tint = if (pl.pinned) colors.emeraldGlow else colors.textMuted) }
                                                            IconButton(onClick = { renameTarget = pl }) { Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = colors.cyanPrism) }
                                                            IconButton(onClick = { store.deletePlaylist(pl.id) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = colors.roseAccent) }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    2 -> {
                                        val list = downloadedTracks.map { it.track }
                                        LazyColumn(contentPadding = PaddingValues(bottom = bottomPad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(downloadedTracks, key = { "dl_${it.track.id}" }) { dl ->
                                                DesktopGlassBox(modifier = Modifier.fillMaxWidth().desktopBounceClick { player.playTrack(dl.track, list) }) {
                                                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                        DesktopArtworkThumb(httpClient, dl.track.artworkUrl, Modifier.size(46.dp))
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(dl.track.title, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                                                            Text("${dl.track.artist} • ${dl.bitrateKbps} kbps • ${formatBytes(dl.fileSizeBytes)}", color = colors.textSecondary, fontSize = 12.sp)
                                                        }
                                                        IconButton(onClick = { downloader.deleteDownload(dl.track.id) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = colors.roseAccent) }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    else -> LazyColumn(contentPadding = PaddingValues(bottom = bottomPad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(pcLocalTracks, key = { it.id }) { t ->
                                            PcTrackRow(httpClient, t, t.id == playerState.currentTrack?.id, t.id in likedIds, true, null, { player.playTrack(t, pcLocalTracks) }, { store.toggleLike(t) }, {}, { playlistTarget = t })
                                        }
                                    }
                                }
                            }
                        }

                        PcNavTab.SETTINGS -> {
                            PcNestedSettingsScreen(
                                logoPainter = logoPainter,
                                themePreset = themePreset,
                                glassIntensity = glassIntensity,
                                dynamicGlow = dynamicGlow,
                                audioQuality = audioQuality,
                                crossfadeSeconds = crossfadeSeconds,
                                cacheSizeMb = cacheSizeMb,
                                cacheUsedBytes = cacheUsedBytes,
                                eqConfig = eqConfig,
                                homePersonalization = homePersonalization,
                                playerPrefs = playerPrefs,
                                sourcesConfig = sourcesConfig,
                                sourceTestResults = sourceTestResults,
                                offlineCount = downloadedTracks.size,
                                offlineBytes = downloadedTracks.sumOf { it.fileSizeBytes },
                                backupStatusMsg = backupStatusMsg,
                                updateState = updateState,
                                currentVersion = currentPcVersion,
                                bottomPad = bottomPad,
                                onSelectTheme = store::setThemePreset,
                                onSelectDepth = store::setGlassIntensity,
                                onToggleAura = store::setDynamicArtworkGlow,
                                onSelectQuality = store::setAudioQuality,
                                onSelectCrossfade = store::setCrossfadeSeconds,
                                onApplyEq = player::applyEqualizerConfig,
                                onSelectCacheLimit = store::setCacheSizeMb,
                                onClearCache = store::clearCache,
                                onUpdateHome = { store.setHomePersonalization(it); reloadHome() },
                                onUpdatePrefs = ::updatePrefs,
                                onUpdateSources = store::updateSourcesConfig,
                                onTestSource = { src ->
                                    scope.launch {
                                        val res = onlineSource.testAudioSource(src, store.sourcesConfig.value)
                                        sourceTestResults = sourceTestResults + (src to res)
                                    }
                                },
                                onResetHistory = { store.resetPlaybackHistoryStats(); reloadHome() },
                                onOpenOffline = { librarySubTab = 2; currentTab = PcNavTab.LIBRARY },
                                onExportBackup = {
                                    runCatching {
                                        val chooser = JFileChooser().apply {
                                            dialogTitle = "Export Lively Music Backup"
                                            selectedFile = File("lively-music-backup.json")
                                            fileFilter = FileNameExtensionFilter("JSON Backup", "json")
                                        }
                                        if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                                            chooser.selectedFile.writeText(store.exportBackupJson())
                                            backupStatusMsg = "Backup exported to ${chooser.selectedFile.name}"
                                        }
                                    }.onFailure { backupStatusMsg = "Export failed: ${it.localizedMessage}" }
                                },
                                onImportBackup = {
                                    runCatching {
                                        val chooser = JFileChooser().apply {
                                            dialogTitle = "Import Lively Music Backup"
                                            fileFilter = FileNameExtensionFilter("JSON Backup", "json")
                                        }
                                        if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                                            val raw = chooser.selectedFile.readText()
                                            backupStatusMsg = store.importBackupJson(raw).getOrThrow()
                                            player.applyPlaybackPreferences()
                                            reloadHome()
                                        }
                                    }.onFailure { backupStatusMsg = "Import failed: ${it.localizedMessage}" }
                                },
                                onCheckUpdates = { checkUpdates(manual = true) },
                                onDownloadUpdate = ::downloadPcUpdate,
                                onOpenReleasePage = { url -> if (url.isNotBlank()) runCatching { Desktop.getDesktop().browse(URI(url)) } },
                            )
                        }
                    }

                    // Bottom Detached Glass Player Bar
                    if (playerState.currentTrack != null) {
                        val tr = playerState.currentTrack!!
                        DesktopGlassBox(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .desktopBounceClick { showFullPlayer = true },
                            shape = RoundedCornerShape(24.dp),
                            useContentBlur = true,
                            accentTint = colors.cyanPrism,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    DesktopArtworkThumb(httpClient, tr.artworkUrl, Modifier.size(48.dp))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tr.title, color = colors.textPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${tr.artist} • ${if (playerState.streamBitrateKbps > 0) "${playerState.streamBitrateKbps} kbps" else audioQuality.shortBadge}", color = colors.textSecondary, fontSize = 12.sp, maxLines = 1)
                                    }
                                    DesktopSpectrumBars(playerState.isPlaying, colors.emeraldGlow)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    IconButton(onClick = { player.skipPrevious() }) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = colors.textPrimary) }
                                    IconButton(onClick = { player.togglePlayPause() }) { Icon(if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play", tint = colors.emeraldGlow, modifier = Modifier.size(30.dp)) }
                                    IconButton(onClick = { player.skipNext() }) { Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = colors.textPrimary) }
                                    IconButton(onClick = { player.toggleMute() }) {
                                        Icon(
                                            if (playerState.isMuted || playerState.volumePercent == 0) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                            contentDescription = "Mute",
                                            tint = if (playerState.isMuted) colors.roseAccent else colors.textSecondary,
                                        )
                                    }
                                    Slider(
                                        value = if (playerState.isMuted) 0f else playerState.volumePercent / 100f,
                                        onValueChange = { player.setVolumePercent((it * 100).toInt()) },
                                        colors = SliderDefaults.colors(thumbColor = colors.emeraldGlow, activeTrackColor = colors.emeraldGlow),
                                        modifier = Modifier.width(88.dp),
                                    )
                                    IconButton(onClick = { downloader.downloadTrack(tr) }) {
                                        Icon(if (tr.id in downloadedIds) Icons.Rounded.CheckCircle else Icons.Rounded.Download, contentDescription = "Download", tint = if (tr.id in downloadedIds) colors.emeraldGlow else colors.cyanPrism)
                                    }
                                }
                                val pct = if (playerState.durationMs > 0L) (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
                                LinearProgressIndicator(progress = { pct }, color = colors.emeraldGlow, trackColor = Color.White.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth().height(3.dp))
                            }
                        }
                    }
                }
            }

            // Full PC Now Playing Glass Overlay
            AnimatedVisibility(visible = showFullPlayer && playerState.currentTrack != null, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                playerState.currentTrack?.let { tr ->
                    var tabMode by remember { mutableIntStateOf(0) }
                    var showTrackInfoDialog by remember { mutableStateOf(false) }
                    if (showTrackInfoDialog) {
                        val genreLabel = remember(tr.id) { OnlineMusicSource.inferLocalGenre(tr) ?: "General" }
                        Dialog(onDismissRequest = { showTrackInfoDialog = false }) {
                            DesktopGlassBox(modifier = Modifier.width(420.dp), shape = RoundedCornerShape(26.dp), accentTint = colors.emeraldGlow) {
                                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Track & Audio Info", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Text(tr.title, color = colors.emeraldGlow, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(tr.artist, color = colors.textSecondary, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val infoRows = listOfNotNull(
                                        tr.album.takeIf { it.isNotBlank() }?.let { "Album" to it },
                                        "Genre" to genreLabel,
                                        "Quality" to (if (playerState.streamBitrateKbps > 0) "${playerState.streamBitrateKbps} kbps" else audioQuality.label),
                                        playerState.streamMimeType.substringAfter("/").uppercase().takeIf { it.isNotBlank() }?.let { "Codec" to it },
                                        "Duration" to formatDurationMs(playerState.durationMs.coerceAtLeast(tr.durationMs)),
                                        "Source" to (if (playerState.isCachedOrOffline) "Offline App Storage" else playerState.streamSourceTag.ifBlank { tr.source.name }),
                                    )
                                    infoRows.forEach { (k, v) ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(k, color = colors.textMuted, fontSize = 12.sp)
                                            Text(v, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = {
                                            copyToClipboard("${tr.title} — ${tr.artist}\n($genreLabel, ${if (playerState.streamBitrateKbps > 0) "${playerState.streamBitrateKbps} kbps" else audioQuality.shortBadge}) • Lively Music", "Track info copied")
                                        }) { Text("Copy Info", color = colors.cyanPrism) }
                                        TextButton(onClick = { showTrackInfoDialog = false }) { Text("Close", color = colors.textSecondary) }
                                    }
                                }
                            }
                        }
                    }
                    DesktopGlassBox(modifier = Modifier.fillMaxSize().padding(18.dp), shape = RoundedCornerShape(30.dp), useContentBlur = true, accentTint = colors.emeraldGlow) {
                        Column(modifier = Modifier.fillMaxSize().padding(22.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { showFullPlayer = false }) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close", tint = colors.textPrimary, modifier = Modifier.size(30.dp)) }
                                Column(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { showTrackInfoDialog = true }.padding(vertical = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text("APP CREATED BY RYZEN", color = colors.emeraldGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                    Text(
                                        buildString {
                                            append(if (playerState.streamBitrateKbps > 0) "${playerState.streamBitrateKbps} kbps" else audioQuality.shortBadge)
                                            if (playerPrefs.showStatsForNerds) {
                                                val codec = playerState.streamMimeType.substringAfter("/").uppercase()
                                                if (codec.isNotBlank()) append(" • $codec")
                                                if (playerState.streamSourceTag.isNotBlank()) append(" • ${playerState.streamSourceTag}")
                                                if (playerPrefs.playbackSpeed != 1.0f) append(" • ${playerPrefs.playbackSpeed}x")
                                            }
                                            if (playerState.isCachedOrOffline) append(" • OFFLINE")
                                            else if (playerPrefs.showStatsForNerds) append(" • STREAM")
                                        },
                                        color = colors.textSecondary,
                                        fontSize = 11.sp,
                                    )
                                }
                                IconButton(onClick = { showSleepDialog = true }) {
                                    Icon(
                                        Icons.Rounded.Bedtime,
                                        contentDescription = "Sleep Timer & Speed",
                                        tint = if (playerState.sleepOption != SleepTimerOption.OFF || playerPrefs.playbackSpeed != 1.0f) colors.emeraldGlow else colors.textPrimary,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(0 to "Stage", 1 to "Lyrics", 2 to "Queue").forEach { (id, lbl) ->
                                        Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(if (tabMode == id) colors.emeraldGlow.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f)).clickable { tabMode = id }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                            Text(lbl, color = if (tabMode == id) colors.emeraldGlow else colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                when (tabMode) {
                                    0 -> DesktopArtworkThumb(
                                        httpClient, tr.artworkUrl,
                                        modifier = Modifier.size(320.dp).pointerInput(tr.id) {
                                            detectTapGestures(onDoubleTap = { store.toggleLike(tr) }, onTap = { player.togglePlayPause() })
                                        },
                                        shape = RoundedCornerShape(28.dp),
                                    )
                                    1 -> {
                                        val lyrics = playerState.lyrics
                                        val lyricsListState = rememberLazyListState()
                                        val offsetMs = playerPrefs.lyricsOffsetMs
                                        val adjPos = (playerState.positionMs + offsetMs).coerceAtLeast(0L)
                                        val activeIdx = remember(lyrics, adjPos) {
                                            val s = lyrics?.syncedLines.orEmpty()
                                            if (s.isEmpty()) -1 else s.indexOfLast { it.timeMs <= adjPos }.coerceAtLeast(0)
                                        }
                                        LaunchedEffect(activeIdx) {
                                            if (activeIdx >= 2) {
                                                lyricsListState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
                                            }
                                        }
                                        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 40.dp)) {
                                            if (lyrics != null) {
                                                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(onClick = { updatePrefs { it.copy(lyricsOffsetMs = (it.lyricsOffsetMs - 500L).coerceIn(-10_000L, 10_000L)) } }, modifier = Modifier.size(30.dp)) {
                                                        Icon(Icons.Rounded.Remove, contentDescription = "Delay lyrics", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                                    }
                                                    Text(
                                                        if (offsetMs == 0L) "Sync 0.0s" else "Sync %+.1fs".format(offsetMs / 1000f),
                                                        color = if (offsetMs != 0L) colors.emeraldGlow else colors.textSecondary,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { updatePrefs { it.copy(lyricsOffsetMs = 0L) } }.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                    IconButton(onClick = { updatePrefs { it.copy(lyricsOffsetMs = (it.lyricsOffsetMs + 500L).coerceIn(-10_000L, 10_000L)) } }, modifier = Modifier.size(30.dp)) {
                                                        Icon(Icons.Rounded.Add, contentDescription = "Advance lyrics", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                                    }
                                                    Spacer(modifier = Modifier.weight(1f))
                                                    Row(
                                                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(colors.emeraldGlow.copy(alpha = 0.16f)).clickable {
                                                            val snippet = if (lyrics.syncedLines.isNotEmpty() && activeIdx >= 0) {
                                                                val st = (activeIdx - 1).coerceAtLeast(0)
                                                                val en = (activeIdx + 2).coerceAtMost(lyrics.syncedLines.lastIndex)
                                                                lyrics.syncedLines.slice(st..en).joinToString("\n") { it.text }
                                                            } else lyrics.plainLyrics.orEmpty().lines().take(4).joinToString("\n")
                                                            if (snippet.isNotBlank()) {
                                                                copyToClipboard("\"$snippet\"\n\n— ${tr.title} by ${tr.artist}\n(Lively Music)", "Lyrics copied to clipboard")
                                                            }
                                                        }.padding(horizontal = 12.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy lyrics", tint = colors.emeraldGlow, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text("Copy Lyrics", color = colors.emeraldGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                            if (lyrics == null) {
                                                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                                    Text("No synced lyrics found for this track yet.", color = colors.textSecondary)
                                                }
                                            } else {
                                                LazyColumn(state = lyricsListState, modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    if (lyrics.syncedLines.isNotEmpty()) {
                                                        itemsIndexed(lyrics.syncedLines) { idx, line ->
                                                            val active = idx == activeIdx
                                                            val dist = kotlin.math.abs(idx - activeIdx)
                                                            val alpha = when { active -> 1f; dist == 1 -> 0.72f; dist == 2 -> 0.48f; else -> 0.30f }
                                                            val blurMod = if (playerPrefs.blurUnfocusedLyrics && !active && activeIdx >= 0) Modifier.blur(if (dist == 1) 1.2.dp else 2.6.dp) else Modifier
                                                            Text(
                                                                line.text,
                                                                color = if (active) colors.emeraldGlow else colors.textPrimary,
                                                                fontSize = if (active) 22.sp else 16.sp,
                                                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                                                modifier = Modifier.fillMaxWidth().clickable { player.seekTo((line.timeMs - offsetMs).coerceAtLeast(0L)) }.then(blurMod).alpha(alpha),
                                                            )
                                                        }
                                                    } else {
                                                        item { Text(lyrics.plainLyrics.orEmpty(), color = colors.textPrimary, fontSize = 15.sp) }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    else -> LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 40.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (playerPrefs.showQueueHistory && playerState.queueHistory.isNotEmpty()) {
                                            item {
                                                Text("PREVIOUSLY PLAYED (${playerState.queueHistory.size})", color = colors.textMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                                            }
                                            items(playerState.queueHistory, key = { "hist_${it.id}" }) { hTrack ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.04f)).clickable { player.playTrack(hTrack) }.alpha(0.75f).padding(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    DesktopArtworkThumb(httpClient, hTrack.artworkUrl, Modifier.size(34.dp))
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text("${hTrack.title} • ${hTrack.artist}", color = colors.textPrimary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                        item {
                                            val upcoming = if (playerState.currentIndex in playerState.queue.indices && playerState.currentIndex + 1 < playerState.queue.size) {
                                                playerState.queue.subList(playerState.currentIndex + 1, playerState.queue.size)
                                            } else emptyList()
                                            val upcomingMs = upcoming.sumOf { it.durationMs.coerceAtLeast(0L) }
                                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    buildString {
                                                        append("UP NEXT (${upcoming.size})")
                                                        if (upcomingMs > 0L) append(" • ${formatDurationMs(upcomingMs)}")
                                                    },
                                                    color = colors.emeraldGlow,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    letterSpacing = 0.8.sp,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (playerState.queue.size > 1) {
                                                    Row(
                                                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color.White.copy(alpha = 0.08f)).clickable { player.clearUpcomingQueue() }.padding(horizontal = 10.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = colors.roseAccent, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text("Clear", color = colors.roseAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }
                                        itemsIndexed(playerState.queue) { idx, qTrack ->
                                            val isCur = idx == playerState.currentIndex
                                            val isUpcoming = idx > playerState.currentIndex
                                            Row(
                                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (isCur) colors.emeraldGlow.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f)).clickable { player.playTrack(qTrack) }.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                DesktopArtworkThumb(httpClient, qTrack.artworkUrl, Modifier.size(40.dp))
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(qTrack.title, color = if (isCur) colors.emeraldGlow else colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(qTrack.artist, color = colors.textSecondary, fontSize = 11.sp, maxLines = 1)
                                                }
                                                if (isUpcoming && idx > playerState.currentIndex + 1) {
                                                    IconButton(onClick = { player.moveQueueItem(idx, idx - 1) }, modifier = Modifier.size(28.dp)) {
                                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = colors.cyanPrism, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                                if (!isCur) {
                                                    IconButton(onClick = { player.removeFromQueue(idx) }, modifier = Modifier.size(28.dp)) {
                                                        Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tr.title, color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                    Text(tr.artist, color = colors.textSecondary, fontSize = 14.sp)
                                    if (playerState.sleepOption != SleepTimerOption.OFF && playerState.sleepRemainingMs > 0L) {
                                        Text("Sleep timer: ${formatDurationMs(playerState.sleepRemainingMs)}", color = colors.emeraldGlow, fontSize = 11.sp)
                                    }
                                }
                                if (tr.source == TrackSource.ONLINE) {
                                    IconButton(onClick = { player.startRadioFromTrack(tr) }, enabled = !playerState.isLoadingRadio) {
                                        if (playerState.isLoadingRadio) CircularProgressIndicator(color = colors.violetAura, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                        else Icon(Icons.Rounded.Radio, contentDescription = "Start radio", tint = colors.violetAura)
                                    }
                                }
                                IconButton(onClick = { store.toggleLike(tr) }) { Icon(if (tr.id in likedIds) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = if (tr.id in likedIds) colors.roseAccent else colors.textPrimary) }
                            }
                            val total = playerState.durationMs.coerceAtLeast(1L)
                            Slider(value = (playerState.positionMs.toFloat() / total.toFloat()).coerceIn(0f, 1f), onValueChange = { player.seekTo((it * total).toLong()) }, colors = SliderDefaults.colors(thumbColor = colors.emeraldGlow, activeTrackColor = colors.emeraldGlow))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(formatDurationMs(playerState.positionMs), color = colors.textSecondary, fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(onClick = { player.seekTo((playerState.positionMs - 10_000L).coerceAtLeast(0L)) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Replay10, contentDescription = "Back 10s", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { player.seekTo((playerState.positionMs + 10_000L).coerceAtMost(total)) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(formatDurationMs(playerState.durationMs), color = colors.textSecondary, fontSize = 12.sp)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { player.toggleShuffle() }) { Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (playerState.shuffleEnabled) colors.emeraldGlow else colors.textSecondary) }
                                IconButton(onClick = { player.skipPrevious() }) { Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = colors.textPrimary, modifier = Modifier.size(34.dp)) }
                                Box(modifier = Modifier.size(58.dp).clip(CircleShape).background(colors.emeraldGlow).desktopBounceClick { player.togglePlayPause() }, contentAlignment = Alignment.Center) {
                                    Icon(if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color(0xFF03140E), modifier = Modifier.size(32.dp))
                                }
                                IconButton(onClick = { player.skipNext() }) { Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = colors.textPrimary, modifier = Modifier.size(34.dp)) }
                                IconButton(onClick = { player.cycleRepeatMode() }) { Icon(if (playerState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, contentDescription = "Repeat", tint = if (playerState.repeatMode != RepeatMode.OFF) colors.emeraldGlow else colors.textSecondary) }
                            }
                        }
                    }
                }
            }

            // Toast banner
            val bannerMsg = infoToast ?: dlToast ?: playerState.errorMessage
            if (bannerMsg != null) {
                DesktopGlassBox(modifier = Modifier.align(Alignment.TopEnd).padding(20.dp), shape = RoundedCornerShape(18.dp), useContentBlur = true, accentTint = colors.emeraldGlow) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(bannerMsg, color = colors.textPrimary, fontSize = 12.sp)
                        if (playerState.errorMessage != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(onClick = { player.clearError() }) { Text("Dismiss", color = colors.emeraldGlow, fontSize = 12.sp) }
                        }
                    }
                }
            }

            if (showSpotifyDialog) {
                var urlInput by remember { mutableStateOf("") }
                Dialog(onDismissRequest = { if (!spotifyState.isRunning) showSpotifyDialog = false }) {
                    DesktopGlassBox(shape = RoundedCornerShape(26.dp), useContentBlur = true, accentTint = colors.emeraldGlow) {
                        Column(modifier = Modifier.padding(20.dp).width(420.dp)) {
                            Text("Import Playlist Link", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(value = urlInput, onValueChange = { urlInput = it }, label = { Text("Playlist URL") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.fillMaxWidth())
                            if (spotifyState.isRunning) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Matching ${spotifyState.playlistTitle} (${spotifyState.completedCount}/${spotifyState.totalCount})…", color = colors.emeraldGlow, fontSize = 12.sp)
                            } else if (spotifyState.error != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(spotifyState.error!!, color = colors.roseAccent, fontSize = 12.sp)
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { showSpotifyDialog = false }) { Text("Close", color = colors.textSecondary) }
                                TextButton(enabled = !spotifyState.isRunning && urlInput.isNotBlank(), onClick = {
                                    scope.launch {
                                        spotifyState = SpotifyImportProgress(isRunning = true, playlistTitle = "Loading…")
                                        runCatching {
                                            val col = spotifyRepo.fetchPublicCollection(urlInput)
                                            spotifyState = SpotifyImportProgress(isRunning = true, playlistTitle = col.title, totalCount = col.seeds.size)
                                            val matched = spotifyRepo.matchSeedsToStreams(col.seeds) { d, tot ->
                                                spotifyState = spotifyState.copy(completedCount = d, totalCount = tot)
                                            }
                                            val pl = store.createPlaylist(col.title, "${matched.size}/${col.seeds.size} matched")!!
                                            store.addTracksToPlaylist(pl.id, matched)
                                            showSpotifyDialog = false
                                            spotifyState = SpotifyImportProgress()
                                            librarySubTab = 1
                                            currentTab = PcNavTab.LIBRARY
                                        }.onFailure { err -> spotifyState = SpotifyImportProgress(error = err.localizedMessage) }
                                    }
                                }) { Text("Import", color = colors.emeraldGlow, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }

            if (showCreatePlaylist) {
                var pName by remember { mutableStateOf("") }
                Dialog(onDismissRequest = { showCreatePlaylist = false }) {
                    DesktopGlassBox(shape = RoundedCornerShape(24.dp), useContentBlur = true, accentTint = colors.cyanPrism) {
                        Column(modifier = Modifier.padding(18.dp).width(360.dp)) {
                            Text("Create Playlist", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(value = pName, onValueChange = { pName = it }, label = { Text("Name") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel", color = colors.textSecondary) }
                                TextButton(onClick = { if (pName.isNotBlank()) { store.createPlaylist(pName.trim()); showCreatePlaylist = false } }) { Text("Create", color = colors.emeraldGlow, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }

            playlistTarget?.let { target ->
                Dialog(onDismissRequest = { playlistTarget = null }) {
                    DesktopGlassBox(shape = RoundedCornerShape(24.dp), useContentBlur = true, accentTint = colors.emeraldGlow) {
                        Column(modifier = Modifier.padding(18.dp).width(360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Add to Playlist", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(target.title, color = colors.textSecondary, fontSize = 12.sp)
                            playlists.forEach { pl ->
                                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.08f)).clickable { store.addTrackToPlaylist(pl.id, target); playlistTarget = null }.padding(10.dp)) {
                                    Text(pl.name, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    Text("${pl.trackIds.size}", color = colors.textSecondary, fontSize = 12.sp)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { playlistTarget = null }) { Text("Close", color = colors.textSecondary) }
                            }
                        }
                    }
                }
            }

            if (showSleepDialog) {
                Dialog(onDismissRequest = { showSleepDialog = false }) {
                    DesktopGlassBox(shape = RoundedCornerShape(26.dp), useContentBlur = true, accentTint = colors.cyanPrism) {
                        Column(modifier = Modifier.padding(18.dp).width(380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Sleep Timer & Speed", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Playback Speed", color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PlaybackSpeedOption.entries.forEach { sp ->
                                    val sel = playerPrefs.playbackSpeed == sp.speed
                                    Box(
                                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (sel) colors.cyanPrism.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f)).clickable { updatePrefs { it.copy(playbackSpeed = sp.speed) } }.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(sp.label, color = if (sel) colors.cyanPrism else colors.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text("Fade out last 30s before pausing", color = colors.textPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                Switch(checked = playerPrefs.sleepFadeOut, onCheckedChange = { c -> updatePrefs { it.copy(sleepFadeOut = c) } })
                            }
                            SleepTimerOption.entries.forEach { opt ->
                                val act = opt == playerState.sleepOption
                                Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (act) colors.emeraldGlow.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f)).clickable { player.setSleepTimer(opt); showSleepDialog = false }.padding(horizontal = 14.dp, vertical = 9.dp)) {
                                    Text(opt.label, color = if (act) colors.emeraldGlow else colors.textPrimary, fontWeight = if (act) FontWeight.Bold else FontWeight.Normal, fontSize = 13.sp)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { showSleepDialog = false }) { Text("Close", color = colors.textSecondary) }
                            }
                        }
                    }
                }
            }

            renameTarget?.let { target ->
                var draft by remember(target.id) { mutableStateOf(target.name) }
                Dialog(onDismissRequest = { renameTarget = null }) {
                    DesktopGlassBox(shape = RoundedCornerShape(24.dp), useContentBlur = true, accentTint = colors.cyanPrism) {
                        Column(modifier = Modifier.padding(18.dp).width(360.dp)) {
                            Text("Rename Playlist", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(value = draft, onValueChange = { draft = it }, label = { Text("Name") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = colors.textSecondary) }
                                TextButton(onClick = { if (draft.isNotBlank()) { store.renamePlaylist(target.id, draft.trim()); renameTarget = null } }) { Text("Save", color = colors.emeraldGlow, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }

            if (showReplayDialog) {
                val mins = (replayStats.totalListenMs / 60_000L).toInt()
                val replayQueue = replayStats.topTracks.map { it.first }
                Dialog(onDismissRequest = { showReplayDialog = false }) {
                    DesktopGlassBox(shape = RoundedCornerShape(28.dp), useContentBlur = true, accentTint = colors.emeraldGlow) {
                        Column(modifier = Modifier.padding(20.dp).width(440.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Your Replay", color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    Text("Built privately on this PC", color = colors.textSecondary, fontSize = 11.sp)
                                }
                                IconButton(onClick = {
                                    val artistsTxt = replayStats.topArtists.take(3).mapIndexed { i, (n, c) -> "${i + 1}. $n ($c plays)" }.joinToString("\n")
                                    val share = buildString {
                                        append("My Lively Music Replay\n$mins min listened • ${replayStats.totalPlays} plays • ${replayStats.uniqueTracksCount} songs\n")
                                        if (artistsTxt.isNotBlank()) append("\nTop Artists:\n$artistsTxt\n")
                                        append("\n(App created by ryzen)")
                                    }
                                    copyToClipboard(share, "Replay summary copied to clipboard")
                                }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Replay", tint = colors.emeraldGlow) }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(Triple("Minutes", "$mins", colors.emeraldGlow), Triple("Plays", "${replayStats.totalPlays}", colors.cyanPrism), Triple("Songs", "${replayStats.uniqueTracksCount}", colors.violetAura)).forEach { (lbl, v, acc) ->
                                    Column(modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(acc.copy(alpha = 0.14f)).padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(v, color = acc, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                        Text(lbl, color = colors.textSecondary, fontSize = 10.sp)
                                    }
                                }
                            }
                            if (replayStats.totalPlays == 0) {
                                Text("Listen to a few songs to unlock your on-device Replay stats.", color = colors.textSecondary, fontSize = 12.sp)
                            } else {
                                if (replayStats.topArtists.isNotEmpty()) {
                                    Text("TOP ARTISTS", color = colors.cyanPrism, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    replayStats.topArtists.take(5).forEachIndexed { idx, (name, c) ->
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            Text("${idx + 1}. $name", color = colors.textPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                            Text("$c plays", color = colors.textSecondary, fontSize = 11.sp)
                                        }
                                    }
                                }
                                if (replayStats.topTracks.isNotEmpty()) {
                                    Text("TOP TRACKS", color = colors.emeraldGlow, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    replayStats.topTracks.take(5).forEachIndexed { idx, (tr, c) ->
                                        Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { player.playTrack(tr, replayQueue); showReplayDialog = false }.padding(4.dp)) {
                                            Text("${idx + 1}. ${tr.title}", color = colors.textPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("$c×", color = colors.emeraldGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    DesktopGlassPillButton(onClick = { player.playTrack(replayQueue.first(), replayQueue); showReplayDialog = false }, modifier = Modifier.fillMaxWidth()) {
                                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.emeraldGlow, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Play your Replay", color = colors.emeraldGlow, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { showReplayDialog = false }) { Text("Close", color = colors.textSecondary) }
                            }
                        }
                    }
                }
            }
            val latestPcUpdate = updateState.latest
            if (updateState.showPromptDialog && updateState.updateAvailable && latestPcUpdate != null) {
                Dialog(onDismissRequest = { updateState = updateState.copy(showPromptDialog = false) }) {
                    DesktopGlassBox(shape = RoundedCornerShape(26.dp), useContentBlur = true, accentTint = colors.emeraldGlow) {
                        Column(modifier = Modifier.padding(20.dp).width(420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Update Available (v${latestPcUpdate.version})", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(latestPcUpdate.releaseNotes.ifBlank { "A newer version of Lively Music is ready to download." }.take(320), color = colors.textSecondary, fontSize = 12.sp)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { updateState = updateState.copy(showPromptDialog = false) }) { Text("Later", color = colors.textSecondary) }
                                TextButton(onClick = { downloadPcUpdate(latestPcUpdate) }) { Text("Download Update", color = colors.emeraldGlow, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PcTrackCard(
    httpClient: OkHttpClient,
    track: Track,
    isCurrent: Boolean,
    isDownloaded: Boolean,
    dlProgress: Float?,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
) {
    val colors = LocalDesktopColors.current
    DesktopGlassBox(
        modifier = Modifier.width(168.dp).desktopBounceClick(onClick = onPlay),
        shape = RoundedCornerShape(22.dp),
        accentTint = if (isCurrent) colors.emeraldGlow else null,
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box {
                DesktopArtworkThumb(httpClient, track.artworkUrl, Modifier.fillMaxWidth().height(142.dp), RoundedCornerShape(16.dp))
                Box(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(30.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.72f)).clickable { onDownload() },
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        dlProgress != null -> CircularProgressIndicator(progress = { dlProgress }, color = colors.emeraldGlow, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        isDownloaded -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.emeraldGlow, modifier = Modifier.size(16.dp))
                        else -> Icon(Icons.Rounded.Download, contentDescription = null, tint = colors.cyanPrism, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(track.title, color = if (isCurrent) colors.emeraldGlow else colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = colors.textSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PcTrackRow(
    httpClient: OkHttpClient,
    track: Track,
    isCurrent: Boolean,
    isLiked: Boolean,
    isDownloaded: Boolean,
    dlProgress: Float?,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onDownload: () -> Unit,
    onAddToPlaylist: () -> Unit,
) {
    val colors = LocalDesktopColors.current
    DesktopGlassBox(modifier = Modifier.fillMaxWidth().desktopBounceClick(onClick = onPlay), shape = RoundedCornerShape(18.dp), accentTint = if (isCurrent) colors.emeraldGlow else null) {
        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            DesktopArtworkThumb(httpClient, track.artworkUrl, Modifier.size(46.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = if (isCurrent) colors.emeraldGlow else colors.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${track.artist} ${if (track.durationMs > 0L) "• ${formatDurationMs(track.durationMs)}" else ""}", color = colors.textSecondary, fontSize = 12.sp, maxLines = 1)
            }
            IconButton(onClick = onDownload) {
                when {
                    dlProgress != null -> CircularProgressIndicator(progress = { dlProgress }, color = colors.emeraldGlow, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    isDownloaded -> Icon(Icons.Rounded.CheckCircle, contentDescription = "Downloaded", tint = colors.emeraldGlow)
                    else -> Icon(Icons.Rounded.Download, contentDescription = "Download", tint = colors.cyanPrism)
                }
            }
            IconButton(onClick = onToggleLike) { Icon(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Like", tint = if (isLiked) colors.roseAccent else colors.textSecondary) }
            IconButton(onClick = onAddToPlaylist) { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Playlist", tint = colors.textSecondary) }
        }
    }
}

@Composable
private fun PcNestedSettingsScreen(
    logoPainter: BitmapPainter?,
    themePreset: AppThemePreset,
    glassIntensity: GlassIntensity,
    dynamicGlow: Boolean,
    audioQuality: AudioQualityPref,
    crossfadeSeconds: Int,
    cacheSizeMb: Int,
    cacheUsedBytes: Long,
    eqConfig: com.ryzen.livelymusic.data.model.EqualizerConfig,
    homePersonalization: HomePersonalizationConfig,
    playerPrefs: PlayerPreferences,
    sourcesConfig: SourcesConfig,
    sourceTestResults: Map<AudioSourceId, SourceTestResult>,
    offlineCount: Int,
    offlineBytes: Long,
    backupStatusMsg: String?,
    updateState: UpdateCheckState,
    currentVersion: String,
    bottomPad: androidx.compose.ui.unit.Dp,
    onSelectTheme: (AppThemePreset) -> Unit,
    onSelectDepth: (GlassIntensity) -> Unit,
    onToggleAura: (Boolean) -> Unit,
    onSelectQuality: (AudioQualityPref) -> Unit,
    onSelectCrossfade: (Int) -> Unit,
    onApplyEq: (com.ryzen.livelymusic.data.model.EqualizerConfig) -> Unit,
    onSelectCacheLimit: (Int) -> Unit,
    onClearCache: () -> Unit,
    onUpdateHome: (HomePersonalizationConfig) -> Unit,
    onUpdatePrefs: ((PlayerPreferences) -> PlayerPreferences) -> Unit,
    onUpdateSources: ((SourcesConfig) -> SourcesConfig) -> Unit,
    onTestSource: (AudioSourceId) -> Unit,
    onResetHistory: () -> Unit,
    onOpenOffline: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (UpdateInfo) -> Unit,
    onOpenReleasePage: (String) -> Unit,
) {
    val colors = LocalDesktopColors.current
    var mainObj by remember { mutableStateOf<PcSettingsCategory?>(null) }
    var subObj by remember { mutableStateOf<PcSettingsSub?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (mainObj != null || subObj != null) {
                IconButton(onClick = { if (subObj != null) subObj = null else mainObj = null }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
                }
            }
            Text(subObj?.title ?: mainObj?.title ?: "Settings", color = colors.textPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(contentPadding = PaddingValues(bottom = bottomPad), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                mainObj == null && subObj == null -> {
                    items(PcSettingsCategory.entries) { cat ->
                        val summary = when (cat) {
                            PcSettingsCategory.THEME -> "${themePreset.label} • ${glassIntensity.label}"
                            PcSettingsCategory.AUDIO -> "${audioQuality.shortBadge} • EQ ${if (eqConfig.enabled) eqConfig.presetName else "Off"}"
                            PcSettingsCategory.SOURCES -> "${sourcesConfig.enabledAudioSources.size} audio • ${sourcesConfig.enabledLyricsSources.size} lyrics"
                            PcSettingsCategory.PLAYBACK -> "Crossfade ${if (crossfadeSeconds == 0) "Off" else "${crossfadeSeconds}s"}"
                            PcSettingsCategory.APP -> "$offlineCount offline • App created by ryzen"
                        }
                        DesktopGlassBox(modifier = Modifier.fillMaxWidth().desktopBounceClick { mainObj = cat }) {
                            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(cat.icon, contentDescription = null, tint = colors.emeraldGlow)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.title, color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text("${cat.subtitle} • $summary", color = colors.textSecondary, fontSize = 12.sp)
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                            }
                        }
                    }
                }
                subObj == null && mainObj != null -> {
                    items(PcSettingsSub.entries.filter { it.parent == mainObj }) { item ->
                        DesktopGlassBox(modifier = Modifier.fillMaxWidth().desktopBounceClick { subObj = item }) {
                            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(item.icon, contentDescription = null, tint = colors.cyanPrism)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(item.title, color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                            }
                        }
                    }
                }
                else -> item {
                    DesktopGlassBox(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            when (subObj!!) {
                                PcSettingsSub.THEME_PALETTE -> AppThemePreset.entries.forEach { p ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(p.cardHex).copy(alpha = 0.85f)).border(1.dp, if (p == themePreset) Color(p.primaryHex) else Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp)).clickable { onSelectTheme(p) }.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(Color(p.primaryHex)))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(p.label, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                        if (p == themePreset) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(p.primaryHex))
                                    }
                                }
                                PcSettingsSub.THEME_DEPTH -> GlassIntensity.entries.forEach { g ->
                                    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (g == glassIntensity) colors.emeraldGlow.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.06f)).clickable { onSelectDepth(g) }.padding(12.dp)) {
                                        Text(g.label, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                        if (g == glassIntensity) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.emeraldGlow)
                                    }
                                }
                                PcSettingsSub.THEME_AURA -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Dynamic Cover Art Aura", color = colors.textPrimary, modifier = Modifier.weight(1f))
                                    Switch(checked = dynamicGlow, onCheckedChange = onToggleAura)
                                }
                                PcSettingsSub.THEME_APPEARANCE -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Blur unfocused lyrics lines", color = colors.textPrimary, modifier = Modifier.weight(1f)); Switch(checked = playerPrefs.blurUnfocusedLyrics, onCheckedChange = { c -> onUpdatePrefs { it.copy(blurUnfocusedLyrics = c) } }) }
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Stats for nerds (codec & source)", color = colors.textPrimary, modifier = Modifier.weight(1f)); Switch(checked = playerPrefs.showStatsForNerds, onCheckedChange = { c -> onUpdatePrefs { it.copy(showStatsForNerds = c) } }) }
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Drifting ambient gradient orbs", color = colors.textPrimary, modifier = Modifier.weight(1f)); Switch(checked = playerPrefs.driftingAmbientGradient, onCheckedChange = { c -> onUpdatePrefs { it.copy(driftingAmbientGradient = c) } }) }
                                }
                                PcSettingsSub.AUDIO_QUALITY -> AudioQualityPref.entries.forEach { q ->
                                    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (q == audioQuality) colors.cyanPrism.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.06f)).clickable { onSelectQuality(q) }.padding(12.dp)) {
                                        Text(q.label, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                        if (q == audioQuality) Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.cyanPrism)
                                    }
                                }
                                PcSettingsSub.AUDIO_EQ -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Enable VLC Equalizer (${eqConfig.presetName})", color = colors.textPrimary, modifier = Modifier.weight(1f))
                                        Switch(checked = eqConfig.enabled, onCheckedChange = { onApplyEq(eqConfig.copy(enabled = it)) })
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DesktopPlayerController.EQ_PRESETS.forEach { (name, levels) ->
                                            Box(modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(if (eqConfig.enabled && eqConfig.presetName == name) colors.emeraldGlow else Color.White.copy(alpha = 0.08f)).clickable { onApplyEq(eqConfig.copy(enabled = true, presetName = name, bandLevelsDb = levels)) }.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                                Text(name, color = if (eqConfig.enabled && eqConfig.presetName == name) Color(0xFF03140E) else colors.textPrimary, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                                PcSettingsSub.AUDIO_CACHE -> {
                                    Text("Used: ${formatBytes(cacheUsedBytes)} / $cacheSizeMb MB", color = colors.textSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CacheSizeOption.entries.forEach { c ->
                                            Box(modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (c.sizeMb == cacheSizeMb) colors.cyanPrism.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f)).clickable { onSelectCacheLimit(c.sizeMb) }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                Text(c.label, color = colors.textPrimary)
                                            }
                                        }
                                    }
                                    DesktopGlassPillButton(onClick = onClearCache) {
                                        Text("Clear Cache", color = colors.roseAccent, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                                    }
                                }
                                PcSettingsSub.AUDIO_DSP -> {
                                    Text("On-device audio normalization powered by VLC preamp.", color = colors.textSecondary, fontSize = 12.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Loudness normalization boost", color = colors.textPrimary, modifier = Modifier.weight(1f)); Switch(checked = playerPrefs.loudnessNormalize, onCheckedChange = { c -> onUpdatePrefs { it.copy(loudnessNormalize = c) } }) }
                                }
                                PcSettingsSub.SOURCES_AUDIO -> {
                                    val ordered = (sourcesConfig.audioOrder + AudioSourceId.entries).distinct()
                                    Text("Sources, tried in this order", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                    ordered.forEachIndexed { idx, src ->
                                        val en = src in sourcesConfig.enabledAudioSources
                                        val res = sourceTestResults[src]
                                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = if (en) 0.08f else 0.03f)).padding(10.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text("${idx + 1}.", color = colors.emeraldGlow, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(src.label, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                                    Text(src.subtitle, color = colors.textSecondary, fontSize = 11.sp)
                                                }
                                                if (idx > 0) IconButton(onClick = { onUpdateSources { c -> val l = (c.audioOrder + AudioSourceId.entries).distinct().toMutableList(); val x = l.removeAt(idx); l.add(idx - 1, x); c.copy(audioOrder = l) } }) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up", tint = colors.cyanPrism) }
                                                if (idx < ordered.lastIndex) IconButton(onClick = { onUpdateSources { c -> val l = (c.audioOrder + AudioSourceId.entries).distinct().toMutableList(); val x = l.removeAt(idx); l.add(idx + 1, x); c.copy(audioOrder = l) } }) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Down", tint = colors.cyanPrism) }
                                                Switch(checked = en, onCheckedChange = { ch -> onUpdateSources { c -> val s = if (ch) c.enabledAudioSources + src else (c.enabledAudioSources - src).ifEmpty { setOf(src) }; c.copy(enabledAudioSources = s) } })
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                DesktopGlassPillButton(onClick = { onTestSource(src) }) { Text("Test", color = colors.emeraldGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) }
                                                if (res != null) Text(res.message, color = if (res.ok) colors.emeraldGlow else colors.roseAccent, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                                PcSettingsSub.SOURCES_LYRICS -> {
                                    val ordered = (sourcesConfig.lyricsOrder + LyricsSourceId.entries).distinct()
                                    Text("Lyrics sources, tried in this order", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                    ordered.forEachIndexed { idx, src ->
                                        val en = src in sourcesConfig.enabledLyricsSources
                                        Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = if (en) 0.08f else 0.03f)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text("${idx + 1}.", color = colors.violetAura, fontWeight = FontWeight.Bold, modifier = Modifier.width(22.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(src.label, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                                Text(src.subtitle, color = colors.textSecondary, fontSize = 11.sp)
                                            }
                                            if (idx > 0) IconButton(onClick = { onUpdateSources { c -> val l = (c.lyricsOrder + LyricsSourceId.entries).distinct().toMutableList(); val x = l.removeAt(idx); l.add(idx - 1, x); c.copy(lyricsOrder = l) } }) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up", tint = colors.cyanPrism) }
                                            Switch(checked = en, onCheckedChange = { ch -> onUpdateSources { c -> c.copy(enabledLyricsSources = if (ch) c.enabledLyricsSources + src else c.enabledLyricsSources - src) } })
                                        }
                                    }
                                }
                                PcSettingsSub.SOURCES_SERVER -> {
                                    var urlDraft by remember(sourcesConfig.customServerUrl) { mutableStateOf(sourcesConfig.customServerUrl) }
                                    var labelDraft by remember(sourcesConfig.customServerLabel) { mutableStateOf(sourcesConfig.customServerLabel) }
                                    Text("Duration matching tolerance: ±${sourcesConfig.matchToleranceSec}s", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                                    Slider(value = sourcesConfig.matchToleranceSec.toFloat(), onValueChange = { v -> onUpdateSources { it.copy(matchToleranceSec = v.toInt().coerceIn(2, 25)) } }, valueRange = 2f..25f)
                                    Text("Shared Music Server (HTTP / WebDAV, no login)", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(value = labelDraft, onValueChange = { labelDraft = it }, label = { Text("Server label") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = urlDraft, onValueChange = { urlDraft = it }, label = { Text("Folder URL (e.g. http://192.168.1.10:8080/music)") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary), modifier = Modifier.fillMaxWidth())
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        DesktopGlassPillButton(onClick = { onUpdateSources { it.copy(customServerUrl = urlDraft.trim(), customServerLabel = labelDraft.trim().ifBlank { "Shared Music Server" }, enabledAudioSources = if (urlDraft.isNotBlank()) it.enabledAudioSources + AudioSourceId.CUSTOM_SERVER else it.enabledAudioSources) } }) {
                                            Text("Save", color = colors.emeraldGlow, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                                        }
                                        DesktopGlassPillButton(onClick = { onTestSource(AudioSourceId.CUSTOM_SERVER) }) {
                                            Text("Test Folder", color = colors.cyanPrism, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                                        }
                                        sourceTestResults[AudioSourceId.CUSTOM_SERVER]?.let { res ->
                                            Text(res.message, color = if (res.ok) colors.emeraldGlow else colors.roseAccent, fontSize = 11.sp)
                                        }
                                    }
                                }
                                PcSettingsSub.PLAYBACK_CROSSFADE -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CrossfadeOption.entries.forEach { c ->
                                        Box(modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (c.seconds == crossfadeSeconds) colors.emeraldGlow.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f)).clickable { onSelectCrossfade(c.seconds) }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                            Text(c.label, color = colors.textPrimary)
                                        }
                                    }
                                }
                                PcSettingsSub.PLAYBACK_SPEED_QUEUE -> {
                                    Text("Playback Speed", color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PlaybackSpeedOption.entries.forEach { sp ->
                                            val sel = playerPrefs.playbackSpeed == sp.speed
                                            Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (sel) colors.emeraldGlow.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f)).clickable { onUpdatePrefs { it.copy(playbackSpeed = sp.speed) } }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                Text(sp.label, color = if (sel) colors.emeraldGlow else colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Sleep timer 30s fade-out", color = colors.textPrimary, modifier = Modifier.weight(1f)); Switch(checked = playerPrefs.sleepFadeOut, onCheckedChange = { c -> onUpdatePrefs { it.copy(sleepFadeOut = c) } }) }
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Don't repeat songs this session", color = colors.textPrimary, modifier = Modifier.weight(1f)); Switch(checked = playerPrefs.noRepeatSession, onCheckedChange = { c -> onUpdatePrefs { it.copy(noRepeatSession = c) } }) }
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Show queue history", color = colors.textPrimary, modifier = Modifier.weight(1f)); Switch(checked = playerPrefs.showQueueHistory, onCheckedChange = { c -> onUpdatePrefs { it.copy(showQueueHistory = c) } }) }
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text("AutoPlay similar tracks", color = colors.textPrimary, modifier = Modifier.weight(1f)); Switch(checked = playerPrefs.autoPlaySimilar, onCheckedChange = { c -> onUpdatePrefs { it.copy(autoPlaySimilar = c) } }) }
                                }
                                PcSettingsSub.PLAYBACK_HOME -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Personalize from Playback", color = colors.textPrimary, modifier = Modifier.weight(1f)); Switch(checked = homePersonalization.enabled, onCheckedChange = { onUpdateHome(homePersonalization.copy(enabled = it)) }) }
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Haryanvi 320k Catalog", color = colors.textPrimary, modifier = Modifier.weight(1f)); Switch(checked = homePersonalization.showHaryanviCatalog, onCheckedChange = { onUpdateHome(homePersonalization.copy(showHaryanviCatalog = it)) }) }
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text("Punjabi 320k Catalog", color = colors.textPrimary, modifier = Modifier.weight(1f)); Switch(checked = homePersonalization.showPunjabiCatalog, onCheckedChange = { onUpdateHome(homePersonalization.copy(showPunjabiCatalog = it)) }) }
                                    DesktopGlassPillButton(onClick = onResetHistory) { Text("Reset Playback Stats", color = colors.roseAccent, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) }
                                }
                                PcSettingsSub.APP_OFFLINE -> {
                                    Text("$offlineCount offline track(s) (${formatBytes(offlineBytes)})", color = colors.textSecondary)
                                    DesktopGlassPillButton(onClick = onOpenOffline) { Text("Open Offline Library", color = colors.emeraldGlow, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
                                }
                                PcSettingsSub.APP_BACKUP -> {
                                    Text("Export or import playlists, liked songs, Replay stats, and settings as local JSON (no login needed).", color = colors.textSecondary, fontSize = 12.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        DesktopGlassPillButton(onClick = onExportBackup) { Text("Export JSON", color = colors.emeraldGlow, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)) }
                                        DesktopGlassPillButton(onClick = onImportBackup) { Text("Import JSON", color = colors.cyanPrism, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)) }
                                    }
                                    if (!backupStatusMsg.isNullOrBlank()) {
                                        Text(backupStatusMsg, color = colors.emeraldGlow, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                PcSettingsSub.APP_UPDATES -> {
                                    Text("Installed version: v$currentVersion. Checks public releases directly with no login required.", color = colors.textSecondary, fontSize = 12.sp)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Auto-check for updates on launch", color = colors.textPrimary, modifier = Modifier.weight(1f))
                                        Switch(checked = playerPrefs.autoCheckUpdates, onCheckedChange = { c -> onUpdatePrefs { it.copy(autoCheckUpdates = c) } })
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        DesktopGlassPillButton(onClick = onCheckUpdates) {
                                            Text(if (updateState.isChecking) "Checking…" else "Check for Updates Now", color = colors.cyanPrism, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                                        }
                                        updateState.latest?.let { latest ->
                                            if (updateState.updateAvailable && !updateState.isDownloading) {
                                                DesktopGlassPillButton(onClick = { onDownloadUpdate(latest) }) {
                                                    Text("Download v${latest.version}", color = colors.emeraldGlow, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                                                }
                                            }
                                            if (latest.htmlUrl.isNotBlank()) {
                                                DesktopGlassPillButton(onClick = { onOpenReleasePage(latest.htmlUrl) }) {
                                                    Text("Release Page", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                                                }
                                            }
                                        }
                                    }
                                    if (updateState.isDownloading) {
                                        LinearProgressIndicator(progress = { updateState.downloadProgress }, color = colors.emeraldGlow, trackColor = Color.White.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth().height(5.dp))
                                    }
                                    if (!updateState.message.isNullOrBlank()) {
                                        Text(updateState.message, color = if (updateState.updateAvailable) colors.emeraldGlow else colors.textSecondary, fontSize = 12.sp)
                                    }
                                    if (!updateState.error.isNullOrBlank()) {
                                        Text(updateState.error, color = colors.roseAccent, fontSize = 12.sp)
                                    }
                                }
                                PcSettingsSub.APP_ABOUT -> Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (logoPainter != null) Image(painter = logoPainter, contentDescription = null, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)))
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("App created by ryzen", color = colors.emeraldGlow, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    Text("Version 2.2.1 (Windows PC)", color = colors.textSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
