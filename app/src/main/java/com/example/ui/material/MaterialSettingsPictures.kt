package com.example.ui.material

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.example.data.settings.GeetSettingsState
import com.example.ui.settings.SettingsRoute
import com.example.ui.theme.ThemeMode
import com.example.ui.utils.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Live themed Compose `Canvas` miniature illustrations for Mornye v5.6.1 `Settings Places`
 * (`screens/settings/places/pictures`). Every picture reads live user settings and tints
 * strictly from `MaterialTheme.colorScheme` so toggling Light/Dark, Dynamic/Seed Color, AMOLED,
 * Equalizer, Skip Silence, or Cover Photo immediately repaints the tile AND the expanded header.
 */
@Composable
fun MaterialSettingsPlacePicture(
    route: SettingsRoute,
    settings: GeetSettingsState,
    themeMode: ThemeMode,
    eqEnabled: Boolean,
    eqGains: List<Float>,
    coverEnabled: Boolean,
    trackCount: Int,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current

    val eqAnim = eqGains.mapIndexed { idx, v ->
        animateFloatAsState(
            targetValue = if (eqEnabled) v else 0f,
            animationSpec = if (reduceMotion) tween(0) else spring(stiffness = 240f, dampingRatio = 0.72f),
            label = "tileEq$idx",
        ).value
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        when (route) {
            SettingsRoute.APPEARANCE -> drawAppearancePicture(scheme, themeMode)
            SettingsRoute.COVER_PHOTO -> drawCoverPhotoPicture(scheme, coverEnabled)
            SettingsRoute.LIQUID_GLASS -> drawGlassNotePicture(scheme)
            SettingsRoute.PLAYBACK_QUEUE -> drawPlaybackQueuePicture(scheme, settings.rememberShuffleRepeat)
            SettingsRoute.PLAYER_AUDIO -> drawEqualizerAudioPicture(scheme, eqEnabled, eqAnim, settings.skipSilence)
            SettingsRoute.LOCAL_LIBRARY -> drawLibraryPicture(scheme, trackCount)
            SettingsRoute.STORAGE_CACHE -> drawStoragePicture(scheme)
            SettingsRoute.PRIVACY_DATA -> drawPrivacyPicture(scheme)
            SettingsRoute.BACKUP_RESTORE -> drawBackupPicture(scheme)
            SettingsRoute.ABOUT -> drawAboutEmblemPicture(scheme)
            else -> drawAppearancePicture(scheme, themeMode)
        }
    }
}

private fun DrawScope.drawAppearancePicture(scheme: ColorScheme, themeMode: ThemeMode) {
    val w = size.width
    val h = size.height
    val phoneW = (h * 0.62f).coerceAtMost(w * 0.44f)
    val phoneH = h * 0.88f
    val left = w - phoneW - 14.dp.toPx()
    val top = h - phoneH + 10.dp.toPx()
    val phoneRect = androidx.compose.ui.geometry.Rect(left, top, left + phoneW, top + phoneH)
    val r = 18.dp.toPx()

    // Miniature phone frame showing live scheme surface & bars
    drawRoundRect(
        color = scheme.surfaceContainerHighest,
        topLeft = phoneRect.topLeft,
        size = phoneRect.size,
        cornerRadius = CornerRadius(r, r),
    )
    val inset = 5.dp.toPx()
    val screenTL = Offset(left + inset, top + inset)
    val screenSz = Size(phoneW - inset * 2f, phoneH - inset * 2f)
    val screenR = CornerRadius(r - 4.dp.toPx(), r - 4.dp.toPx())
    drawRoundRect(color = scheme.surface, topLeft = screenTL, size = screenSz, cornerRadius = screenR)

    // Opposite half diagonal split when following System theme (exact Mornye appearance_pictures.dart!)
    if (themeMode == ThemeMode.SYSTEM) {
        val clipP = Path().apply {
            moveTo(screenTL.x + screenSz.width * 0.58f, screenTL.y)
            lineTo(screenTL.x + screenSz.width, screenTL.y)
            lineTo(screenTL.x + screenSz.width, screenTL.y + screenSz.height)
            lineTo(screenTL.x + screenSz.width * 0.34f, screenTL.y + screenSz.height)
            close()
        }
        clipPath(clipP) {
            drawRoundRect(color = scheme.inverseSurface, topLeft = screenTL, size = screenSz, cornerRadius = screenR)
        }
    }

    // Mini hero card + floating pill nav inside phone preview
    val cardPad = 8.dp.toPx()
    val heroH = screenSz.height * 0.36f
    drawRoundRect(
        color = scheme.primaryContainer,
        topLeft = Offset(screenTL.x + cardPad, screenTL.y + cardPad * 1.4f),
        size = Size(screenSz.width - cardPad * 2f, heroH),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
    )
    drawCircle(
        color = scheme.primary,
        radius = 8.dp.toPx(),
        center = Offset(screenTL.x + screenSz.width - cardPad - 10.dp.toPx(), screenTL.y + cardPad * 1.4f + heroH - 4.dp.toPx()),
    )
    // Two mini quick-play rows
    repeat(2) { i ->
        val ry = screenTL.y + cardPad * 1.4f + heroH + 10.dp.toPx() + i * 16.dp.toPx()
        drawRoundRect(
            color = scheme.surfaceContainerHigh,
            topLeft = Offset(screenTL.x + cardPad, ry),
            size = Size(screenSz.width - cardPad * 2f, 11.dp.toPx()),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        )
    }
    // Mini floating pill bar
    drawRoundRect(
        color = scheme.primary,
        topLeft = Offset(screenTL.x + screenSz.width * 0.2f, screenTL.y + screenSz.height - 16.dp.toPx()),
        size = Size(screenSz.width * 0.6f, 9.dp.toPx()),
        cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
    )

    // Floating color swatches beside phone
    val swatches = listOf(scheme.primary, scheme.tertiary, scheme.secondaryContainer)
    swatches.forEachIndexed { idx, col ->
        val cx = left - 26.dp.toPx() - (idx * 16.dp.toPx())
        val cy = h * 0.68f - idx * 14.dp.toPx()
        if (cx > 12.dp.toPx()) {
            val shape = if (idx == 0) SoftShape.COOKIE12 else if (idx == 1) SoftShape.CLOVER else SoftShape.CIRCLE
            drawPath(buildSoftShapePath(Offset(cx, cy), (12 - idx * 1.5f).dp.toPx(), shape), col)
        }
    }
}

