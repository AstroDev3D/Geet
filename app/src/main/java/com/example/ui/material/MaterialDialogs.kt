package com.example.ui.material

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.Playlist
import com.example.data.Track
import com.example.ui.TrackCover
import com.example.ui.TrackViewModel
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.materialGroupColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private suspend fun persistMaterialPlaylistArtwork(context: Context, uri: Uri, previousArtwork: String? = null): String =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "playlist_covers").apply { mkdirs() }
            val temp = File(dir, "playlist_cover_${System.currentTimeMillis()}.tmp")
            val target = File(dir, "playlist_cover_${System.currentTimeMillis()}.jpg")
            val input = context.contentResolver.openInputStream(uri) ?: return@runCatching uri.toString()
            input.use { src -> FileOutputStream(temp).use { dst -> src.copyTo(dst) } }
            if (temp.length() <= 0L) {
                temp.delete()
                return@runCatching uri.toString()
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            previousArtwork
                ?.takeIf { it.startsWith("file://") }
                ?.let { runCatching { File(android.net.Uri.parse(it).path ?: "") }.getOrNull() }
                ?.takeIf { it.parentFile?.canonicalPath == dir.canonicalPath && it.absolutePath != target.absolutePath }
                ?.delete()
            "file://${target.absolutePath}"
        }.getOrElse { uri.toString() }
    }

// ──────────────────────────────────────────────────────────────────────────────
// SongActionSheet (exact Mornye lib/widgets/song_action_sheet.dart layout)
// ──────────────────────────────────────────────────────────────────────────────

@Composable
fun MaterialSongActionSheet(
    track: Track,
    trackViewModel: TrackViewModel,
    onDismiss: () -> Unit,
    showSpeedDial: Boolean = true,
    showLibrary: Boolean = true,
    onDetails: (Track) -> Unit = {},
    onAddToPlaylist: (Track) -> Unit = {},
    onRemoveFromQueue: (() -> Unit)? = null,
    onDeleteTrack: ((Track) -> Unit)? = null,
    deleteActionLabel: String = "Delete Track",
    isLocked: Boolean? = null,
    onToggleLock: (() -> Unit)? = null,
    onGoToAlbum: ((String) -> Unit)? = null,
    onGoToArtist: ((String) -> Unit)? = null,
) {
    var showEqualizer by remember { mutableStateOf(false) }
    if (showEqualizer) {
        MaterialEqualizerDialog(
            trackViewModel = trackViewModel,
            onDismissRequest = {
                showEqualizer = false
                onDismiss()
            },
        )
        return
    }
    MaterialSongMenuSheet(
        track = track,
        trackViewModel = trackViewModel,
        onDismiss = {
            if (!showEqualizer) onDismiss()
        },
        showSpeedDial = showSpeedDial,
        onOpenEqualizer = { showEqualizer = true },
        onGoToAlbum = onGoToAlbum,
        onGoToArtist = onGoToArtist,
        onRemoveFromQueue = onRemoveFromQueue,
        onDeleteTrack = onDeleteTrack,
        deleteActionLabel = deleteActionLabel,
        isLocked = isLocked,
        onToggleLock = onToggleLock,
    )
}

private data class SheetEntry(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val trailing: String? = null,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val testTag: String? = null,
    val onClick: () -> Unit,
)

