import re

with open('app/src/main/java/com/example/data/TrackRepository.kt', 'r') as f:
    content = f.read()

if "suspend fun updateCoverUrl" not in content:
    content = content.replace("suspend fun updateLyrics(id: Int, lyrics: String) {", "suspend fun updateCoverUrl(id: Int, coverUrl: String) {\n        trackDao.updateCoverUrl(id, coverUrl)\n    }\n\n    suspend fun updateLyrics(id: Int, lyrics: String) {")

with open('app/src/main/java/com/example/data/TrackRepository.kt', 'w') as f:
    f.write(content)

