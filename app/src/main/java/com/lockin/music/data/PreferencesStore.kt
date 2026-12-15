package com.lockin.music.data

import android.content.Context
import androidx.media3.common.Player

class PreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences("lockin_music_prefs", Context.MODE_PRIVATE)

    var lastTrackId: Long
        get() = prefs.getLong("last_track_id", -1L)
        set(value) = prefs.edit().putLong("last_track_id", value).apply()

    var lastPositionMs: Long
        get() = prefs.getLong("last_position_ms", 0L)
        set(value) = prefs.edit().putLong("last_position_ms", value).apply()

    var selectedFolder: String?
        get() = prefs.getString("selected_folder", null)
        set(value) = prefs.edit().putString("selected_folder", value).apply()

    var favoriteTrackIds: Set<Long>
        get() = prefs.getStringSet("favorite_ids", emptySet())
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            ?: emptySet()
        set(value) = prefs.edit().putStringSet("favorite_ids", value.map { it.toString() }.toSet()).apply()

    var eqEnabled: Boolean
        get() = prefs.getBoolean("eq_enabled", true)
        set(value) = prefs.edit().putBoolean("eq_enabled", value).apply()

    var eqPresetName: String
        get() = prefs.getString("eq_preset", EqualizerPresets.DeepSleep.name) ?: EqualizerPresets.DeepSleep.name
        set(value) = prefs.edit().putString("eq_preset", value).apply()

    var eqBass: Float
        get() = prefs.getFloat("eq_bass", EqualizerPresets.DeepSleep.bass)
        set(value) = prefs.edit().putFloat("eq_bass", value).apply()

    var eqTreble: Float
        get() = prefs.getFloat("eq_treble", EqualizerPresets.DeepSleep.treble)
        set(value) = prefs.edit().putFloat("eq_treble", value).apply()

    var eqBands: List<Float>
        get() {
            val raw = prefs.getString("eq_bands", null) ?: return EqualizerPresets.DeepSleep.bands
            val parsed = raw.split(",").mapNotNull { it.toFloatOrNull() }
            return if (parsed.size == 5) parsed else EqualizerPresets.DeepSleep.bands
        }
        set(value) = prefs.edit().putString("eq_bands", value.joinToString(",")).apply()

    var crossfadeSeconds: Int
        get() = prefs.getInt("crossfade_seconds", 4)
        set(value) = prefs.edit().putInt("crossfade_seconds", value).apply()

    var repeatMode: Int
        get() = prefs.getInt("repeat_mode", Player.REPEAT_MODE_ALL)
        set(value) = prefs.edit().putInt("repeat_mode", value).apply()

    var shuffleEnabled: Boolean
        get() = prefs.getBoolean("shuffle_enabled", false)
        set(value) = prefs.edit().putBoolean("shuffle_enabled", value).apply()

    var lastUpdateCheckMs: Long
        get() = prefs.getLong("last_update_check_ms", 0L)
        set(value) = prefs.edit().putLong("last_update_check_ms", value).apply()
}
