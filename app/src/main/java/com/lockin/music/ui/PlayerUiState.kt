package com.lockin.music.ui

import androidx.compose.ui.graphics.Color
import androidx.media3.common.Player
import com.lockin.music.data.AlbumGroup
import com.lockin.music.data.AudioTrack
import com.lockin.music.data.EqualizerPresets
import com.lockin.music.update.ReleaseInfo

val DefaultAccentColor = Color(0xFF5CE1E6)
val DefaultSecondaryGlow = Color(0xFF7B74FF)

data class PlayerUiState(
    val tracks: List<AudioTrack> = emptyList(),
    val albums: List<AlbumGroup> = emptyList(),
    val activeQueue: List<AudioTrack> = emptyList(),
    val selectedFolder: String? = null,
    val folders: List<Pair<String, Int>> = emptyList(),
    val favoriteTrackIds: Set<Long> = emptySet(),
    val currentTrack: AudioTrack? = null,
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_ALL,
    val sleepTimerRemainingMs: Long? = null,
    val accentColor: Color = DefaultAccentColor,
    val secondaryGlowColor: Color = DefaultSecondaryGlow,
    val waveformBars: List<Float> = emptyList(),
    val hasAudioPermission: Boolean = false,
    val isLoadingLibrary: Boolean = false,
    val eqEnabled: Boolean = true,
    val eqPresetName: String = EqualizerPresets.DeepSleep.name,
    val eqBass: Float = EqualizerPresets.DeepSleep.bass,
    val eqTreble: Float = EqualizerPresets.DeepSleep.treble,
    val eqBands: List<Float> = EqualizerPresets.DeepSleep.bands,
    val crossfadeSeconds: Int = 4,
    val trackChangeDirection: Int = 1,
    val availableUpdate: ReleaseInfo? = null,
    val updateDownloadProgress: Float? = null
)
