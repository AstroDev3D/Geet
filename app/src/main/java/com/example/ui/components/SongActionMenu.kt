package com.example.ui.components

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Track
import com.example.ui.TrackViewModel
import com.example.ui.player.LocalPearMenuController
import com.example.ui.player.PearMenuAction
import com.example.ui.player.PearMenuSpec

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongActionMenu(
    track: Track,
    trackViewModel: TrackViewModel,
    onDismiss: () -> Unit,
    showSpeedDial: Boolean = true,
    showLibrary: Boolean = true,
    onDetails: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onRemoveFromQueue: (() -> Unit)? = null,
    onDeleteTrack: ((Track) -> Unit)? = null,
    deleteActionLabel: String = "Delete Track",
    isLocked: Boolean? = null,
    onToggleLock: (() -> Unit)? = null,
    anchor: Offset? = null,
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialSongActionSheet(
            track = track,
            trackViewModel = trackViewModel,
            onDismiss = onDismiss,
            showSpeedDial = showSpeedDial,
            showLibrary = showLibrary,
            onDetails = onDetails,
            onAddToPlaylist = onAddToPlaylist,
            onRemoveFromQueue = onRemoveFromQueue,
            onDeleteTrack = onDeleteTrack,
            deleteActionLabel = deleteActionLabel,
            isLocked = isLocked,
            onToggleLock = onToggleLock,
        )
        return
    }
    val menuController = LocalPearMenuController.current
    val context = LocalContext.current

    if (menuController != null) {
        LaunchedEffect(
            track.id,
            track.title,
            track.artist,
            track.coverUrl,
            track.isFavorite,
            track.isPinned,
            anchor,
            showSpeedDial,
            showLibrary,
            isLocked,
            deleteActionLabel,
            onRemoveFromQueue != null,
            onDeleteTrack != null,
            onToggleLock != null,
        ) {
            val quick = listOf(
                PearMenuAction("Play Next", Icons.AutoMirrored.Rounded.QueueMusic) {
                    trackViewModel.enqueueNext(track)
                    Toast.makeText(context, "Playing next", Toast.LENGTH_SHORT).show()
                },
                PearMenuAction("Play Last", Icons.AutoMirrored.Rounded.PlaylistAdd) {
                    trackViewModel.enqueue(track)
                    Toast.makeText(context, "Added to end of queue", Toast.LENGTH_SHORT).show()
                },
                PearMenuAction(
                    label = if (track.isFavorite) "Unfavorite" else "Favorite",
                    icon = if (track.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                ) {
                    trackViewModel.toggleFavorite(track)
                },
                PearMenuAction("Share", Icons.Rounded.Share) {
                    val shareText = buildString {
                        append(track.title)
                        if (track.artist.isNotBlank()) append(" — ").append(track.artist)
                        if (track.album.isNotBlank() && !track.album.equals("Unknown Album", ignoreCase = true)) {
                            append(" (").append(track.album).append(")")
                        }
                    }
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, track.title)
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(intent, "Share Song"))
                    }
                },
            )

            val libraryGroup = buildList {
                add(
                    PearMenuAction("Add to Playlist", Icons.AutoMirrored.Rounded.PlaylistAdd) {
                        onAddToPlaylist(track)
                    },
                )
                if (showSpeedDial) {
                    add(
                        PearMenuAction(
                            label = if (track.isPinned) "Unpin from Speed Dial" else "Pin to Speed Dial",
                            icon = Icons.Rounded.PushPin,
                        ) {
                            trackViewModel.toggleSpeedDial(track)
                        },
                    )
                }
                if (showLibrary) {
                    add(
                        PearMenuAction("Add to Library", Icons.Rounded.LibraryAdd) {
                            trackViewModel.addToLibrary(track)
                        },
                    )
                }
                if (onToggleLock != null && isLocked != null) {
                    add(
                        PearMenuAction(
                            label = if (isLocked) "Unlock queue position" else "Lock queue position",
                            icon = if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        ) {
                            onToggleLock()
                        },
                    )
                }
                if (onRemoveFromQueue != null) {
                    add(
                        PearMenuAction(
                            label = "Remove from Queue",
                            icon = Icons.Rounded.RemoveCircleOutline,
                            destructive = true,
                            enabled = isLocked != true,
                        ) {
                            onRemoveFromQueue()
                        },
                    )
                }
            }

            val infoGroup = listOf(
                PearMenuAction("Track Details", Icons.Rounded.Info) {
                    onDetails(track)
                },
            )

            val destructiveGroup = if (onDeleteTrack != null) {
                listOf(
                    PearMenuAction(
                        label = deleteActionLabel,
                        icon = Icons.Rounded.RemoveCircleOutline,
                        destructive = true,
                    ) {
                        onDeleteTrack(track)
                    },
                )
            } else {
                emptyList()
            }

            menuController.showMenu(
                spec = PearMenuSpec(
                    title = track.title,
                    subtitle = track.artist,
                    artworkUrl = track.coverUrl.takeIf { it.isNotBlank() },
                    quick = quick,
                    groups = listOf(libraryGroup, infoGroup, destructiveGroup).filter { it.isNotEmpty() },
                ),
                at = anchor,
                onDismiss = onDismiss,
            )
        }
        return
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 28.dp)) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                Text(
                    text = track.title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            ActionMenuRow(Icons.AutoMirrored.Filled.PlaylistPlay, "Play Next") {
                trackViewModel.enqueueNext(track)
                onDismiss()
            }
            ActionMenuRow(Icons.AutoMirrored.Filled.QueueMusic, "Add to Queue") {
                trackViewModel.enqueue(track)
                onDismiss()
            }
            ActionMenuRow(
                icon = if (track.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                label = if (track.isFavorite) "Remove from Liked" else "Add to Liked",
                highlight = track.isFavorite
            ) {
                trackViewModel.toggleFavorite(track)
                onDismiss()
            }
            if (showSpeedDial) {
                ActionMenuRow(
                    icon = Icons.Default.PushPin,
                    label = if (track.isPinned) "Unpin from Speed Dial" else "Pin to Speed Dial"
                ) {
                    trackViewModel.toggleSpeedDial(track)
                    onDismiss()
                }
            }
            if (showLibrary) {
                ActionMenuRow(Icons.Default.LibraryAdd, "Add to Library") {
                    trackViewModel.addToLibrary(track)
                    onDismiss()
                }
            }
            if (onRemoveFromQueue != null) {
                val removeEnabled = isLocked != true
                ActionMenuRow(
                    icon = Icons.Default.Delete,
                    label = "Remove from Queue",
                    enabled = removeEnabled
                ) {
                    onRemoveFromQueue()
                    onDismiss()
                }
            }
            ActionMenuRow(Icons.AutoMirrored.Filled.PlaylistAdd, "Add to Playlist") {
                onAddToPlaylist(track)
                onDismiss()
            }
            ActionMenuRow(Icons.Default.Info, "Track Details") {
                onDetails(track)
                onDismiss()
            }
            if (onToggleLock != null && isLocked != null) {
                ActionMenuRow(
                    icon = if (isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                    label = if (isLocked) "Unlock queue position" else "Lock queue position"
                ) {
                    onToggleLock()
                    onDismiss()
                }
            }
            if (onDeleteTrack != null) {
                ActionMenuRow(
                    icon = Icons.Default.Delete,
                    label = deleteActionLabel,
                    isDestructive = true
                ) {
                    onDeleteTrack(track)
                    onDismiss()
                }
            }
        }
    }
}

@Composable
private fun ActionMenuRow(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    highlight: Boolean = false,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        isDestructive -> MaterialTheme.colorScheme.error
        highlight -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint)
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
