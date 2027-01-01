package com.example.ui.material

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.core.view.drawToBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private const val PIXEL_COPY_TIMEOUT_MS = 250L

@Stable
class ThemeRevealController internal constructor(
    private val trigger: (originInRoot: Offset?, onFlipTheme: () -> Unit) -> Unit,
) {
    fun reveal(originInRoot: Offset? = null, onFlipTheme: () -> Unit) {
        trigger(originInRoot, onFlipTheme)
    }
}

val LocalThemeRevealController = staticCompositionLocalOf<ThemeRevealController?> { null }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Captures the current window frame on-demand via `PixelCopy` (API 26+) with a 250ms timeout.
 * Never recycles the bitmap while an uncancellable `PixelCopy` request may still be in flight.
 */
private suspend fun captureWindowSnapshot(view: View): ImageBitmap? {
    if (!view.isAttachedToWindow || view.width <= 0 || view.height <= 0) return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val window = view.context.findActivity()?.window ?: return null
        if (window.decorView.width <= 0 || window.decorView.height <= 0) return null
        val bitmap = runCatching {
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        }.getOrNull() ?: return null
        val loc = IntArray(2)
        view.getLocationInWindow(loc)
        val srcRect = android.graphics.Rect(loc[0], loc[1], loc[0] + view.width, loc[1] + view.height)
        val copied = withTimeoutOrNull(PIXEL_COPY_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                val done = AtomicBoolean(false)
                val requested = runCatching {
                    PixelCopy.request(
                        window,
                        srcRect,
                        bitmap,
                        { result ->
                            if (done.compareAndSet(false, true) && cont.isActive) {
                                cont.resume(result == PixelCopy.SUCCESS)
                            }
                        },
                        Handler(Looper.getMainLooper()),
                    )
                }.isSuccess
                if (!requested && done.compareAndSet(false, true) && cont.isActive) {
                    cont.resume(false)
                }
            }
        } == true
        // Do not call bitmap.recycle() on timeout: PixelCopy cannot be cancelled and may still write to it.
        return if (copied) bitmap.asImageBitmap() else null
    }
    return runCatching { view.drawToBitmap().asImageBitmap() }.getOrNull()
}

private class RevealJobHolder {
    var job: Job? = null
    var capturing: Boolean = false
}

/**
 * Wraps the root UI with zero idle overhead. Keep mounted at a single stable call site
 * so toggling appearance modes never unmounts the Navigation host.
 */
@Composable
fun ThemeRevealHost(
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scope: CoroutineScope = rememberCoroutineScope()
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current

    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var snapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var revealCenter by remember { mutableStateOf(Offset.Zero) }
    val progress = remember { Animatable(1f) }
    var active by remember { mutableStateOf(false) }
    val jobHolder = remember { RevealJobHolder() }
    val cutoutPath = remember { Path() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                jobHolder.job?.cancel()
                jobHolder.job = null
                jobHolder.capturing = false
                active = false
                snapshot = null
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            jobHolder.job?.cancel()
            jobHolder.job = null
            jobHolder.capturing = false
            active = false
            snapshot = null
        }
    }

    val controller = remember(enabled, reduceMotion, animSpeed, scope, view) {
        ThemeRevealController { originInRoot, onFlipTheme ->
            if (!enabled || reduceMotion || active || jobHolder.capturing) {
                onFlipTheme()
                return@ThemeRevealController
            }
            jobHolder.job?.cancel()
            jobHolder.capturing = true
            jobHolder.job = scope.launch {
                val captured = try {
                    captureWindowSnapshot(view)
                } finally {
                    jobHolder.capturing = false
                }
                if (captured == null) {
                    onFlipTheme()
                    return@launch
                }
                val localOrigin = if (originInRoot != null) {
                    originInRoot - rootOrigin
                } else {
                    Offset(captured.width * 0.5f, captured.height * 0.25f)
                }
                try {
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
                } finally {
                    active = false
                    snapshot = null
                    jobHolder.job = null
                }
            }
        }
    }

    CompositionLocalProvider(LocalThemeRevealController provides controller) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { coords -> rootOrigin = coords.positionInRoot() },
        ) {
            content()

            val bmp = snapshot
            if (active && bmp != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val t = progress.value
                    if (t >= 0.999f) return@Canvas
                    val w = size.width
                    val h = size.height
                    if (w.toInt() <= 0 || h.toInt() <= 0) return@Canvas
                    val far = maxOf(
                        hypot(revealCenter.x, revealCenter.y),
                        hypot(w - revealCenter.x, revealCenter.y),
                        hypot(revealCenter.x, h - revealCenter.y),
                        hypot(w - revealCenter.x, h - revealCenter.y),
                    )
                    val waves = 9
                    val depth = 0.08f
                    val maxRadius = far / (1f - depth) * 1.02f
                    val baseR = maxRadius * t
                    val rot = t * 0.8f

                    cutoutPath.reset()
                    cutoutPath.fillType = PathFillType.EvenOdd
                    cutoutPath.addRect(Rect(Offset.Zero, size))
                    val steps = 108
                    val stepAng = (2.0 * PI) / steps
                    for (i in 0..steps) {
                        val ang = i * stepAng
                        val wave = 1f - depth + depth * cos(waves * ang).toFloat()
                        val r = baseR * wave
                        val px = revealCenter.x + (r * cos(ang + rot)).toFloat()
                        val py = revealCenter.y + (r * sin(ang + rot)).toFloat()
                        if (i == 0) cutoutPath.moveTo(px, py) else cutoutPath.lineTo(px, py)
                    }
                    cutoutPath.close()
                    clipPath(cutoutPath) {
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
