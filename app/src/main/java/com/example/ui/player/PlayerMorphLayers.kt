package com.example.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.TrackCover
import kotlin.math.roundToInt

/**
 * BeatWave's `InstallPlayerMorphLayers`: hosts the shared [PlayerLayoutRegistry] and
 * draws the elevated, continuously morphing album artwork overlay above both the floating
 * navigation bar and the expanding full-screen player container during `0.005f < progress < 0.995f`.
 *
 * Because the Mini Player hides its inline artwork and the Full Player hides its inline
 * artwork during the exact same `PlayerMorphMath.isMorphInFlight(progress)` window, the
 * album cover flies as ONE single physical object with zero duplication, clipping, or flicker.
 */
@Composable
fun InstallPlayerMorphLayers(
    sheetState: PlayerSheetState,
    registry: PlayerLayoutRegistry,
    coverUrl: String?,
    trackTitle: String?,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalPlayerLayoutRegistry provides registry,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            content()

            val progress = sheetState.progress
            if (PlayerMorphMath.isMorphInFlight(progress)) {
                PlayerArtworkMorphOverlay(
                    progress = progress,
                    registry = registry,
                    coverUrl = coverUrl,
                    trackTitle = trackTitle,
                    screenWidthPx = constraints.maxWidth.toFloat(),
                    screenHeightPx = constraints.maxHeight.toFloat(),
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(10f),
                )
            }
        }
    }
}

/**
 * BeatWave's `PlayerArtworkMorph`: smoothly interpolates the album artwork's position,
 * dimensions, corner radius, and elevation shadow from [PlayerLayoutRegistry.miniArtworkBounds]
 * to [PlayerLayoutRegistry.fullArtworkBounds].
 */
@Composable
fun PlayerArtworkMorphOverlay(
    progress: Float,
    registry: PlayerLayoutRegistry,
    coverUrl: String?,
    trackTitle: String?,
    screenWidthPx: Float,
    screenHeightPx: Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current

    val overlayAlpha = PlayerMorphMath.morphOverlayAlpha(progress)
    if (overlayAlpha <= 0.005f) return

    // Graceful default rects aligned to FloatingMiniPlayer (left) and PearFullBleedArtwork (top)
    val defaultMiniRect = with(density) {
        val artSize = 44.dp.toPx()
        val left = 27.dp.toPx()
        val bottom = screenHeightPx - 96.dp.toPx()
        Rect(left, bottom - artSize, left + artSize, bottom)
    }
    val defaultFullRect = Rect(
        left = 0f,
        top = 0f,
        right = screenWidthPx,
        bottom = (screenWidthPx / 0.76f).coerceAtMost(screenHeightPx * 0.68f),
    )

    val sourceRect = registry.miniArtworkBounds ?: defaultMiniRect
    val targetRect = registry.fullArtworkBounds ?: defaultFullRect

    val currentRect = PlayerMorphMath.lerpArtworkRect(sourceRect, targetRect, progress)
    val miniRadiusPx = if (registry.miniArtworkCornerRadiusPx > 0f) {
        registry.miniArtworkCornerRadiusPx
    } else {
        with(density) { 10.dp.toPx() }
    }
    val fullRadiusPx = if (registry.fullArtworkCornerRadiusPx > 0f) {
        registry.fullArtworkCornerRadiusPx
    } else {
        0f
    }
    val currentRadiusPx = PlayerMorphMath.artworkCornerRadiusPx(miniRadiusPx, fullRadiusPx, progress)
    val currentRadiusDp = with(density) { currentRadiusPx.toDp() }
    val widthDp = with(density) { currentRect.width.coerceAtLeast(1f).toDp() }
    val heightDp = with(density) { currentRect.height.coerceAtLeast(1f).toDp() }
    val artShape = RoundedCornerShape(currentRadiusDp)
    val elevationDp = ((4f + 16f * progress) * overlayAlpha).dp

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .offset { IntOffset(currentRect.left.roundToInt(), currentRect.top.roundToInt()) }
                .size(width = widthDp, height = heightDp)
                .graphicsLayer {
                    alpha = overlayAlpha
                    shape = artShape
                    clip = true
                    shadowElevation = elevationDp.toPx()
                    ambientShadowColor = Color.Black.copy(alpha = 0.35f * overlayAlpha)
                    spotShadowColor = Color.Black.copy(alpha = 0.45f * overlayAlpha)
                }
                .clip(artShape)
                .border(
                    width = 0.6.dp,
                    color = Color.White.copy(alpha = 0.22f * overlayAlpha),
                    shape = artShape,
                )
        ) {
            TrackCover(
                coverUrl = coverUrl,
                contentDescription = "${trackTitle ?: "Track"} album art",
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
