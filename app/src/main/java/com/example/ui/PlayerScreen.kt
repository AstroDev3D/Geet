package com.example.ui

import androidx.compose.runtime.Composable
import com.example.ui.player.PlayerV2

enum class PlayerTab {
    NOW_PLAYING, QUEUE, LYRICS
}

/**
 * Standalone entry point for the `"player"` NavHost destination and UI tests,
 * delegating directly to BeatWave's [PlayerV2] implementation.
 */
@Composable
fun PlayerScreen(
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel? = null,
) {
    if (trackViewModel == null) return
    PlayerV2(
        trackViewModel = trackViewModel,
        onCollapse = onNavigateBack,
        morphProgress = 1f,
    )
}
