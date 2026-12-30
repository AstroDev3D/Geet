package com.example.ui.material

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Controller provided by [ThemeRevealHost] so the Appearance Sun/Moon button triggers
 * Mornye's 9-wave rotating radial theme reveal (`lib/widgets/theme_reveal.dart`).
 */
@Stable
class ThemeRevealController internal constructor(
    private val triggerImpl: (originInRoot: Offset?, onFlipTheme: () -> Unit) -> Unit,
) {
    fun reveal(originInRoot: Offset? = null, onFlipTheme: () -> Unit) {
        triggerImpl(originInRoot, onFlipTheme)
    }
}

val LocalThemeRevealController = staticCompositionLocalOf<ThemeRevealController?> { null }

/**
 * Wraps the root UI in Material mode. When [ThemeRevealController.reveal] fires:
 * 1. Captures the current screen into a hardware `GraphicsLayer` -> `ImageBitmap` snapshot.
 * 2. Invokes `onFlipTheme()` immediately so the live UI beneath swaps to the new theme.
 * 3. Plays Mornye's exact 900ms `easeInOutCubic` 9-wave rotating scalloped radial cutout
 *    growing from the exact tap coordinates of the Sun/Moon toggle button.
 *
 * Respects [LocalReduceMotion] and gracefully degrades if snapshot capture is unavailable.
 */
@Composable
fun ThemeRevealHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scope: CoroutineScope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current

    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var snapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var revealCenter by remember { mutableStateOf(Offset.Zero) }
    val progress = remember { Animatable(1f) }
    var active by remember { mutableStateOf(false) }

    val controller = remember(reduceMotion, animSpeed, scope, graphicsLayer) {
        ThemeRevealController { originInRoot, onFlipTheme ->
            if (reduceMotion || active) {
                onFlipTheme()
                return@ThemeRevealController
            }
            scope.launch {
                val captured = runCatching { graphicsLayer.toImageBitmap() }.getOrNull()
                if (captured == null) {
                    onFlipTheme()
                    return@launch
                }
                val localOrigin = if (originInRoot != null) {
                    originInRoot - rootOrigin
                } else {
                    Offset(captured.width * 0.5f, captured.height * 0.25f)
                }
                revealCenter = localOrigin
                snapshot = captured
                active = true
                progress.snapTo(0f)
                onFlipTheme()
                val durationMs = (900f / animSpeed.coerceIn(0.5f, 2f)).toInt().coerceAtLeast(300)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = durationMs,
                        easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f),
                    ),
                )
                active = false
                snapshot = null
            }
        }
    }

    CompositionLocalProvider(LocalThemeRevealController provides controller) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { coords -> rootOrigin = coords.positionInRoot() },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    },
            ) {
                content()
            }

            val bmp = snapshot
            if (active && bmp != null && progress.value < 0.999f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val t = progress.value
                    val w = size.width
                    val h = size.height
                    val far = maxOf(
                        hypot(revealCenter.x, revealCenter.y),
                        hypot(w - revealCenter.x, revealCenter.y),
                        hypot(revealCenter.x, h - revealCenter.y),
                        hypot(w - revealCenter.x, h - revealCenter.y),
                    )
                    // Exact Mornye theme_reveal.dart geometry: 9 waves, depth 0.08
                    val waves = 9
                    val depth = 0.08f
                    val maxRadius = far / (1f - depth) * 1.02f
                    val baseR = maxRadius * t
                    val rot = t * (PI.toFloat() * 0.55f)

                    val cutout = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(Offset.Zero, size))
                        val steps = 108
                        val stepAng = (2.0 * PI) / steps
                        for (i in 0..steps) {
                            val ang = i * stepAng
                            val wave = 1f - depth + depth * cos(waves * ang).toFloat()
                            val r = baseR * wave
                            val px = revealCenter.x + (r * cos(ang + rot)).toFloat()
                            val py = revealCenter.y + (r * sin(ang + rot)).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    clipPath(cutout) {
                        drawImage(
                            image = bmp,
                            dstSize = IntSize(w.toInt(), h.toInt()),
                        )
                    }
                }
            }
        }
    }
}
