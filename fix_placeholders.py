import re

def fix_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()

    if "import androidx.compose.ui.graphics.vector.rememberVectorPainter" not in content:
        content = content.replace("import coil.compose.AsyncImage", "import coil.compose.AsyncImage\nimport androidx.compose.ui.graphics.vector.rememberVectorPainter\nimport androidx.compose.material.icons.Icons\nimport androidx.compose.material.icons.filled.MusicNote\nimport androidx.compose.foundation.background\nimport androidx.compose.ui.graphics.Color")
    
    if "contentScale = ContentScale.Crop" in content:
        content = content.replace("contentScale = ContentScale.Crop", "contentScale = ContentScale.Crop,\n                    fallback = rememberVectorPainter(Icons.Default.MusicNote),\n                    error = rememberVectorPainter(Icons.Default.MusicNote)")
    
    with open(filepath, 'w') as f:
        f.write(content)

fix_file('app/src/main/java/com/example/ui/PlayerScreen.kt')
fix_file('app/src/main/java/com/example/ui/MiniPlayer.kt')
fix_file('app/src/main/java/com/example/ui/PlayerSheets.kt')
