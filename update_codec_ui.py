import re

path = "app/src/main/java/com/example/ui/PlayerScreen.kt"
with open(path, "r") as f:
    content = f.read()

old_badge = """                val codecText = currentTrack?.codec ?: currentTrack?.mimeType?.substringAfter("audio/")?.uppercase()
                val isLossless = codecText?.contains("FLAC", ignoreCase = true) == true || codecText?.contains("ALAC", ignoreCase = true) == true || codecText?.contains("WAV", ignoreCase = true) == true
                val badgeText = if (isLossless) "$codecText • Lossless" else codecText ?: "Unknown" """

new_badge = """                val codecStr = currentTrack?.codec ?: currentTrack?.mimeType?.substringAfter("audio/")?.uppercase() ?: "Unknown"
                val sampleRateStr = currentTrack?.sampleRate?.let { " • ${it / 1000.0} kHz".replace(".0", "") } ?: ""
                val bitrateStr = currentTrack?.bitrate?.let { " • $it kbps" } ?: ""
                val bitDepthStr = if (codecStr.contains("FLAC", true)) currentTrack?.bitDepth?.let { " • $it-bit" } ?: "" else ""
                val badgeText = "$codecStr$bitDepthStr$bitrateStr$sampleRateStr" """

content = content.replace(old_badge, new_badge)

with open(path, "w") as f:
    f.write(content)
