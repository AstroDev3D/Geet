package com.example.ui.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.CupertinoSquircleShape
import com.example.ui.theme.AppTheme
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.MornyeMotion
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.exp

/**
 * Port of Mornye v5.6.7 `lib/widgets/opening/mornye_opening.dart`:
 * - Exact critically-damped visual settle curve: `1 - (1 + x) * exp(-x)` where `x = 2π/length * t`.
 * - Icon lifts off the field (`iconSide = mark * 1.5`), flanking glass album cards swing inward
 *   from `±58°` rotationY toward front, and the continuous-corner window (`44dp`) expands into the app.
 * - Clean fade-only exit under `LocalReduceMotion`. Tap anywhere to skip immediately.
 */
internal fun mornyeOpeningSettle(t: Float, length: Float): Float {
    if (t <= 0f || length <= 0f) return 0f
    val x = (2.0 * PI / length) * t
    return (1.0 - (1.0 + x) * exp(-x)).toFloat().coerceIn(0f, 1f)
}

@Composable
fun GeetLaunchOverlay(
    ready: Boolean,
    onFinished: () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val accent = AppTheme.colors.accent
    var skip by remember { mutableStateOf(false) }
    val timeline = remember { Animatable(0f) }

    val shouldExit = ready || skip
    LaunchedEffect(shouldExit, reduceMotion, animSpeed) {
        if (reduceMotion) {
            if (shouldExit) {
                timeline.animateTo(1.16f, tween(150))
                onFinished()
            }
            return@LaunchedEffect
        }
        if (!shouldExit) {
            timeline.animateTo(0.28f, tween(MornyeMotion.scaledDurationMs(320, animSpeed), easing = LinearEasing))
            delay(80)
        } else {
            val dur = MornyeMotion.scaledDurationMs(620, animSpeed)
            timeline.animateTo(1.16f, tween(dur, easing = LinearEasing))
            onFinished()
        }
    }

    val at = timeline.value
    val leaves = 0.24f
    val grown = mornyeOpeningSettle(at - leaves, 0.56f)
    val groundFade = (1f - ((at - (leaves + 0.24f)) / 0.36f).coerceIn(0f, 1f))
    val iconShape = remember { CupertinoSquircleShape(30.dp) }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = if (reduceMotion) {
                    (1f - ((at - 0.1f) / 1.0f).coerceIn(0f, 1f))
                } else {
                    groundFade.coerceIn(0f, 1f)
                }
            }
            .background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { skip = true } },
        contentAlignment = Alignment.Center,
    ) {
        // Flanking turned cards behind the rising icon (Mornye `_turn = 58°`)
        if (!reduceMotion) {
            val leftFlight = mornyeOpeningSettle(at - leaves - 0.02f, 0.62f)
            val rightFlight = mornyeOpeningSettle(at - leaves - 0.04f, 0.62f)
            listOf(
                Triple(-1f, leftFlight, accent.copy(alpha = 0.32f)),
                Triple(1f, rightFlight, Color.White.copy(alpha = 0.16f)),
            ).forEach { (dir, flight, tint) ->
                Canvas(
                    modifier = Modifier
                        .size(width = 112.dp, height = 112.dp)
                        .graphicsLayer {
                            translationX = dir * (62.dp.toPx() + 140.dp.toPx() * flight)
                            translationY = -12.dp.toPx() * flight
                            rotationY = dir * 58f * (1f - flight)
                            cameraDistance = 12f * density
                            val s = 0.88f + 0.24f * flight
                            scaleX = s
                            scaleY = s
                            alpha = (1f - flight * 0.85f).coerceIn(0f, 1f)
                        },
                ) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(tint, Color(0xFF1C1C1E).copy(alpha = 0.85f))),
                        topLeft = Offset.Zero,
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    )
                }
            }
        }

        val lifted = ((at / 0.22f).coerceIn(0f, 1f)).let { x -> x * x * (3f - 2f * x) }
        val iconScale = if (reduceMotion) 1f else (1f + 0.08f * lifted + 2.2f * grown)
        val iconAlpha = if (reduceMotion) 1f else (1f - ((grown - 0.22f) / 0.50f).coerceIn(0f, 1f))

        Box(
            Modifier
                .size(116.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                    alpha = iconAlpha
                }
                .clip(iconShape),
        ) {
            Image(
                painterResource(R.drawable.ic_app_logo),
                contentDescription = "Geet",
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
