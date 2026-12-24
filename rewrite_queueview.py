import re
with open("app/src/main/java/com/example/ui/PlayerViews.kt", "r") as f:
    text = f.read()

target = """fun QueueView(queueListState: LazyListState, trackViewModel: TrackViewModel, currentTrack: Track?) {
    val queue by trackViewModel.queue.collectAsStateWithLifecycle()
    
    // Stable keys by generating occurrences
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
                .reorderable(reorderState)
                .detectReorderAfterLongPress(reorderState),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(queue, key = { index, _ -> keys.getOrNull(index) ?: index.toString() }) { index, track ->
                ReorderableItem(reorderState, key = keys.getOrNull(index) ?: index.toString()) { isDragging ->
                    val elevation = if (isDragging) 8.dp else 0.dp
                    val isCurrent = track.id == currentTrack?.id
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { 
                            if (!isDragging && (it == SwipeToDismissBoxValue.EndToStart || it == SwipeToDismissBoxValue.StartToEnd)) {
                                trackViewModel.removeFromQueue(track)
                                true
                            } else false
                        }
                    )
                    
                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                            }
                        }
                    ) {
                        
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { trackViewModel.playTrack(track) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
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
                            Text(track.title, fontWeight = FontWeight.Bold, color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground)
                            Text(track.artist, color = Color.Gray, fontSize = 12.sp)
                        }
                        Icon(Icons.Default.DragHandle, contentDescription = "Reorder", tint = Color.Gray)
                    }

                    }
                }
            }
        }
    }
}"""

replacement = """fun QueueView(queueListState: LazyListState, trackViewModel: TrackViewModel, currentTrack: Track?) {
    val queue by trackViewModel.queue.collectAsStateWithLifecycle()
    val lockedKeys by trackViewModel.lockedQueueItems.collectAsStateWithLifecycle()
    
    var showTrackMenu by remember { mutableStateOf<Track?>(null) }
    var showTrackDetails by remember { mutableStateOf<Track?>(null) }
    var showAddToPlaylistTrack by remember { mutableStateOf<Track?>(null) }
    
    if (showTrackMenu != null) {
        com.example.ui.components.SongActionMenu(
            track = showTrackMenu!!,
            trackViewModel = trackViewModel,
            onDismiss = { showTrackMenu = null },
            showSpeedDial = false,
            showLibrary = false,
            onDetails = { showTrackDetails = it },
            onAddToPlaylist = { showAddToPlaylistTrack = it }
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
                .reorderable(reorderState)
                .detectReorderAfterLongPress(reorderState),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(queue, key = { index, _ -> keys.getOrNull(index) ?: index.toString() }) { index, track ->
                ReorderableItem(reorderState, key = keys.getOrNull(index) ?: index.toString()) { isDragging ->
                    val elevation = if (isDragging) 8.dp else 0.dp
                    val isCurrent = track.id == currentTrack?.id
                    val isLocked = lockedKeys.contains(keys.getOrNull(index))
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { 
                            if (!isLocked && !isDragging && (it == SwipeToDismissBoxValue.EndToStart || it == SwipeToDismissBoxValue.StartToEnd)) {
                                trackViewModel.removeFromQueue(track)
                                true
                            } else false
                        }
                    )
                    
                    val content = @Composable {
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
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground)
                                Text(track.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            
                            IconButton(onClick = { trackViewModel.toggleQueueItemLock(keys.getOrNull(index) ?: "") }) {
                                Icon(if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen, contentDescription = "Lock", tint = if (isLocked) Color.Red else Color.Gray)
                            }
                            
                            IconButton(onClick = { showTrackMenu = track }) {
                                Icon(Icons.Default.MoreVert, "More", tint = Color.Gray)
                            }
                            
                            IconButton(
                                onClick = { trackViewModel.removeFromQueue(track) },
                                enabled = !isLocked
                            ) {
                                Icon(Icons.Default.Delete, "Delete", tint = if (isLocked) Color.DarkGray else Color.Red)
                            }
                            
                            Icon(Icons.Default.DragHandle, "Move", tint = if (isLocked) Color.DarkGray else Color.Gray, modifier = Modifier.padding(8.dp))
                        }
                    }
                    
                    if (isLocked) {
                        content()
                    } else {
                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
                                }
                            }
                        ) {
                            content()
                        }
                    }
                }
            }
        }
    }
}"""

if target in text:
    text = text.replace(target, replacement)
else:
    print("TARGET NOT FOUND!")

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "w") as f:
    f.write(text)
