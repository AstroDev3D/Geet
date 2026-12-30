package com.example.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ViewCompact
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PlaybackPreferences
import com.example.data.settings.GeetSettingsRepository
import com.example.ui.QuickEqualizerDialog
import com.example.ui.TrackViewModel
import com.example.ui.theme.ThemePreferences
import kotlin.math.roundToInt

/**
 * Player & Audio settings screen combining preserved GEET controls (Crossfade, Album Art Colors,
 * real 5-band Equalizer) with new BeatWave-derived player ergonomics and ExoPlayer audio controls.
 */
@Composable
fun PlayerAudioSettingsScreen(
    settingsRepository: GeetSettingsRepository,
    trackViewModel: TrackViewModel?,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val playbackPrefs = remember { PlaybackPreferences(context) }
    val themePrefs = remember { ThemePreferences(context) }

    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val crossfadeEnabled by playbackPrefs.crossfadeEnabled.collectAsStateWithLifecycle()
    val crossfadeDurationMs by playbackPrefs.crossfadeDurationMs.collectAsStateWithLifecycle()
    val playerArtworkColors by themePrefs.playerArtworkColors.collectAsStateWithLifecycle()
    val eqState = trackViewModel?.equalizerState?.collectAsStateWithLifecycle()?.value

    var showEqualizerDialog by remember { mutableStateOf(false) }

    if (showEqualizerDialog && trackViewModel != null) {
        QuickEqualizerDialog(
            trackViewModel = trackViewModel,
            onDismiss = { showEqualizerDialog = false },
        )
    }

    SettingsSubScreenScaffold(
        title = "Player & Audio",
        onNavigateBack = onNavigateBack,
    ) {
        // 1. Player Interface & Controls
        Material3SettingsGroup(title = "Player Interface") {
            SwitchPreference(
                title = "Hide Volume Bar",
                subtitle = "Hide the liquid-glass volume slider inside the full music player",
                icon = Icons.AutoMirrored.Outlined.VolumeOff,
                checked = settings.hidePlayerVolumeBar,
                onCheckedChange = { settingsRepository.setHidePlayerVolumeBar(it) },
                testTag = "player_hide_volume_toggle",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Compact Mini Player",
                subtitle = "Use a slimmer floating mini player pill above the navigation bar",
                icon = Icons.Outlined.ViewCompact,
                checked = settings.compactMiniPlayer,
                onCheckedChange = { settingsRepository.setCompactMiniPlayer(it) },
                testTag = "player_compact_mini_toggle",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Keep Screen On",
                subtitle = "Keep the display awake while the full-screen player is expanded",
                icon = Icons.Outlined.PhonelinkLock,
                checked = settings.keepScreenOnPlayer,
                onCheckedChange = { settingsRepository.setKeepScreenOnPlayer(it) },
                testTag = "player_keep_screen_on_toggle",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Dynamic Album Art Colors",
                subtitle = "Extract vibrant colors from album artwork for player backdrops",
                icon = Icons.Outlined.ColorLens,
                checked = playerArtworkColors,
                onCheckedChange = { themePrefs.setPlayerArtworkColors(it) },
                testTag = "player_artwork_colors_toggle",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Auto-Fullscreen Lyrics",
                subtitle = "Fade bottom controls after 5 seconds idle while playing synced lyrics",
                icon = Icons.Outlined.MusicNote,
                checked = settings.autoFullscreenLyrics,
                onCheckedChange = { settingsRepository.setAutoFullscreenLyrics(it) },
                testTag = "player_auto_fullscreen_lyrics_toggle",
            )
        }

        // 2. Audio Engine & DSP
        Material3SettingsGroup(title = "Audio Processing") {
            if (trackViewModel != null) {
                PreferenceEntry(
                    title = "5-Band Equalizer",
                    subtitle = if (eqState?.isEnabled == true) {
                        "Active preset: ${eqState.preset}"
                    } else {
                        "Adjust hardware 5-band frequency levels and custom presets"
                    },
                    icon = Icons.Outlined.Equalizer,
                    trailingText = if (eqState?.isEnabled == true) "On" else "Off",
                    testTag = "player_open_equalizer_row",
                    onClick = { showEqualizerDialog = true },
                )
                SettingsGroupDivider()
            }
            SwitchPreference(
                title = "Skip Silence",
                subtitle = "Automatically skip silent gaps in local audio using ExoPlayer",
                icon = Icons.Outlined.GraphicEq,
                checked = settings.skipSilence,
                onCheckedChange = { settingsRepository.setSkipSilence(it) },
                testTag = "player_skip_silence_toggle",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Crossfade Transitions",
                subtitle = "Smoothly blend the end of one track into the start of the next",
                icon = Icons.Outlined.MusicNote,
                checked = crossfadeEnabled,
                onCheckedChange = { playbackPrefs.setCrossfadeEnabled(it) },
                testTag = "player_crossfade_toggle",
            )
            if (crossfadeEnabled) {
                SettingsGroupDivider()
                SliderPreference(
                    title = "Crossfade Duration",
                    subtitle = "Overlap duration between adjacent tracks",
                    value = (crossfadeDurationMs / 1000f).coerceIn(1f, 12f),
                    valueRange = 1f..12f,
                    steps = 10,
                    onValueChange = { seconds ->
                        playbackPrefs.setCrossfadeDuration((seconds.roundToInt() * 1000))
                    },
                    valueLabel = "${(crossfadeDurationMs / 1000f).roundToInt()}s",
                    testTag = "player_crossfade_slider",
                )
            }
        }

        // 3. Speed & Seeking
        Material3SettingsGroup(title = "Speed & Seeking") {
            SegmentedPreference(
                title = "Default Playback Speed",
                subtitle = "Applied automatically when connecting playback and starting tracks",
                options = listOf(
                    0.75f to "0.75x",
                    1.0f to "1.0x",
                    1.25f to "1.25x",
                    1.5f to "1.5x",
                    2.0f to "2.0x",
                ),
                selected = settings.defaultPlaybackSpeed,
                onSelect = { speed ->
                    settingsRepository.setDefaultPlaybackSpeed(speed)
                    trackViewModel?.setPlaybackSpeed(speed)
                },
                testTagPrefix = "player_default_speed",
            )
            SettingsGroupDivider()
            SegmentedPreference(
                title = "Quick Seek Interval",
                subtitle = "Jump duration used for quick skip-forward / rewind actions",
                options = listOf(
                    5 to "5s",
                    10 to "10s",
                    15 to "15s",
                    30 to "30s",
                ),
                selected = settings.seekIntervalSeconds,
                onSelect = { settingsRepository.setSeekIntervalSeconds(it) },
                testTagPrefix = "player_seek_interval",
            )
        }
    }
}
