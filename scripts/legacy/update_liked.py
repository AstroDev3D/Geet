import re

with open("app/src/main/java/com/example/ui/LikedScreen.kt", "r") as f:
    text = f.read()

text = text.replace("import com.example.ui.components.TrackItem", "import com.example.ui.components.TrackItem\nimport com.example.data.PlaybackPreferences\nimport androidx.compose.runtime.remember\nimport androidx.compose.ui.platform.LocalContext\nimport androidx.compose.runtime.setValue\nimport androidx.compose.runtime.mutableStateOf\nimport androidx.compose.ui.graphics.Color")

replacement = """
    val context = LocalContext.current
    val prefs = remember { PlaybackPreferences(context) }
    var sortMode by remember { mutableStateOf(prefs.getSortMode("liked")) }

    val sortedTracks = remember(favoriteTracks, sortMode) {
        favoriteTracks.sortedByMode(sortMode)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Liked Songs") },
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
                            prefs.setSortMode("liked", it)
                        },
                        primaryTextColor = MaterialTheme.colorScheme.onSurface,
                        controlBgColor = Color.Transparent
                    )
                }
            )
"""

text = re.sub(r'Scaffold\(\s*topBar = \{\s*TopAppBar\(\s*title = \{ Text\("Liked Songs"\) \},\s*navigationIcon = \{\s*IconButton\(onClick = onNavigateBack\) \{\s*Icon\(Icons\.Default\.ArrowBack, contentDescription = "Back"\)\s*\}\s*\}\s*\)\s*\}\s*\)', replacement.strip(), text, flags=re.DOTALL)

text = text.replace("items(favoriteTracks)", "items(sortedTracks)")

with open("app/src/main/java/com/example/ui/LikedScreen.kt", "w") as f:
    f.write(text)

