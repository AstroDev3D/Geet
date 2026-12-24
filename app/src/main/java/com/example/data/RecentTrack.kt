package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_tracks")
data class RecentTrackEntity(
    @PrimaryKey
    val trackId: Int,
    val lastPlayedAt: Long,
    val playCount: Long
)
