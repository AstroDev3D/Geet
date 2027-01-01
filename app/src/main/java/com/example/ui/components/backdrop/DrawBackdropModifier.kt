package com.example.ui.components.backdrop

import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import com.example.ui.components.backdrop.highlight.Highlight
import com.example.ui.components.backdrop.highlight.toClipPath
import com.example.ui.components.backdrop.shadow.InnerShadow
import com.example.ui.components.backdrop.shadow.Shadow
import kotlin.math.ceil
import kotlin.math.max

/**
 * BeatWave's core [Modifier.drawBackdrop] rendering node.
 *
 * Samples [backdrop] into a bounded offscreen [GraphicsLayer] at [backdropScale] resolution,
 * applies the hardware [effects] chain (saturation, Gaussian blur, and AGSL lens refraction
 * on API 33+), strictly clips the processed layer to [shape] (guaranteeing zero rectangular
 * blur overflow), overlays [onDrawSurface] tint and directional specular [highlight] rim,
 * draws soft drop [shadow] beneath the shape, and finally draws the composable's own content.
 *
 * Supports:
 * - [frozen]: holds the last processed backdrop layer during transient bounds animations.
 * - [loopBucket]: pools one processed layer per bucket for looping canvas backdrops.
 */
fun Modifier.drawBackdrop(
    backdrop: Backdrop,
    shape: () -> Shape,
    effects: BackdropEffectScope.() -> Unit,
    highlight: (() -> Highlight?)? = null,
    shadow: (() -> Shadow?)? = null,
    innerShadow: (() -> InnerShadow?)? = null,
    onDrawBehind: (DrawScope.() -> Unit)? = null,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    backdropScale: Float = 1f,
    frozen: () -> Boolean = { false },
    loopBucket: (() -> Int)? = null,
): Modifier = this then DrawBackdropElement(
    backdrop = backdrop,
    shape = shape,
    effects = effects,
    highlight = highlight,
    shadow = shadow,
    innerShadow = innerShadow,
    onDrawBehind = onDrawBehind,
    onDrawSurface = onDrawSurface,
    backdropScale = backdropScale,
    frozen = frozen,
    loopBucket = loopBucket,
)

