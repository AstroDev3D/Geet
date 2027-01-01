package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class CacheStats(
    val artworkBytes: Long,
    val lyricsBytes: Long,
    val temporaryBytes: Long,
    val totalBytes: Long
)

class CacheManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("cache_prefs", Context.MODE_PRIVATE)

    suspend fun getCacheStats(): CacheStats = withContext(Dispatchers.IO) {
        val artworkDir = File(context.cacheDir, "artwork")
        val lyricsDir = File(context.cacheDir, "lyrics")
        val tempDir = File(context.cacheDir, "tmp")

        val artworkBytes = getFolderSize(artworkDir)
        val lyricsBytes = getFolderSize(lyricsDir)
        val tempBytes = getFolderSize(tempDir)
        val coilBytes = getFolderSize(File(context.cacheDir, "image_cache"))

        val totalBytes = artworkBytes + lyricsBytes + tempBytes + coilBytes

        CacheStats(
            artworkBytes = artworkBytes + coilBytes,
            lyricsBytes = lyricsBytes,
            temporaryBytes = tempBytes,
            totalBytes = totalBytes
        )
    }

    private fun getFolderSize(file: File): Long {
        if (!file.exists()) return 0
        if (!file.isDirectory) return file.length()
        var size = 0L
        file.listFiles()?.forEach { child ->
            size += getFolderSize(child)
        }
        return size
    }

    suspend fun enforceCacheLimit() = withContext(Dispatchers.IO) {
        if (prefs.getBoolean("preserve_cache", false)) return@withContext
        val maxMb = prefs.getInt("max_cache_size_mb", 250).coerceAtLeast(10)
        val maxBytes = maxMb * 1024L * 1024L
        val dirs = listOf("tmp", "lyrics", "artwork", "image_cache")
            .map { File(context.cacheDir, it) }
        var total = dirs.sumOf { getFolderSize(it) }
        if (total <= maxBytes) return@withContext
        val files = dirs.flatMap { dir -> dir.walkTopDown().filter { it.isFile }.toList() }
            .sortedBy { it.lastModified() }
        for (f in files) {
            if (total <= maxBytes) break
            val len = f.length()
            if (f.delete()) total -= len
        }
    }

    suspend fun clearCache(respectPreserveFlag: Boolean = false) = withContext(Dispatchers.IO) {
        if (respectPreserveFlag && prefs.getBoolean("preserve_cache", false)) return@withContext
        File(context.cacheDir, "artwork").deleteRecursively()
        File(context.cacheDir, "lyrics").deleteRecursively()
        File(context.cacheDir, "tmp").deleteRecursively()
        File(context.cacheDir, "image_cache").deleteRecursively()
        // Clear legacy SharedPreferences lyrics cache if present.
        runCatching {
            context.getSharedPreferences("geet_online_lyrics_cache", Context.MODE_PRIVATE).edit().clear().apply()
        }
    }
}
