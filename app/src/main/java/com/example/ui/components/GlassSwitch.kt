package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion

/**
 * iOS 27-style 64×28 capsule toggle switch with press-stretching pill thumb,
 * neutral grey off-track (high contrast in both Light and Dark themes),
 * TalkBack `toggleable` semantics, haptic feedback, and Reduce Motion support.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    checkedTrackColor: Color = MaterialTheme.colorScheme.primary,
) {
    val haptics = LocalHapticFeedback.current
    if (com.example.ui.theme.isMaterialAppearance) {
        androidx.compose.material3.Switch(
            checked = checked,
            onCheckedChange = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            },
            enabled = enabled,
            thumbContent = if (checked) {
                {
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.material.icons.Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(androidx.compose.material3.SwitchDefaults.IconSize),
                    )
                }
            } else {
                null
            },
            modifier = modifier,
        )
        return
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current

    val thumbWidth by animateDpAsState(
        targetValue = if (isPressed && !reduceMotion) 44.dp else 39.dp,
        animationSpec = if (reduceMotion) snap() else Motion.pressSpring(),
        label = "thumbWidth",
    )
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else Motion.puckSpring(),
        label = "switchProgress",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) checkedTrackColor else Color(0x52787880),
        animationSpec = if (reduceMotion) snap() else Motion.appear(),
        label = "switchTrack",
    )

    Box(
        modifier = modifier
            .size(width = 64.dp, height = 48.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(it)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 64.dp, height = 28.dp)
                .background(trackColor, CircleShape),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset {
                        val travel = 60.dp - thumbWidth
                        IntOffset((2.dp + travel * progress).roundToPx(), 0)
                    }
                    .size(width = thumbWidth, height = 24.dp)
                    .shadow(2.dp, CircleShape)
                    .background(Color.White, CircleShape),
            )
        }
    }
}
