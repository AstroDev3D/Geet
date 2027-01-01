package com.example.ui.material

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure Kotlin + Jetpack Compose port of Mornye's `HolidaySnow` and `SnowLedge`
 * (`lib/widgets/holiday_snow.dart`).
 *
 * - Falling flakes render behind Material pages (`SnowBackdrop`) using a shared deterministic
 *   flake table (`Random(1225)`).
 * - Undulating snowbank settles organically on top of floating ledges (`SnowLedge`), tapering
 *   to zero across rounded corners and respecting light/dark colors.
 * - Horizontal drag brushes clumps off under the finger; vertical pull-up drops all clumps
 *   with gravity (`620 dp/s^2`).
 * - Battery-safe: settles after 20 seconds idle and pauses when `LocalReduceMotion` is active.
 */

private const val FLAKE_COUNT = 120
private const val FLAKE_MARGIN_DP = 8f
private const val AREA_PER_FLAKE_DP = 9500f
private const val SETTLE_AFTER_SECONDS = 20f
private const val FADE_SECONDS = 2.5f

private const val DRIFT_STEP_DP = 3f
private const val DRIFT_DEEPEST_DP = 7.5f
private const val DRIFT_THIN_DP = 0.35f
private const val DRIFT_SPREAD_DP = 9f

private const val SWEEP_SLOP_DP = 10f
private const val SWEEP_REACH_DP = 34f
private const val MELT_SECONDS = 8f

private const val CLUMP_GRAVITY_DP = 620f
private const val CLUMP_LIFE_SECONDS = 0.85f
private const val CLUMP_LIMIT = 140

private data class FlakeSpec(
    val x: Float,
    val start: Float,
    val depth: Float,
    val sway: Float,
    val rate: Float,
    val phase: Float,
) {
    val radiusDp: Float get() = 1f + depth * 1.8f
    val alpha: Float get() = 0.32f + depth * 0.40f

    fun xAt(timeSec: Float, widthDp: Float): Float =
        x * widthDp + sway * sin(rate * timeSec + phase)

    fun yAt(timeSec: Float, heightDp: Float): Float {
        val fall = heightDp + FLAKE_MARGIN_DP * 2f
        val raw = (start * fall + (34f + depth * 46f) * timeSec) % fall
        return (if (raw < 0f) raw + fall else raw) - FLAKE_MARGIN_DP
    }
}

private val SHARED_FLAKES: List<FlakeSpec> = run {
    val rng = Random(1225)
    List(FLAKE_COUNT) {
        FlakeSpec(
            x = rng.nextFloat(),
            start = rng.nextFloat(),
            depth = rng.nextFloat(),
            sway = 6f + rng.nextFloat() * 12f,
            rate = 0.35f + rng.nextFloat() * 0.55f,
            phase = rng.nextFloat() * (PI.toFloat() * 2f),
        )
    }
}

internal class SnowClump(
    var xPx: Float,
    var yPx: Float,
    var vxPx: Float,
    var vyPx: Float,
    val radiusPx: Float,
    var ageSec: Float,
)

@Stable
class SnowDriftState {
    private var depthsDp: FloatArray = FloatArray(0)
    private var widthDp: Float = 0f
    private var radiusDp: Float = 0f
    private var hasSnow: Boolean = false
    private var seeded: Boolean = false

    val version = mutableIntStateOf(0)
    val isEmpty: Boolean get() = !hasSnow
    val length: Int get() = depthsDp.size

    fun depthAt(index: Int): Float = depthsDp[index]
    fun xAtDp(index: Int): Float = (index + 0.5f) * DRIFT_STEP_DP

    fun fallAtDp(x: Float): Float {
        val edge = min(x, widthDp - x)
        if (edge >= radiusDp) return 0f
        val across = radiusDp - edge
        return radiusDp - sqrt(max(0f, radiusDp * radiusDp - across * across))
    }

    private fun roomAtDp(x: Float): Float {
        val edge = min(x, widthDp - x)
        val t = ((edge - radiusDp * 0.35f) / (radiusDp * 1.1f).coerceAtLeast(1f)).coerceIn(0f, 1f)
        val lumps = 0.62f +
            0.20f * sin(x / 23f + 1.3f) +
            0.12f * sin(x / 9.5f + 4.1f) +
            0.06f * sin(x / 41f + 0.4f)
        return DRIFT_DEEPEST_DP * lumps * t * t * (3f - 2f * t)
    }

