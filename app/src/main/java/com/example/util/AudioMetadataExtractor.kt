package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

object AudioMetadataExtractor {
    private const val TAG = "GeetMetadata"
    private const val MAX_ARTWORK_BYTES = 8 * 1024 * 1024
    private const val MAX_ARTWORK_DIM_PX = 1200
    private const val MAX_META_TEMP_BYTES = 256L * 1024L * 1024L

    data class ExtractedMetadata(
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val durationMs: Long,
        val coverPath: String? = null,
        val codec: String? = null,
        val mimeType: String? = null,
        val bitrate: Int? = null,
        val sampleRate: Int? = null,
        val channelCount: Int? = null,
        val bitDepth: Int? = null,
        val lyrics: String? = null
    )

    fun extractFromFile(
        context: Context,
        file: File,
        fallbackTitle: String? = null,
    ): ExtractedMetadata {
        val defaultTitle = fallbackTitle?.takeIf { it.isNotBlank() } ?: file.nameWithoutExtension
        var title = defaultTitle
        var artist = "Unknown Artist"
        var album = "Unknown Album"
        var genre = "Unknown Genre"
        var durationMs = 0L
        var coverPath: String? = null
        var codec: String? = null
        var mimeType: String? = null
        var bitrate: Int? = null
        var sampleRate: Int? = null
        var channelCount: Int? = null
        var bitDepth: Int? = null
        var lyrics: String? = null

        // 1. jaudiotagger parsing
        try {
            val audioFile = AudioFileIO.read(file)
            val header = audioFile.audioHeader
            val tag = audioFile.tag

            durationMs = (header.trackLength * 1000).toLong().coerceAtLeast(0L)
            codec = header.format
            runCatching { bitrate = header.bitRateAsNumber.toInt() }
            runCatching { sampleRate = header.sampleRateAsNumber.toInt() }
            runCatching { bitDepth = header.bitsPerSample }

            val channels = header.channels
            if (!channels.isNullOrBlank()) {
                channelCount = channels.toIntOrNull()
                    ?: if (channels.contains("mono", ignoreCase = true)) 1 else 2
            }

            if (tag != null) {
                tag.getFirst(FieldKey.TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
                tag.getFirst(FieldKey.ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
                tag.getFirst(FieldKey.ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
                tag.getFirst(FieldKey.GENRE)?.takeIf { it.isNotBlank() }?.let { genre = it }
                tag.getFirst(FieldKey.LYRICS)?.takeIf { it.isNotBlank() }?.let { lyrics = it }

                val artwork = tag.firstArtwork
                val rawArt = artwork?.binaryData
                if (rawArt != null && rawArt.isNotEmpty()) {
                    coverPath = saveBoundedArtwork(context, file.absolutePath, rawArt, artwork.mimeType)
                }
            }
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "OOM reading tags for ${file.name}", e)
        } catch (e: Exception) {
            Log.w(TAG, "jaudiotagger failed for ${file.absolutePath}, falling back.", e)
        }

        // 2. MediaExtractor fallback for MimeType / Codec if missing
        val fileExtractor = MediaExtractor()
        try {
            fileExtractor.setDataSource(file.absolutePath)
            for (i in 0 until fileExtractor.trackCount) {
                val format = fileExtractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME)
                if (mime?.startsWith("audio/") == true) {
                    mimeType = mime
                    if (sampleRate == null && format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (channelCount == null && format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }
                    if (codec == null) {
                        codec = mime.removePrefix("audio/").uppercase()
                    }
                    if (bitrate == null && format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                        bitrate = format.getInteger(MediaFormat.KEY_BIT_RATE) / 1000
                    }
                    break
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "MediaExtractor fallback failed", e)
        } finally {
            runCatching { fileExtractor.release() }
        }

        // 3. MediaMetadataRetriever fallback for basic metadata
        val fileRetriever = MediaMetadataRetriever()
        try {
            fileRetriever.setDataSource(file.absolutePath)
            if (durationMs == 0L) {
                fileRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { durationMs = it }
            }
            if (title == defaultTitle) {
                fileRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            }
            if (artist == "Unknown Artist") {
                fileRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
            }
            if (album == "Unknown Album") {
                fileRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
            }
            if (coverPath == null) {
                val art = fileRetriever.embeddedPicture
                if (art != null && art.isNotEmpty()) {
                    coverPath = saveBoundedArtwork(context, file.absolutePath, art, null)
                }
            }
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "OOM reading embedded picture for ${file.name}", e)
        } catch (e: Exception) {
            Log.w(TAG, "MediaMetadataRetriever fallback failed", e)
        } finally {
            runCatching { fileRetriever.release() }
        }

        return ExtractedMetadata(
            title = title,
            artist = artist,
            album = album,
            genre = genre,
            durationMs = durationMs,
            coverPath = coverPath,
            codec = codec,
            mimeType = mimeType,
            bitrate = bitrate,
            sampleRate = sampleRate,
            channelCount = channelCount,
            bitDepth = bitDepth,
            lyrics = lyrics
        )
    }

    fun extract(context: Context, uri: Uri, fileName: String): ExtractedMetadata {
        val fallbackTitle = fileName.substringBeforeLast('.').ifBlank { fileName }
        var title = fallbackTitle
        var artist = "Unknown Artist"
        var album = "Unknown Album"
        var genre = "Unknown Genre"
        var durationMs = 0L
        var coverPath: String? = null
        var codec: String? = null
        var mimeType: String? = null
        var bitrate: Int? = null
        var sampleRate: Int? = null
        var channelCount: Int? = null
        var bitDepth: Int? = null
        var lyrics: String? = null

        val ext = fileName.substringAfterLast('.', "")
            .lowercase()
            .takeIf { it.matches(Regex("[a-z0-9]{2,5}")) }
            ?.let { ".$it" }
            ?: ".audio"

        // Try to copy to temp file preserving extension for jaudiotagger (bounded size).
        var tempFile: File? = null
        try {
            val stream = context.contentResolver.openInputStream(uri)
            if (stream != null) {
                tempFile = File.createTempFile("geet_meta", ext, context.cacheDir)
                var totalBytes = 0L
                val buf = ByteArray(64 * 1024)
                var exceeded = false
                stream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            val read = input.read(buf)
                            if (read < 0) break
                            totalBytes += read
                            if (totalBytes > MAX_META_TEMP_BYTES) {
                                exceeded = true
                                break
                            }
                            output.write(buf, 0, read)
                        }
                    }
                }
                if (!exceeded && totalBytes > 0L) {
                    return extractFromFile(context, tempFile, fallbackTitle = fallbackTitle)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy URI to temp file for metadata extraction", e)
        } finally {
            tempFile?.delete()
        }

        // Fallback if temp file skipped/failed
        val uriRetriever = MediaMetadataRetriever()
        try {
            uriRetriever.setDataSource(context, uri)
            uriRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            uriRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
            uriRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
            uriRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.takeIf { it.isNotBlank() }?.let { genre = it }
            uriRetriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.takeIf { it.isNotBlank() }?.let { durationMs = it.toLongOrNull() ?: 0L }
            val art = uriRetriever.embeddedPicture
            if (art != null && art.isNotEmpty()) {
                coverPath = saveBoundedArtwork(context, uri.toString(), art, null)
            }
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "OOM reading URI embedded picture for $uri", e)
        } catch (e: Exception) {
            Log.w(TAG, "MediaMetadataRetriever failed for URI: $uri", e)
        } finally {
            runCatching { uriRetriever.release() }
        }

        val uriExtractor = MediaExtractor()
        try {
            uriExtractor.setDataSource(context, uri, null)
            for (i in 0 until uriExtractor.trackCount) {
                val format = uriExtractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME)
                if (mime?.startsWith("audio/") == true) {
                    mimeType = mime
                    if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    if (format.containsKey(MediaFormat.KEY_BIT_RATE)) bitrate = format.getInteger(MediaFormat.KEY_BIT_RATE) / 1000
                    codec = mime.removePrefix("audio/").uppercase()
                    break
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "MediaExtractor failed for URI: $uri", e)
        } finally {
            runCatching { uriExtractor.release() }
        }

        return ExtractedMetadata(title, artist, album, genre, durationMs, coverPath, codec, mimeType, bitrate, sampleRate, channelCount, bitDepth, lyrics)
    }

