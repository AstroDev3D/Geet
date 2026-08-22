import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

# Replace addTrackFromUri with addTracksFromUris
start_idx = content.find('fun addTrackFromUri')
end_idx = content.find('}', content.find('fun createPlaylist', start_idx))

new_function = """import android.media.MediaExtractor
import android.media.MediaFormat
import android.widget.Toast

    fun addTracksFromUris(context: Context, uris: List<Uri>, isPodcast: Boolean) {
        viewModelScope.launch {
            var successCount = 0
            var failCount = 0
            for (uri in uris) {
                val retriever = MediaMetadataRetriever()
                val extractor = MediaExtractor()
                try {
                    retriever.setDataSource(context, uri)
                    extractor.setDataSource(context, uri, null)
                    
                    var title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    if (title.isNullOrBlank()) {
                        val cursor = context.contentResolver.query(uri, null, null, null, null)
                        cursor?.use {
                            if (it.moveToFirst()) {
                                val displayNameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                                if (displayNameIndex != -1) {
                                    title = it.getString(displayNameIndex)
                                    title = title?.substringBeforeLast('.')
                                }
                            }
                        }
                    }
                    val finalTitle = title ?: "Unknown Audio"
                    val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Unknown Artist"
                    val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "Unknown Album"
                    val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE) ?: "General"
                    val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    val durationMs = durationStr?.toLongOrNull() ?: 180000L
                    
                    val embeddedLyrics = try {
                        retriever.extractMetadata(22)
                    } catch (e: Exception) {
                        null
                    }
                    val embeddedArtBytes = try {
                        retriever.embeddedPicture
                    } catch (e: Exception) {
                        null
                    }
                       
                    var extractedCoverUrl: String? = null
                    if (embeddedArtBytes != null) {
                        try {
                            val artFile = java.io.File(context.cacheDir, "art_${System.currentTimeMillis()}.jpg")
                            artFile.writeBytes(embeddedArtBytes)
                            extractedCoverUrl = artFile.toURI().toString()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                    val finalCoverUrl = extractedCoverUrl ?: if (isPodcast) "https://images.unsplash.com/photo-1589903308904-1010c2294adc?auto=format&fit=crop&q=80&w=600" else "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?auto=format&fit=crop&q=80&w=600"
                    
                    // Advanced Audio Metadata Extraction
                    var mimeType: String? = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                    var bitrate: Int? = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
                    var sampleRate: Int? = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()
                    } else null
                    var bitDepth: Int? = null

                    if (extractor.trackCount > 0) {
                        for (i in 0 until extractor.trackCount) {
                            val format = extractor.getTrackFormat(i)
                            val mime = format.getString(MediaFormat.KEY_MIME)
                            if (mime?.startsWith("audio/") == true) {
                                if (mimeType == null) mimeType = mime
                                if (sampleRate == null && format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                    sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                                }
                                if (bitrate == null && format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                                    bitrate = format.getInteger(MediaFormat.KEY_BIT_RATE)
                                }
                                if (format.containsKey("bits-per-sample")) {
                                    bitDepth = format.getInteger("bits-per-sample")
                                }
                                // also for FLAC it's sometimes different keys, or just use what we have
                                break
                            }
                        }
                    }
                    
                    // If codec name isn't apparent, derive from mimeType
                    val codec = mimeType?.substringAfter("audio/")?.uppercase()

                    val insertedId = repository.insertTrack(
                        Track(
                            title = finalTitle,
                            artist = artist,
                            coverUrl = finalCoverUrl,
                            localFilePath = uri.toString(),
                            durationMs = durationMs,
                            lyrics = embeddedLyrics,
                            isPodcast = isPodcast,
                            album = album,
                            genre = genre,
                            mimeType = mimeType,
                            codec = codec,
                            sampleRate = sampleRate,
                            bitrate = bitrate?.div(1000), // convert to kbps
                            bitDepth = bitDepth
                        )
                    )
                    
                    // We only want to play the first track automatically if there was nothing playing
                    if (successCount == 0 && _currentTrack.value == null) {
                        val newTrack = repository.getAllTracksFlow().value.find { it.id == insertedId.toInt() }
                        if (newTrack != null) playTrack(newTrack)
                    }
                    successCount++
                } catch (e: Exception) {
                    e.printStackTrace()
                    failCount++
                } finally {
                    try { retriever.release() } catch (e: Exception) {}
                    try { extractor.release() } catch (e: Exception) {}
                }
            }
            
            // Show toast message about the result
            launch(kotlinx.coroutines.Dispatchers.Main) {
                if (successCount > 0) {
                    val msg = if (failCount > 0) "$successCount tracks imported, $failCount failed" else "$successCount tracks imported"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                } else if (failCount > 0) {
                    Toast.makeText(context, "Failed to import tracks", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
"""

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content[:start_idx] + new_function + content[end_idx:])
