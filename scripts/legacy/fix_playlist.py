import re

with open("app/src/main/java/com/example/ui/PlaylistDetailScreen.kt", "r") as f:
    text = f.read()

# Add imports
text = text.replace("import com.example.ui.components.Hicon", "import com.example.ui.components.Hicon\nimport com.example.data.PlaybackPreferences\nimport androidx.compose.ui.platform.LocalContext\nimport com.example.ui.SortButton\nimport com.example.ui.SortMode\nimport com.example.ui.sortedByMode")

replacement = """
    val context = LocalContext.current
    val prefs = remember { PlaybackPreferences(context) }
    var sortMode by remember { mutableStateOf<SortMode?>(null) }

    val tracksFlow = remember(playlistId) { trackViewModel.getTracksForPlaylist(playlistId.toInt()) }
    val tracks by tracksFlow.collectAsStateWithLifecycle(initialValue = emptyList()) ?: remember { mutableStateOf(emptyList()) }
    
    var localTracks by remember { mutableStateOf(emptyList<Track>()) }
    LaunchedEffect(tracks, sortMode) {
        localTracks = if (sortMode != null) {
            tracks.sortedByMode(sortMode!!)
        } else {
            tracks
        }
    }
"""

text = re.sub(r'val tracksFlow = remember\(playlistId\).*?localTracks = tracks\s*\}', replacement.strip(), text, flags=re.DOTALL)

# Add SortButton to the header
sort_ui = """
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            SortButton(
                                currentSortMode = sortMode ?: SortMode.DATE_OLDEST,
                                onSortModeChange = { sortMode = it },
                                primaryTextColor = primaryTextColor,
                                controlBgColor = controlBgColor
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Button(
"""

text = text.replace('Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {\n                            Button(', sort_ui)

with open("app/src/main/java/com/example/ui/PlaylistDetailScreen.kt", "w") as f:
    f.write(text)

