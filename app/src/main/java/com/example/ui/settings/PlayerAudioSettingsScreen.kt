package com.example.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.ViewCompact
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PlaybackPreferences
import com.example.data.settings.GeetSettingsRepository
import com.example.service.OutputDeviceInfo
import com.example.ui.TrackViewModel
import com.example.ui.material.MaterialEqualizerDialog
import com.example.ui.player.openSystemOutputSwitcher
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.isMaterialAppearance
import kotlin.math.roundToInt

/**
 * Player & Audio settings screen wired to GEET's 64-bit Media3 biquad DSP,
 * live `AudioManager` output device readout, hearing-safety threshold warning,
 * and split `Sound | Output` PlaceTabs in Material mode.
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
    val outputInfo = trackViewModel?.outputDeviceInfo?.collectAsStateWithLifecycle()?.value ?: remember {
        com.example.service.GeetDspController.queryOutputDevice(context)
    }

    LaunchedEffect(Unit) {
        trackViewModel?.refreshOutputDevice(context)
    }

    var showEqualizerDialog by remember { mutableStateOf(false) }
    var showLoudVolumeDialog by remember { mutableStateOf(false) }

    if (showEqualizerDialog && trackViewModel != null) {
        MaterialEqualizerDialog(
            trackViewModel = trackViewModel,
            onDismissRequest = { showEqualizerDialog = false },
        )
    }

    if (showLoudVolumeDialog) {
        VolumeSafetyWarningDialog(
            thresholdPercent = settings.loudVolumeThreshold,
            onConfirm = {
                settingsRepository.setConfirmLoudVolume(true)
                showLoudVolumeDialog = false
            },
            onDismiss = { showLoudVolumeDialog = false },
        )
    }

    SettingsSubScreenScaffold(
        title = "Player & Audio",
        onNavigateBack = onNavigateBack,
    ) {
        val isMat = isMaterialAppearance
        val activeTab = LocalSettingsActiveTab.current
        val showSoundTab = !isMat || activeTab == 0
        val showOutputTab = !isMat || activeTab == 1

        if (showSoundTab) {
            // 1. Audio Engine & 64-bit DSP
            Material3SettingsGroup(title = "Audio Processing") {
                if (trackViewModel != null) {
                    PreferenceEntry(
                        title = "Equalizer (64-bit DSP)",
                        subtitle = if (eqState?.isEnabled == true) {
                            if (eqState.parametricMode) {
                                "Parametric · ${eqState.parametricFilters.size} filters active"
                            } else {
                                "${eqState.bandCount}-band · Preset: ${eqState.preset}"
                            }
                        } else {
                            "5/10/15/31-band graphic EQ, parametric filters & limiter"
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

            // 2. Player Interface & Visuals
            Material3SettingsGroup(title = "Player Interface") {
                SwitchPreference(
                    title = "Hide Volume Bar",
                    subtitle = "Hide the volume slider inside the full music player",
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
        }

        if (showOutputTab) {
            // Live AudioManager output device readout card
            OutputDeviceReadoutCard(
                info = outputInfo,
                onRefresh = { trackViewModel?.refreshOutputDevice(context) },
                onSwitchOutput = { openSystemOutputSwitcher(context) },
            )

            // Hearing safety & fine volume
            Material3SettingsGroup(title = "Volume & Safety") {
                SwitchPreference(
                    title = "Confirm Loud Volume",
                    subtitle = "Show a safety warning before exceeding ${settings.loudVolumeThreshold}% output volume",
                    icon = Icons.Outlined.WarningAmber,
                    checked = settings.confirmLoudVolume,
                    onCheckedChange = { enabled ->
                        if (enabled) showLoudVolumeDialog = true
                        else settingsRepository.setConfirmLoudVolume(false)
                    },
                    testTag = "player_confirm_loud_volume_toggle",
                )
                if (settings.confirmLoudVolume) {
                    SettingsGroupDivider()
                    SliderPreference(
                        title = "Loud Volume Threshold",
                        subtitle = "Alert threshold for headphones and external speakers",
                        value = settings.loudVolumeThreshold.toFloat(),
                        valueRange = 50f..95f,
                        steps = 8,
                        onValueChange = { settingsRepository.setLoudVolumeThreshold(it.roundToInt()) },
                        valueLabel = "${settings.loudVolumeThreshold}%",
                        testTag = "player_loud_volume_threshold_slider",
                    )
                }
                SettingsGroupDivider()
                SwitchPreference(
                    title = "Fine Player Volume",
                    subtitle = "Use finer steps when dragging the in-player volume slider",
                    icon = Icons.Outlined.Tune,
                    checked = settings.finePlayerVolume,
                    onCheckedChange = { settingsRepository.setFinePlayerVolume(it) },
                    testTag = "player_fine_volume_toggle",
                )
            }

            // Speed & Seeking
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
}

@Composable
private fun OutputDeviceReadoutCard(
    info: OutputDeviceInfo,
    onRefresh: () -> Unit,
    onSwitchOutput: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val khzLabel = if (info.maxSampleRateHz % 1000 == 0) {
        "${info.maxSampleRateHz / 1000} kHz"
    } else {
        String.format(java.util.Locale.US, "%.1f kHz", info.maxSampleRateHz / 1000.0)
    }
    val icon = when {
        info.isUsb -> Icons.Outlined.Usb
        info.isBluetooth || info.isWired -> Icons.Outlined.Headphones
        else -> Icons.Outlined.Speaker
    }

    Material3SettingsGroup(title = "Live Output Device") {
        Surface(
            onClick = onSwitchOutput,
            shape = RoundedCornerShape(MaterialTokens.radiusCard),
            color = scheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.primaryContainer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = scheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = info.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface,
                    )
                    Text(
                        text = "${info.typeLabel} · $khzLabel · ${info.channels}ch · ${info.volumePercent}% vol",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onRefresh) {
                    Text("Refresh")
                }
            }
        }
    }
}

@Composable
private fun VolumeSafetyWarningDialog(
    thresholdPercent: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(MaterialTokens.radiusSheet),
        containerColor = scheme.surfaceContainerHigh,
        title = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(modifier = Modifier.size(88.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(88.dp)) {
                        val strokeW = 8.dp.toPx()
                        val pad = strokeW * 0.5f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        drawArc(
                            color = scheme.surfaceContainerHighest,
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = scheme.error,
                            startAngle = 135f,
                            sweepAngle = 270f * (thresholdPercent / 100f).coerceIn(0.1f, 1f),
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = null,
                        tint = scheme.error,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Text(
                    text = "Hearing safety alert ($thresholdPercent%)",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        },
        text = {
            Text(
                text = "Listening at high volume for long periods can affect hearing. Enable confirmation prompts above $thresholdPercent%?",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.error,
                    contentColor = scheme.onError,
                ),
            ) {
                Text("Enable warning")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