    private fun saveBoundedArtwork(
        context: Context,
        key: String,
        rawBytes: ByteArray,
        declaredMime: String?,
    ): String? {
        if (rawBytes.size > MAX_ARTWORK_BYTES) {
            Log.w(TAG, "Skipping oversized artwork (${rawBytes.size} bytes) for $key")
            return null
        }
        val hash = sha256Prefix(key)
        val mimeLower = declaredMime?.lowercase().orEmpty()
        val rawExt = when {
            mimeLower.contains("png") -> "png"
            mimeLower.contains("webp") -> "webp"
            else -> "jpg"
        }
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val needsDownsample = bounds.outWidth > MAX_ARTWORK_DIM_PX || bounds.outHeight > MAX_ARTWORK_DIM_PX
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@runCatching null
            }
            if (!needsDownsample && rawBytes.size <= 2 * 1024 * 1024) {
                val artFile = File(context.filesDir, "art_${hash}.$rawExt")
                val tmp = File(context.filesDir, "art_${hash}.$rawExt.tmp")
                FileOutputStream(tmp).use { it.write(rawBytes) }
                if (!tmp.renameTo(artFile)) {
                    tmp.copyTo(artFile, overwrite = true)
                    tmp.delete()
                }
                return@runCatching artFile.absolutePath
            }
            var sample = 1
            while (bounds.outWidth / sample > MAX_ARTWORK_DIM_PX || bounds.outHeight / sample > MAX_ARTWORK_DIM_PX) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts) ?: return@runCatching null
            val artFile = File(context.filesDir, "art_${hash}.jpg")
            val tmp = File(context.filesDir, "art_${hash}.jpg.tmp")
            try {
                FileOutputStream(tmp).use { fos ->
                    decoded.compress(Bitmap.CompressFormat.JPEG, 88, fos)
                }
                if (!tmp.renameTo(artFile)) {
                    tmp.copyTo(artFile, overwrite = true)
                    tmp.delete()
                }
            } finally {
                decoded.recycle()
            }
            artFile.absolutePath
        }.getOrNull()
    }

    private fun sha256Prefix(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(10).joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }
    }
}
