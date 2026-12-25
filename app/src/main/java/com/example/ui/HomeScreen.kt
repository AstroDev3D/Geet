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

    val hasCoverPhoto = !coverPhotoPath.isNullOrEmpty() &&
        runCatching { File(coverPhotoPath!!).exists() }.getOrDefault(false)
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

        item(key = "filters") {
            PearFilterChips(
                options = HomeFilter.entries,
                selected = filter,
                label = { it.label },
                onSelect = { filter = it },
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }

        if (hasCoverPhoto && filter == HomeFilter.ALL) {
            item(key = "custom-hero") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PearGutter, vertical = 8.dp)
                        .pearAppear(0)
                        .shadow(20.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(alpha = 0.30f))
                        .clip(RoundedCornerShape(18.dp))
                        .aspectRatio(16f / 9f)
                        .bounceClick(pressedScale = 0.98f) {
                            val target = currentTrack ?: tracks.firstOrNull()
                            if (target != null) trackViewModel.playQueue(tracks.ifEmpty { listOf(target) }, tracks.indexOf(target).coerceAtLeast(0))
                        },
                ) {
                    AsyncImage(
                        model = File(coverPhotoPath!!),
                        contentDescription = "Home Cover Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))),
                    )
                    Row(
                        Modifier.align(Alignment.BottomStart).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_app_logo),
                            contentDescription = "Geet",
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                currentTrack?.title ?: "Geet",
                                style = AppTheme.type.headline,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                currentTrack?.artist ?: "Tap to start listening",
                                style = AppTheme.type.footnote,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                        }
                        Box(
                            Modifier.size(38.dp).clip(CircleShape).background(c.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }

        // Top Picks / Made For You tall frosted cards (Pear Music TopPicksShelf)
        if (filter == HomeFilter.ALL || filter == HomeFilter.PLAYLISTS) {
            item(key = "top-picks") {
                Column(Modifier.pearAppear(1)) {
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
                            playlists.forEachIndexed { idx, pl ->
                                val art = pl.customArtworkUri?.takeIf { it.isNotBlank() }
                                    ?: tracks.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl
                                add(
                                    Triple("PLAYLIST", pl.name, art)
                                        to (PEAR_PLAYLIST_GRADIENTS[(idx + 2) % PEAR_PLAYLIST_GRADIENTS.size] to onNavigateToPlaylists)
                                )
                            }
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