private fun DrawScope.drawCoverPhotoPicture(scheme: ColorScheme, enabled: Boolean) {
    val w = size.width
    val h = size.height
    val cx = w * 0.72f
    val cy = h * 0.36f
    val bw = w * 0.66f
    val bh = h * 0.44f
    val alpha = if (enabled) 1f else 0.35f
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                scheme.primary.copy(alpha = 0.65f * alpha),
                scheme.tertiary.copy(alpha = 0.8f * alpha),
                Color.Transparent,
            ),
            startX = cx - bw * 0.6f,
            endX = cx + bw * 0.6f,
        ),
        topLeft = Offset(cx - bw * 0.5f, cy - bh * 0.5f),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
    )
    // Soft sun / hills horizon silhouette
    drawCircle(
        color = scheme.onPrimaryContainer.copy(alpha = 0.55f * alpha),
        radius = 10.dp.toPx(),
        center = Offset(cx - 10.dp.toPx(), cy - 6.dp.toPx()),
    )
}

private fun DrawScope.drawGlassNotePicture(scheme: ColorScheme) {
    val cx = size.width * 0.74f
    val cy = size.height * 0.34f
    drawCircle(color = scheme.primary.copy(alpha = 0.25f), radius = 34.dp.toPx(), center = Offset(cx - 12.dp.toPx(), cy + 8.dp.toPx()))
    drawCircle(color = scheme.tertiary.copy(alpha = 0.35f), radius = 24.dp.toPx(), center = Offset(cx + 12.dp.toPx(), cy - 6.dp.toPx()))
    drawCircle(color = scheme.surfaceContainerLowest.copy(alpha = 0.65f), radius = 22.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
}

private fun DrawScope.drawPlaybackQueuePicture(scheme: ColorScheme, rememberState: Boolean) {
    val startX = size.width * 0.52f
    val rowW = size.width * 0.44f
    val rowH = 14.dp.toPx()
    repeat(3) { idx ->
        val y = 18.dp.toPx() + idx * 20.dp.toPx()
        val isTop = idx == 0
        drawRoundRect(
            color = if (isTop) scheme.primary else scheme.surfaceContainerHighest,
            topLeft = Offset(startX + (if (isTop) 0f else 8.dp.toPx()), y),
            size = Size(rowW - (if (isTop) 0f else 8.dp.toPx()), rowH),
            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
        )
        drawCircle(
            color = if (isTop) scheme.onPrimary else scheme.primary.copy(alpha = if (rememberState) 0.9f else 0.45f),
            radius = 3.5.dp.toPx(),
            center = Offset(startX + (if (isTop) 9.dp.toPx() else 16.dp.toPx()), y + rowH * 0.5f),
        )
    }
}

private fun DrawScope.drawEqualizerAudioPicture(
    scheme: ColorScheme,
    eqEnabled: Boolean,
    gains: List<Float>,
    skipSilence: Boolean,
) {
    val w = size.width
    val h = size.height
    val startX = 18.dp.toPx()
    val endX = w - 18.dp.toPx()
    val midY = h * 0.38f
    val safe = if (gains.size >= 5) gains else List(5) { if (eqEnabled) (if (it == 0) 4f else if (it == 4) 3f else 0f) else 0f }
    val pts = safe.mapIndexed { idx, db ->
        Offset(
            x = startX + (idx.toFloat() / 4f) * (endX - startX),
            y = midY - (db / 12f) * (h * 0.22f),
        )
    }
    val path = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        for (i in 0 until pts.lastIndex) {
            val mid = (pts[i].x + pts[i + 1].x) * 0.5f
            cubicTo(mid, pts[i].y, mid, pts[i + 1].y, pts[i + 1].x, pts[i + 1].y)
        }
    }
    val col = if (eqEnabled) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.5f)
    drawPath(path, col.copy(alpha = 0.2f), style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round))
    drawPath(path, col, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
    pts.forEach { pt ->
        drawCircle(col, radius = 3.5.dp.toPx(), center = pt)
    }
    if (skipSilence) {
        drawCircle(scheme.tertiary, radius = 4.dp.toPx(), center = Offset(w - 18.dp.toPx(), 16.dp.toPx()))
    }
}

