import re
with open("app/src/main/java/com/example/ui/PlayerViews.kt", "r") as f:
    text = f.read()

target = """fun QueueView(queueListState: LazyListState, trackViewModel: TrackViewModel, currentTrack: Track?) {"""
end_idx = text.find("data class LyricWord", text.find(target))

replacement = """import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.gestures.detectVerticalDragGestures

@Composable
fun QueueView(queueListState: LazyListState, trackViewModel: TrackViewModel, currentTrack: Track?) {
    val queue by trackViewModel.queue.collectAsStateWithLifecycle()
    val lockedKeys by trackViewModel.lockedQueueItems.collectAsStateWithLifecycle()
    
    var showTrackMenuIndex by remember { mutableStateOf<Int?>(null) }
    var showTrackDetails by remember { mutableStateOf<Track?>(null) }
    var showAddToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    
    val keys = remember(queue) {
        val occurrences = mutableMapOf<Int, Int>()
        queue.map { track ->
            val count = (occurrences[track.id] ?: 0) + 1
            occurrences[track.id] = count
            "queue_${track.id}_$count"
        }
    }
    
    if (showTrackMenuIndex != null && showTrackMenuIndex!! in queue.indices) {
        val track = queue[showTrackMenuIndex!!]
        val key = keys.getOrNull(showTrackMenuIndex!!)
        val isLocked = lockedKeys.contains(key)
        com.example.ui.components.SongActionMenu(
            track = track,
            trackViewModel = trackViewModel,
            onDismiss = { showTrackMenuIndex = null },
            showSpeedDial = false,
            showLibrary = false,
            onDetails = { showTrackDetails = it },
            onAddToPlaylist = { showAddToPlaylistTrack = it },
            onRemoveFromQueue = { trackViewModel.removeFromQueueAt(showTrackMenuIndex!!) },
            isLocked = isLocked,
            onToggleLock = { if (key != null) trackViewModel.toggleQueueItemLock(key) }
        )
    }
    
    if (showTrackDetails != null) {
        com.example.ui.components.TrackDetailsDialog(track = showTrackDetails!!, onDismiss = { showTrackDetails = null })
    }
    
    if (showAddToPlaylistTrack != null) {
        com.example.ui.AddToPlaylistDialog(
            track = showAddToPlaylistTrack!!,
            trackViewModel = trackViewModel,
            onDismissRequest = { showAddToPlaylistTrack = null }
        )
    }
    
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var draggedOffset by remember { mutableFloatStateOf(0f) }
    var autoScrollDelta by remember { mutableFloatStateOf(0f) }
    
    val density = LocalDensity.current
    val MAX_AUTO_SCROLL_PX = with(density) { 15.dp.toPx() }
    val edgeDistance = with(density) { 96.dp.toPx() }
    
    LaunchedEffect(autoScrollDelta, draggedIndex) {
        if (draggedIndex != null && autoScrollDelta != 0f) {
            while (true) {
                if ((autoScrollDelta < 0f && queueListState.canScrollBackward) || 
                    (autoScrollDelta > 0f && queueListState.canScrollForward)) {
                    queueListState.scrollBy(autoScrollDelta)
                }
                kotlinx.coroutines.delay(16)
            }
        }
    }
    
    if (queue.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Queue is empty", color = Color.Gray)
        }
    } else {
        LazyColumn(
            state = queueListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(queue, key = { index, _ -> keys.getOrNull(index) ?: index.toString() }) { index, track ->
                val isDragging = draggedIndex == index
                val isLocked = lockedKeys.contains(keys.getOrNull(index))
                val isCurrent = track.id == currentTrack?.id
                
                val zIndex = if (isDragging) 1f else 0f
                val elevation = if (isDragging) 8.dp else 0.dp
                val offset = if (isDragging) draggedOffset else 0f
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(zIndex)
                        .offset { IntOffset(0, offset.roundToInt()) }
                        .background(MaterialTheme.colorScheme.background) // Prevent transparency during drag
                        .clickable { trackViewModel.playTrack(track) }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = track.coverUrl,
                        contentDescription = "Cover",
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground)
                        Text(track.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    
                    IconButton(onClick = { showTrackMenuIndex = index }) {
                        Icon(Icons.Default.MoreVert, "More", tint = Color.Gray)
                    }
                    
                    Icon(
                        Icons.Default.DragHandle, 
                        contentDescription = "Move", 
                        tint = if (isLocked) Color.DarkGray else Color.Gray, 
                        modifier = Modifier
                            .padding(8.dp)
                            .pointerInput(index, isLocked) {
                                if (isLocked) return@pointerInput
                                detectVerticalDragGestures(
                                    onDragStart = { 
                                        draggedIndex = index
                                        draggedOffset = 0f
                                    },
                                    onDragEnd = { draggedIndex = null; draggedOffset = 0f; autoScrollDelta = 0f },
                                    onDragCancel = { draggedIndex = null; draggedOffset = 0f; autoScrollDelta = 0f },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        if (draggedIndex != null) {
                                            draggedOffset += dragAmount
                                            
                                            val currentIdx = draggedIndex!!
                                            val visibleItems = queueListState.layoutInfo.visibleItemsInfo
                                            val draggedItemInfo = visibleItems.find { it.index == currentIdx }
                                            
                                            if (draggedItemInfo != null) {
                                                val draggedCenter = draggedItemInfo.offset + (draggedItemInfo.size / 2f) + draggedOffset
                                                
                                                var targetIdx: Int? = null
                                                var targetItemInfo: LazyListItemInfo? = null
                                                
                                                if (dragAmount > 0) {
                                                    var nextIdx = currentIdx + 1
                                                    while(nextIdx < queue.size && lockedKeys.contains(keys.getOrNull(nextIdx))) { nextIdx++ }
                                                    if (nextIdx < queue.size) {
                                                        targetItemInfo = visibleItems.find { it.index == nextIdx }
                                                        targetIdx = nextIdx
                                                    }
                                                } else if (dragAmount < 0) {
                                                    var prevIdx = currentIdx - 1
                                                    while(prevIdx >= 0 && lockedKeys.contains(keys.getOrNull(prevIdx))) { prevIdx-- }
                                                    if (prevIdx >= 0) {
                                                        targetItemInfo = visibleItems.find { it.index == prevIdx }
                                                        targetIdx = prevIdx
                                                    }
                                                }
                                                
                                                if (targetIdx != null && targetItemInfo != null) {
                                                    val targetCenter = targetItemInfo.offset + (targetItemInfo.size / 2f)
                                                    val shouldSwap = if (dragAmount > 0) draggedCenter > targetCenter else draggedCenter < targetCenter
                                                    
                                                    if (shouldSwap) {
                                                        trackViewModel.swapQueueItems(currentIdx, targetIdx)
                                                        draggedIndex = targetIdx
                                                        val offsetDiff = targetItemInfo.offset - draggedItemInfo.offset
                                                        draggedOffset -= offsetDiff
                                                    }
                                                }
                                                
                                                val viewportStart = queueListState.layoutInfo.viewportStartOffset.toFloat()
                                                val viewportEnd = queueListState.layoutInfo.viewportEndOffset.toFloat()
                                                val draggedTop = draggedItemInfo.offset + draggedOffset
                                                val draggedBottom = draggedTop + draggedItemInfo.size
                                                
                                                val distTop = draggedTop - viewportStart
                                                val distBot = viewportEnd - draggedBottom
                                                
                                                if (distTop < edgeDistance) {
                                                    val intensity = ((edgeDistance - distTop) / edgeDistance).coerceIn(0f, 1f)
                                                    autoScrollDelta = -MAX_AUTO_SCROLL_PX * intensity
                                                } else if (distBot < edgeDistance) {
                                                    val intensity = ((edgeDistance - distBot) / edgeDistance).coerceIn(0f, 1f)
                                                    autoScrollDelta = MAX_AUTO_SCROLL_PX * intensity
                                                } else {
                                                    autoScrollDelta = 0f
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                    )
                }
            }
        }
    }
}

"""
text = text[:text.find(target)] + replacement + text[end_idx:]

# Remove old imports
text = text.replace("import org.burnoutcrew.reorderable.*\n", "")

# We added imports in the replacement block directly at the top of the function to avoid duplicate import issues, but wait! Kotlin doesn't allow imports in the middle of a file.
# We must move the imports to the top.
imports = """import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.gestures.detectVerticalDragGestures
"""

# Place imports at the top
text = text.replace("package com.example.ui", "package com.example.ui\n" + imports)

# Also remove the imports from the replacement string
text = text.replace(imports, "", 1) # First occurrence is at top, second is in replacement string
text = text.replace(imports, "") # Just wipe it from the replacement string

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "w") as f:
    f.write(text)
