package com.lockin.music.data

data class EqPreset(
    val name: String,
    val bass: Float,
    val treble: Float,
    val bands: List<Float>
)

object EqualizerPresets {
    val DeepSleep = EqPreset(
        name = "Deep Sleep",
        bass = 0.45f,
        treble = -0.15f,
        bands = listOf(0.5f, 0.3f, -0.1f, -0.2f, -0.3f)
    )

    val WarmTape = EqPreset(
        name = "Warm Tape",
        bass = 0.35f,
        treble = -0.25f,
        bands = listOf(0.3f, 0.25f, 0.1f, -0.15f, -0.35f)
    )

    val AiryHall = EqPreset(
        name = "Airy Hall",
        bass = 0.15f,
        treble = 0.45f,
        bands = listOf(0.1f, 0.0f, 0.15f, 0.35f, 0.5f)
    )

    val Flat = EqPreset(
        name = "Flat",
        bass = 0.0f,
        treble = 0.0f,
        bands = listOf(0.0f, 0.0f, 0.0f, 0.0f, 0.0f)
    )

    val all: List<EqPreset> = listOf(DeepSleep, WarmTape, AiryHall, Flat)
}
