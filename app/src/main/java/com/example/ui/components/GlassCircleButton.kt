package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.utils.pressScale

/**
 * BeatWave circular Liquid Glass button with tactile spring press feedback and
 * guaranteed >= 48dp accessible hit area.
 */
@Composable
fun GlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    touchTargetSize: Dp = 48.dp,
    selected: Boolean = false,
    accentColor: Color? = null,
    useLiveBackdrop: Boolean = false,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val glassConfig = LocalGlassEffectConfig.current
    val effectiveTint = when {
        selected && accentColor != null -> accentColor.copy(alpha = 0.28f)
        selected -> Color.White.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.12f)
    }

    val surfaceModifier = if (useLiveBackdrop && glassConfig.isEnabledFor(GlassComponent.PLAYER)) {
        Modifier.liquidGlass(
            config = glassConfig.copy(
                surfaceTintColor = if (selected && accentColor != null) accentColor else Color(0xFF22222A),
                surfaceOpacity = if (selected) 0.42f else 0.30f,
                blurRadius = 3f,
                lensHeight = 0.35f,
                lensAmount = 0.45f,
            ),
            shape = CircleShape,
            applyEdgeEffects = true,
            highlightAlpha = if (selected) 0.62f else 0.44f,
            backdropScale = 1f,
        )
    } else {
        Modifier
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        effectiveTint.copy(alpha = (effectiveTint.alpha + 0.08f).coerceAtMost(0.55f)),
                        effectiveTint,
                    )
                ),
                CircleShape,
            )
            .border(
                width = if (selected) 1.dp else 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (selected) 0.48f else 0.30f),
                        Color.White.copy(alpha = if (selected) 0.16f else 0.08f),
                    )
                ),
                shape = CircleShape,
            )
    }

    Box(
        modifier = modifier
            .size(touchTargetSize.coerceAtLeast(size))
            .pressScale(interactionSource = interactionSource, pressedScale = 0.90f, enabled = enabled)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .then(surfaceModifier),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}
