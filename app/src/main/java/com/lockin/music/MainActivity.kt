package com.lockin.music

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lockin.music.data.AlbumGroup
import com.lockin.music.ui.AlbumDetailScreen
import com.lockin.music.ui.AlbumsHomeScreen
import com.lockin.music.ui.PlayerScreen
import com.lockin.music.ui.PlayerViewModel
import com.lockin.music.ui.components.EqualizerBottomSheet
import com.lockin.music.ui.components.LibraryBottomSheet
import com.lockin.music.ui.components.SettingsBottomSheet
import com.lockin.music.ui.components.UpdateDialog
import com.lockin.music.ui.theme.LockInMusicTheme

private sealed interface AppScreen {
    data object HomeAlbums : AppScreen
    data class AlbumDetail(val album: AlbumGroup) : AppScreen
    data object NowPlaying : AppScreen
}

class MainActivity : ComponentActivity() {

    private val viewModel: PlayerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.HomeAlbums) }
            var showHomeLibrary by remember { mutableStateOf(false) }
            var showHomeEq by remember { mutableStateOf(false) }
            var showSettings by remember { mutableStateOf(false) }

            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { results ->
                if (results[audioPermission] == true) {
                    viewModel.onPermissionGranted()
                }
            }

            val filePickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    viewModel.playSingleUri(uri)
                    currentScreen = AppScreen.NowPlaying
                }
            }

            val requestAudioPermission = {
                val toRequest = buildList {
                    add(audioPermission)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }.toTypedArray()
                permissionLauncher.launch(toRequest)
            }

            LaunchedEffect(Unit) {
                val granted = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    audioPermission
                ) == PackageManager.PERMISSION_GRANTED

                if (granted) {
                    viewModel.onPermissionGranted()
                } else {
                    requestAudioPermission()
                }
            }

            BackHandler(enabled = currentScreen != AppScreen.HomeAlbums) {
                currentScreen = AppScreen.HomeAlbums
            }

            LockInMusicTheme {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                    },
                    label = "screenNav"
                ) { screen ->
                    when (screen) {
                        AppScreen.HomeAlbums -> {
                            AlbumsHomeScreen(
                                state = state,
                                onAlbumClick = { album -> currentScreen = AppScreen.AlbumDetail(album) },
                                onOpenNowPlaying = { currentScreen = AppScreen.NowPlaying },
                                onOpenSettings = { showSettings = true },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onRequestPermission = requestAudioPermission,
                                onPickFile = { filePickerLauncher.launch(arrayOf("audio/*", "video/webm", "application/ogg")) }
                            )
                        }

                        is AppScreen.AlbumDetail -> {
                            AlbumDetailScreen(
                                album = screen.album,
                                currentTrackId = state.currentTrack?.id,
                                favoriteIds = state.favoriteTrackIds,
                                accentColor = state.accentColor,
                                onBack = { currentScreen = AppScreen.HomeAlbums },
                                onPlayTrackInAlbum = { index ->
                                    viewModel.playAlbum(screen.album, startIndex = index, shuffle = false)
                                    currentScreen = AppScreen.NowPlaying
                                },
                                onShuffleAlbum = {
                                    val randomIdx = screen.album.tracks.indices.random()
                                    viewModel.playAlbum(screen.album, startIndex = randomIdx, shuffle = true)
                                    currentScreen = AppScreen.NowPlaying
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) }
                            )
                        }

                        AppScreen.NowPlaying -> {
                            PlayerScreen(
                                state = state,
                                onBack = { currentScreen = AppScreen.HomeAlbums },
                                onRequestPermission = requestAudioPermission,
                                onPickFile = {
                                    filePickerLauncher.launch(arrayOf("audio/*", "video/webm", "application/ogg"))
                                },
                                onRescan = { viewModel.refreshLibrary() },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onSkipNext = { viewModel.skipNext() },
                                onSkipPrevious = { viewModel.skipPrevious() },
                                onSeekTo = { viewModel.seekTo(it) },
                                onToggleShuffle = { viewModel.toggleShuffle() },
                                onCycleRepeat = { viewModel.cycleRepeatMode() },
                                onCycleSleepTimer = { viewModel.cycleSleepTimer() },
                                onSelectTrack = { viewModel.playTrack(it) },
                                onSelectTrackById = { viewModel.playTrackById(it) },
                                onSelectFolder = { viewModel.playFolder(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onEqToggle = { viewModel.setEqEnabled(it) },
                                onEqBassChange = { viewModel.setEqBass(it) },
                                onEqTrebleChange = { viewModel.setEqTreble(it) },
                                onEqBandChange = { idx, v -> viewModel.setEqBand(idx, v) },
                                onEqPresetSelect = { viewModel.applyEqPreset(it) },
                                onCrossfadeChange = { viewModel.setCrossfadeSeconds(it) }
                            )
                        }
                    }
                }

                if (showHomeLibrary) {
                    LibraryBottomSheet(
                        tracks = state.activeQueue,
                        allTracks = state.tracks,
                        folders = state.folders,
                        favoriteIds = state.favoriteTrackIds,
                        selectedFolder = state.selectedFolder,
                        currentTrackId = state.currentTrack?.id,
                        accentColor = state.accentColor,
                        onSelectTrack = {
                            viewModel.playTrack(it)
                            currentScreen = AppScreen.NowPlaying
                        },
                        onSelectTrackById = {
                            viewModel.playTrackById(it)
                            currentScreen = AppScreen.NowPlaying
                        },
                        onSelectFolder = {
                            viewModel.playFolder(it)
                            currentScreen = AppScreen.NowPlaying
                        },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onRescan = { viewModel.refreshLibrary() },
                        onPickFile = {
                            filePickerLauncher.launch(arrayOf("audio/*", "video/webm", "application/ogg"))
                        },
                        onDismiss = { showHomeLibrary = false }
                    )
                }

                if (showHomeEq) {
                    EqualizerBottomSheet(
                        enabled = state.eqEnabled,
                        presetName = state.eqPresetName,
                        bass = state.eqBass,
                        treble = state.eqTreble,
                        bands = state.eqBands,
                        crossfadeSeconds = state.crossfadeSeconds,
                        accentColor = state.accentColor,
                        onToggleEnabled = { viewModel.setEqEnabled(it) },
                        onBassChange = { viewModel.setEqBass(it) },
                        onTrebleChange = { viewModel.setEqTreble(it) },
                        onBandChange = { idx, v -> viewModel.setEqBand(idx, v) },
                        onSelectPreset = { viewModel.applyEqPreset(it) },
                        onCrossfadeChange = { viewModel.setCrossfadeSeconds(it) },
                        onDismiss = { showHomeEq = false }
                    )
                }

                if (showSettings) {
                    SettingsBottomSheet(
                        eqPresetName = state.eqPresetName,
                        crossfadeSeconds = state.crossfadeSeconds,
                        accentColor = state.accentColor,
                        onOpenLibrary = { showHomeLibrary = true },
                        onOpenEqualizer = { showHomeEq = true },
                        onPickFile = {
                            filePickerLauncher.launch(arrayOf("audio/*", "video/webm", "application/ogg"))
                        },
                        onRescan = { viewModel.refreshLibrary() },
                        onCheckUpdates = { viewModel.checkForUpdates(force = true) },
                        onDismiss = { showSettings = false }
                    )
                }

                state.availableUpdate?.let { release ->
                    UpdateDialog(
                        release = release,
                        downloadProgress = state.updateDownloadProgress,
                        accentColor = state.accentColor,
                        onInstallClick = { viewModel.downloadAndInstallUpdate() },
                        onDismiss = { viewModel.dismissUpdate() }
                    )
                }
            }
        }
    }
}
