package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentTrackDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(recentTrack: RecentTrackEntity)

    @Query("SELECT * FROM recent_tracks WHERE trackId = :trackId")
    suspend fun getRecentTrackById(trackId: Int): RecentTrackEntity?

    @Query("SELECT t.* FROM tracks t INNER JOIN recent_tracks r ON t.id = r.trackId ORDER BY r.lastPlayedAt DESC")
    fun getRecentTracksByDateDesc(): Flow<List<Track>>

    @Query("SELECT t.* FROM tracks t INNER JOIN recent_tracks r ON t.id = r.trackId ORDER BY t.title COLLATE NOCASE ASC")
    fun getRecentTracksByNameAsc(): Flow<List<Track>>

    @Query("SELECT t.* FROM tracks t INNER JOIN recent_tracks r ON t.id = r.trackId ORDER BY t.title COLLATE NOCASE DESC")
    fun getRecentTracksByNameDesc(): Flow<List<Track>>
    
    @Query("DELETE FROM recent_tracks WHERE trackId = :trackId")
    suspend fun deleteRecentTrack(trackId: Int)
}
