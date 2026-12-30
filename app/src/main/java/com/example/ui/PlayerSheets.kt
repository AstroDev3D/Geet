package com.example.ui

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Track

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerDialog(onDismiss: () -> Unit, trackViewModel: TrackViewModel) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialSleepTimerDialog(onDismiss = onDismiss, trackViewModel = trackViewModel)
        return
    }
    val sleepTimer by trackViewModel.sleepTimerMinutesLeft.collectAsStateWithLifecycle()
    var customMins by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Sleep Timer",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column {
                if (sleepTimer != null) {
                    Text(
                        text = "Timer active: $sleepTimer minutes remaining",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                val options = listOf(15, 30, 45, 60)
                options.forEach { mins ->
                    TextButton(
                        onClick = {
                            trackViewModel.startSleepTimer(mins)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("$mins Minutes", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = customMins,
                    onValueChange = { input -> customMins = input.filter { it.isDigit() } },
                    label = { Text("Custom (minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val mins = customMins.toIntOrNull()
                if (mins != null && mins > 0) {
                    trackViewModel.startSleepTimer(mins)
                    onDismiss()
                }
            }) {
                Text("Start")
            }
        },
        dismissButton = {
            if (sleepTimer != null) {
                TextButton(onClick = {
                    trackViewModel.cancelSleepTimer()
                    onDismiss()
                }) {
                    Text("Cancel Timer", color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        }
    )
}

@Composable
fun OutputDevicesDialog(onDismiss: () -> Unit) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialOutputDevicesDialog(onDismiss = onDismiss)
        return
    }
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val devices = remember(audioManager) {
        runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
        }.getOrDefault(emptyList())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Audio Output Devices",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            if (devices.isEmpty()) {
                Text(
                    text = "Phone Speaker",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn {
                    items(devices.size) { index ->
                        val device = devices[index]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            val icon = if (
                                device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                                device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                            ) {
                                Icons.Default.Bluetooth
                            } else {
                                Icons.Default.Speaker
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = device.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Audio Output",
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickEqualizerDialog(
    trackViewModel: TrackViewModel,
    onDismiss: () -> Unit
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialQuickEqualizerDialog(
            trackViewModel = trackViewModel,
            onDismiss = onDismiss,
        )
        return
    }
    val eqState by trackViewModel.equalizerState.collectAsStateWithLifecycle()
    val presets = listOf("Normal", "Bass Boost", "Vocal", "Rock", "Pop", "Jazz")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Equalizer",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Switch(
                    checked = eqState.isEnabled,
                    onCheckedChange = { trackViewModel.toggleEqualizer(it) }
                )
            }
        },
        text = {
            Column {
                Text(
                    text = "Select a sound preset",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = eqState.preset == preset,
                            onClick = { trackViewModel.applyEqualizerPreset(preset) },
                            label = { Text(preset) },
                            enabled = eqState.isEnabled
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreOptionsBottomSheet(
    onDismiss: () -> Unit,
    currentTrack: Track?,
    trackViewModel: TrackViewModel
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialMoreOptionsSheet(
            onDismiss = onDismiss,
            currentTrack = currentTrack,
            trackViewModel = trackViewModel,
        )
        return
    }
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
        SleepTimerDialog(onDismiss = { showTimer = false; onDismiss() }, trackViewModel = trackViewModel)
    }
    if (showOutputDevices) {
        OutputDevicesDialog(onDismiss = { showOutputDevices = false })
    }
    if (showEqualizer) {
        QuickEqualizerDialog(trackViewModel = trackViewModel, onDismiss = { showEqualizer = false })
    }
    if (showDetails && currentTrack != null) {
        com.example.ui.components.TrackDetailsDialog(track = currentTrack, onDismiss = { showDetails = false })
    }
    if (confirmDelete && currentTrack != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Track?") },
            text = { Text("Remove \"${currentTrack.title}\" from GEET's local library?") },
            confirmButton = {
                TextButton(onClick = {
                    trackViewModel.deleteTrack(currentTrack)
                    confirmDelete = false
                    onDismiss()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 28.dp)
        ) {
            if (currentTrack != null) {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(
                        text = currentTrack.title,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1
                    )
                    Text(
                        text = currentTrack.artist,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
            }

            PlayerSheetActionRow(
                icon = Icons.Default.Speed,
                label = "Playback Speed",
                trailing = "${playbackSpeed}x",
                testTag = "player_option_speed",
                onClick = { trackViewModel.cyclePlaybackSpeed() }
            )
            PlayerSheetActionRow(
                icon = Icons.Default.Timer,
                label = "Sleep Timer",
                trailing = sleepTimer?.let { "${it}m left" },
                testTag = "player_option_sleep_timer",
                onClick = { showTimer = true }
            )
            PlayerSheetActionRow(
                icon = Icons.Default.Equalizer,
                label = "Equalizer",
                trailing = if (eqState.isEnabled) eqState.preset else "Off",
                testTag = "player_option_equalizer",
                onClick = { showEqualizer = true }
            )
            PlayerSheetActionRow(
                icon = Icons.Default.Speaker,
                label = "Output Devices",
                testTag = "player_option_output_devices",
                onClick = { showOutputDevices = true }
            )
            PlayerSheetActionRow(
                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                label = "Add to Playlist",
                testTag = "player_option_add_playlist",
                onClick = {
                    trackViewModel.triggerAddToPlaylist(currentTrack)
                    onDismiss()
                }
            )
            PlayerSheetActionRow(
                icon = Icons.Default.Info,
                label = "Track Details",
                testTag = "player_option_details",
                onClick = { showDetails = true }
            )
            PlayerSheetActionRow(
                icon = Icons.Default.Share,
                label = "Share",
                testTag = "player_option_share",
                onClick = {
                    trackViewModel.shareTrack(context, currentTrack)
                    onDismiss()
                }
            )
            if (currentTrack != null) {
                PlayerSheetActionRow(
                    icon = Icons.Default.Delete,
                    label = "Delete from Library",
                    isDestructive = true,
                    testTag = "player_option_delete",
                    onClick = { confirmDelete = true }
                )
            }
        }
    }
}

@Composable
private fun PlayerSheetActionRow(
    icon: ImageVector,
    label: String,
    trailing: String? = null,
    isDestructive: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    val contentColor = if (isDestructive) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = contentColor)
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
