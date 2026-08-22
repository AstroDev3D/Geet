package com.example.data

import kotlinx.coroutines.flow.Flow
import java.io.File

class TrackRepository(
    private val trackDao: TrackDao,
    private val playlistDao: PlaylistDao
) {
    val allTracks: Flow<List<Track>> = trackDao.getAllTracks()
    val allPodcasts: Flow<List<Track>> = trackDao.getAllPodcasts()
    val allMusic: Flow<List<Track>> = trackDao.getAllMusic()
    val allPlaylists: Flow<List<Playlist>> = playlistDao.getAllPlaylists()

    fun searchTracks(query: String): Flow<List<Track>> = trackDao.searchTracks(query)

    suspend fun createPlaylist(name: String): Long {
        return playlistDao.insertPlaylist(Playlist(name = name))
    }

    suspend fun renamePlaylist(playlistId: Int, newName: String) {
        playlistDao.updatePlaylistName(playlistId, newName)
    }

    suspend fun updatePlaylistArtwork(playlistId: Int, artworkUri: String?) {
        playlistDao.updatePlaylistArtwork(playlistId, artworkUri)
    }

    suspend fun deletePlaylist(playlistId: Int) {
        playlistDao.deletePlaylistTracks(playlistId)
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Int, trackId: Int) {
        playlistDao.addTrackToPlaylist(PlaylistTrackCrossRef(playlistId, trackId))
    }

    suspend fun removeTrackFromPlaylist(playlistId: Int, trackId: Int) {
        playlistDao.removeTrackFromPlaylist(playlistId, trackId)
    }

    fun getTracksForPlaylist(playlistId: Int): Flow<List<Track>> {
        return playlistDao.getTracksForPlaylist(playlistId)
    }

    suspend fun insertTrack(track: Track): Long {
        return trackDao.insertTrack(track)
    }

    suspend fun getTrackById(id: Long): Track? {
        return trackDao.getTrackById(id)
    }

    suspend fun getTrackByUri(uri: String): Track? {
        return trackDao.getTrackByUri(uri)
    }

    suspend fun updateFavorite(id: Int, isFavorite: Boolean) {
        trackDao.updateFavorite(id, isFavorite)
    }

    suspend fun updateCoverUrl(id: Int, coverUrl: String) {
        trackDao.updateCoverUrl(id, coverUrl)
    }

    suspend fun updateLyrics(id: Int, lyrics: String) {
        trackDao.updateLyrics(id, lyrics)
    }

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
}
