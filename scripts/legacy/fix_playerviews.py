import re
with open("app/src/main/java/com/example/ui/PlayerViews.kt", "r") as f:
    text = f.read()

target = """fun QueueView(queueListState: LazyListState, trackViewModel: TrackViewModel, currentTrack: Track?) {"""

# We'll just replace everything from this point to the next function or data class.
start_idx = text.find(target)
end_idx = text.find("data class LyricWord", start_idx)

replacement = """fun QueueView(queueListState: LazyListState, trackViewModel: TrackViewModel, currentTrack: Track?) {
    val queue by trackViewModel.queue.collectAsStateWithLifecycle()
    
    var showTrackMenuIndex by remember { mutableStateOf<Int?>(null) }
    var showTrackDetails by remember { mutableStateOf<Track?>(null) }
    var showAddToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    
    if (showTrackMenuIndex != null && showTrackMenuIndex!! in queue.indices) {
        val track = queue[showTrackMenuIndex!!]
        com.example.ui.components.SongActionMenu(
            track = track,
            trackViewModel = trackViewModel,
            onDismiss = { showTrackMenuIndex = null },
            showSpeedDial = false,
            showLibrary = false,
            onDetails = { showTrackDetails = it },
            onAddToPlaylist = { showAddToPlaylistTrack = it },
            onRemoveFromQueue = { trackViewModel.removeFromQueueAt(showTrackMenuIndex!!) }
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
    
    val keys = remember(queue) {
        val occurrences = mutableMapOf<Int, Int>()
        queue.map { track ->
            val count = (occurrences[track.id] ?: 0) + 1
            occurrences[track.id] = count
            "queue_${track.id}_$count"
        }
    }
    
    val reorderState = rememberReorderableLazyListState(
        listState = queueListState,
        onMove = { from, to ->
            trackViewModel.moveQueueItem(from.index, to.index)
        }
    )
    
    if (queue.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Queue is empty", color = Color.Gray)
        }
    } else {
        LazyColumn(
            state = reorderState.listState,
            modifier = Modifier
                .fillMaxSize()
                .reorderable(reorderState),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(queue, key = { index, _ -> keys.getOrNull(index) ?: index.toString() }) { index, track ->
                ReorderableItem(reorderState, key = keys.getOrNull(index) ?: index.toString()) { isDragging ->
                    val isCurrent = track.id == currentTrack?.id
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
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
                            tint = Color.Gray, 
                            modifier = Modifier
                                .padding(8.dp)
                                .detectReorder(reorderState)
                        )
                    }
                }
            }
        }
    }
}

"""

if start_idx != -1 and end_idx != -1:
    text = text[:start_idx] + replacement + text[end_idx:]
    with open("app/src/main/java/com/example/ui/PlayerViews.kt", "w") as f:
        f.write(text)
else:
    print("FAILED TO FIND INDICES")
