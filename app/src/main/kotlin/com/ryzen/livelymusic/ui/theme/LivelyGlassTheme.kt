/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ryzen.livelymusic.data.model.AppThemePreset
import com.ryzen.livelymusic.data.model.GlassIntensity
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource

@Immutable
data class ResolvedThemeColors(
    val obsidianBg: Color,
    val midnightCard: Color,
    val emeraldGlow: Color,
    val cyanPrism: Color,
    val violetAura: Color,
    val roseAccent: Color = Color(0xFFFF375F),
    val textPrimary: Color = Color(0xFFF8FAFC),
    val textSecondary: Color = Color(0xFFB8C4DA),
    val textMuted: Color = Color(0xFF7D8CA8),
    val borderLight: Color = Color(0x52FFFFFF),
    val borderSoft: Color = Color(0x24FFFFFF),
)

val LocalBackdropHazeState = staticCompositionLocalOf<HazeState?> { null }
val LocalContentHazeState = staticCompositionLocalOf<HazeState?> { null }
val LocalGlassIntensity = staticCompositionLocalOf { GlassIntensity.BALANCED }
val LocalThemePreset = staticCompositionLocalOf { AppThemePreset.LIQUID_EMERALD }
val LocalResolvedTheme = staticCompositionLocalOf {
    ResolvedThemeColors(
        obsidianBg = Color(0xFF060913),
        midnightCard = Color(0xFF0E1526),
        emeraldGlow = Color(0xFF10F5A8),
        cyanPrism = Color(0xFF38BDF8),
        violetAura = Color(0xFF8B5CF6),
    )
}

object LivelyPalette {
    val ObsidianBg: Color
        @Composable get() = LocalResolvedTheme.current.obsidianBg
    val MidnightCard: Color
        @Composable get() = LocalResolvedTheme.current.midnightCard
    val EmeraldGlow: Color
        @Composable get() = LocalResolvedTheme.current.emeraldGlow
    val CyanPrism: Color
        @Composable get() = LocalResolvedTheme.current.cyanPrism
    val VioletAura: Color
        @Composable get() = LocalResolvedTheme.current.violetAura
    val RoseAccent: Color = Color(0xFFFF375F)
    val TextPrimary: Color = Color(0xFFF8FAFC)
    val TextSecondary: Color = Color(0xFFB8C4DA)
    val TextMuted: Color = Color(0xFF7D8CA8)
    val BorderLight: Color = Color(0x52FFFFFF)
    val BorderSoft: Color = Color(0x24FFFFFF)
}

@Composable
fun LivelyMusicTheme(
    backdropHazeState: HazeState,
    contentHazeState: HazeState,
    glassIntensity: GlassIntensity,
    themePreset: AppThemePreset,
    content: @Composable () -> Unit,
) {
    val bg by animateColorAsState(Color(themePreset.backgroundHex), tween(550), label = "bg")
    val card by animateColorAsState(Color(themePreset.cardHex), tween(550), label = "card")
    val primary by animateColorAsState(Color(themePreset.primaryHex), tween(550), label = "primary")
    val secondary by animateColorAsState(Color(themePreset.secondaryHex), tween(550), label = "secondary")
    val tertiary by animateColorAsState(Color(themePreset.tertiaryHex), tween(550), label = "tertiary")

    val resolved = ResolvedThemeColors(
        obsidianBg = bg,
        midnightCard = card,
        emeraldGlow = primary,
        cyanPrism = secondary,
        violetAura = tertiary,
    )

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = Color(0xFF041010),
        secondary = secondary,
        onSecondary = Color(0xFF04101A),
        tertiary = tertiary,
        onTertiary = Color.White,
        background = bg,
        onBackground = LivelyPalette.TextPrimary,
        surface = card,
        onSurface = LivelyPalette.TextPrimary,
        surfaceVariant = card.copy(alpha = 0.85f),
        onSurfaceVariant = LivelyPalette.TextSecondary,
        outline = LivelyPalette.BorderLight,
    )

    CompositionLocalProvider(
        LocalBackdropHazeState provides backdropHazeState,
        LocalContentHazeState provides contentHazeState,
        LocalGlassIntensity provides glassIntensity,
        LocalThemePreset provides themePreset,
        LocalResolvedTheme provides resolved,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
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
    driftingGradient: Boolean = true,
) {
    val colors = LocalResolvedTheme.current
    val infiniteTransition = rememberInfiniteTransition(label = "ambientDrift")
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "driftPhase",
    )
    val drift = if (driftingGradient) driftPhase else 0f
    val primaryBloom by animateColorAsState(
        targetValue = if (dynamicGlowEnabled && !artworkUrl.isNullOrBlank()) {
            colors.cyanPrism.copy(alpha = 0.28f)
        } else {
            colors.emeraldGlow.copy(alpha = 0.24f)
        },
        animationSpec = tween(700),
        label = "primaryBloom",
    )
    val secondaryBloom by animateColorAsState(
        targetValue = if (dynamicGlowEnabled && !artworkUrl.isNullOrBlank()) {
            colors.violetAura.copy(alpha = 0.30f)
        } else {
            colors.violetAura.copy(alpha = 0.22f)
        },
        animationSpec = tween(700),
        label = "secondaryBloom",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.obsidianBg)
            .hazeSource(state = hazeState),
    ) {
        if (dynamicGlowEnabled && !artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.34f,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.obsidianBg.copy(alpha = 0.45f),
                                colors.obsidianBg.copy(alpha = 0.68f),
                                colors.obsidianBg.copy(alpha = 0.90f),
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
                    center = Offset(w * (0.16f + 0.14f * drift), h * (0.14f + 0.08f * drift)),
                    radius = w * 0.88f,
                ),
                center = Offset(w * (0.16f + 0.14f * drift), h * (0.14f + 0.08f * drift)),
                radius = w * 0.88f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.cyanPrism.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(w * (0.88f - 0.16f * drift), h * (0.38f + 0.12f * drift)),
                    radius = w * 0.74f,
                ),
                center = Offset(w * (0.88f - 0.16f * drift), h * (0.38f + 0.12f * drift)),
                radius = w * 0.74f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondaryBloom, Color.Transparent),
                    center = Offset(w * (0.50f - 0.12f * drift), h * (0.88f - 0.10f * drift)),
                    radius = w * 0.94f,
                ),
                center = Offset(w * (0.50f - 0.12f * drift), h * (0.88f - 0.10f * drift)),
                radius = w * 0.94f,
            )
        }
    }
}

