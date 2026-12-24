package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.utils.pressScale

/**
 * Theme- and luminance-aware circular Liquid Glass button with tactile spring press feedback
 * and guaranteed >= 48dp accessible hit area in both Light and Dark modes.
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
    isOnDarkSurface: Boolean? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val glassConfig = LocalGlassEffectConfig.current
    val onDark = isOnDarkSurface ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val resolvedAccent = accentColor ?: MaterialTheme.colorScheme.primary

    val effectiveFill = when {
        selected -> resolvedAccent.copy(alpha = if (onDark) 0.28f else 0.16f)
        onDark -> Color.White.copy(alpha = 0.12f)
        else -> Color.White.copy(alpha = 0.78f)
    }
    val rimTop = when {
        onDark -> Color.White.copy(alpha = if (selected) 0.46f else 0.28f)
        else -> Color.White.copy(alpha = 0.92f)
    }
    val rimBottom = when {
        selected -> resolvedAccent.copy(alpha = if (onDark) 0.22f else 0.28f)
        onDark -> Color.White.copy(alpha = 0.08f)
        else -> Color.Black.copy(alpha = 0.10f)
    }

    val surfaceModifier = if (useLiveBackdrop && glassConfig.isEnabledFor(GlassComponent.PLAYER)) {
        Modifier.liquidGlass(
            config = glassConfig.copy(
                surfaceTintColor = when {
                    selected -> resolvedAccent
                    onDark -> Color(0xFF22222A)
                    else -> Color(0xFFF6F6FA)
                },
                surfaceOpacity = when {
                    selected -> if (onDark) 0.40f else 0.24f
                    onDark -> 0.30f
                    else -> 0.62f
                },
                blurRadius = 3f,
                lensHeight = 0.35f,
                lensAmount = 0.45f,
            ),
            shape = CircleShape,
            applyEdgeEffects = true,
            highlightAlpha = if (onDark) (if (selected) 0.56f else 0.38f) else 0.72f,
            backdropScale = 0.5f,
        )
    } else {
        Modifier
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        effectiveFill.copy(alpha = (effectiveFill.alpha + 0.06f).coerceAtMost(0.92f)),
                        effectiveFill,
                    )
                ),
                CircleShape,
            )
            .border(
                width = if (selected) 1.dp else 0.75.dp,
                brush = Brush.verticalGradient(colors = listOf(rimTop, rimBottom)),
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
