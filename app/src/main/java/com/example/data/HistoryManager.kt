package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class PlayHistoryEntry(
    val songId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val timestamp: Long,
    val duration: Long,
    val artworkUri: String? = null
)

class HistoryManager(context: Context) {
    private val historyFile = File(context.filesDir, "play_history.json")
    private val mutex = Mutex()

    suspend fun loadHistory(): List<PlayHistoryEntry> = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!historyFile.exists()) return@withContext emptyList()
            runCatching {
                val array = JSONArray(historyFile.readText())
                List(array.length()) { index ->
                    val obj = array.getJSONObject(index)
                    PlayHistoryEntry(
                        songId = obj.getLong("songId"),
                        title = obj.getString("title"),
                        artist = obj.getString("artist"),
                        album = obj.getString("album"),
                        timestamp = obj.getLong("timestamp"),
                        duration = obj.getLong("duration"),
                        artworkUri = obj.optString("artworkUri").takeIf { it.isNotBlank() }
                    )
                }
            }.getOrDefault(emptyList())
        }
    }

    suspend fun writeHistory(entries: List<PlayHistoryEntry>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val array = JSONArray()
            entries.forEach {
                array.put(JSONObject().apply {
                    put("songId", it.songId)
                    put("title", it.title)
                    put("artist", it.artist)
                    put("album", it.album)
                    put("timestamp", it.timestamp)
                    put("duration", it.duration)
                    put("artworkUri", it.artworkUri ?: "")
                })
            }
            historyFile.writeText(array.toString())
        }
    }

    suspend fun addPlayEvent(entry: PlayHistoryEntry) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val history = loadHistoryInternal().toMutableList()
            val last = history.firstOrNull()
            
            if (last?.songId == entry.songId && System.currentTimeMillis() - last.timestamp < 10_000L) {
                return@withLock
            }
            
            history.add(0, entry)
            val trimmed = history.take(5000)
            
            val array = JSONArray()
            trimmed.forEach {
                array.put(JSONObject().apply {
                    put("songId", it.songId)
                    put("title", it.title)
                    put("artist", it.artist)
                    put("album", it.album)
                    put("timestamp", it.timestamp)
                    put("duration", it.duration)
                    put("artworkUri", it.artworkUri ?: "")
                })
            }
            historyFile.writeText(array.toString())
        }
    }

    private fun loadHistoryInternal(): List<PlayHistoryEntry> {
        if (!historyFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(historyFile.readText())
            List(array.length()) { index ->
                val obj = array.getJSONObject(index)
                PlayHistoryEntry(
                    songId = obj.getLong("songId"),
                    title = obj.getString("title"),
                    artist = obj.getString("artist"),
                    album = obj.getString("album"),
                    timestamp = obj.getLong("timestamp"),
                    duration = obj.getLong("duration"),
                    artworkUri = obj.optString("artworkUri").takeIf { it.isNotBlank() }
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun removeEntry(songId: Long, timestamp: Long): List<PlayHistoryEntry> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val remaining = loadHistoryInternal().filterNot { it.songId == songId && it.timestamp == timestamp }
            
            val array = JSONArray()
            remaining.forEach {
                array.put(JSONObject().apply {
                    put("songId", it.songId)
                    put("title", it.title)
                    put("artist", it.artist)
                    put("album", it.album)
                    put("timestamp", it.timestamp)
                    put("duration", it.duration)
                    put("artworkUri", it.artworkUri ?: "")
                })
            }
            historyFile.writeText(array.toString())
            remaining
        }
    }

    suspend fun removeAllPlaysOf(songId: Long): List<PlayHistoryEntry> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val remaining = loadHistoryInternal().filterNot { it.songId == songId }
            
            val array = JSONArray()
            remaining.forEach {
                array.put(JSONObject().apply {
                    put("songId", it.songId)
                    put("title", it.title)
                    put("artist", it.artist)
                    put("album", it.album)
                    put("timestamp", it.timestamp)
                    put("duration", it.duration)
                    put("artworkUri", it.artworkUri ?: "")
                })
            }
            historyFile.writeText(array.toString())
            remaining
        }
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (historyFile.exists()) historyFile.delete()
        }
    }
}
