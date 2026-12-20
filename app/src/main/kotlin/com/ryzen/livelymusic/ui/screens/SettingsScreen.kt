/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * App created by ryzen.
 */
package com.ryzen.livelymusic.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ryzen.livelymusic.BuildConfig
import com.ryzen.livelymusic.R
import com.ryzen.livelymusic.data.model.AppThemePreset
import com.ryzen.livelymusic.data.model.AudioQualityPref
import com.ryzen.livelymusic.data.model.AudioSourceId
import com.ryzen.livelymusic.data.model.CacheSizeOption
import com.ryzen.livelymusic.data.model.CrossfadeOption
import com.ryzen.livelymusic.data.model.GlassIntensity
import com.ryzen.livelymusic.data.model.HomePersonalizationConfig
import com.ryzen.livelymusic.data.model.LyricsSourceId
import com.ryzen.livelymusic.data.model.PlaybackSpeedOption
import com.ryzen.livelymusic.data.model.PlayerPreferences
import com.ryzen.livelymusic.data.model.SourceTestResult
import com.ryzen.livelymusic.data.model.SourcesConfig
import com.ryzen.livelymusic.data.model.formatBytes
import com.ryzen.livelymusic.data.source.UpdateCheckState
import com.ryzen.livelymusic.data.source.UpdateInfo
import com.ryzen.livelymusic.playback.AudioEffectsManager
import com.ryzen.livelymusic.playback.EqualizerUiState
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyGlassSurfaceButton
import com.ryzen.livelymusic.ui.theme.LivelyPalette
import com.ryzen.livelymusic.ui.theme.springBounceClick

private enum class SettingsMainObject(
    val title: String,
    val description: String,
    val icon: ImageVector,
) {
    THEME("Theme", "Colors, glass depth & artwork refraction", Icons.Rounded.ColorLens),
    AUDIO("Audio", "Bitrate lock, studio EQ & music cache", Icons.Rounded.GraphicEq),
    SOURCES("Sources", "Audio priority, lyrics & custom server", Icons.Rounded.Dns),
    PLAYBACK("Playback", "Crossfade & playback home personalization", Icons.Rounded.PlayCircleOutline),
    APP("Storage & App", "Offline songs & app info", Icons.Rounded.Info),
}

private enum class SettingsSubObject(
    val parent: SettingsMainObject,
    val title: String,
    val icon: ImageVector,
) {
    THEME_PALETTE(SettingsMainObject.THEME, "Color Themes", Icons.Rounded.ColorLens),
    THEME_GLASS_DEPTH(SettingsMainObject.THEME, "Glass Blur Depth", Icons.Rounded.Layers),
    THEME_ARTWORK_AURA(SettingsMainObject.THEME, "Dynamic Cover Aura", Icons.Rounded.AutoAwesome),
    THEME_PLAYER_APPEARANCE(SettingsMainObject.THEME, "Player Appearance", Icons.Rounded.Visibility),

    AUDIO_QUALITY(SettingsMainObject.AUDIO, "Quality Lock", Icons.Rounded.HighQuality),
    AUDIO_EQUALIZER(SettingsMainObject.AUDIO, "Studio Equalizer", Icons.Rounded.Equalizer),
    AUDIO_CACHE(SettingsMainObject.AUDIO, "Music Stream Cache", Icons.Rounded.Cached),
    AUDIO_PLAYBACK_DSP(SettingsMainObject.AUDIO, "Playback Audio", Icons.Rounded.GraphicEq),

    SOURCES_AUDIO_ORDER(SettingsMainObject.SOURCES, "Audio Sources Order", Icons.Rounded.Dns),
    SOURCES_LYRICS(SettingsMainObject.SOURCES, "Lyrics Sources", Icons.Rounded.Lyrics),
    SOURCES_MATCHING_SERVER(SettingsMainObject.SOURCES, "Matching & Custom Server", Icons.Rounded.Tune),

    PLAYBACK_CROSSFADE(SettingsMainObject.PLAYBACK, "Crossfade", Icons.Rounded.Tune),
    PLAYBACK_SPEED_QUEUE(SettingsMainObject.PLAYBACK, "Speed & Queue", Icons.Rounded.Speed),
    PLAYBACK_HOME(SettingsMainObject.PLAYBACK, "Home Personalization", Icons.Rounded.Home),

    APP_OFFLINE(SettingsMainObject.APP, "Offline App Downloads", Icons.Rounded.DownloadDone),
    APP_BACKUP(SettingsMainObject.APP, "Backup & Restore", Icons.Rounded.Backup),
    APP_UPDATES(SettingsMainObject.APP, "App Updates", Icons.Rounded.SystemUpdate),
    APP_ABOUT(SettingsMainObject.APP, "About", Icons.Rounded.Info),
}

