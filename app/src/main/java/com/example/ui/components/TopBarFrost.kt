package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.glass.GlassBackdrop
import com.example.ui.theme.ThemePreferences
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.drawscope.translate

/**
 * Port of Mornye v5.6.7 `lib/widgets/top_bar_frost.dart`:
 * Progressive scroll-edge blur veil behind pinned top headers & action rows.
 * - Progressively ramps in from `0f` to `1f` based on [scrollProgress] (or scroll offset / 40dp).
 * - Uses `RenderEffect.createBlurEffect` + vertical `DstIn` alpha feather on API 31+.
 * - Falls back smoothly to an eased vertical surface gradient on API 24–30 or when `reduceBlur` is active.
 * - Respects [LocalInsideGlass] so nested headers never trigger recursive backdrop reads.
 */
@Composable
fun TopBarFrost(
    modifier: Modifier = Modifier,
    height: Dp = 88.dp,
    scrollProgress: () -> Float = { 1f },
    surfaceColor: Color = MaterialTheme.colorScheme.background,
    glassBackdrop: GlassBackdrop? = null,
    blurSigma: Dp = 18.dp,
    feather: Dp = 28.dp,
) {
    val context = LocalContext.current
    val themePrefs = remember(context) { ThemePreferences.getInstance(context) }
    val reduceBlur by themePrefs.reduceBlur.collectAsStateWithLifecycle()
    val insideGlass = LocalInsideGlass.current
    val canBlur = !reduceBlur && !insideGlass && glassBackdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val blurLayer = if (canBlur) rememberGraphicsLayer() else null
    var position by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .onGloballyPositioned { position = it.positionInRoot() }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                val p = scrollProgress().coerceIn(0f, 1f)
                if (p <= 0.005f || size.width <= 0.5f || size.height <= 0.5f) {
                    drawContent()
                    return@drawWithContent
                }
                val eased = p * p * (3f - 2f * p)
                val featherPx = feather.toPx().coerceIn(0f, size.height)
                val solidEnd = ((size.height - featherPx) / size.height).coerceIn(0f, 0.85f)

                if (canBlur && blurLayer != null) {
                    val pad = (blurSigma * 2).toPx().coerceAtLeast(0f)
                    val rec = IntSize(
                        (size.width + pad * 2).toInt().coerceAtLeast(1),
                        (size.height + pad * 2).toInt().coerceAtLeast(1),
                    )
                    val dx = position.x - glassBackdrop.origin.x
                    val dy = position.y - glassBackdrop.origin.y
                    runCatching {
                        blurLayer.record(size = rec) {
                            drawRect(glassBackdrop.background)
                            translate(-dx + pad, -dy + pad) { drawLayer(glassBackdrop.layer) }
                        }
                        val b = (blurSigma.toPx() * eased).coerceAtLeast(0.1f)
                        blurLayer.renderEffect = RenderEffect.createBlurEffect(b, b, Shader.TileMode.CLAMP).asComposeRenderEffect()
                        translate(-pad, -pad) { drawLayer(blurLayer) }
                    }
                    drawRect(surfaceColor.copy(alpha = 0.62f * eased))
                } else {
                    drawRect(surfaceColor.copy(alpha = 0.88f * eased))
                }

                // Feather smoothly to transparent at the bottom edge so no hard horizontal seam appears
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Black,
                        solidEnd to Color.Black,
                        1f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
                drawContent()
            },
    )
}
