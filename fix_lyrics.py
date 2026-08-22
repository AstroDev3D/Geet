import re

with open('app/src/main/java/com/example/ui/PlayerSheets.kt', 'r') as f:
    content = f.read()

lyrics_addition = """
        var showAddLyricsDialog by remember { mutableStateOf(false) }

        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("Lyrics", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(bottom = 16.dp))
            val rawLyrics = currentTrack?.lyrics
            if (rawLyrics.isNullOrBlank()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No lyrics available", color = Color.Gray, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { showAddLyricsDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2A2A))
                        ) {
                            Text("Add Lyrics", color = Color.White)
                        }
                    }
                }
            } else {
                val parsedLrc = parseLrc(rawLyrics)
                if (parsedLrc.isNotEmpty()) {
                    val totalSeconds = (currentTrack?.durationMs ?: 180000L) / 1000
                    val currentSeconds = (progress * totalSeconds).toLong()
                    val currentTimeMs = currentSeconds * 1000
                    var currentLineIndex = parsedLrc.indexOfLast { it.startTimeMs <= currentTimeMs }
                    if (currentLineIndex == -1) currentLineIndex = 0
                    
                    val listState = rememberLazyListState()
                    LaunchedEffect(currentLineIndex) {
                        listState.animateScrollToItem(maxOf(0, currentLineIndex - 2))
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        item { Spacer(modifier = Modifier.height(100.dp)) }
                        itemsIndexed(parsedLrc) { index, line ->
                            val isCurrent = index == currentLineIndex
                            Text(
                                text = line.text,
                                color = if (isCurrent) Color.White else Color.Gray.copy(alpha = 0.5f),
                                fontSize = if (isCurrent) 22.sp else 16.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        item { Spacer(modifier = Modifier.height(100.dp)) }
                    }
                } else {
                    val scrollState = rememberScrollState()
                    Text(
                        text = rawLyrics,
                        color = Color.Gray,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(bottom = 24.dp)
                    )
                }
            }
        }

        if (showAddLyricsDialog) {
            var lyricsInput by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showAddLyricsDialog = false },
                containerColor = Color(0xFF2A2A2A),
                title = { Text("Add Lyrics", color = Color.White) },
                text = {
                    OutlinedTextField(
                        value = lyricsInput,
                        onValueChange = { lyricsInput = it },
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        label = { Text("Paste .lrc or plain text", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFB39DDB)
                        )
                    )
                },
                confirmButton = {
                    TextButton(onClick = { 
                        currentTrack?.let { trackViewModel.updateTrackLyrics(it.id, lyricsInput) }
                        showAddLyricsDialog = false 
                    }) {
                        Text("Save", color = Color(0xFFB39DDB))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddLyricsDialog = false }) {
                        Text("Cancel", color = Color.Gray)
                    }
                }
            )
        }
"""

content = re.sub(r'Column\(modifier = Modifier.fillMaxSize\(\).padding\(16.dp\)\) \{[\s\S]*?(?=^    }$)', lyrics_addition.strip() + '\n    ', content, flags=re.MULTILINE)

with open('app/src/main/java/com/example/ui/PlayerSheets.kt', 'w') as f:
    f.write(content)
