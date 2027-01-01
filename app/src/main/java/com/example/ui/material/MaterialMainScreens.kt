package com.example.ui.material

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.PlaybackPreferences
import com.example.data.Playlist
import com.example.data.Track
import com.example.ui.ImportState
import com.example.ui.LibraryGroupNavRequest
import com.example.ui.SortMode
import com.example.ui.TrackCover
import com.example.ui.TrackViewModel
import com.example.ui.EdgeBlurredCoverBanner
import com.example.ui.rememberCurrentGreeting
import com.example.ui.sortedByMode
import com.example.ui.theme.CoverBannerHeight
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.ThemeViewModel
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import com.example.ui.utils.Motion
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable
import java.io.File
import java.text.Collator

// ──────────────────────────────────────────────────────────────────────────────
// 1. Material Home Screen (zero Quick Access / hero pills / Pear / Glass / Solar)
// ──────────────────────────────────────────────────────────────────────────────

private enum class MatHomeFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    RECENT("Recent"),
    PLAYLISTS("Playlists"),
}

@Composable
fun MaterialHomeScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToDownloaded: () -> Unit,
    onNavigateToPlaylists: () -> Unit,
    onNavigateToLiked: () -> Unit,
    onNavigateToRecent: () -> Unit,
    onNavigateToPlaylist: (Long) -> Unit,
    trackViewModel: TrackViewModel,
    themeViewModel: ThemeViewModel?,
    bottomInset: PaddingValues,
) {
    if (themeViewModel != null) {
        MaterialHomeStageScreen(
            onNavigateToSettings = onNavigateToSettings,
            onNavigateToDownloaded = onNavigateToDownloaded,
            onNavigateToPlaylists = onNavigateToPlaylists,
            onNavigateToLiked = onNavigateToLiked,
            onNavigateToRecent = onNavigateToRecent,
            onNavigateToPlaylist = onNavigateToPlaylist,
            trackViewModel = trackViewModel,
            themeViewModel = themeViewModel,
            bottomInset = bottomInset,
        )
        return
    }
    val scheme = MaterialTheme.colorScheme
    val tracks by trackViewModel.tracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    val recentTracks by trackViewModel.recentTracks.collectAsStateWithLifecycle()
    val favoriteTracks by trackViewModel.favoriteTracks.collectAsStateWithLifecycle()
    val pinnedTracks by trackViewModel.pinnedTracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()

    val coverPhotoPath by (themeViewModel?.coverPhotoPath?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) })
    val coverBannerEnabled by (themeViewModel?.coverBannerEnabled?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(true) })
    val coverEdgeFade by (themeViewModel?.coverEdgeFade?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(0.72f) })
    val coverEdgeBlur by (themeViewModel?.coverEdgeBlur?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(0.65f) })
    val coverBannerOpacity by (themeViewModel?.coverBannerOpacity?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(0.96f) })
    val coverBannerHeight by (themeViewModel?.coverBannerHeight?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(CoverBannerHeight.BALANCED) })

    var filter by rememberSaveable { mutableStateOf(MatHomeFilter.ALL) }
    var menuTrack by remember { mutableStateOf<Track?>(null) }
    var detailsTrack by remember { mutableStateOf<Track?>(null) }
    var addPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    menuTrack?.let { t ->
        MaterialSongActionSheet(
            track = t,
            trackViewModel = trackViewModel,
            onDismiss = { menuTrack = null },
            onDetails = { detailsTrack = it },
            onAddToPlaylist = { addPlaylistTrack = it },
        )
    }
    detailsTrack?.let { MaterialTrackDetailsDialog(track = it, onDismiss = { detailsTrack = null }) }
    addPlaylistTrack?.let { MaterialAddToPlaylistDialog(track = it, trackViewModel = trackViewModel, onDismissRequest = { addPlaylistTrack = null }) }

    val coverPhotoFile by androidx.compose.runtime.produceState<File?>(initialValue = null, coverPhotoPath, coverBannerEnabled) {
        value = if (!coverBannerEnabled || coverPhotoPath.isNullOrBlank()) null
        else kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            coverPhotoPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
        }
    }
    val showCoverBanner = coverBannerEnabled && coverPhotoFile != null
    val greeting = rememberCurrentGreeting()

    MaterialCollapsingScaffold(
        title = "Home",
        subtitle = greeting,
        bottomPadding = bottomInset.calculateBottomPadding(),
        actions = {
            FilledTonalIconButton(
                onClick = onNavigateToLiked,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.primary,
                ),
                modifier = Modifier.size(42.dp).testTag("home_liked_button"),
            ) {
                Icon(Icons.Rounded.Favorite, contentDescription = "Liked Songs", modifier = Modifier.size(20.dp))
            }
            FilledTonalIconButton(
                onClick = onNavigateToRecent,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.secondary,
                ),
                modifier = Modifier.size(42.dp).testTag("home_recent_button"),
            ) {
                Icon(Icons.Rounded.History, contentDescription = "Recently Played", modifier = Modifier.size(20.dp))
            }
            FilledTonalIconButton(
                onClick = onNavigateToSettings,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.surfaceContainerHigh,
                    contentColor = scheme.onSurface,
                ),
                modifier = Modifier.size(42.dp).testTag("home_settings_button"),
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", modifier = Modifier.size(20.dp))
            }
        },
    ) {
        // Clean edge-blurred custom Home cover banner (zero overlay buttons)
        if (showCoverBanner && filter == MatHomeFilter.ALL) {
            item(key = "mat-home-cover") {
                EdgeBlurredCoverBanner(
                    photoFile = coverPhotoFile!!,
                    edgeFade = coverEdgeFade,
                    edgeBlur = coverEdgeBlur,
                    opacity = coverBannerOpacity,
                    height = coverBannerHeight.heightDp.dp,
                    backgroundColor = scheme.surface,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }

        item(key = "mat-home-filters") {
            MaterialFilterChips(
                options = MatHomeFilter.entries,
                selected = filter,
                label = { it.label },
                onSelect = { filter = it },
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
            )
        }

        // Your Playlists carousel with live cover resolution
        if (playlists.isNotEmpty() && (filter == MatHomeFilter.ALL || filter == MatHomeFilter.PLAYLISTS)) {
            item(key = "mat-home-playlists") {
                Column(modifier = Modifier.padding(bottom = 18.dp)) {
                    MaterialSectionHeader("Your Playlists", actionLabel = "See All", onAction = onNavigateToPlaylists)
                    val plState = rememberLazyListState()
                    LazyRow(
                        state = plState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        flingBehavior = rememberSnapFlingBehavior(plState, SnapPosition.Start),
                    ) {
                        itemsIndexed(playlists, key = { _, p -> "mat-home-pl-${p.id}" }) { _, pl ->
                            val plTracksFlow = remember(pl.id) { trackViewModel.getTracksForPlaylist(pl.id) }
                            val plTracks by plTracksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                            val covers = remember(pl.customArtworkUri, plTracks) {
                                resolveMaterialPlaylistCovers(pl.customArtworkUri, plTracks)
                            }
                            Column(
                                modifier = Modifier
                                    .width(146.dp)
                                    .clip(RoundedCornerShape(MaterialTokens.radiusCard))
                                    .clickable { onNavigateToPlaylist(pl.id.toLong()) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(146.dp)
                                        .clip(RoundedCornerShape(MaterialTokens.tileCoverRadius)),
                                ) {
                                    MaterialCollageArt(covers = covers, iconSize = 42.dp)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${plTracks.size} ${if (plTracks.size == 1) "song" else "songs"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Picks tonal cards
        if (filter == MatHomeFilter.ALL || filter == MatHomeFilter.PLAYLISTS) {
            item(key = "mat-home-picks") {
                Column(modifier = Modifier.padding(bottom = 18.dp)) {
                    MaterialSectionHeader("Collections")
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MatCollectionHeroTile(
                            title = "Liked Songs",
                            subtitle = "${favoriteTracks.size} songs",
                            coverUrl = favoriteTracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl,
                            icon = Icons.Rounded.Favorite,
                            containerColor = scheme.primaryContainer,
                            contentColor = scheme.onPrimaryContainer,
                            onClick = onNavigateToLiked,
                            modifier = Modifier.weight(1f),
                        )
                        MatCollectionHeroTile(
                            title = "Recent",
                            subtitle = "${recentTracks.size} played",
                            coverUrl = recentTracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl,
                            icon = Icons.Rounded.History,
                            containerColor = scheme.tertiaryContainer,
                            contentColor = scheme.onTertiaryContainer,
                            onClick = onNavigateToRecent,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Featured horizontal album/track shelf
        val heroSource = when (filter) {
            MatHomeFilter.PINNED -> pinnedTracks
            MatHomeFilter.RECENT -> recentTracks
            else -> favoriteTracks.ifEmpty { tracks }
        }
        if (heroSource.isNotEmpty() && filter != MatHomeFilter.PLAYLISTS) {
            val shelf = heroSource.take(12)
            item(key = "mat-home-hero") {
                Column(modifier = Modifier.padding(bottom = 18.dp)) {
                    MaterialSectionHeader(
                        when (filter) {
                            MatHomeFilter.PINNED -> "Pinned Tracks"
                            MatHomeFilter.RECENT -> "Jump Back In"
                            else -> "Listen Now"
                        }
                    )
                    val sState = rememberLazyListState()
                    LazyRow(
                        state = sState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        flingBehavior = rememberSnapFlingBehavior(sState, SnapPosition.Start),
                    ) {
                        itemsIndexed(shelf, key = { _, t -> "mat-hero-${t.id}" }) { idx, track ->
                            Column(
                                modifier = Modifier
                                    .width(152.dp)
                                    .clip(RoundedCornerShape(MaterialTokens.tileCoverRadius))
                                    .clickable { trackViewModel.playQueue(shelf, idx) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(152.dp)
                                        .clip(RoundedCornerShape(MaterialTokens.tileCoverRadius))
                                        .background(scheme.surfaceContainerHigh),
                                ) {
                                    TrackCover(coverUrl = track.coverUrl, contentDescription = track.title, modifier = Modifier.fillMaxSize())
                                    if (currentTrack?.id == track.id) {
                                        Box(
                                            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            MaterialSoundBars(isPlaying = isPlaying, color = Color.White)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (currentTrack?.id == track.id) scheme.primary else scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = track.artist.ifBlank { "Local Audio" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Picks connected rows
        val quickList = when (filter) {
            MatHomeFilter.PINNED -> pinnedTracks.take(8)
            MatHomeFilter.RECENT -> recentTracks.take(8)
            MatHomeFilter.ALL -> tracks.take(8)
            MatHomeFilter.PLAYLISTS -> emptyList()
        }
        if (quickList.isNotEmpty()) {
            item(key = "mat-home-quick-header") {
                MaterialSectionHeader(
                    title = when (filter) {
                        MatHomeFilter.PINNED -> "Pinned Quick Picks"
                        MatHomeFilter.RECENT -> "Recently Played"
                        else -> "Quick Picks"
                    },
                    actionLabel = "Library",
                    onAction = onNavigateToDownloaded,
                )
            }
            itemsIndexed(quickList, key = { _, t -> "mat-qp-${t.id}" }) { idx, track ->
                Column {
                    MaterialTrackRow(
                        track = track,
                        index = idx,
                        count = quickList.size,
                        isPlaying = currentTrack?.id == track.id && isPlaying,
                        isCurrentTrack = currentTrack?.id == track.id,
                        onClick = { trackViewModel.playQueue(quickList, idx) },
                        onLikeToggle = { trackViewModel.toggleFavorite(track) },
                        onShowOptions = { menuTrack = track },
                    )
                    if (idx != quickList.lastIndex) Spacer(Modifier.height(MaterialTokens.connectedRowGap))
                }
            }
            item(key = "mat-home-qp-pad") { Spacer(Modifier.height(16.dp)) }
        }

        if (tracks.isEmpty()) {
            item(key = "mat-home-empty") {
                MaterialEmptyState(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "Your library is empty",
                    message = "Import local audio files from Library to start playing lossless music.",
                    actionLabel = "Open Library",
                    onAction = onNavigateToDownloaded,
                )
            }
        }
    }
}

@Composable
private fun MatCollectionHeroTile(
    title: String,
    subtitle: String,
    coverUrl: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(MaterialTokens.genreCardRadius),
        color = containerColor,
        modifier = modifier.height(112.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Column(modifier = Modifier.align(Alignment.TopStart)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.8f),
                )
            }
            if (!coverUrl.isNullOrBlank()) {
                TrackCover(
                    coverUrl = coverUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(44.dp)
                        .shadow(4.dp, RoundedCornerShape(MaterialTokens.radiusCover))
                        .clip(RoundedCornerShape(MaterialTokens.radiusCover)),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor.copy(alpha = 0.8f),
                    modifier = Modifier.align(Alignment.BottomEnd).size(26.dp),
                )
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// 2. Material Library Screen (from DownloadedScreen)
// ──────────────────────────────────────────────────────────────────────────────

private enum class MatLibraryTab(val label: String) {
    ALL_TRACKS("Tracks"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    GENRES("Genres"),
}

private data class MatGroupSummary(
    val name: String,
    val subtitle: String,
    val covers: List<String>,
    val tracks: List<Track>,
)

@Composable
fun MaterialLibraryScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues,
    searchTriggerId: Int,
    resetTriggerId: Int,
    groupNavRequest: LibraryGroupNavRequest?,
    onGroupNavConsumed: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val tracks by trackViewModel.tracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()
    val importState by trackViewModel.importState.collectAsStateWithLifecycle(initialValue = ImportState.Idle)

    val prefs = remember(context) { PlaybackPreferences.getInstance(context) }
    var selectedTab by rememberSaveable { mutableStateOf(MatLibraryTab.ALL_TRACKS) }
    var selectedGroupName by rememberSaveable { mutableStateOf<String?>(null) }
    var sortMode by remember { mutableStateOf(prefs.getSortMode("downloaded")) }
    var localSearchQuery by rememberSaveable { mutableStateOf("") }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var isCoverGrid by rememberSaveable { mutableStateOf(false) }

    var menuTrack by remember { mutableStateOf<Track?>(null) }
    var detailsTrack by remember { mutableStateOf<Track?>(null) }
    var addPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    var deleteTrack by remember { mutableStateOf<Track?>(null) }

    val listState = rememberLazyListState()
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current

    LaunchedEffect(searchTriggerId) {
        if (searchTriggerId > 0) {
            selectedTab = MatLibraryTab.ALL_TRACKS
            selectedGroupName = null
            showSearch = true
        }
    }
    LaunchedEffect(resetTriggerId) {
        if (resetTriggerId > 0) selectedGroupName = null
    }
    LaunchedEffect(groupNavRequest?.id) {
        val req = groupNavRequest ?: return@LaunchedEffect
        localSearchQuery = ""
        selectedTab = if (req.isArtist) MatLibraryTab.ARTISTS else MatLibraryTab.ALBUMS
        selectedGroupName = req.name
        listState.scrollToItem(0)
        onGroupNavConsumed()
    }
    BackHandler(enabled = selectedGroupName != null) { selectedGroupName = null }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            }
            trackViewModel.addTracksFromUris(context, uris, false)
        }
    }

    val q = localSearchQuery.trim()
    val filtered = remember(tracks, q) {
        if (q.isBlank()) tracks
        else tracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true) ||
                it.genre.contains(q, ignoreCase = true)
        }
    }
    val sorted = remember(filtered, sortMode) { filtered.sortedByMode(sortMode) }
    val gridRows = remember(sorted) { sorted.chunked(3) }
    val groups = remember(sorted, selectedTab) {
        when (selectedTab) {
            MatLibraryTab.ALL_TRACKS -> emptyList()
            MatLibraryTab.ALBUMS -> sorted.groupBy { it.album.ifBlank { "Unknown Album" } }
                .entries.sortedBy { it.key.lowercase(java.util.Locale.ROOT) }
                .map { (name, list) ->
                    MatGroupSummary(
                        name = name,
                        subtitle = "${list.firstOrNull()?.artist ?: "Unknown Artist"} · ${list.size} ${if (list.size == 1) "song" else "songs"}",
                        covers = list.mapNotNull { it.coverUrl.takeIf(String::isNotBlank) }.distinct().take(4),
                        tracks = list,
                    )
                }
            MatLibraryTab.ARTISTS -> sorted.groupBy { it.artist.ifBlank { "Unknown Artist" } }
                .entries.sortedBy { it.key.lowercase(java.util.Locale.ROOT) }
                .map { (name, list) ->
                    val albums = list.map { it.album.ifBlank { "Unknown Album" } }.distinct().size
                    MatGroupSummary(
                        name = name,
                        subtitle = "$albums ${if (albums == 1) "album" else "albums"} · ${list.size} ${if (list.size == 1) "song" else "songs"}",
                        covers = list.mapNotNull { it.coverUrl.takeIf(String::isNotBlank) }.distinct().take(4),
                        tracks = list,
                    )
                }
            MatLibraryTab.GENRES -> sorted.groupBy { it.genre.ifBlank { "General" } }
                .entries.sortedBy { it.key.lowercase(java.util.Locale.ROOT) }
                .map { (name, list) ->
                    MatGroupSummary(
                        name = name,
                        subtitle = "${list.size} ${if (list.size == 1) "song" else "songs"}",
                        covers = list.mapNotNull { it.coverUrl.takeIf(String::isNotBlank) }.distinct().take(4),
                        tracks = list,
                    )
                }
        }
    }
    val genrePairs = remember(groups) { groups.chunked(2) }
    val activeGroup = remember(groups, selectedGroupName) { selectedGroupName?.let { n -> groups.find { it.name == n } } }

    menuTrack?.let { t ->
        MaterialSongActionSheet(
            track = t,
            trackViewModel = trackViewModel,
            onDismiss = { menuTrack = null },
            onDetails = { detailsTrack = it },
            onAddToPlaylist = { addPlaylistTrack = it },
            onDeleteTrack = { deleteTrack = it },
        )
    }
    detailsTrack?.let { MaterialTrackDetailsDialog(track = it, onDismiss = { detailsTrack = null }) }
    addPlaylistTrack?.let { MaterialAddToPlaylistDialog(track = it, trackViewModel = trackViewModel, onDismissRequest = { addPlaylistTrack = null }) }
    deleteTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { deleteTrack = null },
            shape = RoundedCornerShape(MaterialTokens.radiusSheet),
            containerColor = scheme.surfaceContainerHigh,
            icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = scheme.error) },
            title = { Text("Remove song?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${track.title}\" from your Geet library? The original file remains on your device.") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.error, contentColor = scheme.onError),
                    onClick = { trackViewModel.deleteTrack(track); deleteTrack = null },
                ) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { deleteTrack = null }) { Text("Cancel") } },
        )
    }

    AnimatedContent(
        targetState = activeGroup,
        contentKey = { it?.name },
        transitionSpec = {
            Motion.materialPageTransform(forward = targetState != null, reduceMotion = reduceMotion, speed = animSpeed)
        },
        label = "matLibraryGroupTransition",
    ) { grp ->
        if (grp != null) {
            MaterialCollapsingScaffold(
                title = grp.name,
                subtitle = formatMaterialLibraryStats(grp.tracks),
                onBack = { selectedGroupName = null },
                bottomPadding = bottomInset.calculateBottomPadding(),
                modifier = Modifier.testTag("downloaded_group_screen"),
            ) {
                item(key = "grp-actions") {
                    MaterialPlayShuffleSortBar(
                        onPlay = { trackViewModel.playQueue(grp.tracks, 0) },
                        onShuffle = { trackViewModel.playQueue(grp.tracks.shuffled(), 0) },
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                }
                itemsIndexed(grp.tracks, key = { _, t -> "mg-${grp.name}-${t.id}" }, contentType = { _, _ -> "track" }) { idx, track ->
                    Column {
                        MaterialTrackRow(
                            track = track,
                            index = idx,
                            count = grp.tracks.size,
                            isPlaying = currentTrack?.id == track.id && isPlaying,
                            isCurrentTrack = currentTrack?.id == track.id,
                            onClick = { trackViewModel.playQueue(grp.tracks, idx) },
                            onLikeToggle = { trackViewModel.toggleFavorite(track) },
                            onShowOptions = { menuTrack = track },
                        )
                        if (idx != grp.tracks.lastIndex) Spacer(Modifier.height(MaterialTokens.connectedRowGap))
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                MaterialCollapsingScaffold(
                    title = "Library",
                    subtitle = formatMaterialLibraryStats(tracks),
                    listState = listState,
                    bottomPadding = bottomInset.calculateBottomPadding(),
                    modifier = Modifier.testTag("downloaded_screen"),
                    actions = {
                        FilledTonalIconButton(
                            onClick = { launcher.launch(arrayOf("audio/*")) },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.surfaceContainerHigh,
                                contentColor = scheme.onSurface,
                            ),
                            modifier = Modifier.size(42.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Import audio")
                        }
                        FilledTonalIconButton(
                            onClick = { showSearch = !showSearch },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (showSearch) scheme.primaryContainer else scheme.surfaceContainerHigh,
                                contentColor = if (showSearch) scheme.onPrimaryContainer else scheme.onSurface,
                            ),
                            modifier = Modifier.size(42.dp),
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search library")
                        }
                        FilledTonalIconButton(
                            onClick = { isCoverGrid = !isCoverGrid },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (isCoverGrid) scheme.primaryContainer else scheme.surfaceContainerHigh,
                                contentColor = if (isCoverGrid) scheme.onPrimaryContainer else scheme.onSurface,
                            ),
                            modifier = Modifier.size(42.dp),
                        ) {
                            Icon(
                                imageVector = if (isCoverGrid) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                contentDescription = if (isCoverGrid) "List view" else "Cover grid",
                            )
                        }
                        FilledTonalIconButton(
                            onClick = onNavigateToSettings,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = scheme.surfaceContainerHigh,
                                contentColor = scheme.onSurface,
                            ),
                            modifier = Modifier.size(42.dp),
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                        }
                    },
                ) {
                    if (importState is ImportState.Importing) {
                        val st = importState as ImportState.Importing
                        item(key = "mat-import-progress") {
                            Surface(
                                shape = RoundedCornerShape(MaterialTokens.radiusCard),
                                color = scheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Importing ${st.completed} / ${st.total} tracks...",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = scheme.onSecondaryContainer,
                                    )
                                    LinearProgressIndicator(
                                        progress = { (st.completed.toFloat() / st.total.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().clip(CircleShape),
                                    )
                                }
                            }
                        }
                    }

                    item(key = "mat-lib-search") {
                        AnimatedVisibility(visible = showSearch || localSearchQuery.isNotEmpty()) {
                            MaterialSearchBar(
                                query = localSearchQuery,
                                onQueryChange = { localSearchQuery = it },
                                placeholder = "Search tracks, albums, artists...",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }

                    item(key = "mat-lib-segments") {
                        MaterialSegmentedBar(
                            labels = MatLibraryTab.entries.map { it.label },
                            selectedIndex = selectedTab.ordinal,
                            onSelected = { idx ->
                                selectedTab = MatLibraryTab.entries[idx]
                                selectedGroupName = null
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }

                    if (selectedTab == MatLibraryTab.ALL_TRACKS) {
                        item(key = "mat-lib-actions") {
                            MaterialPlayShuffleSortBar(
                                onPlay = { if (sorted.isNotEmpty()) trackViewModel.playQueue(sorted, 0) },
                                onShuffle = { if (sorted.isNotEmpty()) trackViewModel.playQueue(sorted.shuffled(), 0) },
                                sortMode = sortMode,
                                onSortSelected = { mode ->
                                    sortMode = mode
                                    prefs.setSortMode("downloaded", mode)
                                },
                                playEnabled = sorted.isNotEmpty(),
                                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                            )
                        }
                        if (sorted.isEmpty()) {
                            item(key = "mat-lib-empty") {
                                MaterialEmptyState(
                                    icon = Icons.Rounded.LibraryMusic,
                                    title = if (q.isNotBlank()) "No matches found" else "No tracks yet",
                                    message = if (q.isNotBlank()) "Try another search query." else "Tap + above to import audio files from your device.",
                                    actionLabel = if (q.isBlank()) "Import Audio" else null,
                                    onAction = if (q.isBlank()) { { launcher.launch(arrayOf("audio/*")) } } else null,
                                )
                            }
                        } else if (isCoverGrid) {
                            // 3-column Library of Covers with SoftShape clover badge on active item
                            itemsIndexed(gridRows, key = { _, triple -> "mlgrid-${triple.firstOrNull()?.id ?: 0}" }, contentType = { _, _ -> "gridRow" }) { rIdx, triple ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    triple.forEachIndexed { cIdx, track ->
                                        val isCurrent = currentTrack?.id == track.id
                                        val flatIdx = rIdx * 3 + cIdx
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { trackViewModel.playQueue(sorted, flatIdx) },
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(106.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(scheme.surfaceContainerHigh),
                                            ) {
                                                com.example.ui.TrackCover(
                                                    coverUrl = track.coverUrl,
                                                    contentDescription = track.title,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                                if (isCurrent) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomEnd)
                                                            .padding(6.dp)
                                                            .size(28.dp)
                                                            .clip(SoftShapeOutline(SoftShape.CLOVER))
                                                            .background(scheme.primary),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                                                            contentDescription = null,
                                                            tint = scheme.onPrimary,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = track.title,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (isCurrent) scheme.primary else scheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = track.artist.ifBlank { "Unknown" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = scheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    repeat(3 - triple.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        } else {
                            itemsIndexed(sorted, key = { _, t -> "mlt-${t.id}" }, contentType = { _, _ -> "track" }) { idx, track ->
                                Column {
                                    MaterialTrackRow(
                                        track = track,
                                        index = idx,
                                        count = sorted.size,
                                        isPlaying = currentTrack?.id == track.id && isPlaying,
                                        isCurrentTrack = currentTrack?.id == track.id,
                                        onClick = { trackViewModel.playQueue(sorted, idx) },
                                        onLikeToggle = { trackViewModel.toggleFavorite(track) },
                                        onShowOptions = { menuTrack = track },
                                    )
                                    if (idx != sorted.lastIndex) Spacer(Modifier.height(MaterialTokens.connectedRowGap))
                                }
                            }
                        }
                    } else if (selectedTab == MatLibraryTab.GENRES) {
                        if (groups.isEmpty()) {
                            item(key = "mat-gen-empty") {
                                MaterialEmptyState(Icons.Rounded.LibraryMusic, "No genres yet", "Import music to browse by genre.")
                            }
                        } else {
                            itemsIndexed(genrePairs, key = { _, pair -> "gen-row-${pair.firstOrNull()?.name.orEmpty()}" }, contentType = { _, _ -> "genreRow" }) { _, pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    pair.forEach { g ->
                                        MaterialGenreCard(
                                            name = g.name,
                                            subtitle = g.subtitle,
                                            coverUrls = g.covers,
                                            onClick = { selectedGroupName = g.name },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        if (groups.isEmpty()) {
                            item(key = "mat-grp-empty") {
                                MaterialEmptyState(
                                    icon = if (selectedTab == MatLibraryTab.ALBUMS) Icons.Rounded.Album else Icons.Rounded.Person,
                                    title = "Nothing here yet",
                                    message = "Import audio files to explore ${selectedTab.label.lowercase(java.util.Locale.ROOT)}.",
                                )
                            }
                        } else {
                            itemsIndexed(groups, key = { _, g -> "mg-${selectedTab.name}-${g.name}" }, contentType = { _, _ -> "group" }) { idx, g ->
                                Column {
                                    MaterialListActionRow(
                                        title = g.name,
                                        subtitle = g.subtitle,
                                        index = idx,
                                        count = groups.size,
                                        leading = {
                                            Box(
                                                modifier = Modifier
                                                    .size(MaterialTokens.materialRowCoverSize)
                                                    .clip(if (selectedTab == MatLibraryTab.ARTISTS) CircleShape else RoundedCornerShape(MaterialTokens.rowCoverRadius)),
                                            ) {
                                                MaterialCollageArt(
                                                    covers = g.covers,
                                                    fallbackIcon = if (selectedTab == MatLibraryTab.ALBUMS) Icons.Rounded.Album else Icons.Rounded.Person,
                                                    iconSize = 24.dp,
                                                )
                                            }
                                        },
                                        onClick = { selectedGroupName = g.name },
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                    if (idx != groups.lastIndex) Spacer(Modifier.height(MaterialTokens.connectedRowGap))
                                }
                            }
                        }
                    }
                }

                // Alphabetical fast-scroller for long lists (tracks exact header items + grid row count)
                val headerCount = (if (importState is ImportState.Importing) 1 else 0) +
                    2 + // search + segments
                    (if (selectedTab == MatLibraryTab.ALL_TRACKS) 1 else 0)
                val scrollerCount = when {
                    selectedTab == MatLibraryTab.ALL_TRACKS && isCoverGrid -> gridRows.size
                    selectedTab == MatLibraryTab.ALL_TRACKS -> sorted.size
                    else -> groups.size
                }
                if (selectedTab != MatLibraryTab.GENRES && scrollerCount >= 22) {
                    MaterialFastScroller(
                        listState = listState,
                        itemCount = scrollerCount,
                        headerOffset = headerCount,
                        sectionLabelForIndex = { i ->
                            val raw = when {
                                selectedTab == MatLibraryTab.ALL_TRACKS && isCoverGrid -> gridRows.getOrNull(i)?.firstOrNull()?.title
                                selectedTab == MatLibraryTab.ALL_TRACKS -> sorted.getOrNull(i)?.title
                                else -> groups.getOrNull(i)?.name
                            }
                            raw?.firstOrNull()?.uppercaseChar()?.toString().orEmpty()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(top = 128.dp, bottom = bottomInset.calculateBottomPadding() + 92.dp),
                    )
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// 3. Material Playlists Screen
// ──────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialPlaylistsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPlaylist: (Long) -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues,
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    val prefs = remember(context) { PlaybackPreferences.getInstance(context) }
    var sortMode by remember { mutableStateOf(prefs.getSortMode("playlists")) }

    val sortedPlaylists = remember(playlists, sortMode) {
        val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
        when (sortMode) {
            SortMode.DATE_NEWEST -> playlists.sortedByDescending { it.id }
            SortMode.DATE_OLDEST -> playlists.sortedBy { it.id }
            SortMode.NAME_AZ -> playlists.sortedWith { p1, p2 -> collator.compare(p1.name.trim(), p2.name.trim()) }
            SortMode.NAME_ZA -> playlists.sortedWith { p1, p2 -> collator.compare(p2.name.trim(), p1.name.trim()) }
        }
    }

    var showCreate by remember { mutableStateOf(false) }
    var showCreateFromFiles by remember { mutableStateOf(false) }
    var filesPlaylistName by remember { mutableStateOf("") }
    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var editCandidate by remember { mutableStateOf<Playlist?>(null) }
    var deleteCandidate by remember { mutableStateOf<Playlist?>(null) }
    var menuCandidate by remember { mutableStateOf<Playlist?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris = uris
            showCreateFromFiles = true
        }
    }

    if (showCreate) {
        MaterialCreatePlaylistDialog(
            onDismissRequest = { showCreate = false },
            onCreatePlaylist = { name, art -> trackViewModel.createPlaylist(name, art) },
        )
    }
    if (showCreateFromFiles) {
        AlertDialog(
            onDismissRequest = {
                filesPlaylistName = ""
                selectedUris = emptyList()
                showCreateFromFiles = false
            },
            shape = RoundedCornerShape(MaterialTokens.radiusSheet),
            containerColor = scheme.surfaceContainerHigh,
            title = { Text("Create from Audio Files", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = filesPlaylistName,
                    onValueChange = { filesPlaylistName = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    shape = RoundedCornerShape(MaterialTokens.radiusSheet),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    enabled = filesPlaylistName.isNotBlank(),
                    onClick = {
                        trackViewModel.createPlaylistWithTracks(filesPlaylistName.trim(), selectedUris)
                        filesPlaylistName = ""
                        selectedUris = emptyList()
                        showCreateFromFiles = false
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        filesPlaylistName = ""
                        selectedUris = emptyList()
                        showCreateFromFiles = false
                    },
                ) { Text("Cancel") }
            },
        )
    }
    editCandidate?.let { pl ->
        MaterialEditPlaylistDialog(
            initialName = pl.name,
            initialArtwork = pl.customArtworkUri,
            onDismissRequest = { editCandidate = null },
            onSave = { name, art ->
                trackViewModel.renamePlaylist(pl.id, name)
                if (art != pl.customArtworkUri) trackViewModel.updatePlaylistArtwork(pl.id, art.orEmpty())
            },
        )
    }
    deleteCandidate?.let { pl ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            shape = RoundedCornerShape(MaterialTokens.radiusSheet),
            containerColor = scheme.surfaceContainerHigh,
            icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = scheme.error) },
            title = { Text("Delete Playlist?", fontWeight = FontWeight.Bold) },
            text = { Text("Delete \"${pl.name}\"? Your songs remain safely in your library.") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.error, contentColor = scheme.onError),
                    onClick = { trackViewModel.deletePlaylist(pl.id); deleteCandidate = null },
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") } },
        )
    }
    menuCandidate?.let { pl ->
        ModalBottomSheet(
            onDismissRequest = { menuCandidate = null },
            shape = RoundedCornerShape(topStart = MaterialTokens.radiusSheet, topEnd = MaterialTokens.radiusSheet),
            containerColor = scheme.surfaceContainerLow,
            dragHandle = { BottomSheetDefaults.DragHandle(color = scheme.outlineVariant) },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = pl.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                MaterialConnectedGroup {
                    MaterialListActionRow("Play", icon = Icons.Rounded.PlayArrow, showChevron = false, index = 0, count = 4, onSheet = true) {
                        menuCandidate = null
                        scope.launch {
                            val list = trackViewModel.getTracksForPlaylist(pl.id).first()
                            if (list.isNotEmpty()) trackViewModel.playQueue(list, 0)
                        }
                    }
                    MaterialListActionRow("Shuffle", icon = Icons.Rounded.Shuffle, showChevron = false, index = 1, count = 4, onSheet = true) {
                        menuCandidate = null
                        scope.launch {
                            val list = trackViewModel.getTracksForPlaylist(pl.id).first()
                            if (list.isNotEmpty()) trackViewModel.playQueue(list.shuffled(), 0)
                        }
                    }
                    MaterialListActionRow("Rename & Cover Art", icon = Icons.Rounded.Edit, showChevron = false, index = 2, count = 4, onSheet = true) {
                        menuCandidate = null
                        editCandidate = pl
                    }
                    MaterialListActionRow("Delete Playlist", icon = Icons.Rounded.DeleteOutline, showChevron = false, isDestructive = true, index = 3, count = 4, onSheet = true) {
                        menuCandidate = null
                        deleteCandidate = pl
                    }
                }
            }
        }
    }

    MaterialCollapsingScaffold(
        title = "Playlists",
        subtitle = "${playlists.size} ${if (playlists.size == 1) "playlist" else "playlists"}",
        bottomPadding = bottomInset.calculateBottomPadding(),
        actions = {
            FilledTonalIconButton(
                onClick = { showCreate = true },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                ),
                modifier = Modifier.size(42.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create playlist")
            }
        },
    ) {
        item(key = "pl-create-row") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = { showCreate = true }, shape = CircleShape, modifier = Modifier.weight(1f).height(46.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Playlist", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = { picker.launch(arrayOf("audio/*")) },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(46.dp),
                ) {
                    Icon(Icons.Rounded.FolderCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("From Files", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        item(key = "pl-sort-chips") {
            MaterialFilterChips(
                options = SortMode.entries,
                selected = sortMode,
                label = { materialSortLabel(it) },
                onSelect = {
                    sortMode = it
                    prefs.setSortMode("playlists", it)
                },
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
            )
        }

        if (sortedPlaylists.isEmpty()) {
            item(key = "pl-empty") {
                MaterialEmptyState(
                    icon = Icons.AutoMirrored.Rounded.QueueMusic,
                    title = "No playlists yet",
                    message = "Create your first playlist or import audio files directly into one.",
                    actionLabel = "Create Playlist",
                    onAction = { showCreate = true },
                )
            }
        } else {
            itemsIndexed(sortedPlaylists, key = { _, p -> "mpl-${p.id}" }, contentType = { _, _ -> "playlist" }) { idx, pl ->
                val plTracksFlow = remember(pl.id) { trackViewModel.getTracksForPlaylist(pl.id) }
                val plTracks by plTracksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                val covers = remember(pl.customArtworkUri, plTracks) {
                    resolveMaterialPlaylistCovers(pl.customArtworkUri, plTracks)
                }
                Column {
                    MaterialListActionRow(
                        title = pl.name,
                        subtitle = "${plTracks.size} ${if (plTracks.size == 1) "song" else "songs"}",
                        index = idx,
                        count = sortedPlaylists.size,
                        showChevron = false,
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(MaterialTokens.materialRowCoverSize)
                                    .clip(RoundedCornerShape(MaterialTokens.rowCoverRadius)),
                            ) {
                                MaterialCollageArt(covers = covers, iconSize = 24.dp)
                            }
                        },
                        trailing = {
                            IconButton(onClick = { menuCandidate = pl }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "Playlist options", tint = scheme.onSurfaceVariant)
                            }
                        },
                        onClick = { onNavigateToPlaylist(pl.id.toLong()) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    if (idx != sortedPlaylists.lastIndex) Spacer(Modifier.height(MaterialTokens.connectedRowGap))
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// 4. Material Playlist Detail Screen (CollectionHero + reorder + Add Songs)
// ──────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialPlaylistDetailScreen(
    playlistId: Long,
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues,
) {
    val scheme = MaterialTheme.colorScheme
    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    val allLibraryTracks by trackViewModel.tracks.collectAsStateWithLifecycle(initialValue = emptyList())
    val playlist = playlists.find { it.id == playlistId.toInt() }
    val tracksFlow = remember(playlistId) { trackViewModel.getTracksForPlaylist(playlistId.toInt()) }
    val tracks by tracksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()

    var editing by rememberSaveable(playlistId) { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAddSongsSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf<SortMode?>(null) }
    val canReorder = sortMode == null && searchQuery.isBlank()
    var reorderDirty by remember { mutableStateOf(false) }

    var localTracks by remember { mutableStateOf(emptyList<Track>()) }
    LaunchedEffect(tracks, sortMode, searchQuery) {
        val base = if (sortMode != null) tracks.sortedByMode(sortMode!!) else tracks
        val q = searchQuery.trim()
        localTracks = if (q.isBlank()) base else base.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)
        }
    }
    LaunchedEffect(canReorder) {
        if (!canReorder && editing) editing = false
    }

    var menuTrack by remember { mutableStateOf<Track?>(null) }
    var detailsTrack by remember { mutableStateOf<Track?>(null) }
    var addPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    menuTrack?.let { t ->
        MaterialSongActionSheet(
            track = t,
            trackViewModel = trackViewModel,
            onDismiss = { menuTrack = null },
            onDetails = { detailsTrack = it },
            onAddToPlaylist = { addPlaylistTrack = it },
            onDeleteTrack = { trackViewModel.removeTrackFromPlaylist(playlistId.toInt(), it.id) },
            deleteActionLabel = "Remove from Playlist",
        )
    }
    detailsTrack?.let { MaterialTrackDetailsDialog(track = it, onDismiss = { detailsTrack = null }) }
    addPlaylistTrack?.let { MaterialAddToPlaylistDialog(track = it, trackViewModel = trackViewModel, onDismissRequest = { addPlaylistTrack = null }) }

    if (showEditDialog && playlist != null) {
        MaterialEditPlaylistDialog(
            initialName = playlist.name,
            initialArtwork = playlist.customArtworkUri,
            onDismissRequest = { showEditDialog = false },
            onSave = { name, art ->
                trackViewModel.renamePlaylist(playlist.id, name)
                if (art != playlist.customArtworkUri) trackViewModel.updatePlaylistArtwork(playlist.id, art.orEmpty())
            },
        )
    }
    if (showDeleteDialog && playlist != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            shape = RoundedCornerShape(MaterialTokens.radiusSheet),
            containerColor = scheme.surfaceContainerHigh,
            icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = scheme.error) },
            title = { Text("Delete Playlist?", fontWeight = FontWeight.Bold) },
            text = { Text("Delete \"${playlist.name}\"? Your songs remain safely in your library.") },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.error, contentColor = scheme.onError),
                    onClick = {
                        trackViewModel.deletePlaylist(playlist.id)
                        showDeleteDialog = false
                        onNavigateBack()
                    },
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } },
        )
    }
    if (showAddSongsSheet && playlist != null) {
        var sheetQuery by remember { mutableStateOf("") }
        val existingIds = remember(tracks) { tracks.map { it.id }.toSet() }
        val candidates = remember(allLibraryTracks, sheetQuery) {
            val q = sheetQuery.trim()
            if (q.isBlank()) allLibraryTracks
            else allLibraryTracks.filter { it.title.contains(q, true) || it.artist.contains(q, true) }
        }
        ModalBottomSheet(
            onDismissRequest = { showAddSongsSheet = false },
            shape = RoundedCornerShape(topStart = MaterialTokens.radiusSheet, topEnd = MaterialTokens.radiusSheet),
            containerColor = scheme.surfaceContainerLow,
            dragHandle = { BottomSheetDefaults.DragHandle(color = scheme.outlineVariant) },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Add Songs", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                MaterialSearchBar(query = sheetQuery, onQueryChange = { sheetQuery = it }, placeholder = "Search library...")
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap),
                    contentPadding = PaddingValues(bottom = 28.dp),
                ) {
                    itemsIndexed(candidates, key = { _, t -> "add-${t.id}" }) { idx, track ->
                        val added = track.id in existingIds
                        MaterialConnectedRow(
                            index = idx,
                            count = candidates.size,
                            onSheet = true,
                            onClick = {
                                if (!added) trackViewModel.addTrackToPlaylist(playlist.id, track.id)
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
                                    Text(track.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(track.artist, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(
                                    imageVector = if (added) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                                    contentDescription = if (added) "Added" else "Add",
                                    tint = if (added) scheme.primary else scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val covers = remember(playlist?.customArtworkUri, tracks) {
        resolveMaterialPlaylistCovers(playlist?.customArtworkUri, tracks)
    }
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(
        listState = listState,
        onMove = { from, to ->
            if (!editing || !canReorder) return@rememberReorderableLazyListState
            val f = from.index - 4
            val t = to.index - 4
            if (f in localTracks.indices && t in localTracks.indices && f != t) {
                val moved = localTracks.toMutableList()
                val item = moved.removeAt(f)
                moved.add(t, item)
                localTracks = moved
                reorderDirty = true
            }
        },
        onDragEnd = { _, _ ->
            if (reorderDirty && canReorder) {
                reorderDirty = false
                playlist?.let { trackViewModel.reorderPlaylistTracks(it.id, localTracks.map { tr -> tr.id }) }
            }
        },
    )

    Box(Modifier.fillMaxSize()) {
        MaterialCollapsingScaffold(
            title = playlist?.name ?: "Playlist",
            subtitle = formatMaterialLibraryStats(tracks),
            onBack = onNavigateBack,
            listState = reorderState.listState,
            listModifier = if (editing) Modifier.reorderable(reorderState) else Modifier,
            bottomPadding = bottomInset.calculateBottomPadding(),
            actions = {
                FilledTonalIconButton(onClick = { showEditDialog = true }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Rename & cover", modifier = Modifier.size(18.dp))
                }
                FilledTonalIconButton(
                    onClick = { showDeleteDialog = true },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = scheme.errorContainer,
                        contentColor = scheme.onErrorContainer,
                    ),
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", modifier = Modifier.size(18.dp))
                }
            },
        ) {
            item(key = "pd-hero") {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .shadow(16.dp, RoundedCornerShape(MaterialTokens.radiusCard))
                            .clip(RoundedCornerShape(MaterialTokens.radiusCard)),
                    ) {
                        MaterialCollageArt(covers = covers, iconSize = 64.dp)
                    }
                }
            }
            item(key = "pd-actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)) {
                    MaterialPlayShuffleSortBar(
                        onPlay = { if (localTracks.isNotEmpty()) trackViewModel.playQueue(localTracks, 0) },
                        onShuffle = { if (localTracks.isNotEmpty()) trackViewModel.playQueue(localTracks.shuffled(), 0) },
                        sortMode = sortMode ?: SortMode.DATE_OLDEST,
                        onSortSelected = { sortMode = it },
                        playEnabled = localTracks.isNotEmpty(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { showAddSongsSheet = true },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Songs")
                        }
                        FilledTonalButton(
                            onClick = { editing = !editing },
                            enabled = canReorder,
                            shape = CircleShape,
                            colors = if (editing) ButtonDefaults.filledTonalButtonColors(
                                containerColor = scheme.primaryContainer,
                                contentColor = scheme.onPrimaryContainer,
                            ) else ButtonDefaults.filledTonalButtonColors(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(if (editing) Icons.Rounded.Check else Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (editing) "Done" else "Reorder")
                        }
                    }
                }
            }
            item(key = "pd-search") {
                MaterialSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search in playlist...",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            item(key = "pd-pad") { Spacer(Modifier.height(6.dp)) }

            if (localTracks.isEmpty()) {
                item(key = "pd-empty") {
                    MaterialEmptyState(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        title = "No songs in playlist",
                        message = "Tap Add Songs to populate this playlist from your library.",
                        actionLabel = "Add Songs",
                        onAction = { showAddSongsSheet = true },
                    )
                }
            } else {
                itemsIndexed(localTracks, key = { _, t -> "mpd-${t.id}" }, contentType = { _, _ -> "track" }) { idx, track ->
                    ReorderableItem(reorderState, key = "mpd-${track.id}") { isDragging ->
                        Column(
                            modifier = Modifier.graphicsLayer {
                                shadowElevation = if (isDragging) 10.dp.toPx() else 0f
                            },
                        ) {
                            MaterialTrackRow(
                                track = track,
                                index = idx,
                                count = localTracks.size,
                                isPlaying = currentTrack?.id == track.id && isPlaying,
                                isCurrentTrack = currentTrack?.id == track.id,
                                onClick = { if (!editing) trackViewModel.playQueue(localTracks, idx) },
                                onLikeToggle = { trackViewModel.toggleFavorite(track) },
                                onShowOptions = { menuTrack = track },
                                trailingContent = if (editing) {
                                    {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(onClick = {
                                                trackViewModel.removeTrackFromPlaylist(playlistId.toInt(), track.id)
                                            }) {
                                                Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Remove", tint = scheme.error)
                                            }
                                            Icon(
                                                Icons.Rounded.DragHandle,
                                                contentDescription = "Reorder",
                                                tint = scheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .padding(end = 8.dp)
                                                    .detectReorder(reorderState),
                                            )
                                        }
                                    }
                                } else null,
                            )
                            if (idx != localTracks.lastIndex) Spacer(Modifier.height(MaterialTokens.connectedRowGap))
                        }
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// 5. Material Liked Screen & 6. Material Recent Screen
// ──────────────────────────────────────────────────────────────────────────────

@Composable
fun MaterialLikedScreen(
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues,
) {
    val favoriteTracks by trackViewModel.favoriteTracks.collectAsStateWithLifecycle()
    MaterialCollectionListScreen(
        title = "Liked Songs",
        prefKey = "liked",
        testTag = "liked_screen",
        fallbackIcon = Icons.Rounded.Favorite,
        tracks = favoriteTracks,
        useLastPlayedDate = false,
        onNavigateBack = onNavigateBack,
        trackViewModel = trackViewModel,
        bottomInset = bottomInset,
    )
}

@Composable
fun MaterialRecentScreen(
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues,
) {
    val recentTracks by trackViewModel.recentTracks.collectAsStateWithLifecycle()
    MaterialCollectionListScreen(
        title = "Recently Played",
        prefKey = "recent",
        testTag = "recent_screen",
        fallbackIcon = Icons.Rounded.History,
        tracks = recentTracks,
        useLastPlayedDate = true,
        onNavigateBack = onNavigateBack,
        trackViewModel = trackViewModel,
        bottomInset = bottomInset,
    )
}

@Composable
private fun MaterialCollectionListScreen(
    title: String,
    prefKey: String,
    testTag: String,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    tracks: List<Track>,
    useLastPlayedDate: Boolean,
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues,
) {
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val prefs = remember(context) { PlaybackPreferences.getInstance(context) }
    var sortMode by remember { mutableStateOf(prefs.getSortMode(prefKey)) }
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(tracks, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) tracks
        else tracks.filter { it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true) }
    }
    val sorted = remember(filtered, sortMode, useLastPlayedDate) {
        if (useLastPlayedDate) filtered.sortedByMode(sortMode, dateSelector = { it.lastPlayedAt })
        else filtered.sortedByMode(sortMode)
    }
    val covers = remember(tracks) { tracks.mapNotNull { it.coverUrl.takeIf(String::isNotBlank) }.distinct().take(4) }

    var menuTrack by remember { mutableStateOf<Track?>(null) }
    var detailsTrack by remember { mutableStateOf<Track?>(null) }
    var addPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    menuTrack?.let { t ->
        MaterialSongActionSheet(
            track = t,
            trackViewModel = trackViewModel,
            onDismiss = { menuTrack = null },
            onDetails = { detailsTrack = it },
            onAddToPlaylist = { addPlaylistTrack = it },
        )
    }
    detailsTrack?.let { MaterialTrackDetailsDialog(track = it, onDismiss = { detailsTrack = null }) }
    addPlaylistTrack?.let { MaterialAddToPlaylistDialog(track = it, trackViewModel = trackViewModel, onDismissRequest = { addPlaylistTrack = null }) }

    MaterialCollapsingScaffold(
        title = title,
        subtitle = formatMaterialLibraryStats(tracks),
        onBack = onNavigateBack,
        bottomPadding = bottomInset.calculateBottomPadding(),
        modifier = Modifier.testTag(testTag),
    ) {
        item(key = "col-hero") {
            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(188.dp)
                        .shadow(14.dp, RoundedCornerShape(MaterialTokens.radiusCard))
                        .clip(RoundedCornerShape(MaterialTokens.radiusCard)),
                ) {
                    MaterialCollageArt(covers = covers, fallbackIcon = fallbackIcon, iconSize = 56.dp)
                }
            }
        }
        item(key = "col-actions") {
            MaterialPlayShuffleSortBar(
                onPlay = { if (sorted.isNotEmpty()) trackViewModel.playQueue(sorted, 0) },
                onShuffle = { if (sorted.isNotEmpty()) trackViewModel.playQueue(sorted.shuffled(), 0) },
                sortMode = sortMode,
                onSortSelected = { mode ->
                    sortMode = mode
                    prefs.setSortMode(prefKey, mode)
                },
                playEnabled = sorted.isNotEmpty(),
                modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
            )
        }
        item(key = "col-search") {
            MaterialSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search $title...",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
        item(key = "col-pad") { Spacer(Modifier.height(6.dp)) }

        if (sorted.isEmpty()) {
            item(key = "col-empty") {
                MaterialEmptyState(
                    icon = fallbackIcon,
                    title = if (searchQuery.isNotBlank()) "No matches" else "Nothing in $title yet",
                    message = if (searchQuery.isNotBlank()) "Try another search query." else "Songs you play or favorite will appear here automatically.",
                )
            }
        } else {
            itemsIndexed(sorted, key = { _, t -> "mc-$prefKey-${t.id}" }, contentType = { _, _ -> "track" }) { idx, track ->
                Column {
                    MaterialTrackRow(
                        track = track,
                        index = idx,
                        count = sorted.size,
                        isPlaying = currentTrack?.id == track.id && isPlaying,
                        isCurrentTrack = currentTrack?.id == track.id,
                        onClick = { trackViewModel.playQueue(sorted, idx) },
                        onLikeToggle = { trackViewModel.toggleFavorite(track) },
                        onShowOptions = { menuTrack = track },
                    )
                    if (idx != sorted.lastIndex) Spacer(Modifier.height(MaterialTokens.connectedRowGap))
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────────────────────
// 7. Material Onboarding Screen (M3 Expressive 4-page walkthrough)
// ──────────────────────────────────────────────────────────────────────────────

@Composable
fun MaterialOnboardingScreen(onNavigateNext: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val reduceMotion = LocalReduceMotion.current
    val animSpeed = LocalAnimationSpeed.current.coerceIn(0.5f, 2f)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val obMiniShiftPx = with(density) { 18.dp.toPx() }
    val pages = 4
    val pager = rememberPagerState { pages }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pages - 1

    Box(Modifier.fillMaxSize().background(scheme.surface)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(48.dp))
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    when (page) {
                        0 -> Surface(
                            shape = SoftShapeOutline(SoftShape.COOKIE12),
                            color = scheme.primary,
                            shadowElevation = 12.dp,
                            modifier = Modifier.size(136.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = "Geet emblem",
                                modifier = Modifier.fillMaxSize().padding(28.dp),
                                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(scheme.onPrimary),
                            )
                        }
                        1 -> {
                            val shiftState = if (reduceMotion) {
                                remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
                            } else {
                                rememberInfiniteTransition(label = "obMiniShift").animateFloat(
                                    initialValue = -obMiniShiftPx,
                                    targetValue = obMiniShiftPx,
                                    animationSpec = infiniteRepeatable(
                                        tween((1500f / animSpeed).toInt().coerceAtLeast(400), easing = FastOutSlowInEasing),
                                        RepeatMode.Reverse,
                                    ),
                                    label = "obMiniX",
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(MaterialTokens.floatingCardRadius),
                                color = scheme.surfaceContainerHigh,
                                shadowElevation = 8.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .graphicsLayer { translationX = shiftState.value },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = scheme.primaryContainer, modifier = Modifier.size(46.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = scheme.onPrimaryContainer)
                                        }
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text("Midnight Drive", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                        Text("Swipe left or right to skip", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                    }
                                    Surface(shape = CircleShape, color = scheme.primary, modifier = Modifier.size(40.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = scheme.onPrimary)
                                        }
                                    }
                                }
                            }
                        }
                        2 -> MaterialConnectedGroup(modifier = Modifier.fillMaxWidth()) {
                            val labels = listOf("Opening Track", "Next Up — Drag to Reorder", "Evening Encore")
                            labels.forEachIndexed { idx, lbl ->
                                MaterialConnectedRow(index = idx, count = labels.size) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.DragHandle, contentDescription = null, tint = scheme.onSurfaceVariant)
                                        Spacer(Modifier.width(12.dp))
                                        Text(lbl, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            val features = listOf(
                                Icons.Rounded.Headphones to "Lossless Offline Playback",
                                Icons.Rounded.FormatQuote to "Synced Karaoke Lyrics",
                                Icons.Rounded.GraphicEq to "5-Band Equalizer & Presets",
                                Icons.Rounded.Timer to "Sleep Timer & Audio Output",
                            )
                            features.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { (icon, label) ->
                                        Surface(
                                            shape = RoundedCornerShape(MaterialTokens.radiusCard),
                                            color = scheme.secondaryContainer,
                                            modifier = Modifier.weight(1f).heightIn(min = 96.dp),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Icon(icon, contentDescription = null, tint = scheme.onSecondaryContainer)
                                                Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = scheme.onSecondaryContainer)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val (title, body) = when (page) {
                    0 -> "Welcome to Geet" to "Your private, offline music player crafted with expressive Material 3 and smooth fluid motion."
                    1 -> "Slide the mini-player" to "Swipe left or right to switch songs instantly, or tap to expand into the full player."
                    2 -> "Shape your queue" to "Drag tracks into any order, lock your favorites in place, and swipe to tidy Up Next."
                    else -> "Everything offline" to "Lossless FLAC playback, synced lyrics, custom playlists, and rich equalizer presets."
                }
                Text(title, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center, color = scheme.onSurface)
                Spacer(Modifier.height(10.dp))
                Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = scheme.onSurfaceVariant)
                Spacer(Modifier.height(28.dp))

                // Expressive pill page indicators
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(pages) { i ->
                        val active = pager.currentPage == i
                        val w by animateDpAsState(if (active) 26.dp else 8.dp, if (reduceMotion) androidx.compose.animation.core.snap() else tween((200f / animSpeed).toInt().coerceAtLeast(60)), label = "obDotW")
                        val col by animateColorAsState(if (active) scheme.primary else scheme.outlineVariant, if (reduceMotion) androidx.compose.animation.core.snap() else tween((200f / animSpeed).toInt().coerceAtLeast(60)), label = "obDotC")
                        Box(Modifier.height(8.dp).width(w).clip(CircleShape).background(col))
                    }
                }
                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = {
                        if (last) onNavigateNext()
                        else scope.launch {
                            if (reduceMotion) pager.scrollToPage(pager.currentPage + 1)
                            else pager.animateScrollToPage(pager.currentPage + 1)
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) {
                    Text(if (last) "Get Started" else "Continue", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                if (!last) {
                    TextButton(onClick = onNavigateNext, modifier = Modifier.padding(top = 6.dp)) {
                        Text("Skip")
                    }
                } else {
                    Spacer(Modifier.height(48.dp))
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
