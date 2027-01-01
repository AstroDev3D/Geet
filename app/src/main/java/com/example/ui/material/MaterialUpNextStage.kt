package com.example.ui.material

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Track
import com.example.ui.RepeatMode
import com.example.ui.TrackCover
import com.example.ui.TrackViewModel
import com.example.ui.theme.MaterialTokens
import com.example.ui.theme.materialGroupColor
import com.example.ui.utils.LocalAnimationSpeed
import com.example.ui.utils.LocalReduceMotion
import kotlinx.coroutines.launch
import org.burnoutcrew.reorderable.ReorderableItem
import org.burnoutcrew.reorderable.detectReorder
import org.burnoutcrew.reorderable.rememberReorderableLazyListState
import org.burnoutcrew.reorderable.reorderable

/**
 * Pure Mornye `UpNextStage` / `UpNextPage` (`lib/widgets/up_next`):
 * - Receives live `foldFraction` (`0f` = player, `1f` = Up next folded).
 * - Top bar: chevron-down, `Played` pill showing overlapping mini circular covers of recently
 *   played songs (tap toggles played history view), 3-dots menu.
 * - Pinned folded Now Playing card (`~22dp` corners) with artwork, title, artist, linear seek bar,
 *   and Play/Pause button; swipe down unfolds smoothly back to the full player.
 * - Up next section header (`Up next`, `<N> songs`, connected Shuffle+Repeat pill pair).
 * - Emphasized larger next-track row (`current + 1`) with live ticking `"In M:SS"` countdown.
 * - Stepped-down upcoming rows with drag handles (`=`) and swipe-to-remove (with Undo snackbar) /
 *   swipe-to-play-next.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialUpNextOverlay(
    trackViewModel: TrackViewModel,
    currentTrack: Track,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    progress: Float,
    foldFraction: Float,
    onFoldBack: () -> Unit,
    onOpenMenu: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val snackbarHostState = remember { SnackbarHostState() }

    val queue by trackViewModel.queue.collectAsStateWithLifecycle()
    val recentTracks by trackViewModel.recentTracks.collectAsStateWithLifecycle()
    val isShuffle by trackViewModel.isShuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by trackViewModel.repeatMode.collectAsStateWithLifecycle()

    var showPlayed by remember { mutableStateOf(false) }

    val currentIdx = remember(queue, currentTrack.id) {
        queue.indexOfFirst { it.id == currentTrack.id }
    }
    val upcomingStartIdx = if (currentIdx >= 0) currentIdx + 1 else 0
    val upcomingTracks = remember(queue, upcomingStartIdx) {
        if (upcomingStartIdx in queue.indices) queue.subList(upcomingStartIdx, queue.size).toList()
        else emptyList()
    }
    val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)

    val playedPreview = remember(recentTracks, currentTrack.id) {
        recentTracks.filter { it.id != currentTrack.id }.take(3)
    }

    val animSpeed = LocalAnimationSpeed.current
    val reorderState = rememberReorderableLazyListState(
        onMove = { from, to ->
            val fromLocal = from.index.coerceIn(0, upcomingTracks.lastIndex.coerceAtLeast(0))
            val toLocal = to.index.coerceIn(0, upcomingTracks.lastIndex.coerceAtLeast(0))
            val realFrom = upcomingStartIdx + fromLocal
            val realTo = upcomingStartIdx + toLocal
            if (realFrom in queue.indices && realTo in queue.indices && realFrom != realTo) {
                trackViewModel.moveQueueItem(realFrom, realTo)
            }
        },
    )

    val surfaceAlpha = (foldFraction * 1.15f).coerceIn(0f, 1f)
    val slideOffsetY = (1f - foldFraction.coerceIn(0f, 1f)) * 110f

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = surfaceAlpha
            }
            .background(scheme.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = slideOffsetY },
        ) {
            // Top bar: chevron-down | Played pill w/ overlapping covers | 3-dots menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FilledTonalIconButton(
                    onClick = onFoldBack,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurface,
                    ),
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Back to player")
                }

                // Played pill showing overlapping circular mini covers
                val pillBg by animateColorAsState(
                    targetValue = if (showPlayed) scheme.primaryContainer else scheme.surfaceContainerHigh,
                    animationSpec = if (reduceMotion) snap() else tween((200f / animSpeed.coerceIn(0.5f, 2f)).toInt()),
                    label = "playedPillBg",
                )
                Surface(
                    onClick = { showPlayed = !showPlayed },
                    shape = CircleShape,
                    color = pillBg,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (playedPreview.isNotEmpty()) {
                            Box(modifier = Modifier.width((16 + (playedPreview.size - 1) * 10).dp).height(20.dp)) {
                                playedPreview.forEachIndexed { idx, t ->
                                    Box(
                                        modifier = Modifier
                                            .offset(x = (idx * 10).dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(scheme.surfaceContainerHighest),
                                    ) {
                                        TrackCover(
                                            coverUrl = t.coverUrl,
                                            contentDescription = t.title,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        )
                                    }
                                }
                            }
                        } else {
                            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp), tint = scheme.onSurface)
                        }
                        Text(
                            text = if (showPlayed) "Back to queue" else "Played",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = if (showPlayed) scheme.onPrimaryContainer else scheme.onSurface,
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = { onOpenMenu(currentTrack) },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurface,
                    ),
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                }
            }

            // Folded pinned Now Playing card (~22dp radius) — swipe down unfolds back to full player
            val latestOnFoldBack by rememberUpdatedState(onFoldBack)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = scheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .pointerInput(Unit) {
                        var dragSum = 0f
                        val triggerPx = 42.dp.toPx()
                        detectVerticalDragGestures(
                            onDragStart = { dragSum = 0f },
                            onDragEnd = {
                                if (dragSum >= triggerPx) latestOnFoldBack()
                                dragSum = 0f
                            },
                            onDragCancel = { dragSum = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dragSum = (dragSum + dragAmount).coerceAtLeast(0f)
                            },
                        )
                    }
                    .clickable(onClick = onFoldBack),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TrackCover(
                            coverUrl = currentTrack.coverUrl,
                            contentDescription = currentTrack.title,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentTrack.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentTrack.artist.ifBlank { "Unknown artist" },
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            onClick = { trackViewModel.togglePlayPause() },
                            shape = if (isPlaying) RoundedCornerShape(14.dp) else CircleShape,
                            color = scheme.primary,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        color = scheme.primary,
                        trackColor = scheme.surfaceContainerHighest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Section header: Up next + song count + connected Shuffle/Repeat pill pair
            val playedTracks = remember(recentTracks, currentTrack.id) {
                recentTracks.filter { it.id != currentTrack.id }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (showPlayed) "Played recently" else "Up next",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (showPlayed) {
                            "${playedTracks.size} ${if (playedTracks.size == 1) "song" else "songs"}"
                        } else {
                            "${upcomingTracks.size} ${if (upcomingTracks.size == 1) "song" else "songs"}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }

                if (!showPlayed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap)) {
                        Surface(
                            onClick = { trackViewModel.toggleShuffle() },
                            shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                            color = if (isShuffle) scheme.primary else scheme.surfaceContainerHigh,
                            modifier = Modifier.size(width = 48.dp, height = 40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = if (isShuffle) scheme.onPrimary else scheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Surface(
                            onClick = { trackViewModel.cycleRepeatMode() },
                            shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 20.dp, bottomEnd = 20.dp),
                            color = if (repeatMode != RepeatMode.OFF) scheme.primary else scheme.surfaceContainerHigh,
                            modifier = Modifier.size(width = 48.dp, height = 40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                    contentDescription = "Repeat",
                                    tint = if (repeatMode != RepeatMode.OFF) scheme.onPrimary else scheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            if (showPlayed) {
                val played = playedTracks
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap),
                ) {
                    if (played.isEmpty()) {
                        item(key = "played-empty", contentType = "empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("No recently played tracks yet", color = scheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = played,
                            key = { _, t -> "played_${t.id}" },
                            contentType = { _, _ -> "played-row" },
                        ) { idx, track ->
                            MaterialConnectedRow(
                                index = idx,
                                count = played.size,
                                onClick = { trackViewModel.playTrack(track) },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    TrackCover(
                                        coverUrl = track.coverUrl,
                                        contentDescription = track.title,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(track.title, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(track.artist, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(formatMaterialMs(track.durationMs), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            } else {
                // Assign stable per-occurrence keys so duplicate IDs stay unique without baking list index.
                val keyedUpcoming = remember(upcomingTracks) {
                    val seen = HashMap<Int, Int>(upcomingTracks.size)
                    upcomingTracks.map { t ->
                        val occ = seen.getOrDefault(t.id, 0)
                        seen[t.id] = occ + 1
                        "upnext_${t.id}_occ$occ" to t
                    }
                }
                LazyColumn(
                    state = reorderState.listState,
                    modifier = Modifier
                        .weight(1f)
                        .reorderable(reorderState),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(MaterialTokens.connectedRowGap),
                ) {
                    if (keyedUpcoming.isEmpty()) {
                        item(key = "upnext-empty", contentType = "empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 56.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Queue is clear", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                                    Spacer(Modifier.height(4.dp))
                                    Text("Add songs from your library using Play Next.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = keyedUpcoming,
                            key = { _, pair -> pair.first },
                            contentType = { _, _ -> "upnext-row" },
                        ) { idx, (itemKey, track) ->
                            val isNextUp = idx == 0
                            val realQueueIdx = upcomingStartIdx + idx
                            val latestRealQueueIdx by rememberUpdatedState(realQueueIdx)
                            val latestTrack by rememberUpdatedState(track)
                            val latestIsNextUp by rememberUpdatedState(isNextUp)
                            val latestUpcomingStartIdx by rememberUpdatedState(upcomingStartIdx)
                            ReorderableItem(reorderState, key = itemKey) { isDragging ->
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { value ->
                                        val qIdx = latestRealQueueIdx
                                        val t = latestTrack
                                        when (value) {
                                            SwipeToDismissBoxValue.EndToStart -> {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                trackViewModel.removeFromQueueAt(qIdx)
                                                scope.launch {
                                                    val res = snackbarHostState.showSnackbar(
                                                        message = "Removed ${t.title}",
                                                        actionLabel = "Undo",
                                                        duration = SnackbarDuration.Short,
                                                    )
                                                    if (res == SnackbarResult.ActionPerformed) {
                                                        trackViewModel.insertQueueItem(qIdx, t)
                                                    }
                                                }
                                                true
                                            }
                                            SwipeToDismissBoxValue.StartToEnd -> {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (!latestIsNextUp) {
                                                    trackViewModel.moveQueueItem(qIdx, latestUpcomingStartIdx)
                                                }
                                                false
                                            }
                                            SwipeToDismissBoxValue.Settled -> false
                                        }
                                    },
                                )

                                SwipeToDismissBox(
                                    state = dismissState,
                                    backgroundContent = {
                                        val isRemove = dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart
                                        val bg = if (isRemove) scheme.errorContainer else scheme.primaryContainer
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(if (isNextUp) 20.dp else 14.dp))
                                                .background(bg)
                                                .padding(horizontal = 20.dp),
                                            contentAlignment = if (isRemove) Alignment.CenterEnd else Alignment.CenterStart,
                                        ) {
                                            Icon(
                                                imageVector = if (isRemove) Icons.Rounded.DeleteOutline else Icons.AutoMirrored.Rounded.PlaylistPlay,
                                                contentDescription = null,
                                                tint = if (isRemove) scheme.onErrorContainer else scheme.onPrimaryContainer,
                                            )
                                        }
                                    },
                                ) {
                                    val elevationScale by animateFloatAsState(
                                        targetValue = if (isDragging && !reduceMotion) 1.02f else 1f,
                                        animationSpec = spring(stiffness = 400f),
                                        label = "upNextDragScale",
                                    )
                                    val rowColor = if (isNextUp) scheme.secondaryContainer else materialGroupColor(scheme)
                                    MaterialConnectedRow(
                                        index = idx,
                                        count = upcomingTracks.size,
                                        backgroundColor = rowColor,
                                        onClick = { trackViewModel.playTrack(track) },
                                        modifier = Modifier.graphicsLayer {
                                            scaleX = elevationScale
                                            scaleY = elevationScale
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = if (isNextUp) 13.dp else 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            TrackCover(
                                                coverUrl = track.coverUrl,
                                                contentDescription = track.title,
                                                modifier = Modifier
                                                    .size(if (isNextUp) 58.dp else 46.dp)
                                                    .clip(RoundedCornerShape(if (isNextUp) 14.dp else 10.dp)),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                if (isNextUp) {
                                                    Text(
                                                        text = "In ${formatMaterialMs(remainingMs)}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = scheme.primary,
                                                    )
                                                }
                                                Text(
                                                    text = track.title,
                                                    style = if (isNextUp) {
                                                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                                    } else {
                                                        MaterialTheme.typography.bodyLarge
                                                    },
                                                    color = if (isNextUp) scheme.onSecondaryContainer else scheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = track.artist.ifBlank { "Unknown artist" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isNextUp) scheme.onSecondaryContainer.copy(alpha = 0.78f) else scheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Rounded.DragHandle,
                                                contentDescription = "Reorder",
                                                tint = (if (isNextUp) scheme.onSecondaryContainer else scheme.onSurfaceVariant).copy(alpha = 0.65f),
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .detectReorder(reorderState),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        )
    }
}