    fun ensureInitialDusting(width: Float, radius: Float) {
        if (seeded || width <= radius * 2f) return
        seeded = true
        val count = max(0, floor(width / DRIFT_STEP_DP).toInt())
        if (count == 0) return
        depthsDp = FloatArray(count)
        widthDp = width
        radiusDp = radius
        // Organic initial winter coat (~65% depth) so the bank reads immediately like Mornye
        for (i in 0 until count) {
            val x = xAtDp(i)
            val cap = roomAtDp(x)
            val ridge = 0.58f + 0.24f * sin(x / 19f + 0.8f) + 0.12f * cos(x / 11f + 2.1f)
            val d = (cap * ridge).coerceIn(0f, cap)
            if (d > DRIFT_THIN_DP) {
                depthsDp[i] = d
                hasSnow = true
            }
        }
        if (hasSnow) version.intValue++
    }

    fun land(xDp: Float, amountDp: Float, width: Float, radius: Float) {
        if (!hasSnow && amountDp <= DRIFT_THIN_DP) return
        val count = max(0, floor(width / DRIFT_STEP_DP).toInt())
        if (count != depthsDp.size || abs(radius - radiusDp) > 0.2f) {
            depthsDp = FloatArray(count)
            hasSnow = false
        }
        widthDp = width
        radiusDp = radius
        val first = floor((xDp - DRIFT_SPREAD_DP * 3f) / DRIFT_STEP_DP).toInt().coerceIn(0, count)
        val last = ceil((xDp + DRIFT_SPREAD_DP * 3f) / DRIFT_STEP_DP).toInt().coerceIn(0, count)
        var grew = false
        for (i in first until last) {
            val at = xAtDp(i)
            val away = (at - xDp) / DRIFT_SPREAD_DP
            val next = min(roomAtDp(at), depthsDp[i] + amountDp * exp(-away * away * 0.5f))
            if (next > depthsDp[i]) {
                depthsDp[i] = next
                grew = true
            }
        }
        if (!grew) return
        hasSnow = true
        version.intValue++
    }

    fun sweep(atDp: Float? = null, reachDp: Float = 0f): List<Offset> {
        if (!hasSnow) return emptyList()
        val clumps = ArrayList<Offset>()
        var left = false
        for (i in depthsDp.indices) {
            val depth = depthsDp[i]
            if (depth <= 0f) continue
            val x = xAtDp(i)
            val keep = if (atDp == null || reachDp <= 0f) {
                0f
            } else {
                val away = abs(x - atDp) / reachDp
                ((away - 0.7f) / 0.3f).coerceIn(0f, 1f)
            }
            val taken = depth * (1f - keep)
            depthsDp[i] = depth - taken
            if (depthsDp[i] > 0.05f) left = true
            val lumpCount = ceil(taken / 4.5f).toInt()
            for (lump in 0 until lumpCount) {
                clumps.add(Offset(x, fallAtDp(x) - taken * (lump + 0.5f) * 0.5f))
            }
        }
        hasSnow = left
        version.intValue++
        return clumps
    }

    fun melt(amountDp: Float) {
        if (!hasSnow || amountDp <= 0f) return
        var left = false
        for (i in depthsDp.indices) {
            val d = depthsDp[i]
            if (d <= 0f) continue
            val next = max(0f, d - amountDp)
            depthsDp[i] = next
            if (next > 0f) left = true
        }
        hasSnow = left
        version.intValue++
    }

    fun clear() {
        if (!hasSnow) return
        depthsDp.fill(0f)
        hasSnow = false
        seeded = true
        version.intValue++
    }
}

@Stable
class SnowLedgeState(
    internal val drift: SnowDriftState = SnowDriftState(),
) {
    internal var coords: LayoutCoordinates? = null
    internal var radiusDp: Float = 20f
    internal var open: Boolean = true
    internal var widthPx: Float = 0f

    fun edgeInRoot(hostRootOrigin: Offset): Rect? {
        val c = coords ?: return null
        if (!c.isAttached || !open || c.size.width <= 0 || c.size.height <= 0) return null
        val p = c.positionInRoot() - hostRootOrigin
        return Rect(p.x, p.y, p.x + c.size.width, p.y + c.size.height)
    }

    fun drop(controller: SnowfallController) {
        val clumps = drift.sweep()
        if (clumps.isNotEmpty()) {
            controller.dropFromLedge(this, clumps, pushDpPerSec = 0f)
        }
    }
}

