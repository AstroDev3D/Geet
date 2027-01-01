package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun getAllPlaylists(): Flow<List<Playlist>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: Playlist): Long

    @Query("UPDATE playlists SET name = :newName WHERE id = :playlistId")
    suspend fun updatePlaylistName(playlistId: Int, newName: String)

    @Query("UPDATE playlists SET customArtworkUri = :artworkUri WHERE id = :playlistId")
    suspend fun updatePlaylistArtwork(playlistId: Int, artworkUri: String?)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Int)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deletePlaylistTracks(playlistId: Int)

    @Query("DELETE FROM playlist_tracks WHERE trackId = :trackId")
    suspend fun deleteTrackFromAllPlaylists(trackId: Int)

    @Transaction
    suspend fun deletePlaylistAndTracks(playlistId: Int) {
        deletePlaylistTracks(playlistId)
        deletePlaylist(playlistId)
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrackToPlaylist(crossRef: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: Int, trackId: Int)

    @Query("SELECT t.* FROM tracks t INNER JOIN playlist_tracks pt ON t.id = pt.trackId WHERE pt.playlistId = :playlistId ORDER BY pt.sortOrder ASC")
    fun getTracksForPlaylist(playlistId: Int): Flow<List<Track>>

    @Query("UPDATE playlist_tracks SET sortOrder = :sortOrder WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun updateTrackSortOrder(playlistId: Int, trackId: Int, sortOrder: Long)

    @Transaction
    suspend fun reorderPlaylistTracks(playlistId: Int, trackIds: List<Int>) {
        trackIds.forEachIndexed { index, trackId ->
            updateTrackSortOrder(playlistId, trackId, index.toLong())
        }
    }

    @Query("SELECT playlistId FROM playlist_tracks WHERE trackId = :trackId")
    suspend fun getPlaylistIdsForTrack(trackId: Int): List<Int>
}
