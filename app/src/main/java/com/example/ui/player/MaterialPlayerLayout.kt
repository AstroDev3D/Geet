package com.example.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ui.TrackViewModel
import com.example.ui.material.MaterialFullPlayer

/**
 * Full-screen Material 3 Expressive Now Playing entry point (preserved symbol for CI & [PlayerV2]).
 * Delegates 100% to pure [MaterialFullPlayer] in `ui/material/` with zero Pear/Glass/Solar imports.
 */
@Composable
fun MaterialPlayerLayout(
    trackViewModel: TrackViewModel,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
    morphProgress: Float = 1f,
    sheetState: PlayerSheetState? = null,
    onDismissed: () -> Unit = onCollapse,
    onGoToAlbum: ((String) -> Unit)? = null,
    onGoToArtist: ((String) -> Unit)? = null,
) {
    MaterialFullPlayer(
        trackViewModel = trackViewModel,
        onCollapse = onCollapse,
        modifier = modifier,
        morphProgress = morphProgress,
        sheetState = sheetState,
        onDismissed = onDismissed,
        onGoToAlbum = onGoToAlbum,
        onGoToArtist = onGoToArtist,
    )
}
