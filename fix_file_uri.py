import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

content = content.replace("coverUrl = metadata.coverPath ?: \"\"", "coverUrl = metadata.coverPath?.let { \"file://$it\" } ?: \"\"")
content = content.replace("repository.updateCoverUrl(track.id, metadata.coverPath)", "repository.updateCoverUrl(track.id, \"file://${metadata.coverPath}\")")

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)