/**
 * Apple iOS Liquid Glass container:
 *  - High-radius Haze backdrop blur
 *  - Subtle curved specular inner sheen (top highlight -> clear -> gentle rim)
 *  - Crisp iOS specular white top hairline fading along the edge
 */
@Composable
fun LivelyGlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    useContentLayerBlur: Boolean = false,
    tintColor: Color? = null,
    accentTint: Color? = null,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalResolvedTheme.current
    val resolvedTint = tintColor ?: colors.midnightCard
    val intensity = LocalGlassIntensity.current
    val targetHaze = if (useContentLayerBlur) {
        LocalContentHazeState.current ?: LocalBackdropHazeState.current
    } else {
        LocalBackdropHazeState.current
    }

    val effectiveAlpha = if (useContentLayerBlur) {
        (intensity.tintAlpha + 0.16f).coerceAtMost(0.74f)
    } else {
        intensity.tintAlpha
    }

    val blurStyle = remember(intensity.blurRadiusDp, effectiveAlpha, resolvedTint, accentTint) {
        HazeBlurStyle {
            blurRadius(intensity.blurRadiusDp.dp)
            noiseFactor(0.03f)
            colorEffects(
                buildList {
                    add(HazeColorEffect.tint(resolvedTint.copy(alpha = effectiveAlpha)))
                    if (accentTint != null) {
                        add(HazeColorEffect.tint(accentTint.copy(alpha = 0.13f)))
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
        clipped.background(resolvedTint.copy(alpha = 0.74f))
    }

    // Apple iOS Liquid Glass top specular edge + subtle inner surface gloss
    val innerGlassSheen = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.02f),
            Color.White.copy(alpha = 0.05f),
        ),
    )

    val specularBorder = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.46f),
            (accentTint ?: colors.cyanPrism).copy(alpha = 0.22f),
            Color.White.copy(alpha = 0.10f),
        ),
    )

    Box(
        modifier = blurred
            .background(innerGlassSheen, shape)
            .border(BorderStroke(borderWidth, specularBorder), shape),
        content = content,
    )
}

@Composable
fun LivelyGlassSurfaceButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(999.dp),
    containerColor: Color? = null,
    borderColor: Color = LivelyPalette.BorderLight,
    content: @Composable () -> Unit,
) {
    val colors = LocalResolvedTheme.current
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = modifier,
        shape = shape,
        color = containerColor ?: colors.midnightCard.copy(alpha = 0.56f),
        border = BorderStroke(1.dp, borderColor),
        content = content,
    )
}

fun Modifier.appleBounceClick(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "appleBounceScale",
    )
    this
        .scale(scale)
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        )
}

@Composable
fun LiquidEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barCount: Int = 4,
    barWidth: Dp = 3.dp,
    maxHeight: Dp = 18.dp,
    color: Color = LivelyPalette.EmeraldGlow,
) {
    val transition = rememberInfiniteTransition(label = "eqBars")
    val fractions = List(barCount) { idx ->
        val animated by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 360 + idx * 115,
                    easing = FastOutSlowInEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bar_$idx",
        )
        if (isPlaying) animated else 0.28f
    }

    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        fractions.forEach { frac ->
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(maxHeight * frac)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color),
            )
        }
    }
}
