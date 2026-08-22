import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

content = content.replace("val existing = repository.getAllPlaylists().value.firstOrNull", "val existing = kotlinx.coroutines.flow.first(repository.getAllPlaylists()).firstOrNull")
content = content.replace("repository.addTrackToPlaylist(recentlyAdded.id, insertedId.toInt())", "repository.addTrackToPlaylist(com.example.data.PlaylistTrackCrossRef(recentlyAdded.id, insertedId.toInt()))")

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
