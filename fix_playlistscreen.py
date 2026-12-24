import re

with open("app/src/main/java/com/example/ui/PlaylistsScreen.kt", "r") as f:
    text = f.read()

# Fix PlaybackPreferences import
text = text.replace("import com.example.ui.PlaybackPreferences", "import com.example.data.PlaybackPreferences")

with open("app/src/main/java/com/example/ui/PlaylistsScreen.kt", "w") as f:
    f.write(text)

