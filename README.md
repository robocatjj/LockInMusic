# Lock in Music

A native Android music player built with **Kotlin**, **Jetpack Compose**, and **Media3 (ExoPlayer)**, combining **Poweramp**'s tactile audio-first ergonomics with **ColorOS 17 Liquid Glass** aesthetics. Designed for local ambient collections, YouTube Opus downloads, and lossless audio.

![Lock in Music Albums](docs/screenshots/albums_home.png)
![Lock in Music Player](docs/screenshots/player_main.png)

## Features

- **Liquid Glass UI (ColorOS 17 Style):** Full-bleed album artwork that melts smoothly into a deep `#070A12` canvas with dynamic `Palette` color extraction and frosted glass controls.
- **120 Hz Animations:** Smooth `AnimatedContent` track transitions, spring-physics button presses, Play/Pause icon morphing, and breathing ambient aura.
- **YouTube Opus & Lossless Support:** Native playback without transcoding for `.opus`, `.ogg`, `.webm` (YouTube Opus), `FLAC`, `MP3`, `WAV`, and `M4A`. Scans both `MediaStore.Audio` and `MediaStore.Files` (`.opus` / `.webm`).
- **Poweramp-Inspired Equalizer & DSP:** Real `Equalizer` & `BassBoost` attached to ExoPlayer's `audioSessionId` with rotary Bass/Treble knobs, 5-band sliders, and presets (`Deep Sleep`, `Warm Tape`, `Airy Hall`, `Flat`).
- **Ambient Features:** Interactive waveform seekbar with haptics, configurable **Crossfade** (`Off / 2s / 4s / 6s / 8s`), **Gapless** playback, and **Sleep Timer** with smooth 15-second volume fade-out.
- **Library & Persistence:** Tracks, Folders, and Favorites tabs with search, SAF file picker, and automatic state restoration (last track, position, EQ, favorites).

## Tech Stack

- **UI:** Jetpack Compose, Material 3, Coil, AndroidX Palette
- **Audio & Background:** AndroidX Media3 (`media3-exoplayer`, `media3-session`), `MediaSessionService`, `android.media.audiofx`
- **Language & Build:** Kotlin 2.0.21, Gradle 8.11.1, Min SDK 26, Target SDK 35

## Build & Install

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Auto-Updates via GitHub Releases

The app checks GitHub Releases once every 24 hours and offers an in-app APK update dialog when a newer tag is published:
1. Set your `owner/repo` in `app/build.gradle.kts`:
   ```kotlin
   buildConfigField("String", "GITHUB_REPO", "\"robocatjj/LockInMusic\"")
   ```
2. Publish a GitHub Release (e.g. `v1.0.1`) with your `.apk` attached.

## License

MIT — see [LICENSE](LICENSE).
