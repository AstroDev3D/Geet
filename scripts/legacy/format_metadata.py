import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

# Generate dynamic metadata string
start_idx = content.find('// Audio quality metadata chip')
end_idx = content.find('Text(totalStr,', start_idx)

new_metadata_logic = """// Audio quality metadata chip
                val sampleRateText = currentTrack?.sampleRate?.let { "${it / 1000.0} kHz" }
                val bitrateText = currentTrack?.bitrate?.let { "$it kbps" }
                val bitDepthText = currentTrack?.bitDepth?.let { "$it-bit" }
                val codecText = currentTrack?.codec ?: currentTrack?.mimeType?.substringAfter("audio/")?.uppercase()
                
                val metadataParts = listOfNotNull(
                    sampleRateText,
                    bitDepthText ?: bitrateText,
                    codecText
                )
                val metadataText = if (metadataParts.isNotEmpty()) metadataParts.joinToString(" • ") else "Audio Format Unknown"

                Box(
                    modifier = Modifier
                        .background(secondaryControlBg, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = metadataText,
                        fontSize = 11.sp,
                        color = secondaryTextColor,
                        fontWeight = FontWeight.Medium
                    )
                }
                
                """

content = content[:start_idx] + new_metadata_logic + content[end_idx:]

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)
