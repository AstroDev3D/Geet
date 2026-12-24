import re

with open("app/src/main/java/com/example/ui/PlaylistsScreen.kt", "r") as f:
    text = f.read()

# I see SortMode already exists and is implemented correctly in Downloaded, Liked, Recent, and PlaylistDetail screens via `sortedByMode`!
# Let's add it to PlaylistsScreen as well!

add_sort_to_playlists = """    val context = LocalContext.current
    val prefs = remember { PlaybackPreferences(context) }
    var sortMode by remember { mutableStateOf(prefs.getSortMode("playlists")) }
    
    val sortedPlaylists = remember(playlists, sortMode) {
        val collator = java.text.Collator.getInstance().apply { strength = java.text.Collator.PRIMARY }
        when (sortMode) {
            SortMode.DATE_NEWEST -> playlists.sortedByDescending { it.id }
            SortMode.DATE_OLDEST -> playlists.sortedBy { it.id }
            SortMode.NAME_AZ -> playlists.sortedWith(Comparator { p1, p2 -> collator.compare(p1.name.trim(), p2.name.trim()) })
            SortMode.NAME_ZA -> playlists.sortedWith(Comparator { p1, p2 -> collator.compare(p2.name.trim(), p1.name.trim()) })
        }
    }
"""

if "sortedPlaylists" not in text:
    text = text.replace("    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle(initialValue = emptyList()) ?: remember { mutableStateOf(emptyList()) }", "    val playlists by trackViewModel.playlists.collectAsStateWithLifecycle(initialValue = emptyList()) ?: remember { mutableStateOf(emptyList()) }\n" + add_sort_to_playlists)
    
    # We need to render the SortButton below the TopAppBar and map items(sortedPlaylists)
    # The current scaffold has:
    #         LazyColumn(
    #            modifier = Modifier
    #                .fillMaxSize()
    #                .padding(paddingValues),
    #            contentPadding = PaddingValues(bottom = bottomInset.calculateBottomPadding() + 80.dp)
    #        ) {
    #            if (playlists.isEmpty()) { ... } else { items(playlists) { ... } }
    
    sort_button_ui = """            item {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
                    SortButton(
                        currentSortMode = sortMode,
                        onSortModeChange = { 
                            sortMode = it
                            prefs.setSortMode("playlists", it)
                        },
                        primaryTextColor = MaterialTheme.colorScheme.onBackground,
                        controlBgColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
"""
    
    text = text.replace("            if (playlists.isEmpty()) {", sort_button_ui + "            if (sortedPlaylists.isEmpty()) {")
    text = text.replace("                items(playlists) { playlist ->", "                items(sortedPlaylists) { playlist ->")
    
    # Add imports
    text = text.replace("import androidx.compose.ui.platform.LocalContext", "import androidx.compose.ui.platform.LocalContext\nimport com.example.ui.PlaybackPreferences\nimport com.example.ui.SortMode\nimport com.example.ui.SortButton")


with open("app/src/main/java/com/example/ui/PlaylistsScreen.kt", "w") as f:
    f.write(text)

