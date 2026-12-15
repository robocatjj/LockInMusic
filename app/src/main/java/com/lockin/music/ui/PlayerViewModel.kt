package com.lockin.music.ui

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import com.google.common.util.concurrent.ListenableFuture
import com.lockin.music.BuildConfig
import com.lockin.music.data.AlbumGroup
import com.lockin.music.data.AudioTrack
import com.lockin.music.data.EqPreset
import com.lockin.music.data.LocalMusicRepository
import com.lockin.music.data.PaletteColorUtils
import com.lockin.music.data.PreferencesStore
import com.lockin.music.data.SleepTimerMath
import com.lockin.music.data.WaveformGenerator
import com.lockin.music.data.buildAlbums
import com.lockin.music.playback.PlaybackEffectsBridge
import com.lockin.music.playback.PlaybackService
import com.lockin.music.update.GitHubUpdateManager
import com.lockin.music.update.VersionComparator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesStore(application)

    private val _uiState = MutableStateFlow(
        PlayerUiState(
            selectedFolder = prefs.selectedFolder,
            favoriteTrackIds = prefs.favoriteTrackIds,
            repeatMode = prefs.repeatMode,
            isShuffleEnabled = prefs.shuffleEnabled,
            eqEnabled = prefs.eqEnabled,
            eqPresetName = prefs.eqPresetName,
            eqBass = prefs.eqBass,
            eqTreble = prefs.eqTreble,
            eqBands = prefs.eqBands,
            crossfadeSeconds = prefs.crossfadeSeconds
        )
    )
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startPositionPolling() else positionJob?.cancel()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            controller?.volume = 1f
            syncCurrentTrackFromController()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncCurrentTrackFromController()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            prefs.shuffleEnabled = shuffleModeEnabled
            _uiState.update { it.copy(isShuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            prefs.repeatMode = repeatMode
            _uiState.update { it.copy(repeatMode = repeatMode) }
        }
    }

    init {
        pushEqToBridge()
        connectController()
        checkForUpdates(force = false)
    }

    fun checkForUpdates(force: Boolean = true) {
        val now = System.currentTimeMillis()
        if (!force && !VersionComparator.shouldCheckNow(prefs.lastUpdateCheckMs, now)) return
        viewModelScope.launch {
            prefs.lastUpdateCheckMs = now
            val release = GitHubUpdateManager.checkForUpdate(
                repo = BuildConfig.GITHUB_REPO,
                currentVersion = BuildConfig.VERSION_NAME
            )
            if (release != null) {
                _uiState.update { it.copy(availableUpdate = release) }
            }
        }
    }

    fun dismissUpdate() {
        _uiState.update { it.copy(availableUpdate = null, updateDownloadProgress = null) }
    }

    fun downloadAndInstallUpdate() {
        val release = _uiState.value.availableUpdate ?: return
        val apkUrl = release.apkDownloadUrl ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(updateDownloadProgress = 0f) }
            val file = GitHubUpdateManager.downloadApk(getApplication(), apkUrl) { progress ->
                _uiState.update { it.copy(updateDownloadProgress = progress) }
            }
            _uiState.update { it.copy(updateDownloadProgress = null) }
            if (file != null) {
                GitHubUpdateManager.launchApkInstaller(getApplication(), file)
                _uiState.update { it.copy(availableUpdate = null) }
            }
        }
    }

    private fun connectController() {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(playerListener)
                    mediaController.repeatMode = _uiState.value.repeatMode
                    mediaController.shuffleModeEnabled = _uiState.value.isShuffleEnabled
                    syncCurrentTrackFromController()
                    if (mediaController.isPlaying) startPositionPolling()
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun onPermissionGranted() {
        if (!_uiState.value.hasAudioPermission) {
            _uiState.update { it.copy(hasAudioPermission = true) }
            refreshLibrary()
        }
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLibrary = true) }
            val loaded = LocalMusicRepository.loadTracks(getApplication())
            val albums = buildAlbums(loaded)
            val folders = loaded
                .groupBy { it.folderName }
                .map { (name, items) -> name to items.size }
                .sortedBy { it.first.lowercase() }

            val selectedFolder = _uiState.value.selectedFolder
            val queue = if (selectedFolder == null) {
                loaded
            } else {
                loaded.filter { it.folderName == selectedFolder }.ifEmpty { loaded }
            }

            val savedTrackId = prefs.lastTrackId
            val savedTrack = queue.firstOrNull { it.id == savedTrackId } ?: queue.firstOrNull()
            val savedPos = if (savedTrack?.id == savedTrackId) prefs.lastPositionMs else 0L

            _uiState.update { state ->
                val current = state.currentTrack ?: savedTrack
                val idx = if (current != null) queue.indexOfFirst { it.id == current.id } else -1
                state.copy(
                    tracks = loaded,
                    albums = albums,
                    activeQueue = queue,
                    folders = folders,
                    currentTrack = current,
                    currentIndex = idx,
                    positionMs = if (state.currentTrack == null) savedPos else state.positionMs,
                    durationMs = current?.durationMs ?: state.durationMs,
                    waveformBars = current?.let { WaveformGenerator.generate(it.id) } ?: state.waveformBars,
                    isLoadingLibrary = false
                )
            }

            val current = _uiState.value.currentTrack
            if (current != null) {
                extractPaletteColors(current.albumArtUri)
                val mc = controller
                if (mc != null && mc.mediaItemCount == 0 && _uiState.value.activeQueue.isNotEmpty()) {
                    setQueueOnPlayer(
                        _uiState.value.activeQueue,
                        _uiState.value.currentIndex.coerceAtLeast(0),
                        startPositionMs = savedPos,
                        autoPlay = false
                    )
                }
            }
        }
    }

    fun playFolder(folderName: String?) {
        prefs.selectedFolder = folderName
        val allTracks = _uiState.value.tracks
        val queue = if (folderName == null) allTracks else allTracks.filter { it.folderName == folderName }
        _uiState.update {
            it.copy(
                selectedFolder = folderName,
                activeQueue = queue,
                trackChangeDirection = 1
            )
        }
        if (queue.isNotEmpty()) {
            setQueueOnPlayer(queue, 0, autoPlay = true)
        }
    }

    fun playAlbum(album: AlbumGroup, startIndex: Int = 0, shuffle: Boolean = false) {
        val queue = album.tracks
        if (queue.isEmpty()) return
        prefs.selectedFolder = album.name
        prefs.shuffleEnabled = shuffle
        controller?.shuffleModeEnabled = shuffle
        _uiState.update {
            it.copy(
                selectedFolder = album.name,
                activeQueue = queue,
                isShuffleEnabled = shuffle,
                trackChangeDirection = 1
            )
        }
        setQueueOnPlayer(queue, startIndex.coerceIn(0, queue.lastIndex), autoPlay = true)
    }

    fun playAllFromStart() {
        val queue = _uiState.value.tracks
        if (queue.isEmpty()) return
        prefs.shuffleEnabled = false
        controller?.shuffleModeEnabled = false
        _uiState.update { it.copy(selectedFolder = null, activeQueue = queue, isShuffleEnabled = false) }
        setQueueOnPlayer(queue, 0, autoPlay = true)
    }

    fun playAllShuffled() {
        val queue = _uiState.value.tracks
        if (queue.isEmpty()) return
        prefs.shuffleEnabled = true
        controller?.shuffleModeEnabled = true
        _uiState.update { it.copy(selectedFolder = null, activeQueue = queue, isShuffleEnabled = true) }
        val randomIdx = (queue.indices).random()
        setQueueOnPlayer(queue, randomIdx, autoPlay = true)
    }

    fun playTrack(index: Int) {
        val queue = _uiState.value.activeQueue
        if (index !in queue.indices) return
        val dir = if (index >= _uiState.value.currentIndex) 1 else -1
        _uiState.update { it.copy(trackChangeDirection = dir) }
        val mc = controller
        if (mc != null && mc.mediaItemCount == queue.size) {
            mc.seekTo(index, 0L)
            mc.prepare()
            mc.play()
        } else {
            setQueueOnPlayer(queue, index, autoPlay = true)
        }
    }

    fun playTrackById(trackId: Long) {
        val idx = _uiState.value.activeQueue.indexOfFirst { it.id == trackId }
        if (idx >= 0) {
            playTrack(idx)
            return
        }
        val allIdx = _uiState.value.tracks.indexOfFirst { it.id == trackId }
        if (allIdx >= 0) {
            prefs.selectedFolder = null
            _uiState.update { it.copy(selectedFolder = null, activeQueue = it.tracks, trackChangeDirection = 1) }
            setQueueOnPlayer(_uiState.value.tracks, allIdx, autoPlay = true)
        }
    }

    fun playSingleUri(uri: Uri) {
        viewModelScope.launch {
            val track = LocalMusicRepository.loadTrackFromUri(getApplication(), uri)
            val queue = listOf(track)
            _uiState.update {
                it.copy(
                    activeQueue = queue,
                    selectedFolder = "Picked Files",
                    currentTrack = track,
                    currentIndex = 0,
                    durationMs = track.durationMs,
                    positionMs = 0L,
                    waveformBars = WaveformGenerator.generate(track.id),
                    trackChangeDirection = 1
                )
            }
            extractPaletteColors(track.albumArtUri)
            setQueueOnPlayer(queue, 0, autoPlay = true)
        }
    }

    private fun setQueueOnPlayer(
        queue: List<AudioTrack>,
        startIndex: Int,
        startPositionMs: Long = 0L,
        autoPlay: Boolean
    ) {
        val mc = controller ?: return
        val mediaItems = queue.map { track ->
            MediaItem.Builder()
                .setMediaId(track.id.toString())
                .setUri(track.contentUri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .setArtworkUri(track.albumArtUri)
                        .build()
                )
                .build()
        }
        mc.setMediaItems(mediaItems, startIndex.coerceIn(0, mediaItems.lastIndex), startPositionMs.coerceAtLeast(0L))
        mc.prepare()
        if (autoPlay) mc.play()
        syncCurrentTrackFromController()
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.mediaItemCount == 0 && _uiState.value.activeQueue.isNotEmpty()) {
            setQueueOnPlayer(
                _uiState.value.activeQueue,
                _uiState.value.currentIndex.coerceAtLeast(0),
                startPositionMs = _uiState.value.positionMs,
                autoPlay = true
            )
            return
        }
        if (mc.isPlaying) mc.pause() else {
            mc.volume = 1f
            mc.play()
        }
    }

    fun skipNext() {
        val mc = controller ?: return
        _uiState.update { it.copy(trackChangeDirection = 1) }
        if (mc.hasNextMediaItem()) {
            mc.seekToNextMediaItem()
        } else if (_uiState.value.activeQueue.isNotEmpty()) {
            mc.seekTo(0, 0L)
        }
    }

    fun skipPrevious() {
        val mc = controller ?: return
        if (mc.currentPosition > 3500L) {
            mc.seekTo(0L)
        } else {
            _uiState.update { it.copy(trackChangeDirection = -1) }
            if (mc.hasPreviousMediaItem()) {
                mc.seekToPreviousMediaItem()
            } else if (_uiState.value.activeQueue.isNotEmpty()) {
                mc.seekTo(_uiState.value.activeQueue.lastIndex, 0L)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _uiState.value.durationMs.coerceAtLeast(1L))
        controller?.seekTo(clamped)
        prefs.lastPositionMs = clamped
        _uiState.update { it.copy(positionMs = clamped) }
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        mc.shuffleModeEnabled = !mc.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        mc.repeatMode = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun toggleFavorite(trackId: Long) {
        val updated = _uiState.value.favoriteTrackIds.toMutableSet().apply {
            if (!add(trackId)) remove(trackId)
        }
        prefs.favoriteTrackIds = updated
        _uiState.update { it.copy(favoriteTrackIds = updated) }
    }

    fun setEqEnabled(enabled: Boolean) {
        prefs.eqEnabled = enabled
        _uiState.update { it.copy(eqEnabled = enabled) }
        pushEqToBridge()
    }

    fun setEqBass(bass: Float) {
        val clamped = bass.coerceIn(-1f, 1f)
        prefs.eqBass = clamped
        prefs.eqPresetName = "Custom"
        _uiState.update { it.copy(eqBass = clamped, eqPresetName = "Custom") }
        pushEqToBridge()
    }

    fun setEqTreble(treble: Float) {
        val clamped = treble.coerceIn(-1f, 1f)
        prefs.eqTreble = clamped
        prefs.eqPresetName = "Custom"
        _uiState.update { it.copy(eqTreble = clamped, eqPresetName = "Custom") }
        pushEqToBridge()
    }

    fun setEqBand(index: Int, value: Float) {
        val updated = _uiState.value.eqBands.toMutableList()
        if (index in updated.indices) {
            updated[index] = value.coerceIn(-1f, 1f)
            prefs.eqBands = updated
            prefs.eqPresetName = "Custom"
            _uiState.update { it.copy(eqBands = updated, eqPresetName = "Custom") }
            pushEqToBridge()
        }
    }

    fun applyEqPreset(preset: EqPreset) {
        prefs.eqPresetName = preset.name
        prefs.eqBass = preset.bass
        prefs.eqTreble = preset.treble
        prefs.eqBands = preset.bands
        _uiState.update {
            it.copy(
                eqEnabled = true,
                eqPresetName = preset.name,
                eqBass = preset.bass,
                eqTreble = preset.treble,
                eqBands = preset.bands
            )
        }
        prefs.eqEnabled = true
        pushEqToBridge()
    }

    fun setCrossfadeSeconds(seconds: Int) {
        prefs.crossfadeSeconds = seconds
        _uiState.update { it.copy(crossfadeSeconds = seconds) }
    }

    private fun pushEqToBridge() {
        val s = _uiState.value
        PlaybackEffectsBridge.applySettings(s.eqEnabled, s.eqBass, s.eqTreble, s.eqBands)
    }

    fun cycleSleepTimer() {
        val currentMs = _uiState.value.sleepTimerRemainingMs
        val nextMinutes = when {
            currentMs == null -> 15
            currentMs > 45 * 60_000L -> null
            currentMs > 30 * 60_000L -> 60
            currentMs > 15 * 60_000L -> 45
            else -> 30
        }
        sleepTimerJob?.cancel()
        if (nextMinutes == null) {
            controller?.volume = 1f
            _uiState.update { it.copy(sleepTimerRemainingMs = null) }
            return
        }
        val totalMs = nextMinutes * 60_000L
        _uiState.update { it.copy(sleepTimerRemainingMs = totalMs) }
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalMs
            while (remaining > 0L && isActive) {
                delay(1000L)
                remaining -= 1000L
                val vol = SleepTimerMath.computeFadeVolume(remaining)
                controller?.volume = vol
                _uiState.update { it.copy(sleepTimerRemainingMs = remaining.coerceAtLeast(0L)) }
            }
            if (isActive) {
                controller?.pause()
                controller?.volume = 1f
                _uiState.update { it.copy(sleepTimerRemainingMs = null) }
            }
        }
    }

    private fun syncCurrentTrackFromController() {
        val mc = controller ?: return
        val queue = _uiState.value.activeQueue
        val idx = mc.currentMediaItemIndex
        val track = queue.getOrNull(idx) ?: _uiState.value.currentTrack
        val duration = mc.duration.takeIf { it > 0L } ?: track?.durationMs ?: 0L
        val pos = mc.currentPosition.coerceAtLeast(0L)
        val trackChanged = track?.id != _uiState.value.currentTrack?.id

        if (track != null) {
            prefs.lastTrackId = track.id
            prefs.lastPositionMs = pos
        }

        _uiState.update {
            it.copy(
                currentTrack = track,
                currentIndex = idx,
                isPlaying = mc.isPlaying,
                positionMs = pos,
                durationMs = duration,
                isShuffleEnabled = mc.shuffleModeEnabled,
                repeatMode = mc.repeatMode,
                waveformBars = if (track != null) WaveformGenerator.generate(track.id) else it.waveformBars
            )
        }
        if (trackChanged && track != null) {
            extractPaletteColors(track.albumArtUri)
        }
    }

    private fun startPositionPolling() {
        positionJob?.cancel()
        positionJob = viewModelScope.launch {
            while (isActive) {
                val mc = controller
                if (mc != null && mc.isPlaying) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    val dur = mc.duration.takeIf { it > 0L } ?: _uiState.value.durationMs
                    prefs.lastPositionMs = pos

                    // Apply smooth crossfade fade-out envelope near track end if sleep timer isn't fading
                    val cfMs = _uiState.value.crossfadeSeconds * 1000L
                    if (_uiState.value.sleepTimerRemainingMs == null && cfMs > 0L && dur > cfMs && mc.hasNextMediaItem()) {
                        val rem = dur - pos
                        if (rem in 1L..cfMs) {
                            mc.volume = (rem.toFloat() / cfMs.toFloat()).coerceIn(0.05f, 1f)
                        } else if (mc.volume < 0.99f) {
                            mc.volume = 1f
                        }
                    }

                    _uiState.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(200L)
            }
        }
    }

    private fun extractPaletteColors(artUri: Uri) {
        viewModelScope.launch {
            val colors = withContext(Dispatchers.Default) {
                runCatching {
                    val bitmap = decodeSampledBitmap(artUri) ?: return@runCatching null
                    val palette = Palette.from(bitmap).generate()
                    val primary = palette.getVibrantColor(
                        palette.getLightVibrantColor(
                            palette.getDominantColor(0xFF5CE1E6.toInt())
                        )
                    )
                    val secondary = palette.getMutedColor(
                        palette.getDarkVibrantColor(0xFF7B74FF.toInt())
                    )
                    val normalizedPrimary = PaletteColorUtils.normalizeAccentRgb(primary)
                    Color(normalizedPrimary) to Color(secondary)
                }.getOrNull()
            }
            _uiState.update {
                it.copy(
                    accentColor = colors?.first ?: DefaultAccentColor,
                    secondaryGlowColor = colors?.second ?: DefaultSecondaryGlow
                )
            }
        }
    }

    private fun decodeSampledBitmap(uri: Uri): Bitmap? {
        val resolver = getApplication<Application>().contentResolver
        val options = BitmapFactory.Options().apply { inSampleSize = 4 }
        return resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }

    override fun onCleared() {
        positionJob?.cancel()
        sleepTimerJob?.cancel()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}
