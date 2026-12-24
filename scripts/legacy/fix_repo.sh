sed -i '/suspend fun deleteTrack(track: Track)/,$d' app/src/main/java/com/example/data/TrackRepository.kt
cat << 'END' >> app/src/main/java/com/example/data/TrackRepository.kt
    suspend fun deleteTrack(track: Track) {
        // Remove from database
        trackDao.deleteTrackById(track.id)
        // Also delete the app-private local file
        if (track.storageType == "APP_PRIVATE") {
            try {
                java.io.File(track.localFilePath).delete()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    suspend fun updatePlaybackPosition(id: Int, position: Long) {
        trackDao.updatePlaybackPosition(id, position)
    }

    fun getRecentTracksByDateDesc(): Flow<List<Track>> = recentTrackDao.getRecentTracksByDateDesc()
    fun getRecentTracksByNameAsc(): Flow<List<Track>> = recentTrackDao.getRecentTracksByNameAsc()
    fun getRecentTracksByNameDesc(): Flow<List<Track>> = recentTrackDao.getRecentTracksByNameDesc()

    suspend fun recordPlay(trackId: Int) {
        val existing = recentTrackDao.getRecentTrackById(trackId)
        if (existing != null) {
            recentTrackDao.insertOrUpdate(existing.copy(lastPlayedAt = System.currentTimeMillis(), playCount = existing.playCount + 1))
        } else {
            recentTrackDao.insertOrUpdate(RecentTrackEntity(trackId = trackId, lastPlayedAt = System.currentTimeMillis(), playCount = 1))
        }
    }
}
END
