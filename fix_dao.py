import re
with open("app/src/main/java/com/example/data/TrackDao.kt", "r") as f:
    text = f.read()

replacement = """    @Query("UPDATE tracks SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Int, isFavorite: Boolean)

    @Query("UPDATE tracks SET isPinned = :isPinned WHERE id = :id")
    suspend fun updatePinned(id: Int, isPinned: Boolean)"""

text = re.sub(r'    @Query\("UPDATE tracks SET isFavorite = :isFavorite WHERE id = :id"\)\s*suspend fun updateFavorite\(id: Int, isFavorite: Boolean\)', replacement, text)

with open("app/src/main/java/com/example/data/TrackDao.kt", "w") as f:
    f.write(text)
