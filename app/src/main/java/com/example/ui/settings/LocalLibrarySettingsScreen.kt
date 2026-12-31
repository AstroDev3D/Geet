package com.example.ui.settings

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.settings.ExcludedFolderMatcher
import com.example.data.settings.GeetSettingsRepository
import com.example.ui.TrackViewModel
import java.text.DateFormat
import java.util.Date

/**
 * Local Music Library settings screen backed by Android SAF (zero broad storage permissions)
 * and GEET's real [TrackViewModel] importer & metadata scanner.
 */
@Composable
fun LocalLibrarySettingsScreen(
    settingsRepository: GeetSettingsRepository,
    trackViewModel: TrackViewModel?,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    val allTracks = trackViewModel?.tracks?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val musicCount = allTracks.count { !it.isPodcast }
    val podcastCount = allTracks.count { it.isPodcast }

    var showClearExcludedConfirm by remember { mutableStateOf(false) }

    // SAF zero-permission audio document picker for importing local music
    val importAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty() && trackViewModel != null) {
            trackViewModel.addTracksFromUris(context, uris, isPodcast = false)
            settingsRepository.recordLibraryScanTimestamp()
        }
    }

    // SAF OpenDocumentTree for selecting excluded folders without broad storage permissions
    val excludeFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            settingsRepository.addExcludedFolderUri(treeUri.toString())
            Toast.makeText(
                context,
                "Excluded folder: ${ExcludedFolderMatcher.formatFolderDisplayName(treeUri.toString())}",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    if (showClearExcludedConfirm) {
        SettingsConfirmDialog(
            title = "Clear Excluded Folders?",
            message = "Remove all ${settings.excludedFolderUris.size} excluded folders from your skip list?",
            confirmLabel = "Clear All",
            isDestructive = true,
            onConfirm = {
                settingsRepository.clearExcludedFolderUris()
                showClearExcludedConfirm = false
            },
            onDismiss = { showClearExcludedConfirm = false },
        )
    }

    val lastScanLabel = remember(settings.lastLibraryScanMs) {
        if (settings.lastLibraryScanMs <= 0L) {
            "Not scanned yet"
        } else {
            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(Date(settings.lastLibraryScanMs))
        }
    }

    SettingsSubScreenScaffold(
        title = "Local Music Library",
        onNavigateBack = onNavigateBack,
    ) {
        val isMat = com.example.ui.theme.isMaterialAppearance
        val activeTab = LocalSettingsActiveTab.current
        val showFolders = !isMat || activeTab == 0
        val showDisplay = !isMat || activeTab == 1

        if (showDisplay) {
            // 1. Live OpenUI Library Snapshot (moved from HomeScreen for content-first Home IA)
            val losslessCount = remember(allTracks) {
                allTracks.count { t ->
                    val codec = t.codec ?: t.mimeType?.substringAfter("audio/")
                    codec?.contains("FLAC", ignoreCase = true) == true ||
                        codec?.contains("ALAC", ignoreCase = true) == true ||
                        codec?.contains("WAV", ignoreCase = true) == true
                }
            }
            val likedCount = remember(allTracks) { allTracks.count { it.isFavorite } }
            val totalDurationLabel = remember(allTracks) {
                val totalMinutes = allTracks.sumOf { it.durationMs.coerceAtLeast(0L) } / 60_000L
                when {
                    totalMinutes >= 60 -> "${totalMinutes / 60}h ${totalMinutes % 60}m"
                    totalMinutes > 0 -> "$totalMinutes min"
                    else -> "Ready offline"
                }
            }
            val playlistsCount = trackViewModel?.playlists?.collectAsStateWithLifecycle(initialValue = emptyList())?.value?.size ?: 0
            val snapshotScript = remember(allTracks.size, likedCount, playlistsCount, losslessCount, totalDurationLabel) {
                com.example.ui.openui.GeetOpenUISchema.librarySnapshotScript(
                    trackCount = allTracks.size,
                    likedCount = likedCount,
                    playlistCount = playlistsCount,
                    losslessCount = losslessCount,
                    totalDurationLabel = totalDurationLabel,
                )
            }
            com.example.ui.openui.OpenUIView(source = snapshotScript)

            // 2. Library Summary
            Material3SettingsGroup(title = "Library Status") {
                PreferenceEntry(
                    title = "Offline Library Index",
                    subtitle = "$musicCount songs · $podcastCount podcasts stored locally in GEET",
                    icon = Icons.Outlined.LibraryMusic,
                    trailingText = "${allTracks.size} total",
                    showChevron = false,
                )
                SettingsGroupDivider()
                PreferenceEntry(
                    title = "Last Scan / Import",
                    subtitle = lastScanLabel,
                    icon = Icons.Outlined.Refresh,
                    showChevron = false,
                )
            }
        }

        if (showFolders) {
            // 3. Scan & Import Actions
            Material3SettingsGroup(title = "Import & Rescan") {
                PreferenceEntry(
                    title = "Import Local Audio Files",
                    subtitle = "Select songs using Android's secure document picker (respects excluded folders)",
                    icon = Icons.Outlined.AudioFile,
                    enabled = trackViewModel != null,
                    testTag = "library_import_audio_row",
                    onClick = {
                        importAudioLauncher.launch(arrayOf("audio/*"))
                    },
                )
                SettingsGroupDivider()
                PreferenceEntry(
                    title = "Rescan Embedded Artwork & Metadata",
                    subtitle = "Refresh missing cover art and verify local files across your library",
                    icon = Icons.Outlined.Refresh,
                    enabled = trackViewModel != null,
                    testTag = "library_rescan_metadata_row",
                    onClick = {
                        trackViewModel?.rescanLibraryMetadata()
                        settingsRepository.recordLibraryScanTimestamp()
                        Toast.makeText(context, "Rescanning local library metadata...", Toast.LENGTH_SHORT).show()
                    },
                )
            }

            // 4. Excluded Folders (SAF)
            Material3SettingsGroup(title = "Excluded Folders") {
                PreferenceEntry(
                    title = "Add Excluded Folder",
                    subtitle = "Files inside excluded folders are automatically skipped during imports",
                    icon = Icons.Outlined.CreateNewFolder,
                    trailingText = "${settings.excludedFolderUris.size}",
                    testTag = "library_add_excluded_folder_row",
                    onClick = { excludeFolderLauncher.launch(null) },
                )

                if (settings.excludedFolderUris.isEmpty()) {
                    SettingsGroupDivider()
                    PreferenceEntry(
                        title = "No Excluded Folders",
                        subtitle = "All folders you select in the audio picker will be imported normally.",
                        icon = Icons.Outlined.FolderOff,
                        showChevron = false,
                    )
                } else {
                    settings.excludedFolderUris.sorted().forEach { uriString ->
                        SettingsGroupDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ExcludedFolderMatcher.formatFolderDisplayName(uriString),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Skipped during audio import",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { settingsRepository.removeExcludedFolderUri(uriString) },
                                modifier = Modifier.testTag("remove_excluded_folder"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove excluded folder",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                    SettingsGroupDivider()
                    PreferenceEntry(
                        title = "Clear All Excluded Folders",
                        subtitle = "Allow importing from all previously excluded directories",
                        isDestructive = true,
                        showChevron = false,
                        onClick = { showClearExcludedConfirm = true },
                    )
                }
            }

            SettingsInfoBanner(
                title = "Privacy-First Storage Access",
                body = "GEET uses Android's Storage Access Framework (SAF) so you choose exact audio files and excluded folders without granting broad file-system permissions.",
            )
        }
    }
}
