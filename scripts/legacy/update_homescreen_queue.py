import re

with open('app/src/main/java/com/example/ui/HomeScreen.kt', 'r') as f:
    content = f.read()

# Replace trackViewModel?.playTrack(...) with trackViewModel?.setQueue(list); trackViewModel?.playTrack(...)
# For artist tracks
content = content.replace(
    """trackViewModel?.playTrack(artistTracks.first())""",
    """trackViewModel?.setQueue(artistTracks)\n                                            trackViewModel?.playTrack(artistTracks.first())"""
)
# For all tracks
content = content.replace(
    """trackViewModel?.playTrack(track)
                                                    trackViewModel?.showPlayerBottomSheet()""",
    """trackViewModel?.setQueue(tracks)
                                                    trackViewModel?.playTrack(track)
                                                    trackViewModel?.showPlayerBottomSheet()"""
)
# For album tracks
content = content.replace(
    """trackViewModel?.playTrack(albumTracks.first())""",
    """trackViewModel?.setQueue(albumTracks)\n                                            trackViewModel?.playTrack(albumTracks.first())"""
)
# For genre tracks
content = content.replace(
    """trackViewModel?.playTrack(genreTracks.first())""",
    """trackViewModel?.setQueue(genreTracks)\n                                            trackViewModel?.playTrack(genreTracks.first())"""
)

# And similarly for the random playTracks in lists
content = content.replace(
    """trackViewModel?.playTrack(track)
                                            trackViewModel?.showPlayerBottomSheet()""",
    """trackViewModel?.setQueue(artistTracks) // Note: this might be wrong context, but I will fix manually next"""
)

with open('app/src/main/java/com/example/ui/HomeScreen.kt', 'w') as f:
    f.write(content)
