import re
with open("app/src/main/java/com/example/data/TrackDao.kt", "r") as f:
    text = f.read()

replacement = """    @Query("SELECT * FROM tracks WHERE isPinned = 1 ORDER BY title ASC")
    fun getPinnedTracks(): Flow<List<Track>>
}"""

text = text.replace("}", replacement)
# Wait, there might be multiple '}' but it should just replace the last one.
# Let's do it safely
text = text[:text.rfind("}")] + replacement

with open("app/src/main/java/com/example/data/TrackDao.kt", "w") as f:
    f.write(text)
