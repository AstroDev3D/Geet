import re

filepath = 'app/src/main/java/com/example/ui/ImageColors.kt'
with open(filepath, 'r') as f:
    content = f.read()

replacement = """
            val dataObj = if (imageUrl.startsWith("file://")) java.io.File(imageUrl.removePrefix("file://")) else imageUrl
            val request = ImageRequest.Builder(context)
                .data(dataObj)
"""
content = content.replace("val request = ImageRequest.Builder(context)\n                .data(imageUrl)", replacement)

with open(filepath, 'w') as f:
    f.write(content)
