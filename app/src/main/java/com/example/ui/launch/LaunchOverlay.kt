package com.example.ui.launch

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AppTheme
import com.example.ui.utils.LocalReduceMotion
import kotlinx.coroutines.delay

/**
 * Pear Music launch screen adapted for Geet:
 * Shows Geet's layered-glass icon on pure black with a glowing Coral-Rose traced outline
 * following startup progress, then zooms into the app cleanly. Tapping skips immediately.
 */
@Composable
fun GeetLaunchOverlay(
    ready: Boolean,
    onFinished: () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    var progress by remember { mutableFloatStateOf(0.25f) }
    var skip by remember { mutableStateOf(false) }
    val exit = remember { Animatable(0f) }
    val trace = remember { Animatable(0.15f) }

    val shouldExit = ready || skip
    LaunchedEffect(shouldExit, reduceMotion) {
        if (reduceMotion) {
            onFinished()
            return@LaunchedEffect
        }
        if (!shouldExit) {
            progress = 0.65f
            trace.animateTo(0.65f, tween(320, easing = FastOutSlowInEasing))
            delay(180)
        } else {
            progress = 1f
            trace.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
            exit.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
            onFinished()
        }
    }

    val pulse = if (reduceMotion) {
        1f
    } else {
        val glow = rememberInfiniteTransition(label = "launchGlow")
        glow.animateFloat(
            initialValue = 0.92f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "launchPulse",
        ).value
    }

    val outlinePath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - exit.value }
            .background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { skip = true } },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(132.dp)
                    .graphicsLayer {
                        val zoom = 1f + exit.value * 2.4f
                        val breathe = if (progress < 1f) pulse else 1f
                        scaleX = zoom * (0.97f + 0.03f * breathe)
                        scaleY = zoom * (0.97f + 0.03f * breathe)
                    }
                    .drawBehind {
                        val inset = -9.dp.toPx()
                        val r = 34.dp.toPx()
                        outlinePath.reset()
                        outlinePath.addRoundRect(
                            RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(r))
                        )
                        pathMeasure.setPath(outlinePath, false)
                        val length = pathMeasure.length.coerceAtLeast(1f)
                        val done = length * trace.value.coerceIn(0f, 1f)
                        val reveal = PathEffect.dashPathEffect(floatArrayOf(done.coerceAtLeast(0.01f), length * 2), 0f)
                        val w = 3.dp.toPx()
                        drawPath(outlinePath, Color.White.copy(alpha = 0.08f), style = Stroke(w))
                        if (done > 1f) {
                            drawPath(
                                outlinePath,
                                Color(0xFFFF4D67).copy(alpha = 0.35f * pulse),
                                style = Stroke(w * 4, cap = StrokeCap.Round, pathEffect = reveal),
                            )
                            drawPath(
                                outlinePath,
                                Brush.linearGradient(
                                    listOf(Color(0xFFFF8FA0), Color(0xFFFA2D48)),
                                    Offset.Zero,
                                    Offset(size.width, size.height),
                                ),
                                style = Stroke(w, cap = StrokeCap.Round, pathEffect = reveal),
                            )
                        }
                    },
            ) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(30.dp))) {
                    Image(
                        painterResource(R.drawable.ic_app_logo),
                        contentDescription = "Geet",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.height(34.dp))
            Text(
                text = if (progress < 1f) "Loading your music…" else "",
                style = AppTheme.type.subhead.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.55f * (1f - exit.value)),
            )
        }
    }
}