@Composable
private fun MaterialSheetEntryGroup(entries: List<SheetEntry>) {
    MaterialConnectedGroup {
        entries.forEachIndexed { idx, entry ->
            MaterialListActionRow(
                title = entry.label,
                icon = entry.icon,
                trailingText = entry.trailing,
                showChevron = false,
                isDestructive = entry.destructive,
                enabled = entry.enabled,
                onSheet = true,
                index = idx,
                count = entries.size,
                testTag = entry.testTag,
                onClick = entry.onClick,
            )
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// Track Details (Mornye lib/widgets/audio_info_sheet.dart grouped spec layout)
// ──────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialTrackDetailsDialog(track: Track, onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val durStr = formatMaterialMs(track.durationMs)
    val specs = listOf(
        "Title" to track.title,
        "Artist" to track.artist.ifBlank { "Unknown" },
        "Album" to track.album.ifBlank { "Unknown" },
        "Genre" to track.genre.ifBlank { "General" },
        "Duration" to durStr,
        "Format" to (track.codec ?: track.mimeType ?: "Unknown"),
        "Bitrate" to (track.bitrate?.let { "$it kbps" } ?: "Unknown"),
        "Sample Rate" to (track.sampleRate?.let { "$it Hz" } ?: "Unknown"),
        "Channels" to (track.channelCount?.toString() ?: "Unknown"),
        "Bit Depth" to (track.bitDepth?.let { "$it-bit" } ?: "Unknown"),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = MaterialTokens.radiusSheet, topEnd = MaterialTokens.radiusSheet),
        containerColor = scheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle(color = scheme.outlineVariant) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                TrackCover(
                    coverUrl = track.coverUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(MaterialTokens.materialRowCoverSize)
                        .clip(RoundedCornerShape(MaterialTokens.rowCoverRadius)),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Audio Info",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                    )
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            MaterialConnectedGroup(title = "Metadata & Signal") {
                specs.forEachIndexed { idx, (label, value) ->
                    MaterialConnectedRow(index = idx, count = specs.size, onSheet = true) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(16.dp))
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = scheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            MaterialConnectedGroup(title = "File") {
                MaterialConnectedRow(index = 0, count = 1, onSheet = true) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Rounded.AudioFile,
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = track.localFilePath.ifBlank { "External content URI" },
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("Close")
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// Equalizer Dialog & Quick Equalizer Dialog (Mornye M3 Expressive)
// ──────────────────────────────────────────────────────────────────────────────

// MaterialEqualizerDialog now lives in MaterialEqualizerScreen.kt (pullable SoundShape EQ)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaterialQuickEqualizerDialog(
    trackViewModel: TrackViewModel,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val eqState by trackViewModel.equalizerState.collectAsStateWithLifecycle()
    val presets = listOf("Normal", "Bass Boost", "Vocal", "Rock", "Pop", "Jazz")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(MaterialTokens.radiusSheet),
        containerColor = scheme.surfaceContainerHigh,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = scheme.primary)
                    Text("Equalizer", fontWeight = FontWeight.Bold)
                }
                MaterialSwitch(
                    checked = eqState.isEnabled,
                    onCheckedChange = { trackViewModel.toggleEqualizer(it) },
                )
            }
        },
        text = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = eqState.preset == preset,
                        enabled = eqState.isEnabled,
                        shape = CircleShape,
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = scheme.surfaceContainerLow,
                            selectedContainerColor = scheme.secondaryContainer,
                            selectedLabelColor = scheme.onSecondaryContainer,
                        ),
                        onClick = { trackViewModel.applyEqualizerPreset(preset) },
                        label = { Text(preset) },
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = CircleShape) { Text("Done") }
        },
    )
}

// ──────────────────────────────────────────────────────────────────────────────
// Sleep Timer, Output Devices, and MoreOptions Sheet (Mornye M3 Expressive)
// ──────────────────────────────────────────────────────────────────────────────

