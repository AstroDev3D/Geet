package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PlaybackPreferences
import com.example.data.Track
import com.example.ui.components.PearEmptyState
import com.example.ui.components.PearFilterChips
import com.example.ui.components.PearGutter
import com.example.ui.components.PearListCover
import com.example.ui.components.PearPlayShuffleButtons
import com.example.ui.components.PearScreenScaffold
import com.example.ui.components.PearSearchField
import com.example.ui.components.SongActionMenu
import com.example.ui.components.TrackDetailsDialog
import com.example.ui.components.TrackItem
import com.example.ui.theme.AppTheme

@Composable
fun RecentScreen(
    onNavigateBack: () -> Unit,
    trackViewModel: TrackViewModel,
    bottomInset: PaddingValues,
) {
    if (com.example.ui.theme.isMaterialAppearance) {
        com.example.ui.material.MaterialRecentScreen(
            onNavigateBack = onNavigateBack,
            trackViewModel = trackViewModel,
            bottomInset = bottomInset,
        )
        return
    }
    val recentTracks by trackViewModel.recentTracks.collectAsStateWithLifecycle()
    val currentTrack by trackViewModel.currentTrack.collectAsStateWithLifecycle()
    val isPlaying by trackViewModel.isPlaying.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val prefs = remember { PlaybackPreferences(context) }
    var sortMode by remember { mutableStateOf(prefs.getSortMode("recent")) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredTracks = remember(recentTracks, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) recentTracks
        else recentTracks.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.artist.contains(q, ignoreCase = true) ||
                it.album.contains(q, ignoreCase = true)
        }
    }
    val sortedTracks = remember(filteredTracks, sortMode) {
        filteredTracks.sortedByMode(sortMode, dateSelector = { it.lastPlayedAt })
    }

    var showTrackMenu by remember { mutableStateOf<Pair<Track, androidx.compose.ui.geometry.Offset?>?>(null) }
    var showTrackDetails by remember { mutableStateOf<Track?>(null) }
    var showAddToPlaylistTrack by remember { mutableStateOf<Track?>(null) }

    showTrackMenu?.let { (track, anchor) ->
        SongActionMenu(
            track = track,
            trackViewModel = trackViewModel,
            onDismiss = { showTrackMenu = null },
            onDetails = { showTrackDetails = it },
            onAddToPlaylist = { showAddToPlaylistTrack = it },
            anchor = anchor,
        )
    }
    showTrackDetails?.let { track ->
        TrackDetailsDialog(track = track, onDismiss = { showTrackDetails = null })
    }
    showAddToPlaylistTrack?.let { track ->
        AddToPlaylistDialog(track = track, trackViewModel = trackViewModel, onDismissRequest = { showAddToPlaylistTrack = null })
    }

    val covers = remember(recentTracks) {
        recentTracks.mapNotNull { it.coverUrl.takeIf { url -> url.isNotBlank() } }.distinct().take(4)
    }

    PearScreenScaffold(
        title = "Recently Played",
        modifier = Modifier.testTag("recent_screen"),
        bottomPadding = bottomInset.calculateBottomPadding(),
        onBack = onNavigateBack,
        backdropUrl = covers.firstOrNull(),
        backdropGlow = true,
    ) {
        item(key = "cover") {
            PearListCover(
                covers = covers,
                icon = Icons.Rounded.History,
                gradient = listOf(Color(0xFF4FACFE), Color(0xFF2B5BD7)),
                subtitle = "Your listening history",
            )
        }

        if (recentTracks.isEmpty()) {
            item(key = "empty") {
                PearEmptyState(
                    icon = Icons.Rounded.History,
                    title = "Nothing played yet",
                    message = "Songs you play will show up here.",
                )
            }
            return@PearScreenScaffold
        }

        item(key = "actions") {
            PearPlayShuffleButtons(
                onPlay = { if (sortedTracks.isNotEmpty()) trackViewModel.playQueue(sortedTracks, 0) },
                onShuffle = {
                    if (sortedTracks.isNotEmpty()) {
                        trackViewModel.playQueue(sortedTracks.shuffled(), 0)
                    }
                },
            )
            Spacer(Modifier.height(14.dp))
        }

        if (recentTracks.size > 4) {
            item(key = "find") {
                PearSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Find in Recently Played",
                    modifier = Modifier.padding(horizontal = PearGutter, vertical = 6.dp),
                )
            }
        }

        if (recentTracks.size > 1) {
            item(key = "sort") {
                PearFilterChips(
                    options = SortMode.entries,
                    selected = sortMode,
                    label = {
                        when (it) {
                            SortMode.DATE_NEWEST -> "Recent"
                            SortMode.DATE_OLDEST -> "Oldest"
                            SortMode.NAME_AZ -> "A–Z"
                            SortMode.NAME_ZA -> "Z–A"
                        }
                    },
                    onSelect = {
                        sortMode = it
                        prefs.setSortMode("recent", it)
                    },
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
            }
        }

        if (sortedTracks.isEmpty()) {
            item(key = "no-match") {
                PearEmptyState(
                    icon = Icons.Rounded.Search,
                    title = "No matches",
                    message = "Try another search.",
                )
            }
        } else {
            itemsIndexed(sortedTracks, key = { _, t -> "recent-${t.id}" }) { i, track ->
                Box(Modifier.animateItem()) {
                    TrackItem(
                        track = track,
                        isPlaying = currentTrack?.id == track.id && isPlaying,
                        isCurrentTrack = currentTrack?.id == track.id,
                        onClick = { trackViewModel.playQueue(sortedTracks, i) },
                        onLikeToggle = { trackViewModel.toggleFavorite(track) },
                        onShowOptions = { showTrackMenu = track to null },
                        onShowOptionsAt = { offset -> showTrackMenu = track to offset },
                        showDivider = i != sortedTracks.lastIndex,
                    )
                }
            }
            item(key = "count") {
                Text(
                    "${recentTracks.size} ${if (recentTracks.size == 1) "song" else "songs"}",
                    style = AppTheme.type.footnote,
                    color = AppTheme.colors.secondaryLabel,
                    modifier = Modifier.padding(horizontal = PearGutter, vertical = 18.dp),
                )
            }
        }
    }
}