@Stable
class SnowfallController internal constructor(
    private val density: Float,
) {
    var enabled by mutableStateOf(true)
    var reduceMotion by mutableStateOf(false)
    var speed by mutableFloatStateOf(1f)

    internal var hostOrigin by mutableStateOf(Offset.Zero)
    internal var hostWidthPx by mutableFloatStateOf(0f)
    internal var hostHeightPx by mutableFloatStateOf(0f)

    internal val clockSec = mutableFloatStateOf(0f)
    internal val level = mutableFloatStateOf(1f)
    internal val clumpsVersion = mutableIntStateOf(0)

    internal val ledges = mutableListOf<SnowLedgeState>()
    internal val clumps = ArrayList<SnowClump>(CLUMP_LIMIT)
    private val rng = Random(2026)

    private var idleSec = 0f
    internal var isAwake = mutableStateOf(true)
    private var lastFrameSec = 0f
    private var landingAccum = 0f

    val falling: Boolean get() = enabled && !reduceMotion

    fun wake() {
        idleSec = 0f
        if (!isAwake.value && falling) {
            isAwake.value = true
        }
    }

    internal fun register(ledge: SnowLedgeState) {
        if (!ledges.contains(ledge)) ledges.add(ledge)
    }

    internal fun unregister(ledge: SnowLedgeState) {
        ledges.remove(ledge)
    }

    internal fun dropFromLedge(ledge: SnowLedgeState, clumpsDp: List<Offset>, pushDpPerSec: Float) {
        val rect = ledge.edgeInRoot(hostOrigin) ?: return
        val pushPx = pushDpPerSec * density
        for (pt in clumpsDp) {
            if (clumps.size >= CLUMP_LIMIT) break
            clumps.add(
                SnowClump(
                    xPx = rect.left + pt.x * density,
                    yPx = rect.top + pt.y * density,
                    vxPx = pushPx * (0.3f + rng.nextFloat() * 0.7f) + (rng.nextFloat() - 0.5f) * 36f * density,
                    vyPx = -rng.nextFloat() * 46f * density,
                    radiusPx = (0.9f + rng.nextFloat() * 1.4f) * density,
                    ageSec = -rng.nextFloat() * 0.10f,
                ),
            )
        }
        if (clumps.isNotEmpty()) {
            clumpsVersion.intValue++
            wake()
        }
    }

    internal fun advance(dtSec: Float) {
        val step = dtSec.coerceIn(0f, 0.05f) * speed.coerceIn(0.5f, 2f)
        if (!falling) {
            if (level.floatValue > 0f) {
                level.floatValue = max(0f, level.floatValue - step / FADE_SECONDS)
            }
            if (clumps.isNotEmpty()) {
                clumps.clear()
                clumpsVersion.intValue++
            }
            for (ledge in ledges) {
                if (!ledge.drift.isEmpty) ledge.drift.clear()
            }
            return
        }

        val prevTime = clockSec.floatValue
        val nowTime = prevTime + step
        clockSec.floatValue = nowTime
        if (level.floatValue < 1f) {
            level.floatValue = min(1f, level.floatValue + step / FADE_SECONDS)
        }

        // Advance falling clumps
        if (clumps.isNotEmpty()) {
            val gPx = CLUMP_GRAVITY_DP * density
            val iter = clumps.iterator()
            while (iter.hasNext()) {
                val c = iter.next()
                c.ageSec += step
                if (c.ageSec < 0f) continue
                c.vyPx += gPx * step
                c.xPx += c.vxPx * step
                c.yPx += c.vyPx * step
                if (c.ageSec >= CLUMP_LIFE_SECONDS) iter.remove()
            }
            clumpsVersion.intValue++
        }

        // Deposit flakes crossing each active ledge's top edge
        val fieldW = hostWidthPx / density
        val fieldH = hostHeightPx / density
        if (fieldW > 20f && fieldH > 20f && ledges.isNotEmpty()) {
            val count = ((fieldW * fieldH) / AREA_PER_FLAKE_DP).roundToInt().coerceIn(12, FLAKE_COUNT)
            for (ledge in ledges) {
                val rect = ledge.edgeInRoot(hostOrigin) ?: continue
                val ledgeW = rect.width / density
                ledge.drift.ensureInitialDusting(ledgeW, ledge.radiusDp)
                val topDp = rect.top / density
                val leftDp = rect.left / density
                val rightDp = rect.right / density
                for (i in 0 until count) {
                    val flake = SHARED_FLAKES[i]
                    val y0 = flake.yAt(prevTime, fieldH)
                    val y1 = flake.yAt(nowTime, fieldH)
                    if (y1 >= y0 && topDp in y0..y1) {
                        val fx = flake.xAt(nowTime, fieldW)
                        if (fx in leftDp..rightDp) {
                            val localX = fx - leftDp
                            val amount = (0.35f + flake.depth * 0.45f) * 1.15f
                            ledge.drift.land(localX, amount, ledgeW, ledge.radiusDp)
                        }
                    }
                }
            }
        }

        // Periodically top off ledges slightly during idle to avoid starving small viewports
        landingAccum += step
        if (landingAccum >= 1.2f) {
            landingAccum = 0f
            for (ledge in ledges) {
                val rect = ledge.edgeInRoot(hostOrigin) ?: continue
                val ledgeW = rect.width / density
                if (ledgeW > ledge.radiusDp * 2f) {
                    ledge.drift.land(
                        xDp = rng.nextFloat() * ledgeW,
                        amountDp = 0.55f,
                        width = ledgeW,
                        radius = ledge.radiusDp,
                    )
                }
            }
        }

        // Battery budget: pause ticking after 20s idle when no clumps are airborne
        idleSec += dtSec.coerceIn(0f, 0.05f)
        if (idleSec >= SETTLE_AFTER_SECONDS && clumps.isEmpty()) {
            isAwake.value = false
        }
        lastFrameSec = nowTime
    }

    internal fun clearImmediately() {
        level.floatValue = 0f
        isAwake.value = false
        idleSec = 0f
        if (clumps.isNotEmpty()) {
            clumps.clear()
            clumpsVersion.intValue++
        }
        for (ledge in ledges) {
            if (!ledge.drift.isEmpty) ledge.drift.clear()
        }
    }
}