@Composable
fun SettingsScreen(
    themePreset: AppThemePreset,
    glassIntensity: GlassIntensity,
    dynamicArtworkGlow: Boolean,
    audioQuality: AudioQualityPref,
    crossfadeSeconds: Int,
    cacheSizeMb: Int,
    cacheUsedBytes: Long,
    eqState: EqualizerUiState,
    homePersonalization: HomePersonalizationConfig,
    playerPrefs: PlayerPreferences = PlayerPreferences(),
    sourcesConfig: SourcesConfig = SourcesConfig(),
    sourceTestResults: Map<AudioSourceId, SourceTestResult> = emptyMap(),
    offlineCount: Int,
    offlineBytes: Long,
    backupStatusMsg: String? = null,
    updateState: UpdateCheckState = UpdateCheckState(),
    bottomOverlayPadding: Dp,
    onSelectThemePreset: (AppThemePreset) -> Unit,
    onSelectGlassIntensity: (GlassIntensity) -> Unit,
    onToggleDynamicGlow: (Boolean) -> Unit,
    onSelectAudioQuality: (AudioQualityPref) -> Unit,
    onSelectCrossfadeSeconds: (Int) -> Unit,
    onToggleEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (String) -> Unit,
    onChangeEqBandDb: (Int, Float) -> Unit,
    onChangeBassBoost: (Int) -> Unit,
    onChangeVirtualizer: (Int) -> Unit,
    onSelectCacheLimitMb: (Int) -> Unit,
    onClearCache: () -> Unit,
    onUpdateHomePersonalization: (HomePersonalizationConfig) -> Unit,
    onUpdatePlayerPrefs: ((PlayerPreferences) -> PlayerPreferences) -> Unit = {},
    onUpdateSourcesConfig: ((SourcesConfig) -> SourcesConfig) -> Unit = {},
    onTestAudioSource: (AudioSourceId) -> Unit = {},
    onResetPlaybackStats: () -> Unit,
    onOpenOfflineLibrary: () -> Unit,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onCheckUpdates: () -> Unit = {},
    onInstallUpdate: (UpdateInfo) -> Unit = {},
) {
    var selectedMain by remember { mutableStateOf<SettingsMainObject?>(null) }
    var selectedSub by remember { mutableStateOf<SettingsSubObject?>(null) }

    BackHandler(enabled = selectedSub != null || selectedMain != null) {
        when {
            selectedSub != null -> selectedSub = null
            selectedMain != null -> selectedMain = null
        }
    }

    val headerTitle = when {
        selectedSub != null -> selectedSub!!.title
        selectedMain != null -> selectedMain!!.title
        else -> "Settings"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Minimal drill-down header (no "Lively Music" banner)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 12.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selectedMain != null || selectedSub != null) {
                IconButton(
                    onClick = {
                        if (selectedSub != null) selectedSub = null else selectedMain = null
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = LivelyPalette.TextPrimary,
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = headerTitle,
                    color = LivelyPalette.TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (selectedSub != null) {
                    Text(
                        text = "${selectedSub!!.parent.title} > ${selectedSub!!.title}",
                        color = LivelyPalette.TextSecondary,
                        fontSize = 11.sp,
                    )
                } else if (selectedMain != null) {
                    Text(
                        text = "Select an option to customize",
                        color = LivelyPalette.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
            }
        }

        AnimatedContent(
            targetState = Triple(selectedMain, selectedSub, Unit),
            label = "settingsHierarchy",
            modifier = Modifier.weight(1f),
        ) { (mainObj, subObj, _) ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 6.dp,
                    bottom = bottomOverlayPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when {
                    // LEVEL 1: MAIN SETTINGS OBJECTS (NO DIRECT EDITING!)
                    mainObj == null && subObj == null -> {
                        items(SettingsMainObject.entries) { category ->
                            val summary = when (category) {
                                SettingsMainObject.THEME -> "${themePreset.label} • ${glassIntensity.label}"
                                SettingsMainObject.AUDIO -> "${audioQuality.shortBadge} • EQ ${if (eqState.config.enabled) eqState.config.presetName else "Off"}"
                                SettingsMainObject.SOURCES -> "${sourcesConfig.enabledAudioSources.size} audio • ${sourcesConfig.enabledLyricsSources.size} lyrics"
                                SettingsMainObject.PLAYBACK -> "Crossfade ${if (crossfadeSeconds == 0) "Off" else "${crossfadeSeconds}s"} • Personalized ${if (homePersonalization.enabled) "On" else "Off"}"
                                SettingsMainObject.APP -> "$offlineCount offline • App created by ryzen"
                            }
                            DrillDownRowCard(
                                icon = category.icon,
                                title = category.title,
                                subtitle = category.description,
                                valueBadge = summary,
                                accent = when (category) {
                                    SettingsMainObject.THEME -> LivelyPalette.EmeraldGlow
                                    SettingsMainObject.AUDIO -> LivelyPalette.CyanPrism
                                    SettingsMainObject.SOURCES -> LivelyPalette.EmeraldGlow
                                    SettingsMainObject.PLAYBACK -> LivelyPalette.VioletAura
                                    SettingsMainObject.APP -> LivelyPalette.EmeraldGlow
                                },
                                onClick = { selectedMain = category },
                            )
                        }
                    }

                    // LEVEL 2: SUB-OBJECTS OF CHOSEN CATEGORY (STILL NO DIRECT EDITING!)
                    subObj == null && mainObj != null -> {
                        val children = SettingsSubObject.entries.filter { it.parent == mainObj }
                        items(children) { item ->
                            val currentValue = when (item) {
                                SettingsSubObject.THEME_PALETTE -> themePreset.label
                                SettingsSubObject.THEME_GLASS_DEPTH -> glassIntensity.label
                                SettingsSubObject.THEME_ARTWORK_AURA -> if (dynamicArtworkGlow) "Enabled" else "Off"
                                SettingsSubObject.THEME_PLAYER_APPEARANCE -> buildString {
                                    append(if (playerPrefs.blurUnfocusedLyrics) "Blur Lyrics" else "Clear Lyrics")
                                    if (playerPrefs.showStatsForNerds) append(" • Nerds")
                                }
                                SettingsSubObject.AUDIO_QUALITY -> audioQuality.shortBadge
                                SettingsSubObject.AUDIO_EQUALIZER -> if (eqState.config.enabled) eqState.config.presetName else "Off"
                                SettingsSubObject.AUDIO_CACHE -> "${formatBytes(cacheUsedBytes)} / ${cacheSizeMb} MB"
                                SettingsSubObject.AUDIO_PLAYBACK_DSP -> buildString {
                                    if (playerPrefs.skipSilence) append("Skip Silence")
                                    if (playerPrefs.loudnessNormalize) {
                                        if (isNotEmpty()) append(" • ")
                                        append("Normalized")
                                    }
                                    if (isEmpty()) append("Standard")
                                }
                                SettingsSubObject.SOURCES_AUDIO_ORDER -> "${sourcesConfig.enabledAudioSources.size} active"
                                SettingsSubObject.SOURCES_LYRICS -> "${sourcesConfig.enabledLyricsSources.size} active"
                                SettingsSubObject.SOURCES_MATCHING_SERVER -> "±${sourcesConfig.matchToleranceSec}s"
                                SettingsSubObject.PLAYBACK_CROSSFADE -> if (crossfadeSeconds == 0) "Off" else "${crossfadeSeconds}s"
                                SettingsSubObject.PLAYBACK_SPEED_QUEUE -> "${playerPrefs.playbackSpeed}x • AutoPlay ${if (playerPrefs.autoPlaySimilar) "On" else "Off"}"
                                SettingsSubObject.PLAYBACK_HOME -> if (homePersonalization.enabled) "Active" else "Off"
                                SettingsSubObject.APP_OFFLINE -> "$offlineCount track(s)"
                                SettingsSubObject.APP_BACKUP -> "Local JSON (No Login)"
                                SettingsSubObject.APP_UPDATES -> if (updateState.updateAvailable && updateState.latest != null) "v${updateState.latest.version} available" else "v${BuildConfig.VERSION_NAME}"
                                SettingsSubObject.APP_ABOUT -> "Version ${BuildConfig.VERSION_NAME}"
                            }
                            DrillDownRowCard(
                                icon = item.icon,
                                title = item.title,
                                subtitle = "Tap to open editor",
                                valueBadge = currentValue,
                                accent = LivelyPalette.CyanPrism,
                                onClick = { selectedSub = item },
                            )
                        }
                    }

                    // LEVEL 3: SUB-SUB-OBJECT EDITOR PAGES (EDITING LIVES EXCLUSIVELY HERE!)
                    subObj != null -> {
                        item {
                            when (subObj) {
                                SettingsSubObject.THEME_PALETTE -> ThemePaletteEditor(
                                    current = themePreset,
                                    onSelect = onSelectThemePreset,
                                )

                                SettingsSubObject.THEME_GLASS_DEPTH -> GlassDepthEditor(
                                    current = glassIntensity,
                                    onSelect = onSelectGlassIntensity,
                                )

                                SettingsSubObject.THEME_ARTWORK_AURA -> ArtworkAuraEditor(
                                    enabled = dynamicArtworkGlow,
                                    onToggle = onToggleDynamicGlow,
                                )

                                SettingsSubObject.THEME_PLAYER_APPEARANCE -> PlayerAppearanceEditor(
                                    prefs = playerPrefs,
                                    onUpdate = onUpdatePlayerPrefs,
                                )

                                SettingsSubObject.AUDIO_QUALITY -> QualityLockEditor(
                                    current = audioQuality,
                                    onSelect = onSelectAudioQuality,
                                )

                                SettingsSubObject.AUDIO_EQUALIZER -> InlineEqualizerEditor(
                                    state = eqState,
                                    onToggleEnabled = onToggleEqEnabled,
                                    onSelectPreset = onSelectEqPreset,
                                    onChangeBandDb = onChangeEqBandDb,
                                    onChangeBassBoost = onChangeBassBoost,
                                    onChangeVirtualizer = onChangeVirtualizer,
                                )

                                SettingsSubObject.AUDIO_CACHE -> MusicCacheEditor(
                                    usedBytes = cacheUsedBytes,
                                    limitMb = cacheSizeMb,
                                    onSelectLimitMb = onSelectCacheLimitMb,
                                    onClearCache = onClearCache,
                                )

                                SettingsSubObject.AUDIO_PLAYBACK_DSP -> PlaybackAudioDspEditor(
                                    prefs = playerPrefs,
                                    onUpdate = onUpdatePlayerPrefs,
                                )

                                SettingsSubObject.SOURCES_AUDIO_ORDER -> AudioSourcesOrderEditor(
                                    config = sourcesConfig,
                                    testResults = sourceTestResults,
                                    onUpdate = onUpdateSourcesConfig,
                                    onTest = onTestAudioSource,
                                )

                                SettingsSubObject.SOURCES_LYRICS -> LyricsSourcesEditor(
                                    config = sourcesConfig,
                                    onUpdate = onUpdateSourcesConfig,
                                )

                                SettingsSubObject.SOURCES_MATCHING_SERVER -> MatchingAndServerEditor(
                                    config = sourcesConfig,
                                    testResult = sourceTestResults[AudioSourceId.CUSTOM_SERVER],
                                    onUpdate = onUpdateSourcesConfig,
                                    onTestServer = { onTestAudioSource(AudioSourceId.CUSTOM_SERVER) },
                                )

                                SettingsSubObject.PLAYBACK_CROSSFADE -> CrossfadeEditor(
                                    seconds = crossfadeSeconds,
                                    onSelect = onSelectCrossfadeSeconds,
                                )

                                SettingsSubObject.PLAYBACK_SPEED_QUEUE -> SpeedAndQueueEditor(
                                    prefs = playerPrefs,
                                    onUpdate = onUpdatePlayerPrefs,
                                )

                                SettingsSubObject.PLAYBACK_HOME -> HomePersonalizationEditor(
                                    config = homePersonalization,
                                    onUpdate = onUpdateHomePersonalization,
                                    onResetHistory = onResetPlaybackStats,
                                )

                                SettingsSubObject.APP_OFFLINE -> OfflineStorageEditor(
                                    count = offlineCount,
                                    totalBytes = offlineBytes,
                                    onOpenDownloads = onOpenOfflineLibrary,
                                )

                                SettingsSubObject.APP_BACKUP -> BackupRestoreEditor(
                                    statusMessage = backupStatusMsg,
                                    onExport = onExportBackup,
                                    onImport = onImportBackup,
                                )

                                SettingsSubObject.APP_UPDATES -> AppUpdatesEditor(
                                    autoCheckEnabled = playerPrefs.autoCheckUpdates,
                                    updateState = updateState,
                                    onToggleAutoCheck = { checked -> onUpdatePlayerPrefs { it.copy(autoCheckUpdates = checked) } },
                                    onCheckNow = onCheckUpdates,
                                    onInstall = onInstallUpdate,
                                )

                                SettingsSubObject.APP_ABOUT -> AboutAppCard()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrillDownRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    valueBadge: String,
    accent: Color,
    onClick: () -> Unit,
) {
    LivelyGlassBox(
        modifier = Modifier
            .fillMaxWidth()
            .springBounceClick(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        accentTint = accent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = LivelyPalette.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    color = LivelyPalette.TextSecondary,
                    fontSize = 11.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = valueBadge,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open",
                tint = LivelyPalette.TextSecondary,
            )
        }
    }
}

@Composable
private fun ThemePaletteEditor(
    current: AppThemePreset,
    onSelect: (AppThemePreset) -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.EmeraldGlow) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Choose Glass Theme", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            AppThemePreset.entries.forEach { preset ->
                val selected = preset == current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(preset.cardHex).copy(alpha = if (selected) 0.92f else 0.58f))
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) Color(preset.primaryHex) else Color.White.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(18.dp),
                        )
                        .springBounceClick { onSelect(preset) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(preset.primaryHex), Color(preset.secondaryHex), Color(preset.tertiaryHex)),
                                ),
                            ),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = preset.label,
                        color = LivelyPalette.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(preset.primaryHex))
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassDepthEditor(
    current: GlassIntensity,
    onSelect: (GlassIntensity) -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.CyanPrism) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Frosted Glass Blur Depth", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            GlassIntensity.entries.forEach { level ->
                val selected = level == current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) LivelyPalette.EmeraldGlow.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                        .springBounceClick { onSelect(level) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(level.label, color = LivelyPalette.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("${level.blurRadiusDp.toInt()} dp blur radius", color = LivelyPalette.TextSecondary, fontSize = 11.sp)
                    }
                    if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = LivelyPalette.EmeraldGlow)
                }
            }
        }
    }
}

