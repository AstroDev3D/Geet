import re

with open('app/src/main/java/com/example/data/TrackDao.kt', 'r') as f:
    content = f.read()

content = content.replace("    suspend fun updateCoverUrl(id: Int, coverUrl: String)(id: Int, lyrics: String)", "    suspend fun updateCoverUrl(id: Int, coverUrl: String)")

with open('app/src/main/java/com/example/data/TrackDao.kt', 'w') as f:
    f.write(content)