private fun DrawScope.drawLibraryPicture(scheme: ColorScheme, trackCount: Int) {
    val cols = 4
    val card = 26.dp.toPx()
    val gap = 6.dp.toPx()
    val startX = size.width - (cols * card + (cols - 1) * gap) - 16.dp.toPx()
    val startY = 18.dp.toPx()
    val palette = listOf(scheme.primary, scheme.tertiary, scheme.secondary, scheme.primaryContainer)
    for (r in 0..1) {
        for (c in 0 until cols) {
            val idx = r * cols + c
            val x = startX + c * (card + gap)
            val y = startY + r * (card + gap)
            if (x > size.width * 0.36f) {
                val activeAlpha = if (trackCount > 0 || idx < 4) 0.85f else 0.35f
                drawRoundRect(
                    color = palette[idx % palette.size].copy(alpha = activeAlpha),
                    topLeft = Offset(x, y),
                    size = Size(card, card),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                )
            }
        }
    }
}

private fun DrawScope.drawStoragePicture(scheme: ColorScheme) {
    val w = size.width
    val h = size.height
    val barW = w * 0.72f
    val startX = (w - barW) * 0.5f
    val y = h * 0.32f
    val barH = 12.dp.toPx()
    drawRoundRect(scheme.surfaceContainerHighest, Offset(startX, y), Size(barW, barH), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
    drawRoundRect(scheme.primary, Offset(startX, y), Size(barW * 0.48f, barH), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
    drawRoundRect(scheme.tertiary, Offset(startX + barW * 0.51f, y), Size(barW * 0.22f, barH), CornerRadius(6.dp.toPx(), 6.dp.toPx()))
}

private fun DrawScope.drawPrivacyPicture(scheme: ColorScheme) {
    val cx = size.width * 0.74f
    val cy = size.height * 0.32f
    val shield = buildSoftShapePath(Offset(cx, cy), 26.dp.toPx(), SoftShape.PUFF)
    drawPath(shield, scheme.primaryContainer)
    drawCircle(scheme.primary, radius = 9.dp.toPx(), center = Offset(cx, cy))
}

private fun DrawScope.drawBackupPicture(scheme: ColorScheme) {
    val cx = size.width * 0.74f
    val cy = size.height * 0.34f
    drawRoundRect(scheme.secondaryContainer, Offset(cx - 24.dp.toPx(), cy - 12.dp.toPx()), Size(48.dp.toPx(), 24.dp.toPx()), CornerRadius(12.dp.toPx(), 12.dp.toPx()))
    drawCircle(scheme.primary, radius = 6.dp.toPx(), center = Offset(cx - 10.dp.toPx(), cy))
    drawCircle(scheme.tertiary, radius = 6.dp.toPx(), center = Offset(cx + 10.dp.toPx(), cy))
}

private fun DrawScope.drawAboutEmblemPicture(scheme: ColorScheme) {
    val cx = size.width * 0.74f
    val cy = size.height * 0.32f
    val path = buildSoftShapePath(Offset(cx, cy), 28.dp.toPx(), SoftShape.COOKIE12)
    drawPath(path, scheme.primary)
    drawCircle(scheme.onPrimary, radius = 7.dp.toPx(), center = Offset(cx, cy))
}
