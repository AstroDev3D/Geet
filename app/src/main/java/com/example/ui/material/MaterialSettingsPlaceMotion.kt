package com.example.ui.material

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.settings.SettingsRoute
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import kotlinx.coroutines.isActive

/**
 * Shared live phase clock for Mornye's Settings Places illustrations (`PlaceMotion`).
 * - Ticks smoothly via `withFrameNanos` strictly read inside `Canvas` draw scopes.
 * - Rests automatically after 12 seconds idle to save battery; woken by taps, scrolls, or tab changes.
 * - Pauses completely when `LocalReduceMotion` is active, on `ON_STOP`, or on dispose.
 */
private const val PLACE_MOTION_IDLE_SECONDS = 12f

@Stable
class PlaceMotionState {
    val nowSec = mutableFloatStateOf(0f)
    internal val isAwake = mutableStateOf(true)
    private var idleSec = 0f

    fun wake() {
        idleSec = 0f
        if (!isAwake.value) isAwake.value = true
    }

    internal fun advance(dtSec: Float, speed: Float) {
        val clampedDt = dtSec.coerceIn(0f, 0.05f)
        val step = clampedDt * speed.coerceIn(0.5f, 2f)
        nowSec.floatValue += step
        idleSec += clampedDt
        if (idleSec >= PLACE_MOTION_IDLE_SECONDS) {
            isAwake.value = false
        }
    }
}

val LocalPlaceMotion = staticCompositionLocalOf<PlaceMotionState?> { null }

@Composable
fun PlaceMotionHost(
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state = remember { PlaceMotionState() }
    var isStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isStarted = true
                    state.wake()
                }
                Lifecycle.Event.ON_STOP -> isStarted = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            isStarted = false
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(state, state.isAwake.value, reduceMotion, isStarted, animSpeed) {
        if (!isStarted || !state.isAwake.value || reduceMotion) return@LaunchedEffect
        var prevNanos = 0L
        while (isActive && isStarted && state.isAwake.value && !reduceMotion) {
            withFrameNanos { nanos ->
                val dt = if (prevNanos == 0L) 0.016f else (nanos - prevNanos) / 1_000_000_000f
                prevNanos = nanos
                state.advance(dt, animSpeed)
            }
        }
    }

    CompositionLocalProvider(LocalPlaceMotion provides state) {
        content()
    }
}

/**
 * Real live state forwarded into Settings Place tiles, hero transitions, and collapsible headers
 * so zero placeholder EQ/track counts leak anywhere in Material Settings.
 */
@Immutable
data class SettingsPlaceFacts(
    val eqEnabled: Boolean = false,
    val eqGains: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val coverEnabled: Boolean = false,
    val trackCount: Int = 0,
    val sampleRateHz: Int? = null,
    val versionName: String = "",
    val lyricsScale: Float = 1.0f,
    val lyricsOffsetMs: Int = 0,
    val lyricLineEnabled: Boolean = true,
    val romanizationEnabled: Boolean = true,
)

val LocalSettingsPlaceFacts = staticCompositionLocalOf { SettingsPlaceFacts() }

/**
 * Connected `PlaceTabs` definitions shown in the collapsible visual header of multi-section
 * Material Settings places (matching Mornye Videos 1–4).
 */
fun placeTabsForRoute(route: SettingsRoute): List<String> = when (route) {
    SettingsRoute.APPEARANCE -> listOf("Theme", "Text & Motion")
    SettingsRoute.LYRICS -> listOf("Reading", "Language", "Sources")
    SettingsRoute.PLAYBACK_QUEUE -> listOf("Up Next", "Controls")
    SettingsRoute.PLAYER_AUDIO -> listOf("Sound", "Output")
    SettingsRoute.LOCAL_LIBRARY -> listOf("Folders", "Display")
    else -> emptyList()
}

fun mapSettingsTitleToRoute(title: String): SettingsRoute = when {
    title.contains("Profile", ignoreCase = true) -> SettingsRoute.PROFILE
    title.contains("Palette", ignoreCase = true) -> SettingsRoute.COLOR_PALETTE
    title.contains("Appearance", ignoreCase = true) -> SettingsRoute.APPEARANCE
    title.contains("Cover", ignoreCase = true) -> SettingsRoute.COVER_PHOTO
    title.contains("Lyrics", ignoreCase = true) -> SettingsRoute.LYRICS
    title.contains("Glass", ignoreCase = true) -> SettingsRoute.LIQUID_GLASS
    title.contains("Player", ignoreCase = true) || title.contains("Audio", ignoreCase = true) -> SettingsRoute.PLAYER_AUDIO
    title.contains("Queue", ignoreCase = true) || title.contains("Playback", ignoreCase = true) -> SettingsRoute.PLAYBACK_QUEUE
    title.contains("Local", ignoreCase = true) || title.contains("Library", ignoreCase = true) -> SettingsRoute.LOCAL_LIBRARY
    title.contains("Storage", ignoreCase = true) || title.contains("Cache", ignoreCase = true) -> SettingsRoute.STORAGE_CACHE
    title.contains("Privacy", ignoreCase = true) || title.contains("History", ignoreCase = true) -> SettingsRoute.PRIVACY_DATA
    title.contains("Backup", ignoreCase = true) -> SettingsRoute.BACKUP_RESTORE
    title.contains("About", ignoreCase = true) -> SettingsRoute.ABOUT
    else -> SettingsRoute.APPEARANCE
}
