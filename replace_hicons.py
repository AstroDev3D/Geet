import os
import re

replacements = {
    "Icons.Default.PlayArrow": "painterResource(Hicon.Play)",
    "Icons.Filled.PlayArrow": "painterResource(Hicon.Play)",
    "Icons.Default.Pause": "painterResource(Hicon.Pause)",
    "Icons.Filled.Pause": "painterResource(Hicon.Pause)",
    "Icons.Default.SkipNext": "painterResource(Hicon.Next)",
    "Icons.Filled.SkipNext": "painterResource(Hicon.Next)",
    "Icons.Default.SkipPrevious": "painterResource(Hicon.Previous)",
    "Icons.Filled.SkipPrevious": "painterResource(Hicon.Previous)",
    "Icons.Default.Shuffle": "painterResource(Hicon.Shuffle)",
    "Icons.Filled.Shuffle": "painterResource(Hicon.Shuffle)",
    "Icons.Default.Repeat": "painterResource(Hicon.Repeat)",
    "Icons.Filled.Repeat": "painterResource(Hicon.Repeat)",
    "Icons.Default.QueueMusic": "painterResource(Hicon.Queue)",
    "Icons.Filled.QueueMusic": "painterResource(Hicon.Queue)",
    "Icons.Default.Lyrics": "painterResource(Hicon.Lyrics)",
    "Icons.Filled.Lyrics": "painterResource(Hicon.Lyrics)",
    "Icons.Default.FavoriteBorder": "painterResource(Hicon.Like)",
    "Icons.Default.Favorite": "painterResource(Hicon.LikeFilled)",
    "Icons.Filled.FavoriteBorder": "painterResource(Hicon.Like)",
    "Icons.Filled.Favorite": "painterResource(Hicon.LikeFilled)"
}

def process_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()
    
    original = content
    # First, handle standard Icon(Icons.Default.X, ...) -> Icon(painter = painterResource(Hicon.X), ...)
    # Wait, some places use imageVector = Icons.Default.PlayArrow
    
    # We will do regex replacement for the simple Icon(Icons.Default.X...)
    for old, new_painter in replacements.items():
        # replace `Icon(Icons.Default.X` with `Icon(painter = new_painter`
        content = content.replace(f"Icon({old}", f"Icon(painter = {new_painter}")
        content = content.replace(f"Icon(imageVector = {old}", f"Icon(painter = {new_painter}")
        content = content.replace(f"imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow", f"painter = if (isPlaying) painterResource(Hicon.Pause) else painterResource(Hicon.Play)")
        content = content.replace(f"if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow", f"if (isPlaying) painterResource(Hicon.Pause) else painterResource(Hicon.Play)")
        # content = content.replace(old, new_painter) # doing it globally is dangerous if it expects ImageVector

    if content != original:
        # add imports
        if "import com.example.ui.components.Hicon" not in content:
            content = content.replace("import androidx.compose.ui.Modifier", "import androidx.compose.ui.Modifier\nimport com.example.ui.components.Hicon\nimport androidx.compose.ui.res.painterResource")
        with open(filepath, 'w') as f:
            f.write(content)
        print(f"Updated {filepath}")

for root, dirs, files in os.walk("app/src/main/java/"):
    for file in files:
        if file.endswith(".kt") and not file.endswith("PlayerViews.kt") and not file.endswith("MiniPlayer.kt"):
            process_file(os.path.join(root, file))

# Wait, I explicitly skip PlayerViews and components/MiniPlayer which I already did manually, but what about ui/MiniPlayer.kt?
process_file("app/src/main/java/com/example/ui/MiniPlayer.kt")

