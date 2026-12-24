import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    text = f.read()

# Replace _useCrossfade
if 'private val _useCrossfade = MutableStateFlow(false)' in text:
    text = text.replace('private val _useCrossfade = MutableStateFlow(false)\n    val useCrossfade: StateFlow<Boolean> = _useCrossfade.asStateFlow()', 
                        'private val playbackPrefs = com.example.data.PlaybackPreferences(application)\n    val useCrossfade: StateFlow<Boolean> = playbackPrefs.crossfadeEnabled')

text = re.sub(r'fun toggleCrossfade\(\) \{\s*_useCrossfade.value = !_useCrossfade.value\s*\}', 'fun toggleCrossfade() { playbackPrefs.setCrossfadeEnabled(!useCrossfade.value) }', text)
text = text.replace('_useCrossfade.value', 'useCrossfade.value')

# Fix save history
text = text.replace('repository.updateLastPlayed(track.id, System.currentTimeMillis())', 
                    'if (playbackPrefs.saveMusicHistory.value) { repository.updateLastPlayed(track.id, System.currentTimeMillis()) }')

# Replace hardcoded delay in crossfade
# 500ms fade out is: for (i in 20 downTo 1) ... delay(25)
# Let's read crossfadeDurationMs
# Duration = playbackPrefs.crossfadeDurationMs.value
# steps = 20
# delay = Duration / 20

text = text.replace('delay(25) // 500ms fade out', 'delay((playbackPrefs.crossfadeDurationMs.value / 20).toLong())')
text = text.replace('delay(25) // 500ms fade in', 'delay((playbackPrefs.crossfadeDurationMs.value / 20).toLong())')

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(text)

