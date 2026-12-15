package com.lockin.music.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.lockin.music.data.AudioTrack
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.absoluteValue

@Composable
fun LiquidHeroArtwork(
    queue: List<AudioTrack>,
    currentIndex: Int,
    accentColor: Color,
    secondaryColor: Color,
    isPlaying: Boolean,
    onPageSettled: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "breathingAura")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraPulse"
    )
    val auraScale = if (isPlaying) pulse else 0.92f

    if (queue.isEmpty()) {
        Box(modifier = modifier) {
            ProceduralNebulaArt(accentColor, secondaryColor, auraScale)
            VerticalMeltOverlay()
        }
        return
    }

    val safeIndex = currentIndex.coerceIn(0, queue.lastIndex)
    val pagerState = rememberPagerState(
        initialPage = safeIndex,
        pageCount = { queue.size }
    )

    // Sync external track changes (Next/Prev buttons, Library selection) -> Pager
    LaunchedEffect(safeIndex, queue.size) {
        if (pagerState.currentPage != safeIndex && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(
                page = safeIndex,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
            )
        }
    }

    // Sync user finger swipe -> PlayerViewModel
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (settled != safeIndex && settled in queue.indices) {
                    onPageSettled(settled)
                }
            }
    }

    Box(modifier = modifier) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val track = queue[page]
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = 1f + (pageOffset * 0.04f).coerceAtMost(0.06f)
                        scaleX = scale
                        scaleY = scale
                        alpha = (1f - pageOffset * 0.25f).coerceIn(0.6f, 1f)
                    }
            ) {
                ProceduralNebulaArt(accentColor, secondaryColor, auraScale)
                AsyncImage(
                    model = track.albumArtUri,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        VerticalMeltOverlay()
    }
}

@Composable
private fun VerticalMeltOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to Color(0xFF070A12).copy(alpha = 0.24f),
                    0.35f to Color.Transparent,
                    0.68f to Color(0xFF070A12).copy(alpha = 0.56f),
                    0.88f to Color(0xFF070A12).copy(alpha = 0.92f),
                    1.0f to Color(0xFF070A12)
                )
            )
    )
}

@Composable
private fun ProceduralNebulaArt(
    accentColor: Color,
    secondaryColor: Color,
    auraScale: Float
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090D16))
    ) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.52f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.32f, size.height * 0.35f),
                radius = size.maxDimension * 0.55f * auraScale
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryColor.copy(alpha = 0.45f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.72f, size.height * 0.48f),
                radius = size.maxDimension * 0.50f * auraScale
            )
        )
    }
}
