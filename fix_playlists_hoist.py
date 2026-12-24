import re

with open("app/src/main/java/com/example/ui/PlaylistsScreen.kt", "r") as f:
    text = f.read()

# Hoist selectedUris and context
text = text.replace("var newPlaylistName by remember { mutableStateOf(\"\") }", "var newPlaylistName by remember { mutableStateOf(\"\") }\n    var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }\n    val context = LocalContext.current")

# Remove from FAB
text = text.replace("val context = LocalContext.current\n            var selectedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }", "")

with open("app/src/main/java/com/example/ui/PlaylistsScreen.kt", "w") as f:
    f.write(text)

