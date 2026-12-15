package com.lockin.music.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.lockin.music.data.AudioFormatFormatter
import com.lockin.music.data.EqPreset
import com.lockin.music.ui.components.EqualizerBottomSheet
import com.lockin.music.ui.components.LibraryBottomSheet
import com.lockin.music.ui.components.LiquidHeroArtwork
import com.lockin.music.ui.components.WaveformSeekBar
import com.lockin.music.ui.components.glassSurface
import com.lockin.music.ui.components.springClickable

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerScreen(
    state: PlayerUiState,
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    onPickFile: () -> Unit,
    onRescan: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onSelectTrack: (Int) -> Unit,
    onSelectTrackById: (Long) -> Unit,
    onSelectFolder: (String?) -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onEqToggle: (Boolean) -> Unit,
    onEqBassChange: (Float) -> Unit,
    onEqTrebleChange: (Float) -> Unit,
    onEqBandChange: (Int, Float) -> Unit,
    onEqPresetSelect: (EqPreset) -> Unit,
    onCrossfadeChange: (Int) -> Unit
) {
    var showLibrarySheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }

    val animatedAccent by animateColorAsState(
        targetValue = state.accentColor,
        animationSpec = tween(durationMillis = 850),
        label = "liquidAccent"
    )
    val animatedSecondary by animateColorAsState(
        targetValue = state.secondaryGlowColor,
        animationSpec = tween(durationMillis = 850),
        label = "liquidSecondary"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070A12))
    ) {
        // Concept A: Full-bleed top artwork melting into #070A12
        LiquidHeroArtwork(
            queue = state.activeQueue,
            currentIndex = state.currentIndex,
            accentColor = animatedAccent,
            secondaryColor = animatedSecondary,
            isPlaying = state.isPlaying,
            onPageSettled = onSelectTrack,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.56f)
                .align(Alignment.TopCenter)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Floating Glass Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassIconCircle(
                        onClick = onBack,
                        tint = Color.White,
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back to Albums"
                    )
                    Row(
                        modifier = Modifier
                            .glassSurface(shape = RoundedCornerShape(20.dp), alpha = 0.56f)
                            .springClickable { showLibrarySheet = true }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = animatedAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = state.selectedFolder ?: "All Ambient",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassIconCircle(
                        onClick = onCycleSleepTimer,
                        tint = if (state.sleepTimerRemainingMs != null) animatedAccent else Color.White.copy(alpha = 0.85f),
                        icon = Icons.Rounded.Bedtime,
                        contentDescription = "Sleep Timer"
                    )
                    GlassIconCircle(
                        onClick = { showEqSheet = true },
                        tint = if (state.eqEnabled) animatedAccent else Color.White.copy(alpha = 0.85f),
                        icon = Icons.Rounded.Equalizer,
                        contentDescription = "Equalizer"
                    )
                    GlassIconCircle(
                        onClick = onPickFile,
                        tint = Color.White.copy(alpha = 0.85f),
                        icon = Icons.Rounded.FolderOpen,
                        contentDescription = "Open File"
                    )
                }
            }

            if (!state.hasAudioPermission && state.currentTrack == null) {
                Spacer(modifier = Modifier.weight(1f))
                PermissionOrEmptyCard(
                    title = "Lock in Music",
                    subtitle = "Grant audio access to scan your downloaded ambient collection (including YouTube Opus & WebM), or pick a file directly.",
                    primaryLabel = "Allow Audio Access",
                    onPrimaryClick = onRequestPermission,
                    secondaryLabel = "Open Audio File",
                    onSecondaryClick = onPickFile,
                    accentColor = animatedAccent
                )
                Spacer(modifier = Modifier.weight(1f))
            } else if (state.currentTrack == null && !state.isLoadingLibrary) {
                Spacer(modifier = Modifier.weight(1f))
                PermissionOrEmptyCard(
                    title = "No Ambient Tracks Found",
                    subtitle = "Add OPUS, WEBM, FLAC, MP3, or WAV files to Music or Downloads, then rescan.",
                    primaryLabel = "Rescan Library",
                    onPrimaryClick = onRescan,
                    secondaryLabel = "Open Audio File",
                    onSecondaryClick = onPickFile,
                    accentColor = animatedAccent
                )
                Spacer(modifier = Modifier.weight(1f))
            } else {
                Spacer(modifier = Modifier.weight(1f))

                // Lower Half: Badge + Favorite + Animated Track Info
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        state.currentTrack?.let { track ->
                            Box(
                                modifier = Modifier
                                    .glassSurface(shape = RoundedCornerShape(50), alpha = 0.54f)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = track.audioFormatBadge,
                                    color = animatedAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            val isFav = track.id in state.favoriteTrackIds
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .glassSurface(shape = CircleShape, alpha = 0.50f)
                                    .springClickable { onToggleFavorite(track.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFav) animatedAccent else Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    AnimatedContent(
                        targetState = state.currentTrack?.id,
                        transitionSpec = {
                            (fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 4 }) togetherWith
                                (fadeOut(tween(220)) + slideOutVertically(tween(220)) { -it / 4 })
                        },
                        label = "trackTitleTransition"
                    ) { _ ->
                        Column {
                            Text(
                                text = state.currentTrack?.title ?: "Loading...",
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${state.currentTrack?.artist ?: ""} • ${state.currentTrack?.album ?: ""}",
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Waveform Seekbar
                WaveformSeekBar(
                    bars = state.waveformBars,
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    accentColor = animatedAccent,
                    onSeekTo = onSeekTo
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Liquid Glass Transport Dock
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(shape = RoundedCornerShape(32.dp), alpha = 0.62f)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .springClickable(onClick = onToggleShuffle),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (state.isShuffleEnabled) animatedAccent else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .springClickable(onClick = onSkipPrevious),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFFF4F7FF))
                            .springClickable(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = state.isPlaying,
                            transitionSpec = {
                                (scaleIn(tween(180)) + fadeIn(tween(180))) togetherWith
                                    (scaleOut(tween(140)) + fadeOut(tween(140)))
                            },
                            label = "playPauseMorph"
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playing) "Pause" else "Play",
                                tint = Color(0xFF070A12),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .springClickable(onClick = onSkipNext),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .springClickable(onClick = onCycleRepeat),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.repeatMode == Player.REPEAT_MODE_ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            },
                            contentDescription = "Repeat",
                            tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) animatedAccent else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Status Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val queueLabel = if (state.activeQueue.isNotEmpty() && state.currentIndex >= 0) {
                        "${state.currentIndex + 1} / ${state.activeQueue.size}"
                    } else {
                        "0 / 0"
                    }
                    Text(
                        text = queueLabel,
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )

                    state.sleepTimerRemainingMs?.let { remaining ->
                        Text(
                            text = "Sleep ${AudioFormatFormatter.formatDuration(remaining)}",
                            color = animatedAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = if (state.crossfadeSeconds > 0) "Crossfade ${state.crossfadeSeconds}s" else "Gapless",
                        color = Color.White.copy(alpha = 0.48f),
                        fontSize = 12.sp
                    )
                }
            }
        }
    }

    if (showLibrarySheet) {
        LibraryBottomSheet(
            tracks = state.activeQueue,
            allTracks = state.tracks,
            folders = state.folders,
            favoriteIds = state.favoriteTrackIds,
            selectedFolder = state.selectedFolder,
            currentTrackId = state.currentTrack?.id,
            accentColor = animatedAccent,
            onSelectTrack = onSelectTrack,
            onSelectTrackById = onSelectTrackById,
            onSelectFolder = onSelectFolder,
            onToggleFavorite = onToggleFavorite,
            onRescan = onRescan,
            onPickFile = onPickFile,
            onDismiss = { showLibrarySheet = false }
        )
    }

    if (showEqSheet) {
        EqualizerBottomSheet(
            enabled = state.eqEnabled,
            presetName = state.eqPresetName,
            bass = state.eqBass,
            treble = state.eqTreble,
            bands = state.eqBands,
            crossfadeSeconds = state.crossfadeSeconds,
            accentColor = animatedAccent,
            onToggleEnabled = onEqToggle,
            onBassChange = onEqBassChange,
            onTrebleChange = onEqTrebleChange,
            onBandChange = onEqBandChange,
            onSelectPreset = onEqPresetSelect,
            onCrossfadeChange = onCrossfadeChange,
            onDismiss = { showEqSheet = false }
        )
    }
}

@Composable
private fun GlassIconCircle(
    onClick: () -> Unit,
    tint: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .glassSurface(shape = CircleShape, alpha = 0.56f)
            .springClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PermissionOrEmptyCard(
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String,
    onSecondaryClick: () -> Unit,
    accentColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(shape = RoundedCornerShape(28.dp), alpha = 0.65f)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = subtitle,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onPrimaryClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = Color(0xFF070A12)
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = primaryLabel, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onSecondaryClick,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = secondaryLabel, color = Color.White)
        }
    }
}
