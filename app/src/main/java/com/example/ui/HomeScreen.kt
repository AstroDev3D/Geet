package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Track
import com.example.ui.components.PearCollageArt
import com.example.ui.components.PearEmptyState
import com.example.ui.components.PearFilterChips
import com.example.ui.components.PearGutter
import com.example.ui.components.PearHeroTrackCard
import com.example.ui.components.PearQuickPicksShelf
import com.example.ui.components.PearScreenScaffold
import com.example.ui.components.PearSectionHeader
import com.example.ui.components.PearTopPickCard
import com.example.ui.components.PearTrackShelf
import com.example.ui.components.SongActionMenu
import com.example.ui.components.TrackDetailsDialog
import com.example.ui.components.bounceClick
import com.example.ui.components.pearAppear
import com.example.ui.components.pearPhoneWidth
import com.example.ui.theme.AppTheme
import com.example.ui.theme.ThemeViewModel
import java.io.File

private enum class HomeFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    RECENT("Recent"),
    PLAYLISTS("Playlists"),
}

private val PEAR_PLAYLIST_GRADIENTS = listOf(
    listOf(Color(0xFFFF5E62), Color(0xFFD7263D)),
    listOf(Color(0xFF4FACFE), Color(0xFF2B5BD7)),
    listOf(Color(0xFFFF6CAB), Color(0xFFB33AA8)),
    listOf(Color(0xFF43E97B), Color(0xFF1E9E63)),
    listOf(Color(0xFFB27CFF), Color(0xFF5B3CC4)),
    listOf(Color(0xFFFFB347), Color(0xFFE5532D)),
)

