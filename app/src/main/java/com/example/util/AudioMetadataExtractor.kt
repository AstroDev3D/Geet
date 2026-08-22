package com.example.util

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

object AudioMetadataExtractor {
    private const val TAG = "GeetMetadata"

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

    fun extractFromFile(context: Context, file: File): ExtractedMetadata {
        var title = file.nameWithoutExtension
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

            durationMs = (header.trackLength * 1000).toLong()
            codec = header.format
            try { bitrate = header.bitRateAsNumber.toInt() } catch (e: Exception) {}
            try { sampleRate = header.sampleRateAsNumber.toInt() } catch (e: Exception) {}
            try { bitDepth = header.bitsPerSample } catch (e: Exception) {}
            
            val channels = header.channels
            if (channels != null && channels.isNotEmpty()) {
                channelCount = try { channels.toInt() } catch (e: Exception) { 2 }
            }

            if (tag != null) {
                tag.getFirst(FieldKey.TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
                tag.getFirst(FieldKey.ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
                tag.getFirst(FieldKey.ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
                tag.getFirst(FieldKey.GENRE)?.takeIf { it.isNotBlank() }?.let { genre = it }
                tag.getFirst(FieldKey.LYRICS)?.takeIf { it.isNotBlank() }?.let { lyrics = it }

                val artwork = tag.firstArtwork
                if (artwork != null && artwork.binaryData != null) {
                    val artFile = File(context.filesDir, "art_${file.nameWithoutExtension}_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(artFile).use { fos ->
                        fos.write(artwork.binaryData)
                    }
                    coverPath = artFile.absolutePath
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "jaudiotagger failed for ${file.absolutePath}, falling back.", e)
        }

        // 2. MediaExtractor fallback for MimeType / Codec if missing
        try {
            val extractor = MediaExtractor()
            extractor.setDataSource(file.absolutePath)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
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
            extractor.release()
        } catch (e: Exception) {
            Log.w(TAG, "MediaExtractor fallback failed", e)
        }

        // 3. MediaMetadataRetriever fallback for basic metadata
        try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(file.absolutePath)
            if (durationMs == 0L) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { durationMs = it }
            }
            if (title == file.nameWithoutExtension) {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            }
            if (artist == "Unknown Artist") {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
            }
            if (album == "Unknown Album") {
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
            }
            if (coverPath == null) {
                val art = retriever.embeddedPicture
                if (art != null && art.isNotEmpty()) {
                    val artFile = File(context.filesDir, "art_${file.nameWithoutExtension}_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(artFile).use { fos -> fos.write(art) }
                    coverPath = artFile.absolutePath
                }
            }
            retriever.release()
        } catch (e: Exception) {
            Log.w(TAG, "MediaMetadataRetriever fallback failed", e)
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
        // Since jaudiotagger needs a File, we might copy the URI to a temp file
        // For now, try to get a file or copy it, or just use MediaExtractor
        var title = fileName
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

        // Try to copy to temp file for Jaudiotagger
        var tempFile: File? = null
        try {
            tempFile = File.createTempFile("geet_meta", ".tmp", context.cacheDir)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            }
            val fullMeta = extractFromFile(context, tempFile)
            tempFile.delete()
            return fullMeta
        } catch (e: Exception) {
            Log.e(TAG, "Failed to copy URI to temp file for metadata extraction", e)
            tempFile?.delete()
        }

        // Fallback if temp file failed
        try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let { title = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let { artist = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }?.let { album = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.takeIf { it.isNotBlank() }?.let { genre = it }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.takeIf { it.isNotBlank() }?.let { durationMs = it.toLongOrNull() ?: 0L }
            retriever.release()
        } catch (e: Exception) {
            Log.w(TAG, "MediaMetadataRetriever failed for URI: $uri", e)
        }

        try {
            val extractor = MediaExtractor()
            extractor.setDataSource(context, uri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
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
            extractor.release()
        } catch (e: Exception) {}

        return ExtractedMetadata(title, artist, album, genre, durationMs, coverPath, codec, mimeType, bitrate, sampleRate, channelCount, bitDepth, lyrics)
    }
}
