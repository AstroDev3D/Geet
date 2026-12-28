package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag

/**
 * Volume slider upgraded to Mornye / iOS 27 horizontal slider physics:
 * - Thin 6dp rounded track with active accent fill.
 * - White 37×24dp capsule thumb that lifts into a clear refractive glass lens when dragged.
 */
@Composable
fun LiquidGlassVolumeSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Color.White,
    trackTint: Color = Color.White,
) {
    val pct = (value.coerceIn(0f, 1f) * 100f).toInt()
    MornyeSlider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.testTag("player_volume_slider"),
        activeColor = activeColor,
        inactiveColor = trackTint.copy(alpha = 0.20f),
        contentDescriptionLabel = "Volume $pct percent",
        showRestingThumb = true,
    )
}
