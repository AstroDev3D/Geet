import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

content = content.replace("val metadata = com.example.util.AudioMetadataExtractor.extractFromFile(localFile)", "val metadata = com.example.util.AudioMetadataExtractor.extractFromFile(appContext, localFile)")
content = content.replace("coverUrl = \"\"", "coverUrl = metadata.coverPath ?: \"\"")

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)

