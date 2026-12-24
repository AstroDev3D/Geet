import re

with open("app/src/main/java/com/example/ui/RecentScreen.kt", "r") as f:
    text = f.read()

text = text.replace("import com.example.ui.components.TrackItem", "import com.example.ui.components.TrackItem\nimport com.example.data.PlaybackPreferences\nimport androidx.compose.runtime.remember\nimport androidx.compose.ui.platform.LocalContext\nimport androidx.compose.runtime.setValue\nimport androidx.compose.runtime.mutableStateOf")

replacement = """
    val context = LocalContext.current
    val prefs = remember { PlaybackPreferences(context) }
    var sortMode by remember { mutableStateOf(prefs.getSortMode("recent")) }

    val sortedTracks = remember(recentTracks, sortMode) {
        recentTracks.sortedByMode(sortMode, dateSelector = { it.lastPlayedAt })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recently Played") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    SortButton(
                        currentSortMode = sortMode,
                        onSortModeChange = { 
                            sortMode = it
                            prefs.setSortMode("recent", it)
                        },
                        primaryTextColor = MaterialTheme.colorScheme.onSurface,
                        controlBgColor = Color.Transparent
                    )
                }
            )
"""

text = re.sub(r'val recentSort by trackViewModel\.recentSort.*?\)\s*\}\s*\)\s*\{\s*paddingValues ->', replacement.strip() + '\n    ) { paddingValues ->', text, flags=re.DOTALL)

text = text.replace("items(recentTracks)", "items(sortedTracks)")

with open("app/src/main/java/com/example/ui/RecentScreen.kt", "w") as f:
    f.write(text)

