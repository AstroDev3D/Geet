import re

with open('app/src/main/java/com/example/util/AudioMetadataExtractor.kt', 'r') as f:
    content = f.read()

# Update ExtractedMetadata
content = content.replace("val durationMs: Long\n    )", "val durationMs: Long,\n        val coverPath: String? = null\n    )")

# Update extractFromFile signature
content = content.replace("fun extractFromFile(file: File): ExtractedMetadata {", "fun extractFromFile(context: Context, file: File): ExtractedMetadata {")

# Update extractFromFile body to get art
art_code = """
        var coverPath: String? = null
        try {
            retriever.setDataSource(file.absolutePath)
            
            val art = retriever.embeddedPicture
            if (art != null && art.isNotEmpty()) {
                val artFile = java.io.File(context.filesDir, "art_${file.nameWithoutExtension}_${System.currentTimeMillis()}.jpg")
                java.io.FileOutputStream(artFile).use { fos ->
                    fos.write(art)
                }
                coverPath = artFile.absolutePath
            }
"""
content = content.replace("        try {\n            retriever.setDataSource(file.absolutePath)", art_code)

content = content.replace("genre = genre,\n            durationMs = durationMs\n        )", "genre = genre,\n            durationMs = durationMs,\n            coverPath = coverPath\n        )")

with open('app/src/main/java/com/example/util/AudioMetadataExtractor.kt', 'w') as f:
    f.write(content)

