package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PlaybackPreferences
import com.example.ui.components.Hicon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPlaylist: (Long) -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues = PaddingValues(0.dp)
) {
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    val context = LocalContext.current
    val prefs = remember { PlaybackPreferences(context) }
    var sortMode by remember { mutableStateOf(prefs.getSortMode("playlists")) }

    val sortedPlaylists = remember(playlists, sortMode) {
        val collator = java.text.Collator.getInstance().apply { strength = java.text.Collator.PRIMARY }
        when (sortMode) {
            SortMode.DATE_NEWEST -> playlists.sortedByDescending { it.id }
            SortMode.DATE_OLDEST -> playlists.sortedBy { it.id }
            SortMode.NAME_AZ -> playlists.sortedWith(Comparator { p1, p2 -> collator.compare(p1.name.trim(), p2.name.trim()) })
            SortMode.NAME_ZA -> playlists.sortedWith(Comparator { p1, p2 -> collator.compare(p2.name.trim(), p1.name.trim()) })
        }
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistName.isNotBlank()) {
                        trackViewModel.createPlaylistWithTracks(newPlaylistName.trim(), selectedUris)
                    }
                    showCreateDialog = false
                    newPlaylistName = ""
                    selectedUris = emptyList()
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false; newPlaylistName = ""; selectedUris = emptyList() }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Animated bottom clearance derived directly from GeetBottomPlayerLayout's bottomInset
    // (automatically accounts for MiniPlayer visibility, BottomNavigation height, and system navigation bars)
    val animatedBottomClearance by animateDpAsState(
        targetValue = bottomInset.calculateBottomPadding(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "playlistBottomClearance"
    )

    var isExpanded by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(targetValue = if (isExpanded) 135f else 0f, label = "fabRotate")

    val createPlaylistPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = uris
            showCreateDialog = true
        }
        isExpanded = false
    }

    val importSongsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            trackViewModel.addTracksFromUris(context, uris, false)
        }
        isExpanded = false
    }

    // Structural Column:
    // 1. TopAppBar
    // 2. Available content region (weight(1f)) containing the scrollable LazyColumn and the BottomEnd FAB
    // 3. Structurally reserved bottom spacer matching the persistent MiniPlayer + BottomNavigation region
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Playlists",
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                Box(modifier = Modifier.padding(end = 8.dp)) {
                    SortButton(
                        currentSortMode = sortMode,
                        onSortModeChange = {
                            sortMode = it
                            prefs.setSortMode("playlists", it)
                        },
                        primaryTextColor = MaterialTheme.colorScheme.onBackground,
                        controlBgColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                titleContentColor = MaterialTheme.colorScheme.onBackground,
                navigationIconContentColor = MaterialTheme.colorScheme.onBackground
            ),
            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
        )

        // Content region above the reserved MiniPlayer / BottomNavigation stack
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("playlists_lazy_column"),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = 88.dp // Clearance so the last playlist item scrolls above the floating plus button
                )
            ) {
                if (sortedPlaylists.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp, horizontal = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    painter = painterResource(Hicon.Queue),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No playlists yet",
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                } else {
                    items(sortedPlaylists, key = { it.id }) { playlist ->
                        var showMenu by remember { mutableStateOf(false) }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clickable { onNavigateToPlaylist(playlist.id.toLong()) }
                                .testTag("playlist_item_${playlist.id}"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(Hicon.Queue),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { showMenu = true }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
                                    )
                                }

                                if (showMenu) {
                                    AlertDialog(
                                        onDismissRequest = { showMenu = false },
                                        title = { Text("Delete Playlist") },
                                        text = {
                                            Text("Are you sure you want to delete '${playlist.name}'? The downloaded songs will remain in your library.")
                                        },
                                        confirmButton = {
                                            TextButton(onClick = {
                                                trackViewModel.deletePlaylist(playlist.id)
                                                showMenu = false
                                            }) {
                                                Text("Delete", color = MaterialTheme.colorScheme.error)
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { showMenu = false }) {
                                                Text("Cancel")
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating Plus Button anchored at BottomEnd of the available content region
            // Never covered by MiniPlayer or BottomNavigation
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                importSongsPicker.launch(arrayOf("audio/*"))
                            },
                            icon = { Icon(painterResource(Hicon.Download), contentDescription = null) },
                            text = { Text("Import Songs") },
                            modifier = Modifier
                                .padding(bottom = 12.dp)
                                .testTag("playlist_fab_import_songs")
                        )
                        ExtendedFloatingActionButton(
                            onClick = {
                                createPlaylistPicker.launch(arrayOf("audio/*"))
                            },
                            icon = { Icon(Icons.Default.Add, contentDescription = null) },
                            text = { Text("Create Playlist") },
                            modifier = Modifier
                                .padding(bottom = 12.dp)
                                .testTag("playlist_fab_create_playlist")
                        )
                    }
                }
                FloatingActionButton(
                    onClick = { isExpanded = !isExpanded },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("playlist_plus_fab")
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = if (isExpanded) "Close Playlist Actions" else "Add Playlist",
                        modifier = Modifier.rotate(rotation)
                    )
                }
            }
        }

        // Structurally reserved bottom region matching MiniPlayer + BottomNavigation + system bars
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(animatedBottomClearance)
        )
    }
}
