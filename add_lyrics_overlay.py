import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

start_idx = content.find('// Large Album Art')
end_idx = content.find('Spacer(modifier = Modifier.height(32.dp))', start_idx)

new_album_art = """// Large Album Art
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = currentTrack?.coverUrl ?: "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?auto=format&fit=crop&q=80&w=600",
                contentDescription = "Album Art",
                modifier = Modifier.fillMaxSize(0.9f).clip(RoundedCornerShape(32.dp)),
                contentScale = ContentScale.Crop
            )
            
            val lyricsText = currentTrack?.lyrics
            if (!lyricsText.isNullOrBlank()) {
                val lines = lyricsText.split("\\n").filter { it.isNotBlank() }
                if (lines.isNotEmpty()) {
                    val currentLineIndex = (progress * lines.size).toInt().coerceIn(0, lines.size - 1)
                    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                    LaunchedEffect(currentLineIndex) {
                        listState.animateScrollToItem(maxOf(0, currentLineIndex - 2))
                    }
                    Box(modifier = Modifier.fillMaxSize(0.9f).background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(32.dp)))
                    
                    androidx.compose.foundation.lazy.LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(0.9f).padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        item { Spacer(modifier = Modifier.height(100.dp)) }
                        androidx.compose.foundation.lazy.itemsIndexed(lines) { index, line ->
                            val isCurrent = index == currentLineIndex
                            Text(
                                text = line,
                                color = if (isCurrent) primaryTextColor else secondaryTextColor.copy(alpha = 0.5f),
                                fontSize = if (isCurrent) 22.sp else 16.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        item { Spacer(modifier = Modifier.height(100.dp)) }
                    }
                }
            }
        }

        """

content = content[:start_idx] + new_album_art + content[end_idx:]

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)
