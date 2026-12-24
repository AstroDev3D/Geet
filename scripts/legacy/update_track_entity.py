import re

path = "app/src/main/java/com/example/data/Track.kt"
with open(path, "r") as f:
    content = f.read()

old_fields = """    val durationMs: Long,
    val coverPath: String? = null,
    val isDownloaded: Boolean = false,
    val sourceUri: String? = null"""

new_fields = """    val durationMs: Long,
    val coverPath: String? = null,
    val isDownloaded: Boolean = false,
    val sourceUri: String? = null,
    val codec: String? = null,
    val mimeType: String? = null,
    val bitrate: Int? = null,
    val sampleRate: Int? = null,
    val channelCount: Int? = null,
    val bitDepth: Int? = null,
    val lyrics: String? = null"""

if new_fields not in content:
    content = content.replace(old_fields, new_fields)
    with open(path, "w") as f:
        f.write(content)
