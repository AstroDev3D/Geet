package com.example.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FilterNone
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PlaybackPreferences
import com.example.data.settings.GeetSettingsRepository
import com.example.ui.TrackViewModel

/**
 * Playback & Queue settings screen wired directly to [PlaybackPreferences],
 * [GeetSettingsRepository], [TrackViewModel], and [com.example.service.PlaybackService].
 */
@Composable
fun PlaybackQueueSettingsScreen(
    settingsRepository: GeetSettingsRepository,
    trackViewModel: TrackViewModel?,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val playbackPrefs = remember { PlaybackPreferences(context) }

    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val autoLoadQueue by playbackPrefs.autoLoadQueue.collectAsStateWithLifecycle()
    val queueSize = trackViewModel?.queue?.collectAsStateWithLifecycle()?.value?.size ?: 0
    var showClearQueueDialog by remember { mutableStateOf(false) }

    if (showClearQueueDialog) {
        SettingsConfirmDialog(
            title = "Clear Active Queue?",
            message = "Remove all $queueSize tracks from the active playback queue? Your library and playlists will not be affected.",
            confirmLabel = "Clear Queue",
            isDestructive = true,
            onConfirm = {
                trackViewModel?.clearQueue()
                showClearQueueDialog = false
            },
            onDismiss = { showClearQueueDialog = false },
        )
    }

    SettingsSubScreenScaffold(
        title = "Playback & Queue",
        onNavigateBack = onNavigateBack,
    ) {
        Material3SettingsGroup(title = "Queue Persistence & Rules") {
            SwitchPreference(
                title = "Auto-Load Saved Queue",
                subtitle = "Automatically restore your previous listening queue when opening GEET",
                icon = Icons.AutoMirrored.Outlined.QueueMusic,
                checked = autoLoadQueue,
                onCheckedChange = { playbackPrefs.setAutoLoadQueue(it) },
                testTag = "queue_auto_load_toggle",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Remember Shuffle & Repeat",
                subtitle = "Persist shuffle and repeat modes across app restarts",
                icon = Icons.Outlined.Shuffle,
                checked = settings.rememberShuffleRepeat,
                onCheckedChange = { settingsRepository.setRememberShuffleRepeat(it) },
                testTag = "queue_remember_shuffle_repeat_toggle",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Prevent Duplicate Tracks",
                subtitle = "Avoid adding a track again when it already exists in the active queue",
                icon = Icons.Outlined.FilterNone,
                checked = settings.preventDuplicateQueue,
                onCheckedChange = { settingsRepository.setPreventDuplicateQueue(it) },
                testTag = "queue_prevent_duplicates_toggle",
            )
            SettingsGroupDivider()
            SwitchPreference(
                title = "Auto-Skip Failed Tracks",
                subtitle = "Automatically advance to the next song if a file is unreadable or missing",
                icon = Icons.Outlined.ErrorOutline,
                checked = settings.autoSkipFailedTracks,
                onCheckedChange = { settingsRepository.setAutoSkipFailedTracks(it) },
                testTag = "queue_auto_skip_failed_toggle",
            )
        }

        Material3SettingsGroup(title = "Background Playback Service") {
            SwitchPreference(
                title = "Stop Music on Task Clear",
                subtitle = "Pause playback and stop the Media3 service when GEET is swiped away from Recents",
                icon = Icons.Outlined.PowerSettingsNew,
                checked = settings.stopMusicOnTaskClear,
                onCheckedChange = { settingsRepository.setStopMusicOnTaskClear(it) },
                testTag = "queue_stop_on_task_clear_toggle",
            )
        }

        if (trackViewModel != null) {
            Material3SettingsGroup(title = "Active Queue") {
                PreferenceEntry(
                    title = "Clear Current Queue",
                    subtitle = if (queueSize > 0) {
                        "$queueSize tracks currently queued"
                    } else {
                        "Queue is currently empty"
                    },
                    icon = Icons.Outlined.ClearAll,
                    isDestructive = queueSize > 0,
                    enabled = queueSize > 0,
                    showChevron = false,
                    testTag = "queue_clear_now_row",
                    onClick = { showClearQueueDialog = true },
                )
            }
        }
    }
}
