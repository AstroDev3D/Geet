import re

with open('app/src/main/java/com/example/ui/PlaylistDetailScreen.kt', 'r') as f:
    content = f.read()

content = content.replace("trackViewModel?.removeTrackFromPlaylist(playlistId.toInt(), track.id)", "trackViewModel?.removeTrackFromPlaylist(playlistId.toInt(), track.id); showTrackMenu = null")

with open('app/src/main/java/com/example/ui/PlaylistDetailScreen.kt', 'w') as f:
    f.write(content)

