package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * BeatWave GlassDepth surface helpers for elevated pills, metadata badges, and
 * frosted panels sitting on top of the deep-blurred full-screen player backdrop.
 */
@Composable
fun Modifier.glassDepthSurface(
    shape: CornerBasedShape = RoundedCornerShape(18.dp),
    selected: Boolean = false,
    accentColor: Color? = null,
    borderWidth: Dp = if (selected) 1.dp else 0.75.dp,
): Modifier {
    val topAlpha = if (selected) 0.28f else 0.15f
    val bottomAlpha = if (selected) 0.16f else 0.07f
    val base = if (selected && accentColor != null) accentColor else Color.White

    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    base.copy(alpha = topAlpha),
                    base.copy(alpha = bottomAlpha),
                )
            ),
            shape,
        )
        .border(
            width = borderWidth,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (selected) 0.45f else 0.26f),
                    Color.White.copy(alpha = if (selected) 0.14f else 0.06f),
                )
            ),
            shape = shape,
        )
}
