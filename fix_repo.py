import re
with open("app/src/main/java/com/example/data/TrackRepository.kt", "r") as f:
    text = f.read()

replacement = """    suspend fun updateFavorite(id: Int, isFavorite: Boolean) = trackDao.updateFavorite(id, isFavorite)
    suspend fun updatePinned(id: Int, isPinned: Boolean) = trackDao.updatePinned(id, isPinned)"""

text = re.sub(r'    suspend fun updateFavorite\(id: Int, isFavorite: Boolean\) = trackDao.updateFavorite\(id, isFavorite\)', replacement, text)

with open("app/src/main/java/com/example/data/TrackRepository.kt", "w") as f:
    f.write(text)