@Composable
fun MaterialSleepTimerDialog(onDismiss: () -> Unit, trackViewModel: TrackViewModel) {
    val scheme = MaterialTheme.colorScheme
    val sleepTimer by trackViewModel.sleepTimerMinutesLeft.collectAsStateWithLifecycle()
    var customMins by remember { mutableStateOf("") }
    val options = listOf(15, 30, 45, 60)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(MaterialTokens.radiusSheet),
        containerColor = scheme.surfaceContainerHigh,
        icon = { Icon(Icons.Rounded.Timer, contentDescription = null, tint = scheme.primary) },
        title = { Text("Sleep Timer", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (sleepTimer != null) {
                    Surface(
                        shape = RoundedCornerShape(MaterialTokens.radiusControl),
                        color = scheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Timer active: $sleepTimer minutes remaining",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
                MaterialConnectedGroup {
                    options.forEachIndexed { idx, mins ->
                        MaterialListActionRow(
                            title = "$mins minutes",
                            showChevron = false,
                            index = idx,
                            count = options.size,
                            onSheet = true,
                            onClick = {
                                trackViewModel.startSleepTimer(mins)
                                onDismiss()
                            },
                        )
                    }
                }
                OutlinedTextField(
                    value = customMins,
                    onValueChange = { input -> customMins = input.filter { it.isDigit() }.take(3) },
                    label = { Text("Custom (1–240 min)") },
                    isError = customMins.isNotEmpty() && (customMins.toIntOrNull()?.let { it !in 1..240 } ?: true),
                    singleLine = true,
                    shape = RoundedCornerShape(MaterialTokens.radiusSheet),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = scheme.surfaceContainerLow,
                        focusedContainerColor = scheme.surfaceContainerLow,
                        unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            val validMins = customMins.toIntOrNull()?.takeIf { it in 1..240 }
            Button(
                shape = CircleShape,
                enabled = validMins != null,
                onClick = {
                    val mins = validMins ?: return@Button
                    trackViewModel.startSleepTimer(mins)
                    onDismiss()
                },
            ) { Text("Start") }
        },
        dismissButton = {
            if (sleepTimer != null) {
                TextButton(onClick = {
                    trackViewModel.cancelSleepTimer()
                    onDismiss()
                }) { Text("Cancel Timer", color = scheme.error) }
            } else {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
    )
}

@Composable
fun MaterialOutputDevicesDialog(onDismiss: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var devices by remember(audioManager) {
        mutableStateOf(
            runCatching { audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList() }.getOrDefault(emptyList()),
        )
    }
    androidx.compose.runtime.DisposableEffect(audioManager) {
        val cb = object : android.media.AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                devices = runCatching { audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList() }.getOrDefault(emptyList())
            }
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                devices = runCatching { audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList() }.getOrDefault(emptyList())
            }
        }
        runCatching { audioManager.registerAudioDeviceCallback(cb, android.os.Handler(android.os.Looper.getMainLooper())) }
        onDispose { runCatching { audioManager.unregisterAudioDeviceCallback(cb) } }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(MaterialTokens.radiusSheet),
        containerColor = scheme.surfaceContainerHigh,
        icon = { Icon(Icons.Rounded.Speaker, contentDescription = null, tint = scheme.primary) },
        title = { Text("Audio Output", fontWeight = FontWeight.Bold) },
        text = {
            if (devices.isEmpty()) {
                Text("Phone Speaker", color = scheme.onSurfaceVariant)
            } else {
                MaterialConnectedGroup {
                    devices.take(8).forEachIndexed { idx, device ->
                        val isBt = device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                            device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                        MaterialListActionRow(
                            title = device.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Audio Output",
                            icon = if (isBt) Icons.Rounded.Bluetooth else Icons.Rounded.Speaker,
                            showChevron = false,
                            index = idx,
                            count = devices.size.coerceAtMost(8),
                            onSheet = true,
                            onClick = {
                                com.example.ui.player.openSystemOutputSwitcher(context)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = CircleShape) { Text("Close") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialMoreOptionsSheet(
    onDismiss: () -> Unit,
    currentTrack: Track?,
    trackViewModel: TrackViewModel,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val playbackSpeed by trackViewModel.playbackSpeed.collectAsStateWithLifecycle(initialValue = 1f)
    val sleepTimer by trackViewModel.sleepTimerMinutesLeft.collectAsStateWithLifecycle(initialValue = null)
    val eqState by trackViewModel.equalizerState.collectAsStateWithLifecycle()

    var showDetails by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }
    var showOutputDevices by remember { mutableStateOf(false) }
    var showEqualizer by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (showTimer) {
        MaterialSleepTimerDialog(onDismiss = { showTimer = false }, trackViewModel = trackViewModel)
    }
    if (showOutputDevices) {
        MaterialOutputDevicesDialog(onDismiss = { showOutputDevices = false })
    }
    if (showEqualizer) {
        MaterialEqualizerDialog(trackViewModel = trackViewModel, onDismissRequest = { showEqualizer = false })
    }
    if (showDetails && currentTrack != null) {
        MaterialTrackDetailsDialog(track = currentTrack, onDismiss = { showDetails = false })
    }
    if (confirmDelete && currentTrack != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = RoundedCornerShape(MaterialTokens.radiusSheet),
            containerColor = scheme.surfaceContainerHigh,
            icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = scheme.error) },
            title = { Text("Delete Track?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${currentTrack.title}\" from GEET's local library?") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.error, contentColor = scheme.onError),
                    onClick = {
                        trackViewModel.deleteTrack(currentTrack)
                        confirmDelete = false
                        onDismiss()
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = MaterialTokens.radiusSheet, topEnd = MaterialTokens.radiusSheet),
        containerColor = scheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle(color = scheme.outlineVariant) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (currentTrack != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    TrackCover(
                        coverUrl = currentTrack.coverUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(MaterialTokens.materialRowCoverSize)
                            .clip(RoundedCornerShape(MaterialTokens.rowCoverRadius)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentTrack.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = currentTrack.artist.ifBlank { "Local Audio" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            MaterialSheetEntryGroup(
                listOf(
                    SheetEntry("Playback Speed", Icons.Rounded.Speed, trailing = "${playbackSpeed}x", testTag = "player_option_speed") {
                        trackViewModel.cyclePlaybackSpeed()
                    },
                    SheetEntry("Sleep Timer", Icons.Rounded.Timer, trailing = sleepTimer?.let { "${it}m left" }, testTag = "player_option_sleep_timer") {
                        showTimer = true
                    },
                    SheetEntry("Equalizer", Icons.Rounded.Equalizer, trailing = if (eqState.isEnabled) eqState.preset else "Off", testTag = "player_option_equalizer") {
                        showEqualizer = true
                    },
                    SheetEntry("Output Devices", Icons.Rounded.Speaker, testTag = "player_option_output_devices") {
                        showOutputDevices = true
                    },
                )
            )
            MaterialSheetEntryGroup(
                buildList {
                    if (currentTrack != null) {
                        add(SheetEntry("Add to Playlist", Icons.AutoMirrored.Rounded.PlaylistAdd, testTag = "player_option_add_playlist") {
                            trackViewModel.triggerAddToPlaylist(currentTrack); onDismiss()
                        })
                        add(SheetEntry("Track Details", Icons.Rounded.Info, testTag = "player_option_details") {
                            showDetails = true
                        })
                        add(SheetEntry("Share", Icons.Rounded.Share, testTag = "player_option_share") {
                            trackViewModel.shareTrack(context, currentTrack); onDismiss()
                        })
                        add(SheetEntry("Delete from Library", Icons.Rounded.DeleteOutline, destructive = true, testTag = "player_option_delete") {
                            confirmDelete = true
                        })
                    }
                }
            )
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// Playlist Dialogs (Mornye M3 Expressive — zero Hicon / flat dividers)
// ──────────────────────────────────────────────────────────────────────────────

@Composable
fun MaterialCreatePlaylistDialog(
    onDismissRequest: () -> Unit,
    onCreatePlaylist: (String, String?) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var text by remember { mutableStateOf("") }
    var selectedArtworkUri by remember { mutableStateOf<Uri?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            selectedArtworkUri = it
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismissRequest() },
        shape = RoundedCornerShape(MaterialTokens.radiusSheet),
        containerColor = scheme.surfaceContainerHigh,
        icon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = scheme.primary) },
        title = { Text("Create Playlist", fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (selectedArtworkUri != null) {
                    AsyncImage(
                        model = selectedArtworkUri,
                        contentDescription = "Cover Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(104.dp)
                            .clip(RoundedCornerShape(MaterialTokens.tileCoverRadius))
                            .clickable { picker.launch(arrayOf("image/*")) },
                    )
                } else {
                    FilledTonalButton(
                        onClick = { picker.launch(arrayOf("image/*")) },
                        shape = CircleShape,
                    ) {
                        Text("Add Cover Art")
                    }
                }
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(MaterialTokens.radiusSheet),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = scheme.surfaceContainerLow,
                        focusedContainerColor = scheme.surfaceContainerLow,
                        unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                shape = CircleShape,
                enabled = text.isNotBlank() && !isSaving,
                onClick = {
                    if (text.isNotBlank() && !isSaving) {
                        isSaving = true
                        val trimmed = text.trim()
                        val uri = selectedArtworkUri
                        scope.launch {
                            val saved = uri?.let { persistMaterialPlaylistArtwork(context, it) }
                            onCreatePlaylist(trimmed, saved)
                            isSaving = false
                            onDismissRequest()
                        }
                    }
                },
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest, enabled = !isSaving) { Text("Cancel") }
        },
    )
}

@Composable
fun MaterialEditPlaylistDialog(
    initialName: String,
    initialArtwork: String?,
    onDismissRequest: () -> Unit,
    onSave: (String, String?) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var text by remember(initialName) { mutableStateOf(initialName) }
    var selectedArtworkUri by remember(initialArtwork) { mutableStateOf<Uri?>(initialArtwork?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }) }
    var pickedNew by remember(initialArtwork) { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            selectedArtworkUri = it
            pickedNew = true
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismissRequest() },
        shape = RoundedCornerShape(MaterialTokens.radiusSheet),
        containerColor = scheme.surfaceContainerHigh,
        icon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = scheme.primary) },
        title = { Text("Edit Playlist", fontWeight = FontWeight.Bold) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (selectedArtworkUri != null) {
                    AsyncImage(
                        model = selectedArtworkUri,
                        contentDescription = "Cover Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(104.dp)
                            .clip(RoundedCornerShape(MaterialTokens.tileCoverRadius))
                            .clickable { picker.launch(arrayOf("image/*")) },
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { selectedArtworkUri = null; pickedNew = false }) {
                        Text("Remove Art", color = scheme.error)
                    }
                } else {
                    FilledTonalButton(
                        onClick = { picker.launch(arrayOf("image/*")) },
                        shape = CircleShape,
                    ) { Text("Change Cover Art") }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("New Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(MaterialTokens.radiusSheet),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = scheme.surfaceContainerLow,
                        focusedContainerColor = scheme.surfaceContainerLow,
                        unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                shape = CircleShape,
                enabled = text.isNotBlank() && !isSaving,
                onClick = {
                    if (text.isNotBlank() && !isSaving) {
                        isSaving = true
                        val trimmed = text.trim()
                        val uri = selectedArtworkUri
                        val persist = pickedNew && uri != null
                        scope.launch {
                            val saved = if (persist) persistMaterialPlaylistArtwork(context, uri!!, initialArtwork) else uri?.toString()
                            onSave(trimmed, saved)
                            isSaving = false
                            onDismissRequest()
                        }
                    }
                },
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest, enabled = !isSaving) { Text("Cancel") }
        },
    )
}

@Composable
fun MaterialAddToPlaylistDialog(
    track: Track,
    trackViewModel: TrackViewModel,
    onDismissRequest: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }

    if (showCreate) {
        MaterialCreatePlaylistDialog(
            onDismissRequest = { showCreate = false },
            onCreatePlaylist = { name, art -> trackViewModel.createPlaylist(name, art) },
        )
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(MaterialTokens.radiusSheet),
            color = scheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add to Playlist",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = scheme.onSurface,
                        )
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                FilledTonalButton(
                    onClick = { showCreate = true },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create New Playlist")
                }

                if (playlists.isEmpty()) {
                    Text(
                        text = "No playlists created yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap),
                    ) {
                        itemsIndexed(playlists, key = { _, p -> p.id }) { idx, playlist ->
                            MaterialListActionRow(
                                title = playlist.name,
                                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                showChevron = false,
                                index = idx,
                                count = playlists.size,
                                onSheet = true,
                                onClick = {
                                    trackViewModel.addTrackToPlaylist(playlist.id, track.id)
                                    onDismissRequest()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MaterialPlaylistDetailDialog(
    playlist: Playlist,
    trackViewModel: TrackViewModel,
    onDismissRequest: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val tracksFlow = remember(playlist.id) { trackViewModel.getTracksForPlaylist(playlist.id) }
    val tracks by tracksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    if (showRename) {
        MaterialEditPlaylistDialog(
            initialName = playlist.name,
            initialArtwork = playlist.customArtworkUri,
            onDismissRequest = { showRename = false },
            onSave = { newName, newArt ->
                trackViewModel.renamePlaylist(playlist.id, newName)
                if (newArt != playlist.customArtworkUri) {
                    trackViewModel.updatePlaylistArtwork(playlist.id, newArt.orEmpty())
                }
            },
        )
    }
    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            shape = RoundedCornerShape(MaterialTokens.radiusSheet),
            containerColor = scheme.surfaceContainerHigh,
            icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = scheme.error) },
            title = { Text("Delete Playlist?", fontWeight = FontWeight.Bold) },
            text = { Text("Delete '${playlist.name}'? Tracks stay in your library.") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.error, contentColor = scheme.onError),
                    onClick = {
                        trackViewModel.deletePlaylist(playlist.id)
                        showDelete = false
                        onDismissRequest()
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Cancel") }
            },
        )
    }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            shape = RoundedCornerShape(MaterialTokens.radiusSheet),
            color = scheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${tracks.size} ${if (tracks.size == 1) "track" else "tracks"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    Row {
                        IconButton(onClick = { showRename = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = scheme.primary)
                        }
                        IconButton(onClick = { showDelete = true }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = scheme.error)
                        }
                        IconButton(onClick = onDismissRequest) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }
                }

                if (tracks.isNotEmpty()) {
                    Button(
                        onClick = {
                            trackViewModel.playQueue(tracks, 0)
                            trackViewModel.showPlayerBottomSheet()
                        },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Play All")
                    }
                }

                if (tracks.isEmpty()) {
                    Text(
                        text = "No tracks in this playlist yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap),
                    ) {
                        itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
                            MaterialConnectedRow(
                                index = idx,
                                count = tracks.size,
                                onSheet = true,
                                onClick = {
                                    trackViewModel.playQueue(tracks, idx)
                                    trackViewModel.showPlayerBottomSheet()
                                },
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TrackCover(
                                        coverUrl = track.coverUrl,
                                        contentDescription = null,
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(MaterialTokens.radiusThumb)),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { trackViewModel.removeTrackFromPlaylist(playlist.id, track.id) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
