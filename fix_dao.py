import re

with open('app/src/main/java/com/example/data/TrackDao.kt', 'r') as f:
    content = f.read()

if "import androidx.room.Update" not in content:
    content = content.replace("import androidx.room.Query", "import androidx.room.Query\nimport androidx.room.Update")

if "suspend fun updateTrack" not in content:
    content = content.replace("suspend fun updateLyrics", "suspend fun updateLyrics(id: Int, lyrics: String)\n\n    @Update\n    suspend fun updateTrack(track: Track)\n\n    @Query(\"UPDATE tracks SET coverUrl = :coverUrl WHERE id = :id\")\n    suspend fun updateCoverUrl(id: Int, coverUrl: String)\n")

with open('app/src/main/java/com/example/data/TrackDao.kt', 'w') as f:
    f.write(content)

