package com.lockin.music.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer

class AudioEffectsManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var currentSessionId: Int = 0

    private var lastEnabled: Boolean = true
    private var lastBass: Float = 0.45f
    private var lastTreble: Float = -0.15f
    private var lastBands: List<Float> = listOf(0.5f, 0.3f, -0.1f, -0.2f, -0.3f)

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == currentSessionId) return
        release()
        currentSessionId = audioSessionId
        runCatching {
            equalizer = Equalizer(0, audioSessionId)
        }
        runCatching {
            bassBoost = BassBoost(0, audioSessionId)
        }
        applySettings(lastEnabled, lastBass, lastTreble, lastBands)
    }

    fun applySettings(
        enabled: Boolean,
        bass: Float,
        treble: Float,
        bands: List<Float>
    ) {
        lastEnabled = enabled
        lastBass = bass
        lastTreble = treble
        lastBands = bands

        runCatching {
            equalizer?.let { eq ->
                eq.enabled = enabled
                val numBands = eq.numberOfBands.toInt().coerceAtLeast(1)
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                val midLevel = (minLevel + maxLevel) / 2
                val halfSpan = (maxLevel - minLevel) / 2f

                for (i in 0 until numBands) {
                    val bandNormalized = bands.getOrElse(i.coerceAtMost(bands.lastIndex)) { 0f }
                    val trebleTilt = if (i >= numBands - 2) treble * 0.45f else 0f
                    val combined = (bandNormalized + trebleTilt).coerceIn(-1f, 1f)
                    val level = (midLevel + combined * halfSpan).toInt().coerceIn(minLevel, maxLevel).toShort()
                    eq.setBandLevel(i.toShort(), level)
                }
            }
        }

        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = enabled && bass > 0.02f
                if (bb.strengthSupported) {
                    val strength = (bass.coerceIn(0f, 1f) * 1000f).toInt().toShort()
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

object PlaybackEffectsBridge {
    private val manager = AudioEffectsManager()

    fun attachToSession(audioSessionId: Int) {
        manager.attachToSession(audioSessionId)
    }

    fun applySettings(enabled: Boolean, bass: Float, treble: Float, bands: List<Float>) {
        manager.applySettings(enabled, bass, treble, bands)
    }

    fun release() {
        manager.release()
    }
}
