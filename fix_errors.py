import re

# 1. Fix MainActivity.kt imports
path_main = "app/src/main/java/com/example/MainActivity.kt"
with open(path_main, "r") as f:
    content = f.read()

imports_main = """import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.sp
"""
content = content.replace("import androidx.compose.ui.unit.dp\n", "import androidx.compose.ui.unit.dp\n" + imports_main)

with open(path_main, "w") as f:
    f.write(content)

# 2. Fix PlaylistDialogs.kt issues
path_dialogs = "app/src/main/java/com/example/ui/PlaylistDialogs.kt"
with open(path_dialogs, "r") as f:
    content = f.read()

# Remove one ContentScale import (if it's duplicate)
content = content.replace("import androidx.ui.layout.ContentScale", "")
content = re.sub(r'import androidx\.compose\.ui\.layout\.ContentScale\n(.*)import androidx\.compose\.ui\.layout\.ContentScale\n', r'import androidx.compose.ui.layout.ContentScale\n\1', content, flags=re.DOTALL)

# Capture context outside lambda for CreatePlaylistDialog
content = content.replace("var text by remember { mutableStateOf(\"\") }\n    var selectedArtworkUri by remember { mutableStateOf<Uri?>(null) }\n    \n    val imagePickerLauncher = rememberLauncherForActivityResult(", "var text by remember { mutableStateOf(\"\") }\n    var selectedArtworkUri by remember { mutableStateOf<Uri?>(null) }\n    val context = LocalView.current.context\n    \n    val imagePickerLauncher = rememberLauncherForActivityResult(")
content = content.replace("LocalView.current.context.contentResolver.takePersistableUriPermission", "context.contentResolver.takePersistableUriPermission")

# Capture context outside lambda for EditPlaylistDialog
content = content.replace("var selectedArtworkUri by remember { mutableStateOf<Uri?>(initialArtwork?.let { Uri.parse(it) }) }\n    val view = LocalView.current\n    \n    val imagePickerLauncher = rememberLauncherForActivityResult(", "var selectedArtworkUri by remember { mutableStateOf<Uri?>(initialArtwork?.let { Uri.parse(it) }) }\n    val view = LocalView.current\n    val context = view.context\n    \n    val imagePickerLauncher = rememberLauncherForActivityResult(")
content = content.replace("view.context.contentResolver.takePersistableUriPermission", "context.contentResolver.takePersistableUriPermission")


with open(path_dialogs, "w") as f:
    f.write(content)

