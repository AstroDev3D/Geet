import re

with open("app/src/main/java/com/example/ui/DownloadedScreen.kt", "r") as f:
    text = f.read()

# Add imports
if "import com.example.data.PlaybackPreferences" not in text:
    text = text.replace("import com.example.ui.components.Hicon", "import com.example.ui.components.Hicon\nimport com.example.data.PlaybackPreferences")

# Initialize sort mode
init_code = """
    val context = LocalContext.current
    val prefs = remember { PlaybackPreferences(context) }
    var sortMode by remember { mutableStateOf(prefs.getSortMode("downloaded")) }

    val importState by trackViewModel.importState.collectAsStateWithLifecycle(initialValue = com.example.ui.ImportState.Idle)
"""

text = re.sub(r'\s*val context = LocalContext\.current\s*val importState by trackViewModel\.importState\.collectAsStateWithLifecycle.*?Idle\)', init_code, text)

# Sort tracks
sort_code = """
    val sortedTracks = remember(filteredTracks, sortMode) {
        filteredTracks.sortedByMode(sortMode)
    }
"""

text = text.replace("val useDynamicColors by trackViewModel.useDynamicColors.collectAsStateWithLifecycle(initialValue = true)", sort_code + "\n    val useDynamicColors by trackViewModel.useDynamicColors.collectAsStateWithLifecycle(initialValue = true)")

# Replace the Date added sort UI with SortButton
sort_ui = """
                // Shared Sort Button
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.End) {
                    SortButton(
                        currentSortMode = sortMode,
                        onSortModeChange = { 
                            sortMode = it
                            prefs.setSortMode("downloaded", it)
                        },
                        primaryTextColor = primaryTextColor,
                        controlBgColor = controlBgColor
                    )
                }
"""

text = re.sub(r'// Date added sort.*?Row\(modifier = Modifier\.padding\(horizontal = 24\.dp\)\) \{.*?Row\(verticalAlignment = Alignment\.CenterVertically\) \{.*?Text\("Date added".*?Spacer\(modifier = Modifier\.width\(4\.dp\)\).*?Icon\(Icons\.Default\.KeyboardArrowUp.*?\}\s*\}\s*\}', sort_ui.strip(), text, flags=re.DOTALL)

# Replace filteredTracks with sortedTracks in the item rendering block
# But we need to make sure we don't replace filteredTracks in the About section where it calculates duration. Or we can replace them there too, since sortedTracks has the same size. Let's just replace all `filteredTracks` with `sortedTracks` AFTER `sortedTracks` is defined.
# Actually, it's easier to just use `sortedTracks` in the LazyColumn.
text = re.sub(r'itemsIndexed\(filteredTracks\)', 'itemsIndexed(sortedTracks)', text)
text = re.sub(r'if \(filteredTracks\.isEmpty\(\)\)', 'if (sortedTracks.isEmpty())', text)

with open("app/src/main/java/com/example/ui/DownloadedScreen.kt", "w") as f:
    f.write(text)

