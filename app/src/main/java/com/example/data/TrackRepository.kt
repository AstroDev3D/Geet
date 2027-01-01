package com.example.data

import kotlinx.coroutines.flow.Flow

class TrackRepository(
    private val trackDao: TrackDao,
    private val playlistDao: PlaylistDao
) {
    val allTracks: Flow<List<Track>> = trackDao.getAllTracks()
    val allPodcasts: Flow<List<Track>> = trackDao.getAllPodcasts()
    val allMusic: Flow<List<Track>> = trackDao.getAllMusic()
    val allPlaylists: Flow<List<Playlist>> = playlistDao.getAllPlaylists()
    
    val favoriteTracks: Flow<List<Track>> = trackDao.getFavoriteTracks()
    val pinnedTracks: Flow<List<Track>> = trackDao.getPinnedTracks()
    val recentTracksByDate: Flow<List<Track>> = trackDao.getRecentTracksByDate()
    val recentTracksByNameAsc: Flow<List<Track>> = trackDao.getRecentTracksByNameAsc()
    val recentTracksByNameDesc: Flow<List<Track>> = trackDao.getRecentTracksByNameDesc()

    fun searchTracks(query: String): Flow<List<Track>> = trackDao.searchTracks(query)

    suspend fun createPlaylist(name: String): Long = playlistDao.insertPlaylist(Playlist(name = name))
    suspend fun renamePlaylist(playlistId: Int, newName: String) = playlistDao.updatePlaylistName(playlistId, newName)
    suspend fun updatePlaylistArtwork(playlistId: Int, artworkUri: String?) = playlistDao.updatePlaylistArtwork(playlistId, artworkUri)
    suspend fun deletePlaylist(playlistId: Int) {
        playlistDao.deletePlaylistAndTracks(playlistId)
    }
    suspend fun addTrackToPlaylist(playlistId: Int, trackId: Int) = playlistDao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId, trackId))
    suspend fun removeTrackFromPlaylist(playlistId: Int, trackId: Int) = playlistDao.removeTrackFromPlaylist(playlistId, trackId)
    fun getTracksForPlaylist(playlistId: Int): Flow<List<Track>> = playlistDao.getTracksForPlaylist(playlistId)
    
    suspend fun reorderPlaylistTracks(playlistId: Int, trackIds: List<Int>) {
        playlistDao.reorderPlaylistTracks(playlistId, trackIds)
    }

    suspend fun insertTrack(track: Track): Long = trackDao.insertTrack(track)
    suspend fun getTrackById(id: Long): Track? = trackDao.getTrackById(id)
    suspend fun getTrackByUri(uri: String): Track? = trackDao.getTrackByUri(uri)
    suspend fun updateFavorite(id: Int, isFavorite: Boolean) = trackDao.updateFavorite(id, isFavorite)
    suspend fun updatePinned(id: Int, isPinned: Boolean) = trackDao.updatePinned(id, isPinned)
    suspend fun updateCoverUrl(id: Int, coverUrl: String) = trackDao.updateCoverUrl(id, coverUrl)
    suspend fun updateLyrics(id: Int, lyrics: String) = trackDao.updateLyrics(id, lyrics)
    
    suspend fun deleteTrack(track: Track) {
        playlistDao.deleteTrackFromAllPlaylists(track.id)
        trackDao.deleteTrackById(track.id)
        if (track.storageType == "APP_PRIVATE") {
            runCatching {
                java.io.File(track.localFilePath).takeIf { it.exists() }?.delete()
            }
            val coverPath = track.coverUrl.removePrefix("file://").takeIf { it.isNotBlank() }
            if (coverPath != null) {
                runCatching {
                    val coverFile = java.io.File(coverPath)
                    val audioParent = java.io.File(track.localFilePath).parentFile?.parentFile
                    if (coverFile.name.startsWith("art_") && (audioParent == null || coverFile.canonicalPath.startsWith(audioParent.canonicalPath))) {
                        coverFile.delete()
                    }
                }
            }
        }
    }

    suspend fun updatePlaybackPosition(id: Int, position: Long) = trackDao.updatePlaybackPosition(id, position)
    
    suspend fun updateLastPlayed(id: Int, timestamp: Long) = trackDao.updateLastPlayed(id, timestamp)

    suspend fun pruneHistoryOlderThan(cutoffMs: Long): Int = trackDao.pruneHistoryOlderThan(cutoffMs)
}
