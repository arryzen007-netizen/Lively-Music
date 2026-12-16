/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.ryzen.livelymusic.data.model.CacheSizeOption
import com.ryzen.livelymusic.data.model.CrossfadeOption
import com.ryzen.livelymusic.data.model.EqualizerConfig
import com.ryzen.livelymusic.data.model.GlassIntensity
import com.ryzen.livelymusic.data.model.formatBytes
import com.ryzen.livelymusic.ui.components.LivelyGlassTopBar
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyGlassSurfaceButton
import com.ryzen.livelymusic.ui.theme.LivelyPalette
import com.ryzen.livelymusic.ui.theme.appleBounceClick

@Composable
fun SettingsScreen(
    themePreset: AppThemePreset,
    glassIntensity: GlassIntensity,
    dynamicArtworkGlow: Boolean,
    audioQuality: AudioQualityPref,
    crossfadeSeconds: Int,
    cacheSizeMb: Int,
    cacheUsedBytes: Long,
    eqConfig: EqualizerConfig,
    bottomOverlayPadding: Dp,
    onSelectThemePreset: (AppThemePreset) -> Unit,
    onSelectGlassIntensity: (GlassIntensity) -> Unit,
    onToggleDynamicGlow: (Boolean) -> Unit,
    onSelectAudioQuality: (AudioQualityPref) -> Unit,
    onSelectCrossfadeSeconds: (Int) -> Unit,
    onOpenEqualizer: () -> Unit,
    onSelectCacheLimitMb: (Int) -> Unit,
    onClearCache: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LivelyGlassTopBar(subtitle = "Apple Liquid Glass • Themes, Sound, Cache & Ownership")

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 8.dp,
                bottom = bottomOverlayPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Multiple Apple Liquid Glass Themes
            item {
                LivelyGlassBox(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    accentTint = LivelyPalette.EmeraldGlow,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.ColorLens, contentDescription = null, tint = LivelyPalette.EmeraldGlow)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Liquid Glass Themes",
                                color = LivelyPalette.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Switch color palette and frosted refraction across the entire UI.",
                            color = LivelyPalette.TextSecondary,
                            fontSize = 12.sp,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(AppThemePreset.entries) { preset ->
                                val selected = preset == themePreset
                                Box(
                                    modifier = Modifier
                                        .width(126.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            Color(preset.cardHex).copy(alpha = if (selected) 0.92f else 0.65f),
                                        )
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) Color(preset.primaryHex) else Color.White.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(18.dp),
                                        )
                                        .appleBounceClick { onSelectThemePreset(preset) }
                                        .padding(12.dp),
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.linearGradient(
                                                            colors = listOf(
                                                                Color(preset.primaryHex),
                                                                Color(preset.secondaryHex),
                                                                Color(preset.tertiaryHex),
                                                            ),
                                                        ),
                                                    ),
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = Color(preset.primaryHex),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = preset.label,
                                            color = LivelyPalette.TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Apple Liquid Glass Frost Depth & Dynamic Aura
            item {
                LivelyGlassBox(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    accentTint = LivelyPalette.CyanPrism,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LivelyPalette.CyanPrism)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "iOS Liquid Glass Depth",
                                color = LivelyPalette.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            GlassIntensity.entries.forEach { level ->
                                val selected = level == glassIntensity
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) LivelyPalette.EmeraldGlow.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
                                        )
                                        .appleBounceClick { onSelectGlassIntensity(level) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = level.label,
                                        color = if (selected) LivelyPalette.EmeraldGlow else LivelyPalette.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = LivelyPalette.CyanPrism)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dynamic Cover Art Aura",
                                    color = LivelyPalette.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Refract active album colors through every glass card",
                                    color = LivelyPalette.TextSecondary,
                                    fontSize = 11.sp,
                                )
                            }
                            Switch(
                                checked = dynamicArtworkGlow,
                                onCheckedChange = onToggleDynamicGlow,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF03140E),
                                    checkedTrackColor = LivelyPalette.EmeraldGlow,
                                ),
                            )
                        }
                    }
                }
            }

            // 3. Consistent Audio Quality + Crossfade + Equalizer
            item {
                LivelyGlassBox(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    accentTint = LivelyPalette.VioletAura,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = LivelyPalette.CyanPrism)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Consistent Audio Quality Lock",
                                color = LivelyPalette.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Disables adaptive bitrate downgrades so streams stay locked to your selected tier.",
                            color = LivelyPalette.TextSecondary,
                            fontSize = 11.sp,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AudioQualityPref.entries.forEach { pref ->
                            val selected = pref == audioQuality
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) LivelyPalette.CyanPrism.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f),
                                    )
                                    .appleBounceClick { onSelectAudioQuality(pref) }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = pref.label,
                                    color = if (selected) LivelyPalette.CyanPrism else LivelyPalette.TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selected) {
                                    Text(
                                        text = "LOCKED",
                                        color = LivelyPalette.CyanPrism,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = LivelyPalette.EmeraldGlow)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Crossfade Transitions",
                                color = LivelyPalette.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CrossfadeOption.entries.forEach { opt ->
                                val selected = opt.seconds == crossfadeSeconds
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) LivelyPalette.EmeraldGlow.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
                                        )
                                        .appleBounceClick { onSelectCrossfadeSeconds(opt.seconds) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = opt.label,
                                        color = if (selected) LivelyPalette.EmeraldGlow else LivelyPalette.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(LivelyPalette.VioletAura.copy(alpha = 0.16f))
                                .appleBounceClick(onClick = onOpenEqualizer)
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = LivelyPalette.EmeraldGlow)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Studio Equalizer & Bass Boost",
                                    color = LivelyPalette.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (eqConfig.enabled) "Active • Preset: ${eqConfig.presetName}" else "Off • Tap to tune bands & bass",
                                    color = LivelyPalette.TextSecondary,
                                    fontSize = 11.sp,
                                )
                            }
                            Text(
                                text = "Open",
                                color = LivelyPalette.EmeraldGlow,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // 4. Music Caching Controls
            item {
                LivelyGlassBox(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    accentTint = LivelyPalette.CyanPrism,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Cached, contentDescription = null, tint = LivelyPalette.CyanPrism)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Music Stream Cache",
                                    color = LivelyPalette.TextPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Used: ${formatBytes(cacheUsedBytes)} / ${cacheSizeMb} MB limit",
                                    color = LivelyPalette.TextSecondary,
                                    fontSize = 12.sp,
                                )
                            }
                            LivelyGlassSurfaceButton(onClick = onClearCache) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteSweep,
                                        contentDescription = null,
                                        tint = LivelyPalette.RoseAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear", color = LivelyPalette.RoseAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CacheSizeOption.entries.forEach { opt ->
                                val selected = opt.sizeMb == cacheSizeMb
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) LivelyPalette.CyanPrism.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f),
                                        )
                                        .appleBounceClick { onSelectCacheLimitMb(opt.sizeMb) }
                                        .padding(vertical = 9.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = opt.label,
                                        color = if (selected) LivelyPalette.CyanPrism else LivelyPalette.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Exclusive Ownership Card
            item {
                LivelyGlassBox(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    accentTint = LivelyPalette.VioletAura,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.lively_logo),
                            contentDescription = stringResource(id = R.string.app_name),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(22.dp)),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(id = R.string.app_name),
                            color = LivelyPalette.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} • com.ryzen.livelymusic",
                            color = LivelyPalette.TextSecondary,
                            fontSize = 12.sp,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(LivelyPalette.EmeraldGlow.copy(alpha = 0.16f))
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = LivelyPalette.EmeraldGlow,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Created & Owned by ${stringResource(id = R.string.author_name)}",
                                color = LivelyPalette.EmeraldGlow,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(id = R.string.copyright_notice),
                            color = LivelyPalette.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}
