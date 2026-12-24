sed -i '/fun searchTracks/a \    @Query("SELECT * FROM tracks WHERE isFavorite = 1 ORDER BY downloadedAt DESC")\n    fun getLikedTracks(): Flow<List<Track>>' app/src/main/java/com/example/data/TrackDao.kt
sed -i '/fun searchTracks/a \    val likedTracks: Flow<List<Track>> = trackDao.getLikedTracks()' app/src/main/java/com/example/data/TrackRepository.kt
