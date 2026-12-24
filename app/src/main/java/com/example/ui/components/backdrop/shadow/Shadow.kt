package com.example.ui.components.backdrop.shadow

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * Outer elevation drop shadow rendered cleanly beneath a floating glass surface,
 * matching BeatWave's `Shadow` API.
 */
@Immutable
data class Shadow(
    val radius: Dp = 14.dp,
    val offset: DpOffset = DpOffset(0.dp, 6.dp),
    val color: Color = Color.Black.copy(alpha = 0.24f),
) {
    companion object {
        val Default = Shadow()
    }
}

/**
 * Optional inner ambient shadow for recessed glass controls or concave glass depth.
 */
@Immutable
data class InnerShadow(
    val radius: Dp = 6.dp,
    val offset: DpOffset = DpOffset(0.dp, 2.dp),
    val color: Color = Color.Black.copy(alpha = 0.14f),
)
