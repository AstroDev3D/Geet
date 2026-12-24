package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class Track(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val artist: String,
    val coverUrl: String,
    val localFilePath: String,
    val sourceUri: String? = null,
    val storageType: String = "APP_PRIVATE",
    val durationMs: Long,
    val isPodcast: Boolean = false,
    val downloadedAt: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val lyrics: String? = null,
    val album: String = "Unknown Album",
    val genre: String = "General",
    val mimeType: String? = null,
    val codec: String? = null,
    val sampleRate: Int? = null,
    val bitrate: Int? = null,
    val bitDepth: Int? = null,
    val channelCount: Int? = null,
    val lastPlaybackPositionMs: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val playCount: Int = 0
)
