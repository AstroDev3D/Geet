package com.example.ui.components.backdrop.backdrops

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import com.example.ui.components.backdrop.Backdrop

/**
 * BeatWave's [LayerBackdrop]: records the app's content subtree into a [GraphicsLayer]
 * once per non-frozen frame and allows any floating glass surface to sample the exact
 * pixels behind its root-relative bounds.
 *
 * Note: [hasRecorded] and [layerCoordinates] are deliberately plain non-snapshot fields
 * so reading them during the draw phase never triggers Compose invalidation loops.
 */
@Stable
class LayerBackdrop(
    val graphicsLayer: GraphicsLayer,
    internal val onDraw: ContentDrawScope.() -> Unit = { drawContent() },
) : Backdrop {
    override val isCoordinatesDependent: Boolean = true

    @Volatile
    internal var layerCoordinates: LayoutCoordinates? = null

    @Volatile
    internal var hasRecorded: Boolean = false

    @Volatile
    internal var recordGeneration: Long = 0L

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        if (!hasRecorded) return
        val sourceCoords = layerCoordinates
        if (sourceCoords == null || !sourceCoords.isAttached) return

        val offset = if (coordinates != null && coordinates.isAttached) {
            sourceCoords.positionInRoot() - coordinates.positionInRoot()
        } else {
            Offset.Zero
        }

        withTransform({
            translate(left = offset.x, top = offset.y)
        }) {
            drawLayer(graphicsLayer)
        }
    }
}

/**
 * Creates and remembers a [LayerBackdrop] backed by a Compose [GraphicsLayer].
 * Pass a remembered [onDraw] lambda (just like BeatWave's `MainActivity.kt`) so the
 * backdrop instance is stable across recompositions.
 */
@Composable
fun rememberLayerBackdrop(
    onDraw: ContentDrawScope.() -> Unit = { drawContent() },
): LayerBackdrop {
    val graphicsLayer = rememberGraphicsLayer()
    return remember(graphicsLayer, onDraw) {
        LayerBackdrop(
            graphicsLayer = graphicsLayer,
            onDraw = onDraw,
        )
    }
}

/**
 * Captures the decorated subtree into [backdrop] during draw unless [frozen] returns true.
 * Always emits the real content directly onto the canvas so scrolling remains 100% live
 * even while backdrop re-recording is temporarily frozen during a fast fling or route change.
 */
fun Modifier.layerBackdrop(
    backdrop: LayerBackdrop,
    frozen: () -> Boolean = { false },
): Modifier = this then LayerBackdropElement(backdrop = backdrop, frozen = frozen)

private data class LayerBackdropElement(
    val backdrop: LayerBackdrop,
    val frozen: () -> Boolean,
) : ModifierNodeElement<LayerBackdropNode>() {
    override fun create(): LayerBackdropNode = LayerBackdropNode(backdrop, frozen)

    override fun update(node: LayerBackdropNode) {
        node.backdrop = backdrop
        node.frozen = frozen
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "layerBackdrop"
    }
}

private class LayerBackdropNode(
    var backdrop: LayerBackdrop,
    var frozen: () -> Boolean,
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        backdrop.layerCoordinates = coordinates
    }

    override fun onDetach() {
        backdrop.layerCoordinates = null
        super.onDetach()
    }

    override fun ContentDrawScope.draw() {
        val layer = backdrop.graphicsLayer
        val shouldSkipRecord = backdrop.hasRecorded && frozen()

        if (!shouldSkipRecord && size.width > 0f && size.height > 0f) {
            try {
                layer.record {
                    with(backdrop) {
                        this@draw.onDraw()
                    }
                }
                backdrop.hasRecorded = true
                backdrop.recordGeneration++
            } catch (_: Throwable) {
                // Never crash draw phase if hardware canvas/layer is temporarily detached
            }
        }

        if (backdrop.hasRecorded && !shouldSkipRecord) {
            drawLayer(layer)
        } else {
            drawContent()
        }
    }
}

/**
 * Scroll/fling backdrop freeze controller matching BeatWave's non-snapshot timestamp design.
 *
 * Uses plain `@Volatile` [SystemClock.uptimeMillis] deadlines so calling [frozen] inside
 * the draw phase NEVER registers a Compose snapshot dependency (preventing idle redraw loops).
 */
@Stable
class BackdropFreeze(
    private val settleWindowMs: Long = 140L,
) {
    @Volatile
    private var freezeUntilUptimeMs: Long = 0L

    fun freezeFor(durationMs: Long) {
        val target = SystemClock.uptimeMillis() + durationMs
        if (target > freezeUntilUptimeMs) {
            freezeUntilUptimeMs = target
        }
    }

    fun frozen(): Boolean = SystemClock.uptimeMillis() < freezeUntilUptimeMs

    val connection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y != 0f || available.x != 0f) {
                freezeFor(settleWindowMs)
            }
            return Offset.Zero
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (consumed.y != 0f || consumed.x != 0f) {
                freezeFor(settleWindowMs)
            }
            return Offset.Zero
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            freezeFor(220L)
            return Velocity.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            freezeFor(settleWindowMs)
            return Velocity.Zero
        }
    }
}

@Composable
fun rememberBackdropFreeze(settleWindowMs: Long = 140L): BackdropFreeze =
    remember(settleWindowMs) { BackdropFreeze(settleWindowMs) }

/**
 * Freezes backdrop recording briefly during route transitions so animated screen slides
 * don't re-record the full window on every frame of the transition.
 */
@Stable
class NavTransitionFreeze {
    @Volatile
    private var freezeUntilUptimeMs: Long = 0L

    fun trigger(durationMs: Long = 280L) {
        val target = SystemClock.uptimeMillis() + durationMs
        if (target > freezeUntilUptimeMs) {
            freezeUntilUptimeMs = target
        }
    }

    fun frozen(): Boolean = SystemClock.uptimeMillis() < freezeUntilUptimeMs
}

@Composable
fun rememberNavTransitionFreeze(
    currentRoute: String?,
    durationMs: Long = 280L,
): NavTransitionFreeze {
    val freeze = remember { NavTransitionFreeze() }
    LaunchedEffect(currentRoute) {
        if (currentRoute != null) {
            freeze.trigger(durationMs)
        }
    }
    DisposableEffect(Unit) {
        onDispose { }
    }
    return freeze
}
