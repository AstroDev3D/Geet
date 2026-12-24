with open('app/src/main/java/com/example/data/TrackDao.kt', 'r') as f:
    text = f.read()

new_methods = """
    @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY downloadedAt DESC")
    fun getFavoriteTracks(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE playCount > 0 ORDER BY lastPlayedAt DESC")
    fun getRecentTracksByDate(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE playCount > 0 ORDER BY title ASC")
    fun getRecentTracksByNameAsc(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE playCount > 0 ORDER BY title DESC")
    fun getRecentTracksByNameDesc(): Flow<List<Track>>

    @Query("UPDATE tracks SET lastPlayedAt = :timestamp, playCount = playCount + 1 WHERE id = :id")
    suspend fun updateLastPlayed(id: Int, timestamp: Long)
"""

if "getFavoriteTracks" not in text:
    text = text.replace("}", new_methods + "\n}")
    with open('app/src/main/java/com/example/data/TrackDao.kt', 'w') as f:
        f.write(text)
