import re

with open("app/src/main/java/com/example/data/TrackDao.kt", "r") as f:
    content = f.read()

content = content.replace(
    """@Query("SELECT * FROM tracks WHERE localFilePath = :uri LIMIT 1")
    suspend fun getTrackByUri(uri: String): Track?""",
    """@Query("SELECT * FROM tracks WHERE sourceUri = :uri LIMIT 1")
    suspend fun getTrackByUri(uri: String): Track?"""
)

with open("app/src/main/java/com/example/data/TrackDao.kt", "w") as f:
    f.write(content)