@Composable
private fun ArtworkAuraEditor(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.CyanPrism) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Dynamic Cover Art Aura", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Blend the playing track's artwork softly beneath every frosted glass surface.",
                    color = LivelyPalette.TextSecondary,
                    fontSize = 12.sp,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF03140E),
                    checkedTrackColor = LivelyPalette.EmeraldGlow,
                ),
            )
        }
    }
}

@Composable
private fun QualityLockEditor(
    current: AudioQualityPref,
    onSelect: (AudioQualityPref) -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.CyanPrism) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Consistent Audio Quality Lock", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "Locks playback to the selected tier without adaptive mid-song bitrate downgrades.",
                color = LivelyPalette.TextSecondary,
                fontSize = 12.sp,
            )
            AudioQualityPref.entries.forEach { pref ->
                val selected = pref == current
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) LivelyPalette.CyanPrism.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                        .springBounceClick { onSelect(pref) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = pref.label,
                        color = if (selected) LivelyPalette.CyanPrism else LivelyPalette.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = LivelyPalette.CyanPrism)
                }
            }
        }
    }
}

@Composable
private fun InlineEqualizerEditor(
    state: EqualizerUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onChangeBandDb: (Int, Float) -> Unit,
    onChangeBassBoost: (Int) -> Unit,
    onChangeVirtualizer: (Int) -> Unit,
) {
    val cfg = state.config
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.EmeraldGlow) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Studio Equalizer", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (state.isHardwareAttached) "Active on output • ${cfg.presetName}" else "Attaches when playback starts",
                        color = LivelyPalette.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
                Switch(
                    checked = cfg.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF03140E), checkedTrackColor = LivelyPalette.EmeraldGlow),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AudioEffectsManager.BUILT_IN_PRESETS.keys.toList()) { preset ->
                    val active = cfg.enabled && cfg.presetName == preset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) LivelyPalette.EmeraldGlow else Color.White.copy(alpha = 0.09f))
                            .springBounceClick { onSelectPreset(preset) }
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                    ) {
                        Text(preset, color = if (active) Color(0xFF03140E) else LivelyPalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            state.bands.forEach { band ->
                val db = cfg.bandLevelsDb.getOrElse(band.index) { 0f }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(band.label, color = LivelyPalette.TextSecondary, fontSize = 11.sp, modifier = Modifier.width(52.dp))
                    Slider(
                        value = db,
                        onValueChange = { onChangeBandDb(band.index, it) },
                        valueRange = state.minDb..state.maxDb,
                        colors = SliderDefaults.colors(
                            thumbColor = LivelyPalette.EmeraldGlow,
                            activeTrackColor = LivelyPalette.EmeraldGlow,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Text("%+.1f dB".format(db), color = LivelyPalette.EmeraldGlow, fontSize = 11.sp, modifier = Modifier.width(56.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Bass Boost (${cfg.bassBoostStrength / 10}%)", color = LivelyPalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Slider(
                value = cfg.bassBoostStrength.toFloat(),
                onValueChange = { onChangeBassBoost(it.toInt()) },
                valueRange = 0f..1000f,
                colors = SliderDefaults.colors(thumbColor = LivelyPalette.CyanPrism, activeTrackColor = LivelyPalette.CyanPrism),
            )
            Text("Spatial Audio (${cfg.virtualizerStrength / 10}%)", color = LivelyPalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Slider(
                value = cfg.virtualizerStrength.toFloat(),
                onValueChange = { onChangeVirtualizer(it.toInt()) },
                valueRange = 0f..1000f,
                colors = SliderDefaults.colors(thumbColor = LivelyPalette.VioletAura, activeTrackColor = LivelyPalette.VioletAura),
            )
        }
    }
}

@Composable
private fun MusicCacheEditor(
    usedBytes: Long,
    limitMb: Int,
    onSelectLimitMb: (Int) -> Unit,
    onClearCache: () -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.CyanPrism) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Stream Cache Storage", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Used: ${formatBytes(usedBytes)} / $limitMb MB", color = LivelyPalette.TextSecondary, fontSize = 12.sp)
                }
                LivelyGlassSurfaceButton(onClick = onClearCache) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = LivelyPalette.RoseAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Clear", color = LivelyPalette.RoseAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CacheSizeOption.entries.forEach { opt ->
                    val selected = opt.sizeMb == limitMb
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) LivelyPalette.CyanPrism.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f))
                            .springBounceClick { onSelectLimitMb(opt.sizeMb) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(opt.label, color = if (selected) LivelyPalette.CyanPrism else LivelyPalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CrossfadeEditor(
    seconds: Int,
    onSelect: (Int) -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.EmeraldGlow) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Crossfade Duration", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Smoothly fades between ending and incoming songs.", color = LivelyPalette.TextSecondary, fontSize = 12.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CrossfadeOption.entries.forEach { opt ->
                    val selected = opt.seconds == seconds
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) LivelyPalette.EmeraldGlow.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f))
                            .springBounceClick { onSelect(opt.seconds) }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(opt.label, color = if (selected) LivelyPalette.EmeraldGlow else LivelyPalette.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomePersonalizationEditor(
    config: HomePersonalizationConfig,
    onUpdate: (HomePersonalizationConfig) -> Unit,
    onResetHistory: () -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.VioletAura) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Home Feed Personalization", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            PersonalizationToggleRow("Personalize from Playback History", config.enabled) {
                onUpdate(config.copy(enabled = it))
            }
            PersonalizationToggleRow("Haryanvi 320 kbps Catalog", config.showHaryanviCatalog) {
                onUpdate(config.copy(showHaryanviCatalog = it))
            }
            PersonalizationToggleRow("Punjabi 320 kbps Catalog", config.showPunjabiCatalog) {
                onUpdate(config.copy(showPunjabiCatalog = it))
            }
            PersonalizationToggleRow("Global & Bollywood 320 kbps", config.showGlobalHits) {
                onUpdate(config.copy(showGlobalHits = it))
            }
            LivelyGlassSurfaceButton(onClick = onResetHistory) {
                Text(
                    "Reset Listening Taste Profile",
                    color = LivelyPalette.RoseAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                )
            }
        }
    }
}

