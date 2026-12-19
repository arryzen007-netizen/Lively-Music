/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * App created by ryzen.
 */
package com.ryzen.livelymusic.desktop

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
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ryzen.livelymusic.data.model.AppThemePreset
import com.ryzen.livelymusic.data.model.GlassIntensity
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jetbrains.skia.Image as SkiaImage

@Immutable
data class DesktopColors(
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
)

val LocalDesktopColors = staticCompositionLocalOf {
    DesktopColors(
        obsidianBg = Color(0xFF060913),
        midnightCard = Color(0xFF0E1526),
        emeraldGlow = Color(0xFF10F5A8),
        cyanPrism = Color(0xFF38BDF8),
        violetAura = Color(0xFF8B5CF6),
    )
}
val LocalDesktopBgHaze = staticCompositionLocalOf<HazeState?> { null }
val LocalDesktopContentHaze = staticCompositionLocalOf<HazeState?> { null }
val LocalDesktopIntensity = staticCompositionLocalOf { GlassIntensity.BALANCED }

object DesktopImageCache {
    private val map = object : LinkedHashMap<String, ImageBitmap>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean = size > 120
    }

    @Synchronized
    fun get(url: String): ImageBitmap? = map[url]

    @Synchronized
    fun put(url: String, bmp: ImageBitmap) {
        map[url] = bmp
    }
}

@Composable
fun DesktopTheme(
    bgHaze: HazeState,
    contentHaze: HazeState,
    intensity: GlassIntensity,
    preset: AppThemePreset,
    content: @Composable () -> Unit,
) {
    val bg by animateColorAsState(Color(preset.backgroundHex), tween(500))
    val card by animateColorAsState(Color(preset.cardHex), tween(500))
    val primary by animateColorAsState(Color(preset.primaryHex), tween(500))
    val secondary by animateColorAsState(Color(preset.secondaryHex), tween(500))
    val tertiary by animateColorAsState(Color(preset.tertiaryHex), tween(500))

    val colors = DesktopColors(bg, card, primary, secondary, tertiary)
    CompositionLocalProvider(
        LocalDesktopColors provides colors,
        LocalDesktopBgHaze provides bgHaze,
        LocalDesktopContentHaze provides contentHaze,
        LocalDesktopIntensity provides intensity,
    ) {
        MaterialTheme(
            colorScheme = darkColorScheme(
                primary = primary,
                secondary = secondary,
                tertiary = tertiary,
                background = bg,
                surface = card,
            ),
            content = content,
        )
    }
}

@Composable
fun DesktopAmbientBackdrop(
    httpClient: OkHttpClient,
    artworkUrl: String?,
    dynamicGlow: Boolean,
    hazeState: HazeState,
    driftingGradient: Boolean = true,
) {
    val colors = LocalDesktopColors.current
    val infiniteTransition = rememberInfiniteTransition()
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
    )
    val drift = if (driftingGradient) driftPhase else 0f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.obsidianBg)
            .hazeSource(state = hazeState),
    ) {
        if (dynamicGlow && !artworkUrl.isNullOrBlank()) {
            val artBmp = rememberAsyncArtwork(httpClient, artworkUrl)
            if (artBmp != null) {
                Image(
                    bitmap = artBmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.28f,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colors.obsidianBg.copy(alpha = 0.50f),
                                colors.obsidianBg.copy(alpha = 0.72f),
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
                    listOf(colors.emeraldGlow.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(w * (0.16f + 0.14f * drift), h * (0.18f + 0.08f * drift)),
                    radius = w * 0.55f,
                ),
                center = Offset(w * (0.16f + 0.14f * drift), h * (0.18f + 0.08f * drift)),
                radius = w * 0.55f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(colors.cyanPrism.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(w * (0.84f - 0.16f * drift), h * (0.34f + 0.12f * drift)),
                    radius = w * 0.52f,
                ),
                center = Offset(w * (0.84f - 0.16f * drift), h * (0.34f + 0.12f * drift)),
                radius = w * 0.52f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(colors.violetAura.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(w * (0.52f - 0.12f * drift), h * (0.86f - 0.10f * drift)),
                    radius = w * 0.62f,
                ),
                center = Offset(w * (0.52f - 0.12f * drift), h * (0.86f - 0.10f * drift)),
                radius = w * 0.62f,
            )
        }
    }
}

