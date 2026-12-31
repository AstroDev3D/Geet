package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackDao {
    @Query("SELECT * FROM tracks ORDER BY downloadedAt DESC")
    fun getAllTracks(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE isPodcast = 1 ORDER BY downloadedAt DESC")
    fun getAllPodcasts(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE isPodcast = 0 ORDER BY downloadedAt DESC")
    fun getAllMusic(): Flow<List<Track>>

    @Query("SELECT * FROM tracks WHERE title LIKE '%' || :query || '%' OR artist LIKE '%' || :query || '%' OR album LIKE '%' || :query || '%'")
    fun searchTracks(query: String): Flow<List<Track>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrack(track: Track): Long

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun getTrackById(id: Long): Track?

    @Query("SELECT * FROM tracks WHERE sourceUri = :uri LIMIT 1")
    suspend fun getTrackByUri(uri: String): Track?

    @Query("UPDATE tracks SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Int, isFavorite: Boolean)

    @Query("UPDATE tracks SET isPinned = :isPinned WHERE id = :id")
    suspend fun updatePinned(id: Int, isPinned: Boolean)

    @Query("UPDATE tracks SET lyrics = :lyrics WHERE id = :id")
    suspend fun updateLyrics(id: Int, lyrics: String)

    @Update
    suspend fun updateTrack(track: Track)

    @Query("UPDATE tracks SET coverUrl = :coverUrl WHERE id = :id")
    suspend fun updateCoverUrl(id: Int, coverUrl: String)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteTrackById(id: Int)
    @Query("UPDATE tracks SET lastPlaybackPositionMs = :position WHERE id = :id")
    suspend fun updatePlaybackPosition(id: Int, position: Long)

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

    @Query("SELECT * FROM tracks WHERE isPinned = 1 ORDER BY title ASC")
    fun getPinnedTracks(): Flow<List<Track>>

    @Query("UPDATE tracks SET lastPlayedAt = 0, playCount = 0 WHERE playCount > 0 AND lastPlayedAt > 0 AND lastPlayedAt < :cutoffMs")
    suspend fun pruneHistoryOlderThan(cutoffMs: Long): Int
}