@Composable
private fun PersonalizationToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = LivelyPalette.TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF03140E), checkedTrackColor = LivelyPalette.EmeraldGlow),
        )
    }
}

@Composable
private fun OfflineStorageEditor(
    count: Int,
    totalBytes: Long,
    onOpenDownloads: () -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.EmeraldGlow) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("App-Only Offline Storage", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "$count track(s) stored inside the app (${formatBytes(totalBytes)}).",
                color = LivelyPalette.TextSecondary,
                fontSize = 13.sp,
            )
            LivelyGlassSurfaceButton(
                onClick = onOpenDownloads,
                containerColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.22f),
                borderColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.55f),
            ) {
                Text(
                    "Open Offline Library",
                    color = LivelyPalette.EmeraldGlow,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun PlayerAppearanceEditor(
    prefs: PlayerPreferences,
    onUpdate: ((PlayerPreferences) -> PlayerPreferences) -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.VioletAura) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Player Appearance", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            PersonalizationToggleRow("Blur unfocused lyrics lines", prefs.blurUnfocusedLyrics) { checked ->
                onUpdate { it.copy(blurUnfocusedLyrics = checked) }
            }
            PersonalizationToggleRow("Stats for nerds (codec & source)", prefs.showStatsForNerds) { checked ->
                onUpdate { it.copy(showStatsForNerds = checked) }
            }
            PersonalizationToggleRow("Drifting ambient gradient orbs", prefs.driftingAmbientGradient) { checked ->
                onUpdate { it.copy(driftingAmbientGradient = checked) }
            }
        }
    }
}

