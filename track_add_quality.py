import re

with open('app/src/main/java/com/example/data/Track.kt', 'r') as f:
    content = f.read()

# Add codec, sampleRate, bitrate, bitDepth to Track entity
target = "val durationMs: Long = 0,"
new_target = """val durationMs: Long = 0,
    val codec: String? = null,
    val sampleRate: Int? = null,
    val bitrate: Int? = null,
    val bitDepth: Int? = null,"""
content = content.replace(target, new_target)

with open('app/src/main/java/com/example/data/Track.kt', 'w') as f:
    f.write(content)
