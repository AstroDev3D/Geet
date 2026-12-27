package com.example.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.TrackViewModel
import kotlin.math.roundToInt

/**
 * BeatWave's `BottomSheetPlayer` + `PlayerContainerMorph` host.
 *
 * Continuously morphs the full-screen player container out of the docked Mini Player pill's
 * measured root-coordinate bounds (`PlayerLayoutRegistry.miniPillBounds`) up to full-screen
 * bounds (`0..maxWidth`, `0..maxHeight`), interpolating corner radius from the pill radius
 * (`26.dp`) to the host display's real physical rounded corners (`ScreenCorners`).
 *
 * When `sheetState.isExpanded` (`progress >= 0.995f`), the container settles seamlessly to
 * full-screen with zero layout jump and handles interactive swipe-down dismissal right back
 * into the docked Mini Player pill.
 */
@Composable
fun BottomSheetPlayer(
    sheetState: PlayerSheetState,
    trackViewModel: TrackViewModel,
    onDismissed: () -> Unit,
    modifier: Modifier = Modifier,
    onGoToAlbum: ((String) -> Unit)? = null,
    onGoToArtist: ((String) -> Unit)? = null,
) {
    val progress = sheetState.progress
    if (progress <= 0.001f) return

    BackHandler(enabled = progress > 0.15f) {
        sheetState.collapseSoft(onFinished = onDismissed)
    }

    val registry = LocalPlayerLayoutRegistry.current
    val screenCorners = rememberScreenCorners()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenWidthPx = constraints.maxWidth.toFloat()
        val screenHeightPx = constraints.maxHeight.toFloat()

        // Dim scrim over underlying library content
        val scrimAlpha = PlayerMorphMath.backgroundScrimAlpha(progress)
        if (scrimAlpha > 0.004f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
            )
        }

        val fullRect = Rect(0f, 0f, screenWidthPx, screenHeightPx)
        val fallbackMiniRect = with(density) {
            val hPad = 14.dp.toPx()
            val pillHeight = 64.dp.toPx()
            val bottom = screenHeightPx - 88.dp.toPx()
            Rect(hPad, bottom - pillHeight, screenWidthPx - hPad, bottom)
        }
        val sourceRect = registry?.miniPillBounds ?: fallbackMiniRect
        val containerT = PlayerMorphMath.containerProgress(progress)
        val currentRect = if (progress >= 0.995f) {
            fullRect
        } else {
            PlayerMorphMath.lerpRect(sourceRect, fullRect, containerT)
        }

        val miniCornerPx = registry?.miniPillCornerRadiusPx?.takeIf { it > 0f }
            ?: with(density) { 26.dp.toPx() }
        val screenCornerPx = with(density) { screenCorners.maxCorner.toPx() }
        val currentCornerPx = PlayerMorphMath.containerCornerRadiusPx(
            miniRadiusPx = miniCornerPx,
            screenRadiusPx = screenCornerPx,
            progress = progress,
        )
        val cornerDp = with(density) { currentCornerPx.toDp() }
        val containerShape = RoundedCornerShape(cornerDp)

        val widthDp = with(density) { currentRect.width.coerceAtLeast(1f).toDp() }
        val heightDp = with(density) { currentRect.height.coerceAtLeast(1f).toDp() }
        val containerAlpha = if (progress >= 0.995f) 1f else PlayerMorphMath.containerAlpha(progress)
        val borderAlpha = ((1f - progress) * 0.34f * containerAlpha).coerceIn(0f, 0.34f)

        Box(
            modifier = Modifier
                .offset { IntOffset(currentRect.left.roundToInt(), currentRect.top.roundToInt()) }
                .size(width = widthDp, height = heightDp)
                .graphicsLayer {
                    alpha = containerAlpha
                    shape = containerShape
                    clip = true
                    shadowElevation = (16f * containerAlpha * (1f - progress * 0.5f)).dp.toPx()
                    ambientShadowColor = Color.Black.copy(alpha = 0.45f * containerAlpha)
                    spotShadowColor = Color.Black.copy(alpha = 0.65f * containerAlpha)
                }
                .clip(containerShape)
                .then(
                    if (borderAlpha > 0.01f) {
                        Modifier.border(0.8.dp, Color.White.copy(alpha = borderAlpha), containerShape)
                    } else {
                        Modifier
                    }
                )
        ) {
            PlayerV2(
                trackViewModel = trackViewModel,
                morphProgress = progress,
                sheetState = sheetState,
                onCollapse = {
                    sheetState.collapseSoft(onFinished = onDismissed)
                },
                onDismissed = onDismissed,
                onGoToAlbum = onGoToAlbum,
                onGoToArtist = onGoToArtist,
            )
        }
    }
}
