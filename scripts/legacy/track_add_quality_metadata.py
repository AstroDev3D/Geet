import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    content = f.read()

target = """                val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: fileName
                val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Unknown Artist"
                val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "Unknown Album"
                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                val duration = durationStr?.toLongOrNull() ?: 0L"""

new_target = """                val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: fileName
                val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Unknown Artist"
                val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: "Unknown Album"
                val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                val duration = durationStr?.toLongOrNull() ?: 0L
                val mimeType = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                val bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
                
                var codec: String? = mimeType?.substringAfterLast('/')?.uppercase()
                var sampleRate: Int? = null
                var bitDepth: Int? = null
                
                try {
                    val extractor = android.media.MediaExtractor()
                    extractor.setDataSource(context, uri, null)
                    val format = extractor.getTrackFormat(0)
                    
                    if (format.containsKey(android.media.MediaFormat.KEY_MIME)) {
                        val trackMime = format.getString(android.media.MediaFormat.KEY_MIME)
                        if (trackMime != null) {
                            codec = trackMime.substringAfterLast('/').uppercase()
                            if (codec == "MPEG") codec = "MP3"
                            else if (codec == "MP4A-LATM") codec = "AAC"
                        }
                    }
                    if (format.containsKey(android.media.MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRate = format.getInteger(android.media.MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (format.containsKey("bits-per-sample")) {
                        bitDepth = format.getInteger("bits-per-sample")
                    } else if (format.containsKey(android.media.MediaFormat.KEY_PCM_ENCODING)) {
                        val encoding = format.getInteger(android.media.MediaFormat.KEY_PCM_ENCODING)
                        bitDepth = when(encoding) {
                            android.media.AudioFormat.ENCODING_PCM_8BIT -> 8
                            android.media.AudioFormat.ENCODING_PCM_16BIT -> 16
                            android.media.AudioFormat.ENCODING_PCM_24BIT_PACKED -> 24
                            android.media.AudioFormat.ENCODING_PCM_32BIT -> 32
                            android.media.AudioFormat.ENCODING_PCM_FLOAT -> 32
                            else -> null
                        }
                    }
                    extractor.release()
                } catch (e: Exception) {
                    e.printStackTrace()
                }"""
content = content.replace(target, new_target)

target_track = """                val newTrack = Track(
                    title = title,
                    artist = artist,
                    coverUrl = coverFile.absolutePath,
                    localFilePath = destinationFile.absolutePath,
                    durationMs = duration,
                    isPodcast = isPodcast,
                    album = album,
                    lyrics = lyrics
                )"""
new_target_track = """                val newTrack = Track(
                    title = title,
                    artist = artist,
                    coverUrl = coverFile.absolutePath,
                    localFilePath = destinationFile.absolutePath,
                    durationMs = duration,
                    isPodcast = isPodcast,
                    album = album,
                    lyrics = lyrics,
                    codec = codec,
                    sampleRate = sampleRate,
                    bitrate = bitrate,
                    bitDepth = bitDepth
                )"""
content = content.replace(target_track, new_target_track)

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(content)
