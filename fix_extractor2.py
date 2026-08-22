import re

with open('app/src/main/java/com/example/util/AudioMetadataExtractor.kt', 'r') as f:
    content = f.read()

content = content.replace("durationMs = durationMs,\n            coverPath = coverPath\n        )\n    }\n\n    fun extractFromFile(context: Context, file: File): ExtractedMetadata {", "durationMs = durationMs,\n            coverPath = null\n        )\n    }\n\n    fun extractFromFile(context: Context, file: File): ExtractedMetadata {")

with open('app/src/main/java/com/example/util/AudioMetadataExtractor.kt', 'w') as f:
    f.write(content)