@Composable
fun DesktopGlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    useContentBlur: Boolean = false,
    accentTint: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = LocalDesktopColors.current
    val intensity = LocalDesktopIntensity.current
    val targetHaze = if (useContentBlur) {
        LocalDesktopContentHaze.current ?: LocalDesktopBgHaze.current
    } else {
        LocalDesktopBgHaze.current
    }

    val effectiveAlpha = if (useContentBlur) (intensity.tintAlpha + 0.16f).coerceAtMost(0.74f) else intensity.tintAlpha
    val blurStyle = remember(intensity.blurRadiusDp, effectiveAlpha, colors.midnightCard, accentTint) {
        HazeBlurStyle {
            blurRadius(intensity.blurRadiusDp.dp)
            noiseFactor(0.03f)
            colorEffects(
                buildList {
                    add(HazeColorEffect.tint(colors.midnightCard.copy(alpha = effectiveAlpha)))
                    if (accentTint != null) add(HazeColorEffect.tint(accentTint.copy(alpha = 0.12f)))
                },
            )
        }
    }

    val clipped = modifier.clip(shape)
    val blurred = if (targetHaze != null) {
        clipped.hazeBlur(input = HazeInput.Sources(targetHaze), style = blurStyle)
    } else {
        clipped.background(colors.midnightCard.copy(alpha = 0.72f))
    }

    val innerGlassSheen = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.02f), Color.White.copy(alpha = 0.05f)),
    )
    val specularBorder = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.44f), (accentTint ?: colors.cyanPrism).copy(alpha = 0.22f), Color.White.copy(alpha = 0.10f)),
    )

    Box(
        modifier = blurred.background(innerGlassSheen, shape).border(BorderStroke(1.dp, specularBorder), shape),
        content = content,
    )
}

@Composable
fun DesktopGlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    borderColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val colors = LocalDesktopColors.current
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor ?: colors.midnightCard.copy(alpha = 0.60f),
        border = BorderStroke(1.dp, borderColor ?: colors.borderLight),
        content = content,
    )
}

fun Modifier.desktopBounceClick(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    )
    this
        .scale(scale)
        .clickable(enabled = enabled, interactionSource = interactionSource, indication = null, onClick = onClick)
}

@Composable
fun rememberAsyncArtwork(httpClient: OkHttpClient, url: String): ImageBitmap? {
    val bmp by produceState<ImageBitmap?>(initialValue = DesktopImageCache.get(url), url) {
        if (url.isBlank()) {
            value = null
            return@produceState
        }
        DesktopImageCache.get(url)?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
                httpClient.newCall(req).execute().use { resp ->
                    val bytes = resp.body?.bytes() ?: return@runCatching null
                    SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap().also {
                        DesktopImageCache.put(url, it)
                    }
                }
            }.getOrNull()
        }
    }
    return bmp
}

@Composable
fun DesktopArtworkThumb(
    httpClient: OkHttpClient,
    artworkUrl: String,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(14.dp),
) {
    val colors = LocalDesktopColors.current
    val bmp = rememberAsyncArtwork(httpClient, artworkUrl)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(colors.midnightCard, Color(0xFF1A2742)))),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(bitmap = bmp, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = colors.cyanPrism.copy(alpha = 0.6f), modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
fun DesktopSpectrumBars(
    isPlaying: Boolean,
    color: Color,
    barCount: Int = 4,
    maxHeight: Dp = 16.dp,
) {
    val transition = rememberInfiniteTransition()
    val bars = List(barCount) { i ->
        val anim by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(340 + i * 110, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        )
        if (isPlaying) anim else 0.28f
    }
    Row(modifier = Modifier.height(maxHeight), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        bars.forEach { frac ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(maxHeight * frac)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color),
            )
        }
    }
}