@Composable
private fun PlaybackAudioDspEditor(
    prefs: PlayerPreferences,
    onUpdate: ((PlayerPreferences) -> PlayerPreferences) -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.CyanPrism) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Playback Audio Processing", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "Zero-login on-device audio tuning powered by ExoPlayer & Android AudioFX.",
                color = LivelyPalette.TextSecondary,
                fontSize = 12.sp,
            )
            PersonalizationToggleRow("Skip silence in tracks", prefs.skipSilence) { checked ->
                onUpdate { it.copy(skipSilence = checked) }
            }
            PersonalizationToggleRow("Loudness normalization boost", prefs.loudnessNormalize) { checked ->
                onUpdate { it.copy(loudnessNormalize = checked) }
            }
        }
    }
}

@Composable
private fun SpeedAndQueueEditor(
    prefs: PlayerPreferences,
    onUpdate: ((PlayerPreferences) -> PlayerPreferences) -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.EmeraldGlow) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Speed, Timer & Queue", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Playback Speed", color = LivelyPalette.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PlaybackSpeedOption.entries.forEach { sp ->
                    val selected = prefs.playbackSpeed == sp.speed
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) LivelyPalette.EmeraldGlow.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f))
                            .springBounceClick { onUpdate { it.copy(playbackSpeed = sp.speed) } }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(sp.label, color = if (selected) LivelyPalette.EmeraldGlow else LivelyPalette.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            PersonalizationToggleRow("Sleep timer 30s fade-out", prefs.sleepFadeOut) { checked ->
                onUpdate { it.copy(sleepFadeOut = checked) }
            }
            PersonalizationToggleRow("Don't repeat songs this session", prefs.noRepeatSession) { checked ->
                onUpdate { it.copy(noRepeatSession = checked) }
            }
            PersonalizationToggleRow("Show queue history", prefs.showQueueHistory) { checked ->
                onUpdate { it.copy(showQueueHistory = checked) }
            }
            PersonalizationToggleRow("AutoPlay similar tracks", prefs.autoPlaySimilar) { checked ->
                onUpdate { it.copy(autoPlaySimilar = checked) }
            }
            PersonalizationToggleRow("Swipe right to Play Next", prefs.swipeToPlayNext) { checked ->
                onUpdate { it.copy(swipeToPlayNext = checked) }
            }
        }
    }
}

