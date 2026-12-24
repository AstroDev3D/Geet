package com.example.ui.player

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Physical rounded corner radii of the host display (API 31+), matching BeatWave's
 * `ScreenCorners.kt` so the morphing full-player container lands cleanly on the
 * device's real bezel radius instead of snapping from rounded to sharp corners.
 */
@Immutable
data class ScreenCorners(
    val topStart: Dp = 0.dp,
    val topEnd: Dp = 0.dp,
    val bottomStart: Dp = 0.dp,
    val bottomEnd: Dp = 0.dp,
) {
    val maxCorner: Dp
        get() = maxOf(topStart, topEnd, bottomStart, bottomEnd)

    companion object {
        val Zero = ScreenCorners()
    }
}

@Composable
fun rememberScreenCorners(): ScreenCorners {
    val view = LocalView.current
    val density = LocalDensity.current

    return remember(view, density) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val insets = runCatching { view.rootWindowInsets }.getOrNull()
            if (insets != null) {
                val tl = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0
                val tr = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius ?: 0
                val bl = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius ?: 0
                val br = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius ?: 0
                with(density) {
                    ScreenCorners(
                        topStart = tl.toDp(),
                        topEnd = tr.toDp(),
                        bottomStart = bl.toDp(),
                        bottomEnd = br.toDp(),
                    )
                }
            } else {
                ScreenCorners.Zero
            }
        } else {
            ScreenCorners.Zero
        }
    }
}
