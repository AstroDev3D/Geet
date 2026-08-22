import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

target = """            Text(
                text = "44.1 kHz • 889 kbps • FLAC",
                color = secondaryTextColor.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp
            )"""
            
new_target = """            val qualityParts = mutableListOf<String>()
            if (currentTrack?.sampleRate != null) {
                qualityParts.add("${currentTrack.sampleRate / 1000.0} kHz")
            }
            if (currentTrack?.bitDepth != null) {
                qualityParts.add("${currentTrack.bitDepth}-bit")
            } else if (currentTrack?.bitrate != null && currentTrack.bitrate > 0) {
                qualityParts.add("${currentTrack.bitrate / 1000} kbps")
            }
            if (currentTrack?.codec != null) {
                qualityParts.add(currentTrack.codec.uppercase())
            }
            val qualityText = if (qualityParts.isNotEmpty()) qualityParts.joinToString(" • ") else "AUDIO QUALITIES UNAVAILABLE"
            
            Text(
                text = qualityText,
                color = secondaryTextColor.copy(alpha = 0.7f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp
            )"""

content = content.replace(target, new_target)

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)
