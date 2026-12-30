package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Playback progress slider upgraded to Mornye / iOS 27 horizontal slider physics:
 * - Thin 6dp track with accent fill.
 * - White 37×24dp capsule thumb that lifts and swells (+55%) into a clear refractive
 *   glass lens while dragging, with exterior-only lift shadow and zero layout thrash.
 */
@Composable
fun PlayerSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = Color.White,
    accentGlowColor: Color = Color.White,
    trackTint: Color = Color.White,
) {
    val pct = (value.coerceIn(0f, 1f) * 100f).toInt()
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialWavySlider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            isPlaying = true,
            modifier = modifier,
            activeColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
            inactiveColor = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer,
            contentDescriptionLabel = "Playback progress",
        )
        return
    }
    MornyeSlider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        modifier = modifier,
        activeColor = if (accentGlowColor != Color.Unspecified) accentGlowColor else activeColor,
        inactiveColor = trackTint.copy(alpha = 0.22f),
        contentDescriptionLabel = "Playback progress $pct percent",
        showRestingThumb = true,
    )
}
