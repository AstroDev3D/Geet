import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

target = """                val file = java.io.File(track.localFilePath)
                if (!file.exists()) {"""

replacement = """                val file = java.io.File(track.localFilePath)
                if (!file.exists() || !file.canRead() || file.length() <= 0L) {"""

content = content.replace(target, replacement)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
