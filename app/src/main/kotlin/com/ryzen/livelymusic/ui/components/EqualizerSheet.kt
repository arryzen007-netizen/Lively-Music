/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ryzen.livelymusic.playback.AudioEffectsManager
import com.ryzen.livelymusic.playback.EqualizerUiState
import com.ryzen.livelymusic.ui.theme.LivelyGlassBox
import com.ryzen.livelymusic.ui.theme.LivelyPalette
import com.ryzen.livelymusic.ui.theme.springBounceClick

@Composable
fun EqualizerSheetDialog(
    state: EqualizerUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onChangeBandDb: (Int, Float) -> Unit,
    onChangeBassBoost: (Int) -> Unit,
    onChangeVirtualizer: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val cfg = state.config

    Dialog(onDismissRequest = onDismiss) {
        LivelyGlassBox(
            shape = RoundedCornerShape(30.dp),
            useContentLayerBlur = true,
            accentTint = LivelyPalette.EmeraldGlow,
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = LivelyPalette.EmeraldGlow,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Studio Equalizer",
                            color = LivelyPalette.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (state.isHardwareAttached) {
                                "Active on audio output • ${cfg.presetName}"
                            } else {
                                "Ready • Attaches when audio plays"
                            },
                            color = LivelyPalette.TextSecondary,
                            fontSize = 11.sp,
                        )
                    }
                    Switch(
                        checked = cfg.enabled,
                        onCheckedChange = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleEnabled(it)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF03140E),
                            checkedTrackColor = LivelyPalette.EmeraldGlow,
                        ),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(AudioEffectsManager.BUILT_IN_PRESETS.keys.toList()) { preset ->
                        val active = cfg.enabled && cfg.presetName == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (active) LivelyPalette.EmeraldGlow else Color.White.copy(alpha = 0.09f),
                                )
                                .springBounceClick { onSelectPreset(preset) }
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = preset,
                                color = if (active) Color(0xFF03140E) else LivelyPalette.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Interactive EQ Bands
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.bands.forEach { band ->
                        val db = cfg.bandLevelsDb.getOrElse(band.index) { 0f }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = band.label,
                                color = LivelyPalette.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.width(52.dp),
                            )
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
                            Text(
                                text = "%+.1f dB".format(db),
                                color = if (cfg.enabled) LivelyPalette.EmeraldGlow else LivelyPalette.TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(56.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Bass Boost + Spatializer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bass Boost (${cfg.bassBoostStrength / 10}%)",
                            color = LivelyPalette.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Slider(
                            value = cfg.bassBoostStrength.toFloat(),
                            onValueChange = { onChangeBassBoost(it.toInt()) },
                            valueRange = 0f..1000f,
                            colors = SliderDefaults.colors(
                                thumbColor = LivelyPalette.CyanPrism,
                                activeTrackColor = LivelyPalette.CyanPrism,
                                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                            ),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Spatial Audio (${cfg.virtualizerStrength / 10}%)",
                            color = LivelyPalette.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Slider(
                            value = cfg.virtualizerStrength.toFloat(),
                            onValueChange = { onChangeVirtualizer(it.toInt()) },
                            valueRange = 0f..1000f,
                            colors = SliderDefaults.colors(
                                thumbColor = LivelyPalette.VioletAura,
                                activeTrackColor = LivelyPalette.VioletAura,
                                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
                            ),
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Done", color = LivelyPalette.EmeraldGlow, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
