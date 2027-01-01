package com.example.ui.material

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.data.settings.GeetSettingsState
import com.example.ui.settings.SettingsRoute
import com.example.ui.theme.ThemeMode
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private class PictureDrawScratch {
    val shapePath = Path()
    val clipPath = Path()
    val auxPath = Path()
    val boldTypeface: Typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    val normalTypeface: Typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = boldTypeface }
    val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = boldTypeface
        textAlign = Paint.Align.CENTER
    }
}

private fun resampleToFiveBands(source: List<Float>): FloatArray {
    val out = FloatArray(5)
    if (source.isEmpty()) return out
    if (source.size == 1) {
        val v = source[0].takeIf { it.isFinite() } ?: 0f
        out.fill(v)
        return out
    }
    for (i in 0 until 5) {
        val pos = (i / 4f) * (source.size - 1)
        val lo = pos.toInt().coerceIn(0, source.lastIndex)
        val hi = (lo + 1).coerceIn(0, source.lastIndex)
        val a = source[lo].takeIf { it.isFinite() } ?: 0f
        val b = source[hi].takeIf { it.isFinite() } ?: 0f
        out[i] = a + (b - a) * (pos - lo)
    }
    return out
}

/**
 * Live continuously animated Compose `Canvas` illustrations matching Mornye v5.6.1
 * `screens/settings/places/pictures`:
 * - Reads `LocalPlaceMotion.current?.nowSec` strictly inside `Canvas` draw scope (zero recompositions).
 * - Morphs cleanly when switching `PlaceTabs` (`activeTabIndex`).
 * - Reflects REAL `TrackViewModel` facts (`eqEnabled`, `eqGains`, `trackCount`, `sampleRateHz`, `versionName`).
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
    activeTabIndex: Int = 0,
    sampleRateHz: Int? = null,
    versionName: String = "",
    openProgress: Float = 0f,
) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val motion = LocalPlaceMotion.current
    val scratch = remember { PictureDrawScratch() }

    if (route == SettingsRoute.PLAYER_AUDIO && activeTabIndex == 0) {
        SoundEqualizerPlacePicture(
            scheme = scheme,
            eqEnabled = eqEnabled,
            eqGains = eqGains,
            skipSilence = settings.skipSilence,
            openProgress = openProgress,
            scratch = scratch,
            modifier = modifier,
        )
        return
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val now = if (reduceMotion) 0f else (motion?.nowSec?.floatValue ?: 0f)
        val open = openProgress.coerceIn(0f, 1f)
        when (route) {
            SettingsRoute.APPEARANCE -> drawAppearancePicture(scheme, themeMode, now, activeTabIndex, open, scratch)
            SettingsRoute.COVER_PHOTO -> drawCoverPhotoPicture(scheme, coverEnabled, now, scratch)
            SettingsRoute.LYRICS -> drawLyricsPicture(scheme, settings, now, activeTabIndex, scratch)
            SettingsRoute.LIQUID_GLASS -> drawGlassNotePicture(scheme, now)
            SettingsRoute.PLAYBACK_QUEUE -> {
                if (activeTabIndex == 1) drawPlaybackControlsPicture(scheme, settings.seekIntervalSeconds, now, scratch)
                else drawPlaybackUpNextPicture(scheme, settings.rememberShuffleRepeat, now, scratch)
            }
            SettingsRoute.PLAYER_AUDIO -> drawAudioOutputPicture(scheme, sampleRateHz, now, scratch)
            SettingsRoute.LOCAL_LIBRARY -> {
                if (activeTabIndex == 1) drawLibraryDisplayPicture(scheme, settings, trackCount, now, scratch)
                else drawLibraryPicture(scheme, trackCount, now, scratch)
            }
            SettingsRoute.STORAGE_CACHE -> drawStoragePicture(scheme, trackCount, now, scratch)
            SettingsRoute.PRIVACY_DATA -> drawPrivacyPicture(scheme, now, scratch)
            SettingsRoute.BACKUP_RESTORE -> drawBackupPicture(scheme, now, scratch)
            SettingsRoute.ABOUT -> drawAboutEmblemPicture(scheme, versionName, now, scratch)
            else -> drawAppearancePicture(scheme, themeMode, now, activeTabIndex, open, scratch)
        }
    }
}

@Composable
private fun SoundEqualizerPlacePicture(
    scheme: ColorScheme,
    eqEnabled: Boolean,
    eqGains: List<Float>,
    skipSilence: Boolean,
    openProgress: Float,
    scratch: PictureDrawScratch,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current.coerceIn(0.5f, 2f)
    val motion = LocalPlaceMotion.current
    val resampled = remember(eqGains) { resampleToFiveBands(eqGains) }
    val spec = if (reduceMotion) snap() else spring<Float>(stiffness = 240f * animSpeed, dampingRatio = 0.72f)
    val b0 = animateFloatAsState(if (eqEnabled) resampled[0] else 0f, spec, label = "tileEq0")
    val b1 = animateFloatAsState(if (eqEnabled) resampled[1] else 0f, spec, label = "tileEq1")
    val b2 = animateFloatAsState(if (eqEnabled) resampled[2] else 0f, spec, label = "tileEq2")
    val b3 = animateFloatAsState(if (eqEnabled) resampled[3] else 0f, spec, label = "tileEq3")
    val b4 = animateFloatAsState(if (eqEnabled) resampled[4] else 0f, spec, label = "tileEq4")
    val animatedBands = remember(b0, b1, b2, b3, b4) { listOf(b0, b1, b2, b3, b4) }

    Canvas(modifier = modifier.fillMaxSize()) {
        val now = if (reduceMotion) 0f else (motion?.nowSec?.floatValue ?: 0f)
        drawSoundEqualizerPicture(scheme, eqEnabled, animatedBands, skipSilence, now, openProgress.coerceIn(0f, 1f), scratch)
    }
}

private fun mornyeBeat(i: Int, time: Float): Float =
    0.34f + 0.66f * abs(sin(i * 1.7f + time * 2.7f) * sin(i * 0.63f - time * 1.6f + 2f))

private val APPEARANCE_CYCLE = listOf(SoftShape.COOKIE9, SoftShape.CLOVER, SoftShape.FLOWER, SoftShape.SUN)
private val APPEARANCE_SWATCH_SHAPES = listOf(SoftShape.COOKIE12, SoftShape.CLOVER, SoftShape.FLOWER)
private val COVER_PHOTO_SHAPES = listOf(
    SoftShape.ROUND_SQUARE,
    SoftShape.CLOVER,
    SoftShape.COOKIE9,
    SoftShape.FLOWER,
    SoftShape.PUFF,
    SoftShape.COOKIE6,
)
private val LYRICS_SOURCES_SHAPES = listOf(SoftShape.COOKIE9, SoftShape.CLOVER, SoftShape.FLOWER)
private val LIBRARY_SHAPES = listOf(SoftShape.ROUND_SQUARE, SoftShape.COOKIE9, SoftShape.CLOVER, SoftShape.FLOWER)
private val STORAGE_BUBBLES = listOf(SoftShape.SUN, SoftShape.CLOVER, SoftShape.COOKIE6, SoftShape.FLOWER)
private val STORAGE_ANGLES = floatArrayOf(-2.6f, -0.45f, 2.7f, 0.45f)
private val ABOUT_CYCLE = listOf(SoftShape.COOKIE9, SoftShape.CLOVER, SoftShape.SUN, SoftShape.FLOWER)
private val EQ_LEVEL_BUCKETS = floatArrayOf(1.0f, 0.46f, 0.72f)
private val READING_SAMPLE_LINES = listOf(
    "Paper boats on the evening tide",
    "Carry my name to the other side",
    "Lanterns drift in the amber rain",
    "Calling softly through the pane",
)
private val LANGUAGE_SAMPLE_LINES = listOf(
    Pair("夜の海を渡る灯り", "Yoru no umi o wataru akari"),
    Pair("새벽 바람 속에 노래해", "Saebyeok baram soge noraehae"),
    Pair("दिल की धुन में खो जाएँ", "Dil ki dhun mein kho jaayein"),
)

private fun DrawScope.drawAppearancePicture(
    scheme: ColorScheme,
    themeMode: ThemeMode,
    now: Float,
    tab: Int,
    open: Float,
    scratch: PictureDrawScratch,
) {
    val w = size.width
    val h = size.height
    if (tab == 1) {
        val textCenterX = w * 0.27f
        val textCenterY = h * 0.44f
        drawCenteredText(scratch, textCenterX, textCenterY + 26.dp.toPx(), "Aa", 68.dp.toPx(), scheme.onPrimaryContainer)

        val trackW = (w * 0.44f).coerceAtMost(210.dp.toPx())
        val trackH = 44.dp.toPx()
        val trackLeft = (w * 0.49f).coerceAtMost(w - trackW - 18.dp.toPx())
        val trackTop = h * 0.44f - trackH * 0.5f
        drawRoundRect(
            color = scheme.inverseSurface.copy(alpha = 0.88f),
            topLeft = Offset(trackLeft, trackTop),
            size = Size(trackW, trackH),
            cornerRadius = CornerRadius(trackH * 0.5f, trackH * 0.5f),
        )
        repeat(4) { i ->
            val dx = trackLeft + trackW * (0.2f + i * 0.2f)
            val dy = trackTop + trackH * 0.5f + sin(now * 2.5f + i * 1.1f) * 3.dp.toPx()
            drawCircle(
                color = scheme.inverseOnSurface.copy(alpha = 0.28f),
                radius = 3.2.dp.toPx(),
                center = Offset(dx, dy),
            )
        }
        val slideT = (sin(now * 1.1f) * 0.5f + 0.5f)
        val puckR = trackH * 0.42f
        val puckX = trackLeft + puckR + 6.dp.toPx() + slideT * (trackW - puckR * 2f - 12.dp.toPx())
        val puckY = trackTop + trackH * 0.5f
        val st = (now * 0.45f) % APPEARANCE_CYCLE.size
        val idxA = abs(floor(st).toInt()) % APPEARANCE_CYCLE.size
        val idxB = (idxA + 1) % APPEARANCE_CYCLE.size
        val frac = (st - floor(st)).coerceIn(0f, 1f)
        drawPath(
            path = buildSoftShapePathInto(
                scratch.shapePath,
                Offset(puckX, puckY),
                puckR,
                APPEARANCE_CYCLE[idxA],
                APPEARANCE_CYCLE[idxB],
                frac * frac * (3f - 2f * frac),
                rotationRad = now * 0.6f,
            ),
            color = lerp(scheme.primary, scheme.tertiary, slideT),
        )
        return
    }

    val phoneW = (h * (0.64f + 0.04f * open)).coerceAtMost(w * 0.44f)
    val phoneH = h * (0.94f + 0.04f * open)
    val tileLeft = w - phoneW - 46.dp.toPx()
    val headLeft = (w - phoneW) * 0.5f
    val safeLeft = (tileLeft + (headLeft - tileLeft) * open).coerceAtLeast(w * 0.40f * (1f - open))
    val top = h - phoneH + (12f - 2f * open).dp.toPx()
    val r = (18f + 4f * open).dp.toPx()

    drawRoundRect(
        color = Color(0xFF141318),
        topLeft = Offset(safeLeft, top),
        size = Size(phoneW, phoneH),
        cornerRadius = CornerRadius(r, r),
    )
    val inset = 4.5.dp.toPx()
    val sTL = Offset(safeLeft + inset, top + inset)
    val sSz = Size((phoneW - inset * 2f).coerceAtLeast(1f), (phoneH - inset * 2f).coerceAtLeast(1f))
    val sR = CornerRadius((r - 4.dp.toPx()).coerceAtLeast(4f), (r - 4.dp.toPx()).coerceAtLeast(4f))
    drawRoundRect(color = scheme.surface, topLeft = sTL, size = sSz, cornerRadius = sR)

    scratch.clipPath.reset()
    scratch.clipPath.addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(sTL, sSz), sR))
    clipPath(scratch.clipPath) {
        if (themeMode == ThemeMode.SYSTEM) {
            scratch.auxPath.reset()
            scratch.auxPath.moveTo(sTL.x + sSz.width * 0.60f, sTL.y)
            scratch.auxPath.lineTo(sTL.x + sSz.width, sTL.y)
            scratch.auxPath.lineTo(sTL.x + sSz.width, sTL.y + sSz.height)
            scratch.auxPath.lineTo(sTL.x + sSz.width * 0.34f, sTL.y + sSz.height)
            scratch.auxPath.close()
            clipPath(scratch.auxPath) {
                drawRect(color = scheme.inverseSurface, topLeft = sTL, size = sSz)
            }
        }

        val u = sSz.width / 120f
        val pad = 9f * u
        val greetPaint = scratch.paint
        greetPaint.color = scheme.onSurface.toArgb()
        greetPaint.textSize = (10.5f * u).coerceIn(7.dp.toPx(), 13.dp.toPx())
        greetPaint.typeface = scratch.boldTypeface
        greetPaint.textAlign = Paint.Align.LEFT
        drawContext.canvas.nativeCanvas.drawText("Good evening", sTL.x + pad, sTL.y + 18f * u, greetPaint)

        val heroTop = sTL.y + 26f * u
        val heroW = (sSz.width - pad * 2f).coerceAtLeast(10f)
        val heroH = heroW * 0.88f
        drawRoundRect(
            color = scheme.surfaceContainerHigh,
            topLeft = Offset(sTL.x + pad, heroTop),
            size = Size(heroW, heroH),
            cornerRadius = CornerRadius(14f * u, 14f * u),
        )
        val breathe = 1f + sin(now * 1.9f) * 0.06f
        val blobCenter = Offset(sTL.x + pad + heroW * 0.38f, heroTop + heroH * 0.44f)
        drawPath(
            path = buildSoftShapePathInto(
                out = scratch.shapePath,
                center = blobCenter,
                radius = heroW * 0.28f * breathe,
                from = SoftShape.COOKIE9,
                to = SoftShape.CLOVER,
                fraction = (sin(now * 0.7f) * 0.5f + 0.5f),
                rotationRad = now * 0.24f,
            ),
            color = scheme.primary.copy(alpha = 0.78f),
        )
        val goldCenter = Offset(sTL.x + pad + heroW * 0.74f, heroTop + heroH * 0.30f)
        drawCircle(
            color = Color(0xFFD2C46E),
            radius = heroW * 0.14f * (1f + sin(now * 1.5f + 1.2f) * 0.05f),
            center = goldCenter,
        )
        val fabR = 16f * u
        val fabCenter = Offset(sTL.x + pad + heroW * 0.86f, heroTop + heroH * 0.86f)
        drawPath(
            path = buildSoftShapePathInto(scratch.shapePath, fabCenter, fabR, SoftShape.COOKIE12, rotationRad = now * 0.30f),
            color = scheme.primary,
        )
        scratch.auxPath.reset()
        scratch.auxPath.moveTo(fabCenter.x - fabR * 0.22f, fabCenter.y - fabR * 0.30f)
        scratch.auxPath.lineTo(fabCenter.x + fabR * 0.34f, fabCenter.y)
        scratch.auxPath.lineTo(fabCenter.x - fabR * 0.22f, fabCenter.y + fabR * 0.30f)
        scratch.auxPath.close()
        drawPath(scratch.auxPath, scheme.onPrimary)

        val lineY = heroTop + heroH + 10f * u
        drawRoundRect(
            color = scheme.onSurface.copy(alpha = 0.78f),
            topLeft = Offset(sTL.x + pad, lineY),
            size = Size(heroW * 0.68f, 6f * u),
            cornerRadius = CornerRadius(3f * u, 3f * u),
        )
        drawRoundRect(
            color = scheme.onSurfaceVariant.copy(alpha = 0.45f),
            topLeft = Offset(sTL.x + pad, lineY + 10f * u),
            size = Size(heroW * 0.44f, 4.5f * u),
            cornerRadius = CornerRadius(2.5f * u, 2.5f * u),
        )
        drawRoundRect(
            color = scheme.surfaceContainerHighest,
            topLeft = Offset(sTL.x + sSz.width * 0.16f, sTL.y + sSz.height - 16f * u),
            size = Size(sSz.width * 0.68f, 9f * u),
            cornerRadius = CornerRadius(9f * u, 9f * u),
        )
    }

    if (open > 0.15f) {
        val swatchAlpha = ((open - 0.15f) / 0.55f).coerceIn(0f, 1f)
        val swatches = arrayOf(scheme.primary, scheme.tertiary, scheme.secondary)
        for (idx in swatches.indices) {
            val cx = safeLeft - 28.dp.toPx() - idx * 24.dp.toPx()
            val bob = sin(now * 1.6f + idx * 1.4f) * 3.dp.toPx()
            val cy = h * 0.60f - idx * 18.dp.toPx() + bob
            if (cx > 18.dp.toPx()) {
                drawPath(
                    path = buildSoftShapePathInto(
                        scratch.shapePath,
                        Offset(cx, cy),
                        (12 - idx * 1.5f).dp.toPx(),
                        APPEARANCE_SWATCH_SHAPES[idx],
                        rotationRad = now * 0.22f * if (idx % 2 == 0) 1f else -1f,
                    ),
                    color = swatches[idx].copy(alpha = swatchAlpha),
                )
            }
        }
    }
}

private fun DrawScope.drawCoverPhotoPicture(
    scheme: ColorScheme,
    enabled: Boolean,
    now: Float,
    scratch: PictureDrawScratch,
) {
    val w = size.width
    val h = size.height
    val cols = 3
    val rows = 2
    val gap = 6.dp.toPx()
    val card = ((min(w * 0.62f, h * 0.60f) - gap) / 2f).coerceIn(18.dp.toPx(), 42.dp.toPx())
    val gridW = cols * card + (cols - 1) * gap
    val startX = w - gridW - 14.dp.toPx()
    val startY = (h * 0.14f)
    val alpha = if (enabled) 1f else 0.35f
    val colors = arrayOf(
        scheme.primary,
        scheme.tertiary,
        scheme.secondary,
        scheme.primaryContainer,
        scheme.secondaryContainer,
        scheme.tertiaryContainer,
    )
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val idx = r * cols + c
            val cx = startX + c * (card + gap) + card * 0.5f
            val cy = startY + r * (card + gap) + card * 0.5f + sin(now * 1.4f + idx) * 1.8.dp.toPx()
            drawPath(
                path = buildSoftShapePathInto(
                    scratch.shapePath,
                    Offset(cx, cy),
                    card * 0.52f,
                    COVER_PHOTO_SHAPES[idx],
                    rotationRad = now * 0.1f * if (idx % 2 == 0) 1f else -1f,
                ),
                color = colors[idx].copy(alpha = 0.88f * alpha),
            )
        }
    }
}

private fun DrawScope.drawLyricsPicture(
    scheme: ColorScheme,
    settings: GeetSettingsState,
    now: Float,
    tab: Int,
    scratch: PictureDrawScratch,
) {
    when (tab) {
        1 -> drawLyricsLanguagePicture(scheme, settings.lyricsShowRomanization, now, scratch)
        2 -> drawLyricsSourcesPicture(scheme, settings, now, scratch)
        else -> drawLyricsReadingPicture(scheme, settings, now, scratch)
    }
}

private fun DrawScope.drawLyricsReadingPicture(
    scheme: ColorScheme,
    settings: GeetSettingsState,
    now: Float,
    scratch: PictureDrawScratch,
) {
    val w = size.width
    val h = size.height
    val isHeader = h > 165.dp.toPx()
    val beat = 3.4f
    val rawTime = now / beat
    val sungIdx = floor(rawTime).toInt()
    val offsetShift = (settings.lyricsOffsetMs / 1000f) / beat
    val lineFrac = ((rawTime - sungIdx) * 1.25f - offsetShift).coerceIn(0f, 1f)

    val baseSp = min(h * 0.145f, w * 0.080f).coerceIn(13.dp.toPx(), 24.dp.toPx())
    val scaleFactor = if (isHeader) settings.lyricsTextScale.coerceIn(0.75f, 1.50f) else 1.0f
    val textSizePx = (baseSp * scaleFactor).coerceIn(11.dp.toPx(), 30.dp.toPx())
    val leading = textSizePx * 1.28f
    val marginX = if (isHeader) 22.dp.toPx() else 16.dp.toPx()
    val showCard = isHeader && settings.playerShowLyricLine
    val bottomCut = if (showCard) h - 68.dp.toPx() else h - 22.dp.toPx()

    val paint = scratch.paint
    paint.textSize = textSizePx
    paint.typeface = scratch.boldTypeface
    paint.textAlign = Paint.Align.LEFT

    val startY = h * (if (isHeader) 0.28f else 0.26f)
    val visibleRows = if (isHeader) 3 else 2
    for (row in 0 until visibleRows) {
        val lineIndex = (sungIdx + row).mod(READING_SAMPLE_LINES.size)
        val line = READING_SAMPLE_LINES[lineIndex]
        val y = startY + row * leading
        if (y > bottomCut) continue

        val words = line.split(" ")
        var x = marginX
        val maxLineW = w - marginX * 2f
        for ((wIdx, word) in words.withIndex()) {
            val token = if (wIdx < words.lastIndex) "$word " else word
            val wordW = paint.measureText(token)
            if (x + wordW > marginX + maxLineW && wIdx > 0) break
            val alpha = when (row) {
                0 -> {
                    val lit = ((lineFrac * words.size) - wIdx).coerceIn(0f, 1f)
                    0.34f + 0.66f * lit
                }
                1 -> 0.42f
                else -> 0.24f
            }
            paint.color = scheme.onSurface.copy(alpha = alpha).toArgb()
            drawContext.canvas.nativeCanvas.drawText(token, x, y, paint)
            x += wordW
        }
    }

    if (showCard) {
        val cardW = min(w - 28.dp.toPx(), 320.dp.toPx())
        val cardH = 44.dp.toPx()
        val cardX = (w - cardW) * 0.5f
        val cardY = h - cardH - 12.dp.toPx()
        drawRoundRect(
            color = scheme.surfaceContainerLowest.copy(alpha = 0.94f),
            topLeft = Offset(cardX, cardY),
            size = Size(cardW, cardH),
            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
        )
        val artSz = 28.dp.toPx()
        drawRoundRect(
            color = scheme.primary,
            topLeft = Offset(cardX + 8.dp.toPx(), cardY + (cardH - artSz) * 0.5f),
            size = Size(artSz, artSz),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        )
        val snippet = READING_SAMPLE_LINES[sungIdx.mod(READING_SAMPLE_LINES.size)]
        paint.color = scheme.onSurface.toArgb()
        paint.textSize = 12.5.dp.toPx()
        val availTextW = cardW - 86.dp.toPx()
        val clipped = if (paint.measureText(snippet) > availTextW) {
            var end = snippet.length
            while (end > 4 && paint.measureText(snippet.substring(0, end) + "…") > availTextW) {
                end--
            }
            snippet.substring(0, end) + "…"
        } else {
            snippet
        }
        drawContext.canvas.nativeCanvas.drawText(
            clipped,
            cardX + 46.dp.toPx(),
            cardY + cardH * 0.5f + 4.5.dp.toPx(),
            paint,
        )
        val barW = 3.2.dp.toPx()
        val barH = 13.dp.toPx()
        val bx = cardX + cardW - 22.dp.toPx()
        val by = cardY + (cardH - barH) * 0.5f
        drawRoundRect(scheme.onSurface, Offset(bx, by), Size(barW, barH), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
        drawRoundRect(scheme.onSurface, Offset(bx + 6.dp.toPx(), by), Size(barW, barH), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
    }
}

private fun DrawScope.drawLyricsLanguagePicture(
    scheme: ColorScheme,
    showRomanization: Boolean,
    now: Float,
    scratch: PictureDrawScratch,
) {
    val w = size.width
    val h = size.height
    val idx = floor(now / 3.2f).toInt().mod(LANGUAGE_SAMPLE_LINES.size)
    val (scriptLine, romanized) = LANGUAGE_SAMPLE_LINES[idx]
    val nextScript = LANGUAGE_SAMPLE_LINES[(idx + 1).mod(LANGUAGE_SAMPLE_LINES.size)].first

    val mainSize = min(h * 0.14f, w * 0.072f).coerceIn(16.dp.toPx(), 26.dp.toPx())
    val subSize = (mainSize * 0.60f).coerceIn(11.dp.toPx(), 16.dp.toPx())
    val marginX = 22.dp.toPx()
    val cy = h * (if (showRomanization) 0.44f else 0.50f)

    val paint = scratch.paint
    paint.textAlign = Paint.Align.LEFT
    paint.color = scheme.onSurface.toArgb()
    paint.textSize = mainSize
    paint.typeface = scratch.boldTypeface
    drawContext.canvas.nativeCanvas.drawText(scriptLine, marginX, cy, paint)

    if (showRomanization) {
        paint.color = scheme.primary.copy(alpha = 0.90f).toArgb()
        paint.textSize = subSize
        paint.typeface = scratch.normalTypeface
        drawContext.canvas.nativeCanvas.drawText(romanized, marginX, cy + mainSize * 0.96f, paint)
    }

    paint.color = scheme.onSurfaceVariant.copy(alpha = 0.36f).toArgb()
    paint.textSize = mainSize * 0.88f
    paint.typeface = scratch.boldTypeface
    drawContext.canvas.nativeCanvas.drawText(nextScript, marginX, cy + mainSize * (if (showRomanization) 2.25f else 1.45f), paint)
}

private fun DrawScope.drawLyricsSourcesPicture(
    scheme: ColorScheme,
    settings: GeetSettingsState,
    now: Float,
    scratch: PictureDrawScratch,
) {
    val w = size.width
    val h = size.height
    val letters = arrayOf("Z", "L", "P")
    val enabledArr = booleanArrayOf(
        settings.lyricsEnableZarzLrc,
        settings.lyricsEnableLrcLib,
        settings.lyricsEnableLyricsPlus,
    )
    val fills = arrayOf(scheme.primaryContainer, scheme.tertiaryContainer, scheme.secondaryContainer)
    val r = min(h * 0.19f, w * 0.12f).coerceIn(20.dp.toPx(), 34.dp.toPx())
    val gap = r * 2.45f
    val centerX = w * 0.5f
    val baseY = h * 0.38f

    for (idx in 0 until 3) {
        val cx = centerX + (idx - 1) * gap
        val bob = sin(now * 2.1f + idx * 1.45f) * 4.5.dp.toPx()
        val cy = baseY + bob
        val activeAlpha = if (settings.lyricsAutoFetchOnline && enabledArr[idx]) 1f else 0.30f
        drawPath(
            path = buildSoftShapePathInto(
                out = scratch.shapePath,
                center = Offset(cx, cy),
                radius = r,
                from = LYRICS_SOURCES_SHAPES[idx],
                rotationRad = now * 0.24f * (if (idx % 2 == 0) 1f else -1f),
            ),
            color = fills[idx].copy(alpha = activeAlpha),
        )
        drawCenteredText(
            scratch = scratch,
            cx = cx,
            baselineY = cy + r * 0.26f,
            text = letters[idx],
            sizePx = r * 0.72f,
            color = scheme.onSurface.copy(alpha = activeAlpha),
        )
    }

    val lyricY = h * 0.76f
    val drift = sin(now * 1.2f) * 6.dp.toPx()
    drawCenteredText(
        scratch = scratch,
        cx = centerX + drift,
        baselineY = lyricY,
        text = "Carry my name to the other side",
        sizePx = (min(h * 0.095f, w * 0.048f)).coerceIn(12.dp.toPx(), 18.dp.toPx()),
        color = scheme.onSurface.copy(alpha = 0.85f),
    )
}

private fun DrawScope.drawGlassNotePicture(scheme: ColorScheme, now: Float) {
    val cx = size.width * 0.72f
    val cy = size.height * 0.36f
    val drift = sin(now * 1.4f) * 4.dp.toPx()
    drawCircle(color = scheme.primary.copy(alpha = 0.28f), radius = 34.dp.toPx(), center = Offset(cx - 12.dp.toPx() + drift, cy + 8.dp.toPx()))
    drawCircle(color = scheme.tertiary.copy(alpha = 0.38f), radius = 24.dp.toPx(), center = Offset(cx + 12.dp.toPx() - drift, cy - 6.dp.toPx()))
    drawCircle(color = scheme.surfaceContainerLowest.copy(alpha = 0.70f), radius = 22.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
}

private fun DrawScope.drawPlaybackUpNextPicture(
    scheme: ColorScheme,
    rememberState: Boolean,
    now: Float,
    scratch: PictureDrawScratch,
) {
    val w = size.width
    val h = size.height
    val padX = 20.dp.toPx()
    val availW = (w - padX * 2f).coerceAtLeast(40f)
    val barW = 5.5.dp.toPx()
    val step = 9.5.dp.toPx()
    val count = floor((availW + 3.dp.toPx()) / step).toInt().coerceIn(8, 28)
    val span = (count - 1) * step + barW
    val startX = (w - span) * 0.5f
    val cy = h * (if (h > 160.dp.toPx()) 0.56f else 0.42f)
    val maxHalf = (h * 0.24f).coerceAtMost(48.dp.toPx())
    val cycle = (now % 6f) / 6f
    val cursorX = startX + barW * 0.5f + cycle * (span - barW)

    for (i in 0 until count) {
        val bx = startX + i * step
        val centerBar = bx + barW * 0.5f
        val away = (centerBar - cursorX) / 26.dp.toPx()
        val near = 1f + kotlin.math.exp(-away * away) * 0.25f
        val level = mornyeBeat(i, now)
        val halfH = max(barW * 0.5f, maxHalf * level * near)
        val isSecondSong = i >= count / 2
        val color = if (isSecondSong) scheme.tertiary else scheme.primary
        val alpha = if (rememberState || !isSecondSong) 0.92f else 0.55f
        drawRoundRect(
            color = color.copy(alpha = alpha),
            topLeft = Offset(bx, cy - halfH),
            size = Size(barW, halfH * 2f),
            cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f),
        )
    }
    drawLine(
        color = scheme.onSurface.copy(alpha = 0.85f),
        start = Offset(cursorX, cy - maxHalf - 6.dp.toPx()),
        end = Offset(cursorX, cy + maxHalf + 6.dp.toPx()),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawCircle(scheme.onSurface, radius = 4.dp.toPx(), center = Offset(cursorX, cy - maxHalf - 6.dp.toPx()))

    if (h > 140.dp.toPx()) {
        val r = 13.dp.toPx()
        val markerY = (cy - maxHalf - 28.dp.toPx()).coerceAtLeast(r + 12.dp.toPx())
        drawPath(buildSoftShapePathInto(scratch.shapePath, Offset(startX + r + 8.dp.toPx(), markerY), r, SoftShape.COOKIE9, rotationRad = now * 0.25f), scheme.primaryContainer)
        drawPath(buildSoftShapePathInto(scratch.shapePath, Offset(w * 0.5f + r + 8.dp.toPx(), markerY), r, SoftShape.CLOVER, rotationRad = -now * 0.25f), scheme.tertiaryContainer)
    }
}

private fun DrawScope.drawPlaybackControlsPicture(
    scheme: ColorScheme,
    seekSeconds: Int,
    now: Float,
    scratch: PictureDrawScratch,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.46f
    val reach = min(size.width * 0.28f, 112.dp.toPx())
    val btnR = min(size.height * 0.18f, 36.dp.toPx())

    drawCircle(scheme.surface.copy(alpha = 0.72f), radius = btnR, center = Offset(cx - reach, cy))
    drawCircle(scheme.surface.copy(alpha = 0.72f), radius = btnR, center = Offset(cx + reach, cy))
    drawCenteredText(scratch, cx - reach, cy + 5.dp.toPx(), "-${seekSeconds}s", 13.dp.toPx(), scheme.onSurface)
    drawCenteredText(scratch, cx + reach, cy + 5.dp.toPx(), "+${seekSeconds}s", 13.dp.toPx(), scheme.onSurface)

    val centerR = btnR * 1.24f
    drawPath(buildSoftShapePathInto(scratch.shapePath, Offset(cx, cy), centerR, SoftShape.COOKIE9, rotationRad = now * 0.30f), scheme.primary)
    val barW = centerR * 0.22f
    val barH = centerR * 0.56f
    val barGap = centerR * 0.14f
    drawRoundRect(scheme.onPrimary, Offset(cx - barGap - barW, cy - barH * 0.5f), Size(barW, barH), CornerRadius(barW * 0.5f, barW * 0.5f))
    drawRoundRect(scheme.onPrimary, Offset(cx + barGap, cy - barH * 0.5f), Size(barW, barH), CornerRadius(barW * 0.5f, barW * 0.5f))
}

private fun DrawScope.drawSoundEqualizerPicture(
    scheme: ColorScheme,
    eqEnabled: Boolean,
    gains: List<State<Float>>,
    skipSilence: Boolean,
    now: Float,
    open: Float,
    scratch: PictureDrawScratch,
) {
    val w = size.width
    val h = size.height
    val margin = (18f + 6f * open).dp.toPx()
    val barW = (w / 40f).coerceIn(7.dp.toPx(), 10.dp.toPx())
    val step = barW * 1.62f
    val count = ((w - margin * 2f + step - barW) / step).toInt().coerceAtLeast(3)
    val span = (count - 1) * step + barW
    val startX = (w - span) * 0.5f
    val isHeader = h > 165.dp.toPx()
    val effectiveOpen = if (isHeader) max(open, 0.85f) else open
    val cy = h * (0.50f * effectiveOpen + 0.42f * (1f - effectiveOpen))
    val maxTall = min(h * 0.40f, 150.dp.toPx())

    val lastIdx = gains.lastIndex.coerceAtLeast(0)
    for (i in 0 until count) {
        val along = if (count > 1) i.toFloat() / (count - 1) else 0f
        val bandPos = along * lastIdx
        val lo = bandPos.toInt().coerceIn(0, lastIdx)
        val hi = (lo + 1).coerceIn(0, lastIdx)
        val gLo = gains.getOrNull(lo)?.value ?: 0f
        val gHi = gains.getOrNull(hi)?.value ?: 0f
        val gain = gLo + (gHi - gLo) * (bandPos - lo)
        val gainScale = (1f + (if (eqEnabled) gain else 0f) * 0.065f).coerceIn(0.35f, 1.7f)
        val bucket = min(2, (i * 3) / count.coerceAtLeast(1))
        val ownLevel = EQ_LEVEL_BUCKETS[bucket]
        val loud = (1f - effectiveOpen) + ownLevel * effectiveOpen
        val beat = mornyeBeat(i, now * if (eqEnabled) 1.1f else 0.72f)
        val bh = max(barW, maxTall * gainScale * beat * loud * 0.92f)
        val x = startX + i * step
        val centerTint = if (bucket == 1) effectiveOpen else 0f
        val baseColor = if (eqEnabled) scheme.primary else scheme.primary.copy(alpha = 0.72f)
        val col = if (centerTint > 0f) lerp(baseColor, scheme.tertiary, centerTint) else baseColor

        val haloH = bh * 1.44f
        drawRoundRect(
            color = col.copy(alpha = 0.24f),
            topLeft = Offset(x - 1.dp.toPx(), cy - haloH * 0.5f),
            size = Size(barW + 2.dp.toPx(), haloH),
            cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
        )
        drawRoundRect(
            color = col,
            topLeft = Offset(x, cy - bh * 0.5f),
            size = Size(barW, bh),
            cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f),
        )
    }
    if (skipSilence) {
        drawCircle(scheme.tertiary, radius = 4.dp.toPx(), center = Offset(w - 18.dp.toPx(), 16.dp.toPx()))
    }
}

private fun DrawScope.drawAudioOutputPicture(
    scheme: ColorScheme,
    sampleRateHz: Int?,
    now: Float,
    scratch: PictureDrawScratch,
) {
    val w = size.width
    val h = size.height
    val cy = h * 0.44f
    val r = min(h * 0.19f, w * 0.095f).coerceAtMost(32.dp.toPx())
    val leftX = w * 0.18f
    val rightX = w * 0.82f
    val midX = w * 0.50f

    scratch.auxPath.reset()
    val steps = 40
    for (s in 0..steps) {
        val t = s.toFloat() / steps
        val x = leftX + t * (rightX - leftX)
        val edge = min(t / 0.15f, (1f - t) / 0.15f).coerceIn(0f, 1f)
        val y = cy + sin(x / 18.dp.toPx() - now * 4f) * (r * 0.36f) * edge
        if (s == 0) scratch.auxPath.moveTo(x, y) else scratch.auxPath.lineTo(x, y)
    }
    drawPath(scratch.auxPath, scheme.primary, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))

    drawPath(buildSoftShapePathInto(scratch.shapePath, Offset(leftX, cy), r, SoftShape.CLOVER, rotationRad = now * 0.25f), scheme.primaryContainer)
    drawCircle(scheme.primary, radius = r * 0.32f, center = Offset(leftX, cy))

    drawPath(buildSoftShapePathInto(scratch.shapePath, Offset(rightX, cy), r, SoftShape.CLOVER, rotationRad = -now * 0.20f), scheme.surface)
    drawCircle(scheme.onSurface, radius = r * 0.28f, center = Offset(rightX, cy), style = Stroke(width = 2.5.dp.toPx()))

    val pillW = 74.dp.toPx()
    val pillH = 28.dp.toPx()
    drawRoundRect(scheme.surface, Offset(midX - pillW * 0.5f, cy - pillH * 0.5f), Size(pillW, pillH), CornerRadius(12.dp.toPx(), 12.dp.toPx()))
    drawCenteredText(scratch, midX, cy + 4.dp.toPx(), "Geet", 12.dp.toPx(), scheme.onSurface)

    val khzLabel = when {
        sampleRateHz == null || sampleRateHz <= 0 -> "System output"
        sampleRateHz % 1000 == 0 -> "${sampleRateHz / 1000} kHz"
        else -> String.format(java.util.Locale.ROOT, "%.1f kHz", sampleRateHz / 1000.0)
    }
    drawPlacePillCaption(scratch, Offset(w * 0.5f, h * 0.78f), khzLabel, scheme)
}

private fun DrawScope.drawLibraryPicture(
    scheme: ColorScheme,
    trackCount: Int,
    now: Float,
    scratch: PictureDrawScratch,
) {
    val w = size.width
    val h = size.height
    val gap = 7.dp.toPx()
    val card = (h / 2.6f).coerceIn(24.dp.toPx(), 56.dp.toPx())
    val cell = card + gap
    val cols = (w / cell).toInt() + 2
    val palette = arrayOf(scheme.primary, scheme.tertiary, scheme.secondary, scheme.primaryContainer)
    val driftPx = (now * 10f) % cell

    for (r in 0..1) {
        val y = 14.dp.toPx() + r * cell
        val offset = if (r == 0) -driftPx else driftPx - cell
        for (c in 0 until cols) {
            val x = c * cell + offset
            if (x + card < 0f || x > w) continue
            val idx = r * cols + c
            val col = palette[abs(idx) % palette.size].copy(alpha = if (trackCount > 0 || idx % 2 == 0) 0.88f else 0.42f)
            drawPath(
                path = buildSoftShapePathInto(
                    scratch.shapePath,
                    Offset(x + card * 0.5f, y + card * 0.5f),
                    card * 0.48f,
                    LIBRARY_SHAPES[abs(idx) % LIBRARY_SHAPES.size],
                ),
                color = col,
            )
        }
    }
    drawPlacePillCaption(
        scratch = scratch,
        center = Offset(w - 52.dp.toPx(), 20.dp.toPx()),
        label = "$trackCount ${if (trackCount == 1) "song" else "songs"}",
        scheme = scheme,
    )
}

private fun DrawScope.drawLibraryDisplayPicture(
    scheme: ColorScheme,
    settings: GeetSettingsState,
    trackCount: Int,
    now: Float,
    scratch: PictureDrawScratch,
) {
    val w = size.width
    val h = size.height
    val rowH = when (settings.displayDensity.name) {
        "COMPACT" -> 22.dp.toPx()
        "SPACIOUS" -> 34.dp.toPx()
        else -> 28.dp.toPx()
    }
    val gap = 6.dp.toPx()
    val cardW = min(w - 40.dp.toPx(), 260.dp.toPx())
    val startX = (w - cardW) * 0.5f
    val totalH = rowH * 3 + gap * 2
    val startY = (h - totalH) * 0.46f
    for (i in 0 until 3) {
        val y = startY + i * (rowH + gap)
        val slide = sin(now * 1.4f + i * 0.8f) * 2.dp.toPx()
        drawRoundRect(
            color = if (i == 0) scheme.primaryContainer else scheme.surfaceContainerHigh,
            topLeft = Offset(startX + slide, y),
            size = Size(cardW, rowH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )
        val art = rowH - 8.dp.toPx()
        drawRoundRect(
            color = if (i == 0) scheme.primary else scheme.tertiary.copy(alpha = 0.7f),
            topLeft = Offset(startX + slide + 6.dp.toPx(), y + 4.dp.toPx()),
            size = Size(art, art),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
    }
    drawPlacePillCaption(
        scratch = scratch,
        center = Offset(w * 0.5f, h * 0.82f),
        label = "${settings.defaultStartTab.label} · $trackCount",
        scheme = scheme,
    )
}

private fun DrawScope.drawStoragePicture(
    scheme: ColorScheme,
    trackCount: Int,
    now: Float,
    scratch: PictureDrawScratch,
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.58f
    val cy = h * 0.42f
    val r = min(h * 0.30f, w * 0.20f).coerceAtMost(46.dp.toPx())

    for (idx in STORAGE_BUBBLES.indices) {
        val dist = r * 1.48f
        val bx = cx + cos(STORAGE_ANGLES[idx]) * dist
        val by = cy + sin(STORAGE_ANGLES[idx]) * dist * 0.82f + sin(now * 1.4f + idx * 1.8f) * 3.dp.toPx()
        val br = r * (0.28f - idx * 0.02f)
        drawPath(
            path = buildSoftShapePathInto(
                scratch.shapePath,
                Offset(bx, by),
                br,
                STORAGE_BUBBLES[idx],
                rotationRad = now * 0.2f * if (idx % 2 == 0) 1f else -1f,
            ),
            color = if (idx % 2 == 0) scheme.primary else scheme.tertiary,
        )
    }

    drawPath(
        path = buildSoftShapePathInto(scratch.shapePath, Offset(cx, cy), r, SoftShape.COOKIE12, rotationRad = now * 0.14f),
        color = SleepFlowerMiddle,
    )
    drawCenteredText(scratch, cx, cy + 5.dp.toPx(), if (trackCount > 0) "$trackCount" else "♪", 15.dp.toPx(), SleepFlowerOnMiddle)
}

private fun DrawScope.drawPrivacyPicture(scheme: ColorScheme, now: Float, scratch: PictureDrawScratch) {
    val cx = size.width * 0.68f
    val cy = size.height * 0.38f
    val pulse = 1f + sin(now * 1.8f) * 0.05f
    drawPath(buildSoftShapePathInto(scratch.shapePath, Offset(cx, cy), 30.dp.toPx() * pulse, SoftShape.PUFF, rotationRad = now * 0.1f), scheme.primaryContainer)
    drawCircle(scheme.primary, radius = 10.dp.toPx(), center = Offset(cx, cy))
}

private fun DrawScope.drawBackupPicture(scheme: ColorScheme, now: Float, scratch: PictureDrawScratch) {
    val cx = size.width * 0.68f
    val cy = size.height * 0.40f
    val r = min(size.height * 0.28f, 34.dp.toPx())
    drawPath(
        path = buildSoftShapePathInto(scratch.shapePath, Offset(cx, cy), r, SoftShape.COOKIE9, rotationRad = now * 0.18f),
        color = scheme.primary,
    )
    drawLine(scheme.onPrimary, Offset(cx, cy + r * 0.26f), Offset(cx, cy - r * 0.22f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
    drawLine(scheme.onPrimary, Offset(cx - r * 0.20f, cy - r * 0.04f), Offset(cx, cy - r * 0.24f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
    drawLine(scheme.onPrimary, Offset(cx + r * 0.20f, cy - r * 0.04f), Offset(cx, cy - r * 0.24f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawAboutEmblemPicture(
    scheme: ColorScheme,
    versionName: String,
    now: Float,
    scratch: PictureDrawScratch,
) {
    val cx = size.width * 0.66f
    val cy = size.height * 0.38f
    val r = min(size.height * 0.30f, 38.dp.toPx())
    val t = now / 2.6f
    val idx = abs(floor(t).toInt()) % ABOUT_CYCLE.size
    val next = (idx + 1) % ABOUT_CYCLE.size
    val frac = (t - floor(t)).coerceIn(0f, 1f)
    val smooth = frac * frac * (3f - 2f * frac)
    drawPath(
        path = buildSoftShapePathInto(scratch.shapePath, Offset(cx, cy), r, ABOUT_CYCLE[idx], ABOUT_CYCLE[next], smooth, rotationRad = now * 0.22f),
        color = scheme.primary,
    )
    drawCircle(scheme.onPrimary, radius = r * 0.24f, center = Offset(cx, cy))
    if (versionName.isNotBlank()) {
        drawPlacePillCaption(scratch, Offset(cx, cy + r + 14.dp.toPx()), "v$versionName", scheme)
    }
}

private fun DrawScope.drawPlacePillCaption(
    scratch: PictureDrawScratch,
    center: Offset,
    label: String,
    scheme: ColorScheme,
) {
    val textPx = 11.dp.toPx()
    val paint = scratch.centerPaint
    paint.color = scheme.onSurface.toArgb()
    paint.textSize = textPx
    paint.typeface = scratch.boldTypeface
    paint.textAlign = Paint.Align.CENTER
    val textW = paint.measureText(label)
    val pillW = textW + 16.dp.toPx()
    val pillH = 22.dp.toPx()
    val x = center.x.coerceIn(pillW * 0.5f + 8.dp.toPx(), size.width - pillW * 0.5f - 8.dp.toPx())
    val y = center.y.coerceIn(pillH * 0.5f + 8.dp.toPx(), size.height - pillH * 0.5f - 8.dp.toPx())
    drawRoundRect(
        color = scheme.surfaceContainerLowest.copy(alpha = 0.88f),
        topLeft = Offset(x - pillW * 0.5f, y - pillH * 0.5f),
        size = Size(pillW, pillH),
        cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f),
    )
    drawContext.canvas.nativeCanvas.drawText(label, x, y + textPx * 0.35f, paint)
}

private fun DrawScope.drawCenteredText(
    scratch: PictureDrawScratch,
    cx: Float,
    baselineY: Float,
    text: String,
    sizePx: Float,
    color: Color,
) {
    val paint = scratch.centerPaint
    paint.color = color.toArgb()
    paint.textSize = sizePx
    paint.typeface = scratch.boldTypeface
    paint.textAlign = Paint.Align.CENTER
    drawContext.canvas.nativeCanvas.drawText(text, cx, baselineY, paint)
}
