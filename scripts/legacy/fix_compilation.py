import re

# 1. Fix AsyncImage and ContentScale imports in PlayerViews.kt
with open("app/src/main/java/com/example/ui/PlayerViews.kt", "r") as f:
    text = f.read()

if "import coil.compose.AsyncImage" not in text:
    text = text.replace("import androidx.compose.ui.graphics.Color", "import androidx.compose.ui.graphics.Color\nimport coil.compose.AsyncImage\nimport androidx.compose.ui.layout.ContentScale")

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "w") as f:
    f.write(text)


# 2. Re-check TrackViewModel
with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

# Wait, the error is still: Unresolved reference 'createPlaylistWithTracks' in PlaylistsScreen.kt
# Did the previous script not correctly add it?
if "fun createPlaylistWithTracks" not in text:
    print("createPlaylistWithTracks NOT in TrackViewModel")
else:
    print("createPlaylistWithTracks IS in TrackViewModel")

# 3. Re-check ThemePreferences
with open("app/src/main/java/com/example/ui/theme/ThemePreferences.kt", "r") as f:
    text = f.read()

if "val reduceAnimations: Flow<Boolean>" not in text:
    print("reduceAnimations NOT in ThemePreferences")
else:
    print("reduceAnimations IS in ThemePreferences")

