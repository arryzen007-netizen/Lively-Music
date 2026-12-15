/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.ryzen.livelymusic.data.model.AudioQualityPref
import com.ryzen.livelymusic.data.model.GlassIntensity
import com.ryzen.livelymusic.ui.components.LivelyGlassTopBar
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyPalette

@Composable
fun SettingsScreen(
    glassIntensity: GlassIntensity,
    dynamicArtworkGlow: Boolean,
    audioQuality: AudioQualityPref,
    bottomOverlayPadding: Dp,
    onSelectGlassIntensity: (GlassIntensity) -> Unit,
    onToggleDynamicGlow: (Boolean) -> Unit,
    onSelectAudioQuality: (AudioQualityPref) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LivelyGlassTopBar(subtitle = "Appearance, audio quality & ownership")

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
            item {
                LivelyGlassBox(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    accentTint = LivelyPalette.EmeraldGlow,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = LivelyPalette.EmeraldGlow,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Full-UI Glassmorphism",
                                color = LivelyPalette.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Select frosted blur depth used across all screens, cards, navigation bars, and player surfaces.",
                            color = LivelyPalette.TextSecondary,
                            fontSize = 12.sp,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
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
                                        .clickable { onSelectGlassIntensity(level) }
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
                            Icon(
                                Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = LivelyPalette.CyanPrism,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dynamic Cover Art Aura",
                                    color = LivelyPalette.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Blend playing song artwork under the entire frosted UI",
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

            item {
                LivelyGlassBox(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    accentTint = LivelyPalette.CyanPrism,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.HighQuality,
                                contentDescription = null,
                                tint = LivelyPalette.CyanPrism,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Audio Streaming Quality",
                                color = LivelyPalette.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        AudioQualityPref.entries.forEach { pref ->
                            val selected = pref == audioQuality
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) LivelyPalette.CyanPrism.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f),
                                    )
                                    .clickable { onSelectAudioQuality(pref) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = pref.label,
                                    color = if (selected) LivelyPalette.CyanPrism else LivelyPalette.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selected) {
                                    Text(
                                        text = "Active",
                                        color = LivelyPalette.CyanPrism,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                LivelyGlassBox(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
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
                                .clip(RoundedCornerShape(20.dp)),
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
