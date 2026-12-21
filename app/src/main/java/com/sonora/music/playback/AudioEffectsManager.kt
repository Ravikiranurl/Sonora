package com.sonora.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer

enum class EqPreset(val label: String, val bandsDb: List<Float>, val bassPercent: Int) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f), 0),
    BASS("Bass", listOf(6f, 4f, 0f, 1f, 2f), 55),
    VOCAL("Vocal", listOf(-2f, 1f, 4f, 3f, 0f), 0),
    ROCK("Rock", listOf(4f, 2f, -1f, 3f, 5f), 25),
    POP("Pop", listOf(-1f, 2f, 4f, 2f, -1f), 15),
    LATE_NIGHT("Night", listOf(3f, 1f, -2f, 1f, 2f), 30),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f), 0)
}

data class EqSettings(
    val enabled: Boolean = false,
    val preset: EqPreset = EqPreset.FLAT,
    val bandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f), // 60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz (-12..+12 dB)
    val bassBoostPercent: Int = 0 // 0..100
) {
    companion object {
        val BAND_LABELS = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
    }
}

/**
 * Hardware-accelerated 5-band Equalizer + BassBoost attached directly to ExoPlayer's audio session.
 */
class AudioEffectsManager {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var currentSessionId: Int = 0
    private var lastSettings: EqSettings = EqSettings()

    fun attachToSession(audioSessionId: Int, settings: EqSettings = lastSettings) {
        if (audioSessionId == 0) return
        lastSettings = settings
        if (currentSessionId == audioSessionId && equalizer != null) {
            applySettings(settings)
            return
        }
        release()
        currentSessionId = audioSessionId
        runCatching {
            equalizer = Equalizer(0, audioSessionId)
            bassBoost = BassBoost(0, audioSessionId)
            applySettings(settings)
        }
    }

    fun applySettings(settings: EqSettings) {
        lastSettings = settings
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = settings.enabled
                val bandCount = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minMb = range.getOrNull(0)?.toInt() ?: -1500
                val maxMb = range.getOrNull(1)?.toInt() ?: 1500

                for (i in 0 until bandCount) {
                    val mappedIdx = if (bandCount <= settings.bandsDb.size) i else {
                        ((i.toFloat() / bandCount.coerceAtLeast(1)) * settings.bandsDb.size).toInt()
                            .coerceIn(0, settings.bandsDb.lastIndex)
                    }
                    val db = settings.bandsDb.getOrElse(mappedIdx) { 0f }.coerceIn(-12f, 12f)
                    val millibels = (db * 100f).toInt().coerceIn(minMb, maxMb).toShort()
                    eq.setBandLevel(i.toShort(), millibels)
                }
            }
            bassBoost?.let { bb ->
                bb.enabled = settings.enabled && settings.bassBoostPercent > 0
                if (bb.strengthSupported) {
                    val strength = (settings.bassBoostPercent.coerceIn(0, 100) * 10).toShort()
                    bb.setStrength(strength)
                }
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        currentSessionId = 0
    }
}
