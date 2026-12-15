/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ryzen.livelymusic.data.model.GlassIntensity
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource

object LivelyPalette {
    val ObsidianBg = Color(0xFF060913)
    val MidnightCard = Color(0xFF0E1526)
    val EmeraldGlow = Color(0xFF10F5A8)
    val CyanPrism = Color(0xFF38BDF8)
    val VioletAura = Color(0xFF8B5CF6)
    val RoseAccent = Color(0xFFF472B6)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFB3C0D9)
    val TextMuted = Color(0xFF7B8AA8)
    val BorderLight = Color(0x47FFFFFF)
    val BorderSoft = Color(0x1FFFFFFF)
}

val LocalBackdropHazeState = staticCompositionLocalOf<HazeState?> { null }
val LocalContentHazeState = staticCompositionLocalOf<HazeState?> { null }
val LocalGlassIntensity = staticCompositionLocalOf { GlassIntensity.BALANCED }

private val LivelyColorScheme = darkColorScheme(
    primary = LivelyPalette.EmeraldGlow,
    onPrimary = Color(0xFF03140E),
    secondary = LivelyPalette.CyanPrism,
    onSecondary = Color(0xFF04131D),
    tertiary = LivelyPalette.VioletAura,
    onTertiary = Color.White,
    background = LivelyPalette.ObsidianBg,
    onBackground = LivelyPalette.TextPrimary,
    surface = LivelyPalette.MidnightCard,
    onSurface = LivelyPalette.TextPrimary,
    surfaceVariant = Color(0xFF151F36),
    onSurfaceVariant = LivelyPalette.TextSecondary,
    outline = LivelyPalette.BorderLight,
)

@Composable
fun LivelyMusicTheme(
    backdropHazeState: HazeState,
    contentHazeState: HazeState,
    glassIntensity: GlassIntensity,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalBackdropHazeState provides backdropHazeState,
        LocalContentHazeState provides contentHazeState,
        LocalGlassIntensity provides glassIntensity,
    ) {
        MaterialTheme(
            colorScheme = LivelyColorScheme,
            content = content,
        )
    }
}

@Composable
fun LivelyAmbientBackdrop(
    artworkUrl: String?,
    dynamicGlowEnabled: Boolean,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val primaryBloom by animateColorAsState(
        targetValue = if (dynamicGlowEnabled && !artworkUrl.isNullOrBlank()) {
            LivelyPalette.CyanPrism.copy(alpha = 0.24f)
        } else {
            LivelyPalette.EmeraldGlow.copy(alpha = 0.22f)
        },
        animationSpec = tween(700),
        label = "primaryBloom",
    )
    val secondaryBloom by animateColorAsState(
        targetValue = if (dynamicGlowEnabled && !artworkUrl.isNullOrBlank()) {
            LivelyPalette.VioletAura.copy(alpha = 0.28f)
        } else {
            LivelyPalette.VioletAura.copy(alpha = 0.20f)
        },
        animationSpec = tween(700),
        label = "secondaryBloom",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LivelyPalette.ObsidianBg)
            .hazeSource(state = hazeState),
    ) {
        if (dynamicGlowEnabled && !artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.30f,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                LivelyPalette.ObsidianBg.copy(alpha = 0.52f),
                                LivelyPalette.ObsidianBg.copy(alpha = 0.72f),
                                LivelyPalette.ObsidianBg.copy(alpha = 0.90f),
                            ),
                        ),
                    ),
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryBloom, Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.14f),
                    radius = w * 0.85f,
                ),
                center = Offset(w * 0.18f, h * 0.14f),
                radius = w * 0.85f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(LivelyPalette.CyanPrism.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * 0.86f, h * 0.36f),
                    radius = w * 0.72f,
                ),
                center = Offset(w * 0.86f, h * 0.36f),
                radius = w * 0.72f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondaryBloom, Color.Transparent),
                    center = Offset(w * 0.50f, h * 0.86f),
                    radius = w * 0.90f,
                ),
                center = Offset(w * 0.50f, h * 0.86f),
                radius = w * 0.90f,
            )
        }
    }
}

@Composable
fun LivelyGlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    useContentLayerBlur: Boolean = false,
    tintColor: Color = LivelyPalette.MidnightCard,
    accentTint: Color? = null,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val intensity = LocalGlassIntensity.current
    val targetHaze = if (useContentLayerBlur) {
        LocalContentHazeState.current ?: LocalBackdropHazeState.current
    } else {
        LocalBackdropHazeState.current
    }

    val effectiveAlpha = if (useContentLayerBlur) {
        (intensity.tintAlpha + 0.18f).coerceAtMost(0.76f)
    } else {
        intensity.tintAlpha
    }

    val blurStyle = remember(intensity.blurRadiusDp, effectiveAlpha, tintColor, accentTint) {
        HazeBlurStyle {
            blurRadius(intensity.blurRadiusDp.dp)
            noiseFactor(0.04f)
            colorEffects(
                buildList {
                    add(HazeColorEffect.tint(tintColor.copy(alpha = effectiveAlpha)))
                    if (accentTint != null) {
                        add(HazeColorEffect.tint(accentTint.copy(alpha = 0.12f)))
                    }
                },
            )
        }
    }

    val clipped = modifier.clip(shape)
    val blurred = if (targetHaze != null) {
        clipped.hazeBlur(
            input = HazeInput.Sources(targetHaze),
            style = blurStyle,
        )
    } else {
        clipped.background(tintColor.copy(alpha = 0.72f))
    }

    val sheenBorder = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.32f),
            LivelyPalette.CyanPrism.copy(alpha = 0.18f),
            Color.White.copy(alpha = 0.08f),
        ),
    )

    Box(
        modifier = blurred.border(BorderStroke(borderWidth, sheenBorder), shape),
        content = content,
    )
}

@Composable
fun LivelyGlassSurfaceButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(999.dp),
    containerColor: Color = LivelyPalette.MidnightCard.copy(alpha = 0.56f),
    borderColor: Color = LivelyPalette.BorderLight,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        content = content,
    )
}
