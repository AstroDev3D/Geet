package com.example.ui.components.backdrop

import android.graphics.RenderEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * Abstraction for any drawable backdrop source sampled by [Modifier.drawBackdrop].
 */
@Stable
interface Backdrop {
    val isCoordinatesDependent: Boolean

    fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    )
}

/**
 * A [Backdrop] backed by an arbitrary procedural canvas draw block (e.g. a solid
 * color, gradient, or live artwork wash).
 */
@Immutable
class CanvasBackdrop(
    private val onDraw: DrawScope.() -> Unit,
) : Backdrop {
    override val isCoordinatesDependent: Boolean = false

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        onDraw()
    }
}

/**
 * Composites multiple [Backdrop] layers in order so a glass surface can sample
 * stacked sources seamlessly.
 */
@Immutable
class CombinedBackdrop(
    private vararg val backdrops: Backdrop,
) : Backdrop {
    override val isCoordinatesDependent: Boolean
        get() = backdrops.any { it.isCoordinatesDependent }

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        for (backdrop in backdrops) {
            with(backdrop) {
                drawBackdrop(density, coordinates, layerBlock)
            }
        }
    }
}

/**
 * Receiver scope for composing hardware [RenderEffect] chains inside [Modifier.drawBackdrop].
 */
interface BackdropEffectScope : Density {
    val size: Size
    val layoutDirection: LayoutDirection
    val shape: Shape
    val runtimeShaderCache: RuntimeShaderCache
    var padding: Float
    var renderEffect: RenderEffect?
}

internal class BackdropEffectScopeImpl(
    override val runtimeShaderCache: RuntimeShaderCache = RuntimeShaderCache(),
) : BackdropEffectScope {
    override var density: Float = 1f
    override var fontScale: Float = 1f
    override var size: Size = Size.Zero
    override var layoutDirection: LayoutDirection = LayoutDirection.Ltr
    override var shape: Shape = androidx.compose.ui.graphics.RectangleShape
    override var padding: Float = 0f
    override var renderEffect: RenderEffect? = null

    fun reset(
        density: Density,
        size: Size,
        layoutDirection: LayoutDirection,
        shape: Shape,
    ) {
        this.density = density.density
        this.fontScale = density.fontScale
        this.size = size
        this.layoutDirection = layoutDirection
        this.shape = shape
        this.padding = 0f
        this.renderEffect = null
    }
}