val LocalSnowfallController = staticCompositionLocalOf<SnowfallController?> { null }

/**
 * Root host for Material mode snowfall and falling swept clumps overlay.
 */
@Composable
fun SnowfallHost(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current.density
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f

    val controller = remember(density) { SnowfallController(density) }
    LaunchedEffect(enabled, reduceMotion, animSpeed) {
        controller.enabled = enabled
        controller.reduceMotion = reduceMotion
        controller.speed = animSpeed
        if (enabled && !reduceMotion) controller.wake() else controller.clearImmediately()
    }

    // Wake snowfall whenever the user touches or scrolls anywhere in the app
    val wakeOnTouch = Modifier.pointerInput(controller) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.any { it.pressed }) {
                    controller.wake()
                }
            }
        }
    }

    LaunchedEffect(controller, controller.isAwake.value, enabled, reduceMotion) {
        if (!controller.isAwake.value || !enabled || reduceMotion) return@LaunchedEffect
        var prevNanos = 0L
        while (isActive && controller.isAwake.value && controller.falling) {
            withFrameNanos { nanos ->
                val dt = if (prevNanos == 0L) 0.016f else ((nanos - prevNanos) / 1_000_000_000f)
                prevNanos = nanos
                controller.advance(dt)
            }
        }
    }

    val bankColor = if (isDark) scheme.onSurface else scheme.surfaceContainerLowest
    val rimColor = if (isDark) null else scheme.outline
    val clumpStroke = remember(density, rimColor) { if (rimColor != null) Stroke(width = 0.8f * density) else null }

    CompositionLocalProvider(LocalSnowfallController provides controller) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    controller.hostOrigin = coords.positionInRoot()
                    controller.hostWidthPx = coords.size.width.toFloat()
                    controller.hostHeightPx = coords.size.height.toFloat()
                }
                .then(wakeOnTouch),
        ) {
            content()

            // Swept clumps fall in front of the mini-player & pages
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ver = controller.clumpsVersion.intValue
                if (ver < 0 || controller.clumps.isEmpty()) return@Canvas
                for (c in controller.clumps) {
                    if (c.ageSec < 0f) continue
                    val gone = ((c.ageSec / CLUMP_LIFE_SECONDS - 0.5f) / 0.5f).coerceIn(0f, 1f)
                    val a = 0.90f * (1f - gone)
                    drawCircle(color = bankColor.copy(alpha = a), radius = c.radiusPx, center = Offset(c.xPx, c.yPx))
                    if (rimColor != null && clumpStroke != null) {
                        drawCircle(
                            color = rimColor.copy(alpha = 0.70f * (1f - gone)),
                            radius = c.radiusPx,
                            center = Offset(c.xPx, c.yPx),
                            style = clumpStroke,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Draws falling snow flakes behind Material pages (Home, Library, Playlists).
 * Reads `clockSec` strictly inside `Canvas` draw scope so zero composable recompositions occur.
 */
@Composable
fun SnowBackdrop(
    modifier: Modifier = Modifier,
    flakeLimit: Int = FLAKE_COUNT,
) {
    val controller = LocalSnowfallController.current ?: return
    if (!controller.falling) return
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val flakeColor = if (isDark) scheme.onSurface else scheme.outline
    var localOrigin by remember { mutableStateOf(Offset.Zero) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords -> localOrigin = coords.positionInRoot() },
    ) {
        val shown = controller.level.floatValue
        if (shown <= 0.005f) return@Canvas
        val time = controller.clockSec.floatValue
        val d = density
        val fieldW = (controller.hostWidthPx / d).coerceAtLeast(size.width / d)
        val fieldH = (controller.hostHeightPx / d).coerceAtLeast(size.height / d)
        val offX = (localOrigin.x - controller.hostOrigin.x) / d
        val offY = (localOrigin.y - controller.hostOrigin.y) / d
        val viewW = size.width / d
        val viewH = size.height / d
        val count = ((fieldW * fieldH) / AREA_PER_FLAKE_DP).roundToInt().coerceIn(12, flakeLimit.coerceIn(12, FLAKE_COUNT))
        for (i in 0 until count) {
            val flake = SHARED_FLAKES[i]
            val x = flake.xAt(time, fieldW) - offX
            if (x < -4f || x > viewW + 4f) continue
            val y = flake.yAt(time, fieldH) - offY
            if (y < -4f || y > viewH + 4f) continue
            drawCircle(
                color = flakeColor.copy(alpha = flake.alpha * shown),
                radius = flake.radiusDp * d,
                center = Offset(x * d, y * d),
            )
        }
    }
}

/**
 * Wraps a floating rounded surface (e.g., `MaterialMiniPlayer`) so snow settles organically
 * along its top rim, unclipped above the card corners, and brushes off under horizontal swipes.
 */
@Composable
fun SnowLedge(
    cornerRadius: Dp,
    open: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val controller = LocalSnowfallController.current
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.surface.luminance() < 0.5f
    val bankColor = if (isDark) scheme.onSurface else scheme.surfaceContainerLowest
    val rimColor = if (isDark) null else scheme.outline
    val density = LocalDensity.current.density
    val bankPath = remember { Path() }
    val bankStroke = remember(density, rimColor) { if (rimColor != null) Stroke(width = 0.8f * density) else null }

    val ledgeState = remember { SnowLedgeState() }
    ledgeState.radiusDp = cornerRadius.value
    ledgeState.open = open

    DisposableEffect(controller, ledgeState) {
        controller?.register(ledgeState)
        onDispose { controller?.unregister(ledgeState) }
    }

    LaunchedEffect(open, controller) {
        if (!open && controller != null) {
            ledgeState.drop(controller)
        }
    }

    val snowController = controller
    val falling = snowController?.falling == true
    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                ledgeState.coords = coords
                ledgeState.widthPx = coords.size.width.toFloat()
                if (falling) {
                    ledgeState.drift.ensureInitialDusting(coords.size.width / density, cornerRadius.value)
                }
            }
            .then(
                if (falling) {
                    val activeController = requireNotNull(snowController)
                    Modifier.pointerInput(activeController, ledgeState) {
                        awaitPointerEventScope {
                            var activePointerId: androidx.compose.ui.input.pointer.PointerId? = null
                            var startPos: Offset? = null
                            var prevX = 0f
                            var droppedAll = false
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val tracked = activePointerId?.let { id ->
                                    event.changes.firstOrNull { it.id == id }
                                }
                                if (tracked == null) {
                                    val down = event.changes.firstOrNull { it.pressed }
                                    if (down != null) {
                                        activePointerId = down.id
                                        startPos = down.position
                                        prevX = down.position.x
                                        droppedAll = false
                                    } else {
                                        activePointerId = null
                                        startPos = null
                                        droppedAll = false
                                    }
                                    continue
                                }
                                if (tracked.pressed && startPos != null) {
                                    val moved = tracked.position - startPos
                                    val slopPx = SWEEP_SLOP_DP * density
                                    if (!ledgeState.drift.isEmpty && hypotPx(moved) >= slopPx) {
                                        if (abs(moved.y) > abs(moved.x) * 1.5f) {
                                            if (!droppedAll) {
                                                droppedAll = true
                                                ledgeState.drop(activeController)
                                            }
                                        } else {
                                            val dx = tracked.position.x - prevX
                                            val sign = if (dx >= 0f) 1f else -1f
                                            val clumps = ledgeState.drift.sweep(
                                                atDp = tracked.position.x / density,
                                                reachDp = SWEEP_REACH_DP,
                                            )
                                            if (clumps.isNotEmpty()) {
                                                activeController.dropFromLedge(ledgeState, clumps, pushDpPerSec = sign * 70f)
                                            }
                                        }
                                    }
                                    prevX = tracked.position.x
                                } else if (!tracked.pressed) {
                                    activePointerId = null
                                    startPos = null
                                    droppedAll = false
                                }
                            }
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        content()

        if (falling) {
            val activeController = requireNotNull(snowController)
            val bankTopOffsetPx = (-DRIFT_DEEPEST_DP * density).roundToInt()
            val bankHeight = (DRIFT_DEEPEST_DP + cornerRadius.value).dp
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, bankTopOffsetPx) }
                    .height(bankHeight),
            ) {
                val ver = ledgeState.drift.version.intValue
                if (ver < 0 || ledgeState.drift.isEmpty) return@Canvas
                val shown = activeController.level.floatValue
                if (shown <= 0.005f) return@Canvas

                val d = density
                val drift = ledgeState.drift
                val fill = bankColor.copy(alpha = 0.92f * shown)
                val strokeColor = rimColor?.copy(alpha = 0.70f * shown)

                var from = -1
                val len = drift.length
                for (i in 0..len) {
                    val lying = i < len && drift.depthAt(i) > DRIFT_THIN_DP
                    if (lying && from < 0) from = i
                    if (lying || from < 0) continue
                    buildDriftBankPathInto(bankPath, drift, from, i, d)
                    drawPath(path = bankPath, color = fill)
                    if (bankStroke != null && strokeColor != null) {
                        drawPath(path = bankPath, color = strokeColor, style = bankStroke)
                    }
                    from = -1
                }
            }
        }
    }
}

private fun hypotPx(offset: Offset): Float = sqrt(offset.x * offset.x + offset.y * offset.y)

private fun buildDriftBankPathInto(
    out: Path,
    drift: SnowDriftState,
    from: Int,
    to: Int,
    density: Float,
): Path {
    fun edgeY(i: Int): Float = (DRIFT_DEEPEST_DP + drift.fallAtDp(drift.xAtDp(i))) * density
    var lastX = (drift.xAtDp(from) - DRIFT_STEP_DP * 0.5f) * density
    var lastY = edgeY(from)
    out.reset()
    out.moveTo(lastX, lastY)
    for (i in from until to) {
        val nx = drift.xAtDp(i) * density
        val ny = edgeY(i) - drift.depthAt(i) * density
        val mx = (lastX + nx) * 0.5f
        val my = (lastY + ny) * 0.5f
        out.quadraticTo(lastX, lastY, mx, my)
        lastX = nx
        lastY = ny
    }
    val endX = (drift.xAtDp(to - 1) + DRIFT_STEP_DP * 0.5f) * density
    val endY = edgeY(to - 1)
    out.quadraticTo(lastX, lastY, endX, endY)
    for (i in (to - 1) downTo from) {
        val rest = min(drift.depthAt(i) * 0.40f, 1.2f) * density
        out.lineTo(drift.xAtDp(i) * density, edgeY(i) + rest)
    }
    out.close()
    return out
}