private data class DrawBackdropElement(
    val backdrop: Backdrop,
    val shape: () -> Shape,
    val effects: BackdropEffectScope.() -> Unit,
    val highlight: (() -> Highlight?)?,
    val shadow: (() -> Shadow?)?,
    val innerShadow: (() -> InnerShadow?)?,
    val onDrawBehind: (DrawScope.() -> Unit)?,
    val onDrawSurface: (DrawScope.() -> Unit)?,
    val backdropScale: Float,
    val frozen: () -> Boolean,
    val loopBucket: (() -> Int)?,
) : ModifierNodeElement<DrawBackdropNode>() {
    override fun create(): DrawBackdropNode = DrawBackdropNode(
        backdrop = backdrop,
        shape = shape,
        effects = effects,
        highlight = highlight,
        shadow = shadow,
        innerShadow = innerShadow,
        onDrawBehind = onDrawBehind,
        onDrawSurface = onDrawSurface,
        backdropScale = backdropScale,
        frozen = frozen,
        loopBucket = loopBucket,
    )

    override fun update(node: DrawBackdropNode) {
        val scaleChanged = node.backdropScale != backdropScale
        val backdropChanged = node.backdrop !== backdrop
        node.backdrop = backdrop
        node.shape = shape
        node.effects = effects
        node.highlight = highlight
        node.shadow = shadow
        node.innerShadow = innerShadow
        node.onDrawBehind = onDrawBehind
        node.onDrawSurface = onDrawSurface
        node.backdropScale = backdropScale
        node.frozen = frozen
        node.loopBucket = loopBucket
        if (scaleChanged || backdropChanged) {
            node.invalidateBucketCache()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "drawBackdrop"
    }
}

private class DrawBackdropNode(
    var backdrop: Backdrop,
    var shape: () -> Shape,
    var effects: BackdropEffectScope.() -> Unit,
    var highlight: (() -> Highlight?)?,
    var shadow: (() -> Shadow?)?,
    var innerShadow: (() -> InnerShadow?)?,
    var onDrawBehind: (DrawScope.() -> Unit)?,
    var onDrawSurface: (DrawScope.() -> Unit)?,
    var backdropScale: Float,
    var frozen: () -> Boolean,
    var loopBucket: (() -> Int)?,
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {

    private var coordinates: LayoutCoordinates? = null
    private var primaryLayer: GraphicsLayer? = null
    private var hasPrimaryRecorded: Boolean = false
    private val bucketLayers = HashMap<Int, GraphicsLayer>()
    private val effectScope = BackdropEffectScopeImpl()
    private val shadowPaint = Paint()

    fun invalidateBucketCache() {
        hasPrimaryRecorded = false
        releaseBucketLayers()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
    }

    override fun onDetach() {
        coordinates = null
        releaseAllLayers()
        effectScope.runtimeShaderCache.clear()
        super.onDetach()
    }

    private fun releaseBucketLayers() {
        if (bucketLayers.isEmpty()) return
        val graphicsContext = runCatching { requireGraphicsContext() }.getOrNull()
        if (graphicsContext != null) {
            bucketLayers.values.forEach { layer ->
                runCatching { graphicsContext.releaseGraphicsLayer(layer) }
            }
        }
        bucketLayers.clear()
    }

    private fun releaseAllLayers() {
        val graphicsContext = runCatching { requireGraphicsContext() }.getOrNull()
        primaryLayer?.let { layer ->
            if (graphicsContext != null) {
                runCatching { graphicsContext.releaseGraphicsLayer(layer) }
            }
        }
        primaryLayer = null
        hasPrimaryRecorded = false
        releaseBucketLayers()
    }

    private fun obtainPrimaryLayer(): GraphicsLayer? {
        primaryLayer?.let { return it }
        val graphicsContext = runCatching { requireGraphicsContext() }.getOrNull() ?: return null
        val created = graphicsContext.createGraphicsLayer()
        primaryLayer = created
        return created
    }

    private fun obtainBucketLayer(bucket: Int): Pair<GraphicsLayer, Boolean>? {
        bucketLayers[bucket]?.let { return it to false }
        val graphicsContext = runCatching { requireGraphicsContext() }.getOrNull() ?: return null
        // Cap pool size defensively so runaway bucket indices cannot leak GPU memory
        if (bucketLayers.size >= 24) {
            releaseBucketLayers()
        }
        val created = graphicsContext.createGraphicsLayer()
        bucketLayers[bucket] = created
        return created to true
    }

    override fun ContentDrawScope.draw() {
        if (size.width <= 0.5f || size.height <= 0.5f) {
            drawContent()
            return
        }

        val currentShape = shape()
        val outline = currentShape.createOutline(size, layoutDirection, this)
        val clipPath = outline.toClipPath()

        // 1. Optional shadow drawn strictly behind the glass shape (never clipped by the pill)
        shadow?.invoke()?.let { dropShadow ->
            drawSoftShadow(outline, dropShadow)
        }

        // 2. Optional caller-supplied draw-behind pass
        onDrawBehind?.invoke(this)

        // 3. Hardware RenderEffect backdrop capture & processing clipped strictly to shape
        val clampedScale = backdropScale.coerceIn(0.15f, 1f)
        val scaledWidth = max(1, ceil(size.width * clampedScale).toInt())
        val scaledHeight = max(1, ceil(size.height * clampedScale).toInt())
        val scaledSize = androidx.compose.ui.geometry.Size(scaledWidth.toFloat(), scaledHeight.toFloat())

        val activeBucket = loopBucket?.invoke()
        val targetLayer: GraphicsLayer?
        val shouldRecord: Boolean

        if (activeBucket != null) {
            val pair = obtainBucketLayer(activeBucket)
            targetLayer = pair?.first
            shouldRecord = pair?.second == true
        } else {
            targetLayer = obtainPrimaryLayer()
            shouldRecord = !(hasPrimaryRecorded && frozen())
        }

        if (targetLayer != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (shouldRecord) {
                effectScope.reset(
                    density = this,
                    size = scaledSize,
                    layoutDirection = layoutDirection,
                    shape = currentShape,
                )
                effectScope.effects()

                targetLayer.renderEffect = effectScope.renderEffect?.asComposeRenderEffect()
                targetLayer.clip = true

                try {
                    targetLayer.record(size = IntSize(scaledWidth, scaledHeight)) {
                        scale(
                            scaleX = clampedScale,
                            scaleY = clampedScale,
                            pivot = androidx.compose.ui.geometry.Offset.Zero,
                        ) {
                            with(backdrop) {
                                drawBackdrop(
                                    density = this@draw,
                                    coordinates = coordinates,
                                    layerBlock = null,
                                )
                            }
                        }
                    }
                    if (activeBucket == null) {
                        hasPrimaryRecorded = true
                    }
                } catch (_: Throwable) {
                    if (activeBucket != null) {
                        bucketLayers.remove(activeBucket)?.let { failed ->
                            val gc = runCatching { requireGraphicsContext() }.getOrNull()
                            if (gc != null) runCatching { gc.releaseGraphicsLayer(failed) }
                        }
                    } else {
                        hasPrimaryRecorded = false
                    }
                }
            }

            // Strictly clip processed backdrop, surface tint, and specular rim inside the rounded shape
            clipPath(clipPath) {
                if (activeBucket != null || hasPrimaryRecorded) {
                    val invScaleX = size.width / scaledWidth.toFloat()
                    val invScaleY = size.height / scaledHeight.toFloat()
                    scale(
                        scaleX = invScaleX,
                        scaleY = invScaleY,
                        pivot = androidx.compose.ui.geometry.Offset.Zero,
                    ) {
                        drawLayer(targetLayer)
                    }
                }

                // 4. Surface tint overlay
                onDrawSurface?.invoke(this)

                // 5. Optional inner shadow rim for depth
                innerShadow?.invoke()?.let { inner ->
                    val innerPx = inner.radius.toPx()
                    if (innerPx > 0f && inner.color.alpha > 0.004f) {
                        drawOutline(
                            outline = outline,
                            color = inner.color.copy(alpha = inner.color.alpha * 0.45f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = innerPx.coerceAtMost(8f)),
                        )
                    }
                }

                // 6. Specular rim highlight
                highlight?.invoke()?.let { hl ->
                    val effectiveWidth = (hl.width + hl.blurRadius * 0.25f).toPx()
                    with(hl.style) {
                        drawHighlight(
                            outline = outline,
                            strokeWidthPx = effectiveWidth,
                            alphaMultiplier = hl.alpha,
                        )
                    }
                }
            }
        } else {
            // Safe clipped surface tint fallback on unsupported configurations
            clipPath(clipPath) {
                onDrawSurface?.invoke(this)
                highlight?.invoke()?.let { hl ->
                    val effectiveWidth = (hl.width + hl.blurRadius * 0.25f).toPx()
                    with(hl.style) {
                        drawHighlight(
                            outline = outline,
                            strokeWidthPx = effectiveWidth,
                            alphaMultiplier = hl.alpha,
                        )
                    }
                }
            }
        }

        // 7. Foreground content (icons, text, sliders, etc.)
        drawContent()
    }

    /**
     * Hardware-safe soft ambient drop shadow using concentric translucent outline passes.
     * Avoids `Color.Transparent` + `setShadowLayer`, which Skia frequently suppresses on
     * hardware-accelerated OEM canvases.
     */
    private fun DrawScope.drawSoftShadow(outline: Outline, dropShadow: Shadow) {
        val radiusPx = dropShadow.radius.toPx()
        val baseAlpha = dropShadow.color.alpha
        if (radiusPx <= 0f || baseAlpha <= 0.004f) return

        val dx = dropShadow.offset.x.toPx()
        val dy = dropShadow.offset.y.toPx()
        val layers = 3

        drawIntoCanvas { canvas ->
            val frameworkPaint = shadowPaint.asFrameworkPaint()
            frameworkPaint.reset()
            frameworkPaint.isAntiAlias = true
            frameworkPaint.style = android.graphics.Paint.Style.STROKE

            for (i in layers downTo 1) {
                val fraction = i.toFloat() / layers.toFloat()
                val layerStroke = radiusPx * fraction * 1.15f
                val layerAlpha = (baseAlpha * (1f - fraction * 0.62f) / layers.toFloat())
                    .coerceIn(0f, 1f)
                frameworkPaint.strokeWidth = layerStroke
                frameworkPaint.color = dropShadow.color.copy(alpha = layerAlpha).toArgb()

                canvas.save()
                canvas.translate(dx * fraction * 0.55f, dy * fraction * 0.55f)
                when (outline) {
                    is Outline.Rounded -> {
                        val rr = outline.roundRect
                        canvas.drawRoundRect(
                            left = rr.left,
                            top = rr.top,
                            right = rr.right,
                            bottom = rr.bottom,
                            radiusX = rr.topLeftCornerRadius.x,
                            radiusY = rr.topLeftCornerRadius.y,
                            paint = shadowPaint,
                        )
                    }
                    is Outline.Rectangle -> canvas.drawRect(outline.rect, shadowPaint)
                    is Outline.Generic -> canvas.drawPath(outline.path, shadowPaint)
                }
                canvas.restore()
            }
        }
    }
}
