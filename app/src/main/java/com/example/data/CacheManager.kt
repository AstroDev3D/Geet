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

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        File(context.cacheDir, "artwork").deleteRecursively()
        File(context.cacheDir, "lyrics").deleteRecursively()
        File(context.cacheDir, "tmp").deleteRecursively()
        File(context.cacheDir, "image_cache").deleteRecursively()
    }
}
