package com.example.ui.settings

import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.HistoryManager
import com.example.data.PlaybackPreferences
import com.example.data.settings.GeetSettingsRepository
import com.example.data.settings.HistoryRetention
import kotlinx.coroutines.launch

/**
 * Privacy & Data settings screen preserving GEET's local-only [PlaybackPreferences.saveMusicHistory]
 * and [HistoryManager], plus configurable history retention pruning and confirmed cleanup.
 */
@Composable
fun PrivacyDataSettingsScreen(
    settingsRepository: GeetSettingsRepository,
    onNavigateBack: () -> Unit,
    onOpenLocalHistory: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playbackPrefs = remember { PlaybackPreferences(context) }
    val historyManager = remember { HistoryManager(context) }

    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val saveMusicHistory by playbackPrefs.saveMusicHistory.collectAsStateWithLifecycle()
    var historyCount by remember { mutableIntStateOf(0) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    suspend fun refreshHistoryCount() {
        historyCount = historyManager.loadHistory().size
    }

    LaunchedEffect(Unit) {
        refreshHistoryCount()
    }

    if (showClearHistoryDialog) {
        SettingsConfirmDialog(
            title = "Clear Listening History?",
            message = "Permanently remove all $historyCount locally recorded listening events? Your music files and playlists will remain untouched.",
            confirmLabel = "Clear History",
            isDestructive = true,
            onConfirm = {
                showClearHistoryDialog = false
                scope.launch {
                    historyManager.clearHistory()
                    refreshHistoryCount()
                    Toast.makeText(context, "Listening history cleared", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showClearHistoryDialog = false },
        )
    }

    SettingsSubScreenScaffold(
        title = "Privacy & Data",
        onNavigateBack = onNavigateBack,
    ) {
        SettingsInfoBanner(
            title = "100% Offline & Local-Only",
            body = "GEET does not collect analytics, send telemetry, or upload your listening history to external servers. All preferences, playlists, and play logs stay strictly on your device.",
            icon = Icons.Outlined.Shield,
        )

        Material3SettingsGroup(title = "Listening History") {
            SwitchPreference(
                title = "Save Listening History",
                subtitle = "Record played tracks locally for your Recent screen and play logs",
                icon = Icons.Outlined.History,
                checked = saveMusicHistory,
                onCheckedChange = { playbackPrefs.setSaveMusicHistory(it) },
                testTag = "privacy_save_history_toggle",
            )
            SettingsGroupDivider()
            SegmentedPreference(
                title = "History Retention Window",
                subtitle = "Choose how long local play events are kept before pruning",
                options = HistoryRetention.entries.map { it to it.label },
                selected = settings.historyRetention,
                onSelect = { retention ->
                    settingsRepository.setHistoryRetention(retention)
                    val days = retention.days
                    if (days != null) {
                        scope.launch {
                            val cutoff = System.currentTimeMillis() - (days.toLong() * 24L * 60L * 60L * 1000L)
                            val current = historyManager.loadHistory()
                            val kept = current.filter { it.timestamp >= cutoff }
                            if (kept.size != current.size) {
                                historyManager.writeHistory(kept)
                                refreshHistoryCount()
                                Toast.makeText(
                                    context,
                                    "Pruned ${current.size - kept.size} older entries",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                },
                testTagPrefix = "privacy_retention",
            )
            SettingsGroupDivider()
            PreferenceEntry(
                title = "View & Manage Local History",
                subtitle = "Inspect or delete individual listening events",
                icon = Icons.Outlined.PrivacyTip,
                trailingText = "$historyCount entries",
                testTag = "privacy_open_history_row",
                onClick = onOpenLocalHistory,
            )
        }

        Material3SettingsGroup(title = "Data Controls") {
            PreferenceEntry(
                title = "Clear All Listening History",
                subtitle = if (historyCount > 0) {
                    "Delete $historyCount local play events permanently"
                } else {
                    "No listening history recorded"
                },
                icon = Icons.Outlined.DeleteForever,
                isDestructive = historyCount > 0,
                enabled = historyCount > 0,
                showChevron = false,
                testTag = "privacy_clear_history_row",
                onClick = { showClearHistoryDialog = true },
            )
        }
    }
}
