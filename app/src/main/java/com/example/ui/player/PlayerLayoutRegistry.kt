package com.example.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * BeatWave's `PlayerLayoutRegistry`: stores the measured root-coordinate bounds of the
 * docked Mini Player pill, Mini Player artwork, and Full Player artwork stage.
 *
 * All fields are plain `@Volatile` values (not Compose snapshot state) so reading them
 * inside the morph overlay's draw/graphicsLayer phase NEVER causes per-frame recomposition.
 */
@Stable
class PlayerLayoutRegistry {
    @Volatile
    var miniPillBounds: Rect? = null

    @Volatile
    var miniPillCornerRadiusPx: Float = 0f

    @Volatile
    var miniArtworkBounds: Rect? = null

    @Volatile
    var miniArtworkCornerRadiusPx: Float = 0f

    @Volatile
    var fullArtworkBounds: Rect? = null

    @Volatile
    var fullArtworkCornerRadiusPx: Float = 0f

    fun clearMiniBounds() {
        miniPillBounds = null
        miniArtworkBounds = null
    }

    fun clearFullBounds() {
        fullArtworkBounds = null
        fullArtworkCornerRadiusPx = 0f
    }
}

val LocalPlayerLayoutRegistry = staticCompositionLocalOf<PlayerLayoutRegistry?> { null }

@Composable
fun rememberPlayerLayoutRegistry(): PlayerLayoutRegistry =
    remember { PlayerLayoutRegistry() }

/** Registers the docked Mini Player pill container bounds for container morphing. */
@Composable
fun Modifier.registerMiniPillBounds(
    registry: PlayerLayoutRegistry? = LocalPlayerLayoutRegistry.current,
    cornerRadius: Dp = 26.dp,
): Modifier {
    if (registry == null) return this
    val radiusPx = with(LocalDensity.current) { cornerRadius.toPx() }
    return this.onGloballyPositioned { coords ->
        if (coords.isAttached) {
            val rect = coords.boundsInRoot()
            if (rect.width > 1f && rect.height > 1f) {
                registry.miniPillBounds = rect
                registry.miniPillCornerRadiusPx = radiusPx
            }
        }
    }
}

/** Registers the docked Mini Player artwork bounds as the morph source rect. */
@Composable
fun Modifier.registerMiniArtworkBounds(
    registry: PlayerLayoutRegistry? = LocalPlayerLayoutRegistry.current,
    cornerRadius: Dp = 13.dp,
): Modifier {
    if (registry == null) return this
    val radiusPx = with(LocalDensity.current) { cornerRadius.toPx() }
    return this.onGloballyPositioned { coords ->
        if (coords.isAttached) {
            val rect = coords.boundsInRoot()
            if (rect.width > 1f && rect.height > 1f) {
                registry.miniArtworkBounds = rect
                registry.miniArtworkCornerRadiusPx = radiusPx
            }
        }
    }
}

/** Registers the Full Player elevated artwork bounds as the morph destination rect. */
@Composable
fun Modifier.registerFullArtworkBounds(
    registry: PlayerLayoutRegistry? = LocalPlayerLayoutRegistry.current,
    cornerRadius: Dp = 24.dp,
): Modifier {
    if (registry == null) return this
    val radiusPx = with(LocalDensity.current) { cornerRadius.toPx() }
    return this.onGloballyPositioned { coords ->
        if (coords.isAttached) {
            val rect = coords.boundsInRoot()
            if (rect.width > 1f && rect.height > 1f) {
                registry.fullArtworkBounds = rect
                registry.fullArtworkCornerRadiusPx = radiusPx
            }
        }
    }
}
