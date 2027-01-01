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
    private val appContext = context.applicationContext ?: context
    private val historyFile = File(appContext.filesDir, "play_history.json")
    private val tempFile = File(appContext.filesDir, "play_history.json.tmp")
    private val mutex = Mutex()

    suspend fun loadHistory(): List<PlayHistoryEntry> = withContext(Dispatchers.IO) {
        mutex.withLock { loadHistoryInternal() }
    }

    suspend fun writeHistory(entries: List<PlayHistoryEntry>) = withContext(Dispatchers.IO) {
        mutex.withLock { writeHistoryInternal(entries) }
    }

    suspend fun addPlayEvent(entry: PlayHistoryEntry) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val history = loadHistoryInternal().toMutableList()
            val last = history.firstOrNull()
            val delta = System.currentTimeMillis() - (last?.timestamp ?: 0L)
            if (last?.songId == entry.songId && delta in 0L until 10_000L) {
                return@withLock
            }
            history.add(0, entry)
            writeHistoryInternal(history.take(5000))
        }
    }

    private fun writeHistoryInternal(entries: List<PlayHistoryEntry>) {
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
        tempFile.writeText(array.toString())
        if (!tempFile.renameTo(historyFile)) {
            tempFile.copyTo(historyFile, overwrite = true)
            tempFile.delete()
        }
    }

    private fun loadHistoryInternal(): List<PlayHistoryEntry> {
        if (!historyFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(historyFile.readText())
            buildList(array.length()) {
                for (index in 0 until array.length()) {
                    val obj = array.optJSONObject(index) ?: continue
                    val songId = obj.optLong("songId", -1L)
                    val title = obj.optString("title", "")
                    if (songId < 0L || title.isBlank()) continue
                    add(
                        PlayHistoryEntry(
                            songId = songId,
                            title = title,
                            artist = obj.optString("artist", ""),
                            album = obj.optString("album", ""),
                            timestamp = obj.optLong("timestamp", 0L),
                            duration = obj.optLong("duration", 0L).coerceAtLeast(0L),
                            artworkUri = obj.optString("artworkUri").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun removeEntry(songId: Long, timestamp: Long): List<PlayHistoryEntry> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val remaining = loadHistoryInternal().filterNot { it.songId == songId && it.timestamp == timestamp }
            writeHistoryInternal(remaining)
            remaining
        }
    }

    suspend fun removeAllPlaysOf(songId: Long): List<PlayHistoryEntry> = withContext(Dispatchers.IO) {
        mutex.withLock {
            val remaining = loadHistoryInternal().filterNot { it.songId == songId }
            writeHistoryInternal(remaining)
            remaining
        }
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (historyFile.exists()) historyFile.delete()
            if (tempFile.exists()) tempFile.delete()
        }
    }
}
