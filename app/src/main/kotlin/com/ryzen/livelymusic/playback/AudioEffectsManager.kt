/*
 * Copyright (c) 2026 ryzen. All rights reserved.
 * Lively Music — Independent Audio Experience by ryzen.
 */
package com.ryzen.livelymusic.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import com.ryzen.livelymusic.data.model.EqualizerConfig
import com.ryzen.livelymusic.data.store.LibraryStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqualizerBandSpec(
    val index: Int,
    val centerFreqHz: Int,
    val label: String,
)

data class EqualizerUiState(
    val bands: List<EqualizerBandSpec> = listOf(
        EqualizerBandSpec(0, 60, "60 Hz"),
        EqualizerBandSpec(1, 230, "230 Hz"),
        EqualizerBandSpec(2, 910, "910 Hz"),
        EqualizerBandSpec(3, 3600, "3.6 kHz"),
        EqualizerBandSpec(4, 14000, "14 kHz"),
    ),
    val minDb: Float = -12f,
    val maxDb: Float = 12f,
    val config: EqualizerConfig = EqualizerConfig(),
    val isHardwareAttached: Boolean = false,
)

class AudioEffectsManager(private val libraryStore: LibraryStore) {

    companion object {
        val BUILT_IN_PRESETS: Map<String, List<Float>> = linkedMapOf(
            "Flat" to listOf(0f, 0f, 0f, 0f, 0f),
            "Bass Boost" to listOf(6.5f, 4.5f, 1.0f, 0.0f, 1.0f),
            "Pop Boost" to listOf(2.0f, 4.0f, 3.0f, 1.5f, -1.0f),
            "Electronic" to listOf(5.5f, 3.5f, -1.0f, 3.5f, 5.5f),
            "Rock" to listOf(4.5f, 2.5f, -1.5f, 3.0f, 4.5f),
            "Vocal Clarity" to listOf(-2.5f, -1.0f, 4.5f, 4.0f, 1.5f),
            "Late Night" to listOf(3.0f, 1.5f, 0.5f, 1.5f, 3.0f),
        )
    }

    private var currentSessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val _uiState = MutableStateFlow(
        EqualizerUiState(
            config = normalizeConfig(libraryStore.equalizerConfig.value, 5),
        ),
    )
    val uiState: StateFlow<EqualizerUiState> = _uiState.asStateFlow()

    @Synchronized
    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (audioSessionId == currentSessionId && equalizer != null) {
            applyConfig(_uiState.value.config)
            return
        }
        releaseEffects()
        currentSessionId = audioSessionId

        val eq = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        if (eq != null) {
            equalizer = eq
            val numBands = eq.numberOfBands.toInt().coerceAtLeast(1)
            val range = eq.bandLevelRange
            val minDb = (range[0] / 100f).coerceIn(-18f, 0f)
            val maxDb = (range[1] / 100f).coerceIn(0f, 18f)
            val bands = (0 until numBands).map { i ->
                val hz = (eq.getCenterFreq(i.toShort()) / 1000).coerceAtLeast(20)
                val label = if (hz >= 1000) {
                    val khz = hz / 1000f
                    if (khz % 1f == 0f) "${khz.toInt()} kHz" else "%.1f kHz".format(khz)
                } else {
                    "$hz Hz"
                }
                EqualizerBandSpec(i, hz, label)
            }

            bassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
            virtualizer = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()
            loudnessEnhancer = runCatching { LoudnessEnhancer(audioSessionId) }.getOrNull()

            val normalized = normalizeConfig(_uiState.value.config, numBands)
            _uiState.value = EqualizerUiState(
                bands = bands,
                minDb = minDb,
                maxDb = maxDb,
                config = normalized,
                isHardwareAttached = true,
            )
            applyConfig(normalized)
        }
    }

    fun setEnabled(enabled: Boolean) {
        updateAndApply(_uiState.value.config.copy(enabled = enabled))
    }

    fun selectPreset(presetName: String) {
        val bandCount = _uiState.value.bands.size
        val template = BUILT_IN_PRESETS[presetName] ?: listOf(0f, 0f, 0f, 0f, 0f)
        val mapped = List(bandCount) { idx ->
            template.getOrElse(idx) { template.lastOrNull() ?: 0f }
                .coerceIn(_uiState.value.minDb, _uiState.value.maxDb)
        }
        updateAndApply(
            _uiState.value.config.copy(
                enabled = true,
                presetName = presetName,
                bandLevelsDb = mapped,
            ),
        )
    }

    fun setBandLevelDb(bandIndex: Int, db: Float) {
        val current = _uiState.value.config
        val levels = current.bandLevelsDb.toMutableList()
        if (bandIndex !in levels.indices) return
        levels[bandIndex] = db.coerceIn(_uiState.value.minDb, _uiState.value.maxDb)
        updateAndApply(
            current.copy(
                enabled = true,
                presetName = "Custom",
                bandLevelsDb = levels,
            ),
        )
    }

    fun setBassBoost(strength: Int) {
        updateAndApply(
            _uiState.value.config.copy(
                enabled = true,
                bassBoostStrength = strength.coerceIn(0, 1000),
            ),
        )
    }

    fun setVirtualizer(strength: Int) {
        updateAndApply(
            _uiState.value.config.copy(
                enabled = true,
                virtualizerStrength = strength.coerceIn(0, 1000),
            ),
        )
    }

    @Synchronized
    fun setLoudnessNormalization(enabled: Boolean) {
        runCatching {
            loudnessEnhancer?.let { le ->
                le.setTargetGain(if (enabled) 350 else 0)
                le.enabled = enabled
            }
        }
    }

    private fun updateAndApply(next: EqualizerConfig) {
        libraryStore.setEqualizerConfig(next)
        _uiState.value = _uiState.value.copy(config = next)
        applyConfig(next)
    }

    @Synchronized
    private fun applyConfig(config: EqualizerConfig) {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = config.enabled
                val range = eq.bandLevelRange
                config.bandLevelsDb.forEachIndexed { idx, db ->
                    if (idx < eq.numberOfBands) {
                        val mb = (db * 100f).toInt().coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                        eq.setBandLevel(idx.toShort(), mb)
                    }
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = config.enabled && config.bassBoostStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(config.bassBoostStrength.toShort())
                }
            }
        }
        runCatching {
            virtualizer?.let { vz ->
                vz.enabled = config.enabled && config.virtualizerStrength > 0
                if (vz.strengthSupported) {
                    vz.setStrength(config.virtualizerStrength.toShort())
                }
            }
        }
        runCatching {
            val normEnabled = libraryStore.playerPrefs.value.loudnessNormalize
            loudnessEnhancer?.let { le ->
                le.setTargetGain(if (normEnabled) 350 else 0)
                le.enabled = normEnabled
            }
        }
    }

    private fun normalizeConfig(raw: EqualizerConfig, bandCount: Int): EqualizerConfig {
        val adjusted = if (raw.bandLevelsDb.size == bandCount) {
            raw.bandLevelsDb
        } else {
            List(bandCount) { i -> raw.bandLevelsDb.getOrElse(i) { 0f } }
        }
        return raw.copy(bandLevelsDb = adjusted)
    }

    @Synchronized
    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        currentSessionId = 0
    }
}