@Composable
private fun BackupRestoreEditor(
    statusMessage: String?,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.CyanPrism) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Local Backup & Restore", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "Export or import playlists, liked songs, Replay stats, and settings as a local JSON file — no cloud login needed.",
                color = LivelyPalette.TextSecondary,
                fontSize = 12.sp,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LivelyGlassSurfaceButton(
                    onClick = onExport,
                    containerColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.22f),
                    borderColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        "Export JSON",
                        color = LivelyPalette.EmeraldGlow,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
                LivelyGlassSurfaceButton(
                    onClick = onImport,
                    containerColor = LivelyPalette.CyanPrism.copy(alpha = 0.20f),
                    borderColor = LivelyPalette.CyanPrism.copy(alpha = 0.55f),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        "Import JSON",
                        color = LivelyPalette.CyanPrism,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
            if (!statusMessage.isNullOrBlank()) {
                Text(statusMessage, color = LivelyPalette.EmeraldGlow, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun AudioSourcesOrderEditor(
    config: SourcesConfig,
    testResults: Map<AudioSourceId, SourceTestResult>,
    onUpdate: ((SourcesConfig) -> SourcesConfig) -> Unit,
    onTest: (AudioSourceId) -> Unit,
) {
    val ordered = remember(config.audioOrder) {
        (config.audioOrder + AudioSourceId.entries).distinct()
    }
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.EmeraldGlow) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Sources, tried in this order", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Reorder priority or toggle any zero-login audio source on or off.", color = LivelyPalette.TextSecondary, fontSize = 12.sp)
            ordered.forEachIndexed { idx, src ->
                val enabled = src in config.enabledAudioSources
                val result = testResults[src]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = if (enabled) 0.08f else 0.03f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${idx + 1}", color = LivelyPalette.EmeraldGlow, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(src.label, color = LivelyPalette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(src.subtitle, color = LivelyPalette.TextSecondary, fontSize = 10.sp)
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { checked ->
                                onUpdate { c ->
                                    val nextSet = if (checked) c.enabledAudioSources + src else (c.enabledAudioSources - src).ifEmpty { setOf(src) }
                                    c.copy(enabledAudioSources = nextSet)
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF03140E), checkedTrackColor = LivelyPalette.EmeraldGlow),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = {
                                if (idx > 0) {
                                    onUpdate { c ->
                                        val list = (c.audioOrder + AudioSourceId.entries).distinct().toMutableList()
                                        val item = list.removeAt(idx)
                                        list.add(idx - 1, item)
                                        c.copy(audioOrder = list)
                                    }
                                }
                            },
                            enabled = idx > 0,
                            modifier = Modifier.size(30.dp),
                        ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) LivelyPalette.CyanPrism else LivelyPalette.TextMuted, modifier = Modifier.size(16.dp)) }
                        IconButton(
                            onClick = {
                                if (idx < ordered.lastIndex) {
                                    onUpdate { c ->
                                        val list = (c.audioOrder + AudioSourceId.entries).distinct().toMutableList()
                                        val item = list.removeAt(idx)
                                        list.add(idx + 1, item)
                                        c.copy(audioOrder = list)
                                    }
                                }
                            },
                            enabled = idx < ordered.lastIndex,
                            modifier = Modifier.size(30.dp),
                        ) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = if (idx < ordered.lastIndex) LivelyPalette.CyanPrism else LivelyPalette.TextMuted, modifier = Modifier.size(16.dp)) }
                        Spacer(modifier = Modifier.weight(1f))
                        if (result != null) {
                            Text(
                                result.message,
                                color = if (result.ok) LivelyPalette.EmeraldGlow else LivelyPalette.RoseAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        LivelyGlassSurfaceButton(onClick = { onTest(src) }) {
                            Text("Test", color = LivelyPalette.EmeraldGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsSourcesEditor(
    config: SourcesConfig,
    onUpdate: ((SourcesConfig) -> SourcesConfig) -> Unit,
) {
    val ordered = remember(config.lyricsOrder) {
        (config.lyricsOrder + LyricsSourceId.entries).distinct()
    }
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.VioletAura) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Lyrics Sources", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("Tried in order until matching lyrics are found. Turn all off to disable fetching.", color = LivelyPalette.TextSecondary, fontSize = 12.sp)
            ordered.forEachIndexed { idx, src ->
                val enabled = src in config.enabledLyricsSources
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = if (enabled) 0.08f else 0.03f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${idx + 1}", color = LivelyPalette.VioletAura, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(src.label, color = LivelyPalette.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(src.subtitle, color = LivelyPalette.TextSecondary, fontSize = 10.sp)
                    }
                    if (idx > 0) {
                        IconButton(
                            onClick = {
                                onUpdate { c ->
                                    val list = (c.lyricsOrder + LyricsSourceId.entries).distinct().toMutableList()
                                    val item = list.removeAt(idx)
                                    list.add(idx - 1, item)
                                    c.copy(lyricsOrder = list)
                                }
                            },
                            modifier = Modifier.size(30.dp),
                        ) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = LivelyPalette.CyanPrism, modifier = Modifier.size(16.dp)) }
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { checked ->
                            onUpdate { c ->
                                c.copy(enabledLyricsSources = if (checked) c.enabledLyricsSources + src else c.enabledLyricsSources - src)
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF03140E), checkedTrackColor = LivelyPalette.EmeraldGlow),
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchingAndServerEditor(
    config: SourcesConfig,
    testResult: SourceTestResult?,
    onUpdate: ((SourcesConfig) -> SourcesConfig) -> Unit,
    onTestServer: () -> Unit,
) {
    var serverUrlDraft by remember(config.customServerUrl) { mutableStateOf(config.customServerUrl) }
    var serverLabelDraft by remember(config.customServerLabel) { mutableStateOf(config.customServerLabel) }

    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.CyanPrism) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Source Matching Tolerance", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "Current: ±${config.matchToleranceSec} seconds. Larger accepts more matches; smaller is stricter.",
                color = LivelyPalette.TextSecondary,
                fontSize = 12.sp,
            )
            Slider(
                value = config.matchToleranceSec.toFloat(),
                onValueChange = { v -> onUpdate { it.copy(matchToleranceSec = v.toInt().coerceIn(2, 25)) } },
                valueRange = 2f..25f,
                colors = SliderDefaults.colors(thumbColor = LivelyPalette.EmeraldGlow, activeTrackColor = LivelyPalette.EmeraldGlow),
            )
            Text("Shared Music Server (HTTP / WebDAV)", color = LivelyPalette.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
                "Point to an open LAN or public WebDAV / HTTP audio directory (no login required). Enable \"Shared Music Server\" in Audio Sources Order.",
                color = LivelyPalette.TextSecondary,
                fontSize = 11.sp,
            )
            OutlinedTextField(
                value = serverLabelDraft,
                onValueChange = { serverLabelDraft = it },
                label = { Text("Server label") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = LivelyPalette.TextPrimary, unfocusedTextColor = LivelyPalette.TextPrimary, focusedBorderColor = LivelyPalette.EmeraldGlow),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = serverUrlDraft,
                onValueChange = { serverUrlDraft = it },
                label = { Text("Folder URL (e.g. http://192.168.1.10:8080/music)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = LivelyPalette.TextPrimary, unfocusedTextColor = LivelyPalette.TextPrimary, focusedBorderColor = LivelyPalette.EmeraldGlow),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                LivelyGlassSurfaceButton(
                    onClick = {
                        onUpdate {
                            it.copy(
                                customServerUrl = serverUrlDraft.trim(),
                                customServerLabel = serverLabelDraft.trim().ifBlank { "Shared Music Server" },
                                enabledAudioSources = if (serverUrlDraft.isNotBlank()) it.enabledAudioSources + AudioSourceId.CUSTOM_SERVER else it.enabledAudioSources,
                            )
                        }
                    },
                    containerColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.22f),
                    borderColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.55f),
                ) {
                    Text("Save", color = LivelyPalette.EmeraldGlow, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
                }
                LivelyGlassSurfaceButton(onClick = onTestServer) {
                    Text("Test Folder", color = LivelyPalette.CyanPrism, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                }
                if (testResult != null) {
                    Text(testResult.message, color = if (testResult.ok) LivelyPalette.EmeraldGlow else LivelyPalette.RoseAccent, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun AppUpdatesEditor(
    autoCheckEnabled: Boolean,
    updateState: UpdateCheckState,
    onToggleAutoCheck: (Boolean) -> Unit,
    onCheckNow: () -> Unit,
    onInstall: (UpdateInfo) -> Unit,
) {
    LivelyGlassBox(shape = RoundedCornerShape(26.dp), accentTint = LivelyPalette.EmeraldGlow) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("App Updates", color = LivelyPalette.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "Installed version: v${BuildConfig.VERSION_NAME}. Checks public releases directly with no login required.",
                color = LivelyPalette.TextSecondary,
                fontSize = 12.sp,
            )
            PersonalizationToggleRow("Auto-check for updates on launch", autoCheckEnabled, onToggleAutoCheck)
            LivelyGlassSurfaceButton(
                onClick = onCheckNow,
                containerColor = LivelyPalette.CyanPrism.copy(alpha = 0.20f),
                borderColor = LivelyPalette.CyanPrism.copy(alpha = 0.55f),
            ) {
                Text(
                    if (updateState.isChecking) "Checking…" else "Check for Updates Now",
                    color = LivelyPalette.CyanPrism,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
            if (!updateState.message.isNullOrBlank()) {
                Text(
                    updateState.message,
                    color = if (updateState.updateAvailable) LivelyPalette.EmeraldGlow else LivelyPalette.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (!updateState.error.isNullOrBlank()) {
                Text(updateState.error, color = LivelyPalette.RoseAccent, fontSize = 12.sp)
            }
            if (updateState.isDownloading) {
                LinearProgressIndicator(
                    progress = { updateState.downloadProgress },
                    color = LivelyPalette.EmeraldGlow,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                )
            }
            val latest = updateState.latest
            if (updateState.updateAvailable && latest != null && !updateState.isDownloading) {
                if (latest.releaseNotes.isNotBlank()) {
                    Text(
                        latest.releaseNotes.take(400),
                        color = LivelyPalette.TextSecondary,
                        fontSize = 11.sp,
                    )
                }
                LivelyGlassSurfaceButton(
                    onClick = { onInstall(latest) },
                    containerColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.24f),
                    borderColor = LivelyPalette.EmeraldGlow.copy(alpha = 0.55f),
                ) {
                    Text(
                        if (updateState.downloadedPath != null) "Install v${latest.version}" else "Download & Install v${latest.version}",
                        color = LivelyPalette.EmeraldGlow,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutAppCard() {
    LivelyGlassBox(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        accentTint = LivelyPalette.VioletAura,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.lively_logo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(22.dp)),
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(id = R.string.app_created_by),
                color = LivelyPalette.EmeraldGlow,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Version ${BuildConfig.VERSION_NAME}",
                color = LivelyPalette.TextSecondary,
                fontSize = 12.sp,
            )
        }
    }
}
