import re
with open("app/src/main/java/com/example/data/TrackRepository.kt", "r") as f:
    text = f.read()

replacement = """    val favoriteTracks: Flow<List<Track>> = trackDao.getFavoriteTracks()
    val pinnedTracks: Flow<List<Track>> = trackDao.getPinnedTracks()"""

text = text.replace("    val favoriteTracks: Flow<List<Track>> = trackDao.getFavoriteTracks()", replacement)
with open("app/src/main/java/com/example/data/TrackRepository.kt", "w") as f:
    f.write(text)