@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToDownloaded: () -> Unit,
    onNavigateToPlaylists: () -> Unit,
    onNavigateToLiked: () -> Unit,
    onNavigateToRecent: () -> Unit,
    onNavigateToPlaylist: (Long) -> Unit = { onNavigateToPlaylists() },
    trackViewModel: TrackViewModel,
    themeViewModel: ThemeViewModel? = null,
    bottomInset: PaddingValues = PaddingValues(0.dp),
) {
    val c = AppTheme.colors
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
    val coverBannerHeight by (themeViewModel?.coverBannerHeight?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(com.example.ui.theme.CoverBannerHeight.BALANCED) })

    var filter by rememberSaveable { mutableStateOf(HomeFilter.ALL) }
    var menuTrack by remember { mutableStateOf<Track?>(null) }
    var detailsTrack by remember { mutableStateOf<Track?>(null) }
    var addPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    menuTrack?.let { t ->
        SongActionMenu(
            track = t,
            trackViewModel = trackViewModel,
            onDismiss = { menuTrack = null },
            onDetails = { detailsTrack = it },
            onAddToPlaylist = { addPlaylistTrack = it },
        )
    }
    detailsTrack?.let { t ->
        TrackDetailsDialog(track = t, onDismiss = { detailsTrack = null })
    }
    addPlaylistTrack?.let { t ->
        AddToPlaylistDialog(track = t, trackViewModel = trackViewModel, onDismissRequest = { addPlaylistTrack = null })
    }

    val playFromList: (List<Track>, Int) -> Unit = { list, idx ->
        if (list.isNotEmpty() && idx in list.indices) {
            trackViewModel.playQueue(list, idx)
        }
    }

    val coverPhotoFile = remember(coverPhotoPath) {
        coverPhotoPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    }
    val showCoverBanner = coverBannerEnabled && coverPhotoFile != null
    val backdropCover = currentTrack?.coverUrl?.takeIf { it.isNotBlank() }
        ?: tracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl

    val greeting = rememberCurrentGreeting()

    PearScreenScaffold(
        title = "Home",
        bottomPadding = bottomInset.calculateBottomPadding(),
        backdropUrl = backdropCover,
        backdropGlow = true,
        trailing = {
            Box(
                Modifier
                    .size(36.dp)
                    .bounceClick(pressedScale = 0.88f, onClick = onNavigateToSettings)
                    .clip(CircleShape)
                    .background(if (c.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f))
                    .border(0.6.dp, Color.White.copy(alpha = if (c.isDark) 0.20f else 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = c.label, modifier = Modifier.size(20.dp))
            }
        },
    ) {
        item(key = "greeting") {
            Text(
                text = greeting,
                style = AppTheme.type.subhead.copy(fontWeight = FontWeight.Medium),
                color = c.secondaryLabel,
                modifier = Modifier.padding(horizontal = PearGutter).padding(bottom = 10.dp),
            )
        }

        // Clean edge-blurred custom Home cover photo with ZERO overlay buttons
        if (showCoverBanner && coverPhotoFile != null && filter == HomeFilter.ALL) {
            item(key = "custom-hero") {
                EdgeBlurredCoverBanner(
                    photoFile = coverPhotoFile,
                    edgeFade = coverEdgeFade,
                    edgeBlur = coverEdgeBlur,
                    opacity = coverBannerOpacity,
                    height = coverBannerHeight.heightDp.dp,
                    backgroundColor = c.background,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }

        // Quick Access 4-button row — identical smooth spring bounce & navigation transitions on ALL 4
        if (filter == HomeFilter.ALL) {
            item(key = "quick-access-row") {
                Column(Modifier.padding(top = 6.dp, bottom = 6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PearGutter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        QuickAccessPill(
                            icon = Icons.Rounded.Favorite,
                            label = "Liked",
                            tint = Color(0xFFFF375F),
                            onClick = onNavigateToLiked,
                        )
                        QuickAccessPill(
                            icon = Icons.Rounded.History,
                            label = "Recent",
                            tint = Color(0xFF3A8BFF),
                            onClick = onNavigateToRecent,
                        )
                        QuickAccessPill(
                            icon = Icons.Rounded.LibraryMusic,
                            label = "Library",
                            tint = Color(0xFF34C759),
                            onClick = onNavigateToDownloaded,
                        )
                        QuickAccessPill(
                            icon = Icons.Rounded.AutoAwesome,
                            label = "Playlists",
                            tint = Color(0xFF9D7BFF),
                            onClick = onNavigateToPlaylists,
                        )
                    }
                }
            }
        }

        item(key = "filters") {
            PearFilterChips(
                options = HomeFilter.entries,
                selected = filter,
                label = { it.label },
                onSelect = { filter = it },
                modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
            )
        }

        // Your Playlists carousel with real cover photos & 2×2 collages (matches Playlists tab!)
        if (playlists.isNotEmpty() && (filter == HomeFilter.ALL || filter == HomeFilter.PLAYLISTS)) {
            item(key = "your-playlists") {
                Column {
                    PearSectionHeader("Your Playlists", onClick = onNavigateToPlaylists)
                    val plState = rememberLazyListState()
                    LazyRow(
                        state = plState,
                        contentPadding = PaddingValues(horizontal = PearGutter),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        flingBehavior = rememberSnapFlingBehavior(plState, SnapPosition.Start),
                    ) {
                        items(playlists.size, key = { "home-pl-${playlists[it].id}" }) { idx ->
                            val pl = playlists[idx]
                            val plTracksFlow = remember(pl.id) { trackViewModel.getTracksForPlaylist(pl.id) }
                            val plTracks by plTracksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                            val covers = remember(pl.customArtworkUri, plTracks) {
                                val custom = pl.customArtworkUri?.takeIf { it.isNotBlank() }
                                if (custom != null) listOf(custom)
                                else plTracks.mapNotNull { it.coverUrl.takeIf(String::isNotBlank) }.distinct().take(4)
                            }
                            HomePlaylistCard(
                                name = pl.name,
                                songCount = plTracks.size,
                                covers = covers,
                                fallbackGradient = PEAR_PLAYLIST_GRADIENTS[idx % PEAR_PLAYLIST_GRADIENTS.size],
                                onClick = { onNavigateToPlaylist(pl.id.toLong()) },
                            )
                        }
                    }
                }
            }
        }

        // Top Picks / Made For You tall frosted cards (Pear Music TopPicksShelf)
        if (filter == HomeFilter.ALL || filter == HomeFilter.PLAYLISTS) {
            item(key = "top-picks") {
                Column {
                    PearSectionHeader("Top Picks for You", onClick = onNavigateToPlaylists)
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val cardWidth = (pearPhoneWidth(maxWidth) - PearGutter * 2 - 12.dp) / 1.45f
                        val state = rememberLazyListState()
                        val picks = buildList {
                            add(
                                Triple("COLLECTION", "Liked Songs", favoriteTracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl)
                                    to (PEAR_PLAYLIST_GRADIENTS[0] to onNavigateToLiked)
                            )
                            add(
                                Triple("HISTORY", "Recently Played", recentTracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl)
                                    to (PEAR_PLAYLIST_GRADIENTS[1] to onNavigateToRecent)
                            )
                        }
                        LazyRow(
                            state = state,
                            contentPadding = PaddingValues(horizontal = PearGutter),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Start),
                        ) {
                            items(picks.size) { i ->
                                val (meta, style) = picks[i]
                                PearTopPickCard(
                                    label = meta.first,
                                    title = meta.second,
                                    coverUrl = meta.third,
                                    fallbackGradient = style.first,
                                    modifier = Modifier.width(cardWidth),
                                    onClick = style.second,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Featured Hero Tracks shelf
        val heroSource = when (filter) {
            HomeFilter.PINNED -> pinnedTracks
            HomeFilter.RECENT -> recentTracks
            else -> favoriteTracks.ifEmpty { tracks }
        }
        if (heroSource.isNotEmpty() && filter != HomeFilter.PLAYLISTS) {
            item(key = "hero-shelf") {
                Column(Modifier.pearAppear(2)) {
                    PearSectionHeader(
                        when (filter) {
                            HomeFilter.PINNED -> "Pinned Tracks"
                            HomeFilter.RECENT -> "Jump Back In"
                            else -> "Listen Now"
                        }
                    )
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val cardWidth = pearPhoneWidth(maxWidth) - PearGutter * 2 - 44.dp
                        val state = rememberLazyListState()
                        LazyRow(
                            state = state,
                            contentPadding = PaddingValues(horizontal = PearGutter),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Start),
                        ) {
                            val list = heroSource.take(8)
                            items(list.size, key = { "hero-${list[it].id}" }) { i ->
                                val track = list[i]
                                PearHeroTrackCard(
                                    track = track,
                                    isCurrent = track.id == currentTrack?.id,
                                    isPlaying = isPlaying,
                                    modifier = Modifier.width(cardWidth),
                                    onClick = { playFromList(list, i) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Picks 4-row horizontal grid
        if (tracks.isNotEmpty() && (filter == HomeFilter.ALL || filter == HomeFilter.PINNED)) {
            val quickList = if (filter == HomeFilter.PINNED) pinnedTracks else tracks.take(16)
            if (quickList.isNotEmpty()) {
                item(key = "quick-picks") {
                    Box(Modifier.pearAppear(3)) {
                        PearQuickPicksShelf(
                            title = if (filter == HomeFilter.PINNED) "Pinned Quick Picks" else "Quick Picks",
                            tracks = quickList,
                            currentTrackId = currentTrack?.id,
                            onHeaderClick = onNavigateToDownloaded,
                            onPlay = playFromList,
                            onMore = { menuTrack = it },
                        )
                    }
                }
            }
        }

        // Recently Played shelf
        if (recentTracks.isNotEmpty() && (filter == HomeFilter.ALL || filter == HomeFilter.RECENT)) {
            item(key = "recent-shelf") {
                Box(Modifier.pearAppear(4)) {
                    PearTrackShelf(
                        title = "Recently Played",
                        tracks = recentTracks.take(15),
                        currentTrackId = currentTrack?.id,
                        isPlaying = isPlaying,
                        onHeaderClick = onNavigateToRecent,
                        onPlay = playFromList,
                        onLongClick = { menuTrack = it },
                    )
                }
            }
        }

        // Favorites shelf
        if (favoriteTracks.isNotEmpty() && filter == HomeFilter.ALL) {
            item(key = "favorites-shelf") {
                Box(Modifier.pearAppear(5)) {
                    PearTrackShelf(
                        title = "Your Favorites",
                        tracks = favoriteTracks.take(15),
                        currentTrackId = currentTrack?.id,
                        isPlaying = isPlaying,
                        onHeaderClick = onNavigateToLiked,
                        onPlay = playFromList,
                        onLongClick = { menuTrack = it },
                    )
                }
            }
        }

        if (tracks.isEmpty()) {
            item(key = "empty") {
                PearEmptyState(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "Your library is empty",
                    message = "Import local audio files from Library to start playing lossless music.",
                    action = "Open Library" to onNavigateToDownloaded,
                )
            }
        } else {
            item(key = "spacer") { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickAccessPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val c = AppTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(74.dp)
            .bounceClick(pressedScale = 0.90f, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f))
                .border(
                    width = 0.6.dp,
                    color = Color.White.copy(alpha = if (c.isDark) 0.14f else 0.45f),
                    shape = RoundedCornerShape(18.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = AppTheme.type.footnote.copy(fontWeight = FontWeight.Medium),
            color = c.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomePlaylistCard(
    name: String,
    songCount: Int,
    covers: List<String>,
    fallbackGradient: List<Color>,
    onClick: () -> Unit,
) {
    val c = AppTheme.colors
    Column(
        modifier = Modifier
            .width(142.dp)
            .bounceClick(pressedScale = 0.95f, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(142.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.linearGradient(fallbackGradient))
                .border(
                    width = 0.6.dp,
                    color = Color.White.copy(alpha = if (c.isDark) 0.18f else 0.40f),
                    shape = RoundedCornerShape(18.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            PearCollageArt(
                covers = covers,
                icon = Icons.Rounded.LibraryMusic,
                iconSize = 44.dp,
            )
            if (covers.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)))),
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = name,
            style = AppTheme.type.subhead.copy(fontWeight = FontWeight.SemiBold),
            color = c.label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "$songCount ${if (songCount == 1) "song" else "songs"}",
            style = AppTheme.type.footnote,
            color = c.secondaryLabel,
            maxLines = 1,
        )
    }
}
