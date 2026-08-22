import re

filepath = 'app/src/main/java/com/example/ui/PlaylistDetailScreen.kt'
with open(filepath, 'r') as f:
    content = f.read()

content = re.sub(r'AsyncImage\(\s*model = tracks\.first\(\)\.coverUrl,\s*contentDescription = null,\s*modifier = (.*?),\s*contentScale = ContentScale\.Crop\s*\)',
                 r'TrackCover(coverUrl = tracks.first().coverUrl, contentDescription = null, modifier = \1)',
                 content, flags=re.DOTALL)

content = re.sub(r'AsyncImage\(\s*model = track\.coverUrl,\s*contentDescription = null,\s*modifier = (.*?),\s*contentScale = ContentScale\.Crop\s*\)',
                 r'TrackCover(coverUrl = track.coverUrl, contentDescription = null, modifier = \1)',
                 content, flags=re.DOTALL)

with open(filepath, 'w') as f:
    f.write(content)
