import re

with open("app/src/main/java/com/example/ui/PlaylistsScreen.kt", "r") as f:
    text = f.read()

# Fix context re-declaration
text = text.replace("    val context = LocalContext.current\n    val scope = rememberCoroutineScope()", "    val scope = rememberCoroutineScope()")

# Fix import for SortButton since it's probably in ui package directly, not components (from looking at SortMode.kt)
text = text.replace("import com.example.ui.components.SortButton", "import com.example.ui.SortButton")

with open("app/src/main/java/com/example/ui/PlaylistsScreen.kt", "w") as f:
    f.write(text)
