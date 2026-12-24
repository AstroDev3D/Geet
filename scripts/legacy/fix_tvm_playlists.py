import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

replacement = """    fun createPlaylistWithTracks(context: Context, name: String, uris: List<Uri>) {
        viewModelScope.launch {
            val playlistId = trackDao.insertPlaylist(Playlist(name = name, artworkUri = uris.firstOrNull()?.toString()))
            if (uris.isNotEmpty()) {
                val newTracks = mutableListOf<Track>()
                for (uri in uris) {
                    val track = parseTrackFromUri(context, uri)
                    if (track != null) {
                        newTracks.add(track)
                    }
                }
                
                newTracks.forEach { track ->
                    // Check if track exists, if not insert it
                    var existingTrack = trackDao.getTrackByUri(track.uri)
                    if (existingTrack == null) {
                        trackDao.insertTrack(track)
                        existingTrack = trackDao.getTrackByUri(track.uri)
                    }
                    if (existingTrack != null) {
                        trackDao.insertPlaylistTrack(
                            com.example.data.PlaylistTrackCrossRef(
                                playlistId = playlistId,
                                trackId = existingTrack.id
                            )
                        )
                    }
                }
            }
        }
    }
"""

if "fun createPlaylistWithTracks" not in text:
    text = text.replace("fun createPlaylist(name: String) {", replacement + "\n    fun createPlaylist(name: String) {")

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)

