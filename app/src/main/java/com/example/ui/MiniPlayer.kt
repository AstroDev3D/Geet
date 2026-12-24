package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ui.player.FloatingMiniPlayer
import com.example.ui.player.PlayerSheetState

/**
 * Delegates directly to BeatWave's [FloatingMiniPlayer] so all call sites and tests
 * share the unified Liquid Glass pill and morph source registration.
 */
@Composable
fun MiniPlayer(
    trackViewModel: TrackViewModel,
    onNavigateToPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: PlayerSheetState? = null,
    backdropFrozen: () -> Boolean = { false },
) {
    FloatingMiniPlayer(
        trackViewModel = trackViewModel,
        onExpandPlayer = onNavigateToPlayer,
        modifier = modifier,
        sheetState = sheetState,
        backdropFrozen = backdropFrozen,
    )
}
