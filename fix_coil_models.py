import re
import glob

def fix_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()

    if "model = currentTrack?.coverUrl," in content:
        content = content.replace("model = currentTrack?.coverUrl,", 
            "model = currentTrack?.coverUrl?.let { if (it.startsWith(\"file://\")) java.io.File(it.removePrefix(\"file://\")) else it.ifEmpty { null } },")
    elif "model = track.coverUrl," in content:
        content = content.replace("model = track.coverUrl,", 
            "model = track.coverUrl.let { if (it.startsWith(\"file://\")) java.io.File(it.removePrefix(\"file://\")) else it.ifEmpty { null } },")
    
    with open(filepath, 'w') as f:
        f.write(content)

fix_file('app/src/main/java/com/example/ui/PlayerScreen.kt')
fix_file('app/src/main/java/com/example/ui/MiniPlayer.kt')
fix_file('app/src/main/java/com/example/ui/PlayerSheets.kt')
