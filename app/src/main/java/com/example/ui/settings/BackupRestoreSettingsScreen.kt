package com.example.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.data.settings.BackupRestoreManager
import com.example.data.settings.GeetBackupPayload
import com.example.data.settings.GeetSettingsRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local offline Backup & Restore screen using Android SAF (`CreateDocument` / `OpenDocument`)
 * for schema-versioned JSON snapshots of preferences, Liquid Glass settings, playlists,
 * and favorite/pinned metadata — never copying raw audio files.
 */
@Composable
fun BackupRestoreSettingsScreen(
    settingsRepository: GeetSettingsRepository,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingRestorePayload by remember { mutableStateOf<GeetBackupPayload?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            isBusy = true
            scope.launch {
                val result = BackupRestoreManager.exportToUri(context, uri, settingsRepository)
                isBusy = false
                result.onSuccess { payload ->
                    statusMessage = "Backup saved: ${payload.playlists.size} playlists, " +
                        "${payload.favoriteTrackUris.size} favorites, and all appearance & glass settings."
                    Toast.makeText(context, "GEET backup exported successfully", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    statusMessage = "Export failed: ${err.message ?: "Unknown error"}"
                    Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isBusy = true
            scope.launch {
                val result = BackupRestoreManager.readFromUri(context, uri)
                isBusy = false
                result.onSuccess { payload ->
                    pendingRestorePayload = payload
                }.onFailure { err ->
                    statusMessage = "Invalid backup file: ${err.message ?: "Unrecognized format"}"
                    Toast.makeText(context, err.message ?: "Invalid backup file", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    pendingRestorePayload?.let { payload ->
        val dateText = if (payload.exportedAtMs > 0L) {
            SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(payload.exportedAtMs))
        } else {
            "Unknown date"
        }
        SettingsConfirmDialog(
            title = "Restore GEET Backup?",
            message = "Backup from $dateText (GEET ${payload.appVersionName.ifBlank { "v1" }}, schema v${payload.schemaVersion}).\n\n" +
                "This will restore your theme, Liquid Glass configuration, player/queue preferences, " +
                "${payload.playlists.size} playlists, and ${payload.favoriteTrackUris.size} favorites.\n\n" +
                "Your existing local audio files will NOT be deleted.",
            confirmLabel = "Restore Now",
            onConfirm = {
                val toApply = payload
                pendingRestorePayload = null
                isBusy = true
                scope.launch {
                    val applied = BackupRestoreManager.applyPayload(context, toApply, settingsRepository)
                    isBusy = false
                    applied.onSuccess { summary ->
                        statusMessage = "Restored settings, ${summary.playlistsRestored} new playlists, " +
                            "${summary.favoritesRestored} favorites, and ${summary.pinnedRestored} pinned tracks."
                        Toast.makeText(context, "Backup restored successfully", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        statusMessage = "Restore failed: ${err.message ?: "Unknown error"}"
                        Toast.makeText(context, "Restore failed", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { pendingRestorePayload = null },
        )
    }

    SettingsSubScreenScaffold(
        title = "Backup & Restore",
        onNavigateBack = onNavigateBack,
    ) {
        SettingsInfoBanner(
            title = "Lightweight JSON Backups",
            body = "Backups save your Theme, Liquid Glass studio settings, Player & Queue preferences, Excluded Folders, Playlists, and Favorites in a small JSON file. Raw audio files are never copied.",
            icon = Icons.Outlined.VerifiedUser,
        )

        Material3SettingsGroup(title = "Local Backup Actions") {
            PreferenceEntry(
                title = "Export Backup (.json)",
                subtitle = "Save a complete snapshot of your GEET settings and playlist metadata",
                icon = Icons.Outlined.Backup,
                enabled = !isBusy,
                testTag = "backup_export_row",
                onClick = {
                    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                    exportLauncher.launch("geet-backup-$stamp.json")
                },
            )
            SettingsGroupDivider()
            PreferenceEntry(
                title = "Restore from Backup (.json)",
                subtitle = "Validate and restore a previously exported GEET backup file",
                icon = Icons.Outlined.Restore,
                enabled = !isBusy,
                testTag = "backup_restore_row",
                onClick = {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
            )
        }

        statusMessage?.let { msg ->
            SettingsInfoBanner(
                title = "Last Action",
                body = msg,
            )
        }
    }
}
