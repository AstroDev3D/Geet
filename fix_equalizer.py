import re

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

old_eq = """    private fun applyEqualizerSettings() {
        try {
            if (nativeEqualizer == null) {
                nativeEqualizer = android.media.audiofx.Equalizer(0, 0)
            }
            val eq = nativeEqualizer ?: return
            
            eq.enabled = _equalizerState.value.isEnabled
            if (_equalizerState.value.isEnabled) {
                for (i in 0 until 5) {
                    val millibels = (_equalizerState.value.bands[i] * 100).toInt().toShort()
                    eq.setBandLevel(i.toShort(), millibels)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("GeetPlayback", "Failed to apply equalizer settings", e)
        }
    }"""

new_eq = """    private fun applyEqualizerSettings() {
        // Disabled native equalizer temporarily to ensure stability as requested.
        /* 
        try {
            if (nativeEqualizer == null) {
                nativeEqualizer = android.media.audiofx.Equalizer(0, 0)
            }
            val eq = nativeEqualizer ?: return
            
            eq.enabled = _equalizerState.value.isEnabled
            if (_equalizerState.value.isEnabled) {
                for (i in 0 until 5) {
                    val millibels = (_equalizerState.value.bands[i] * 100).toInt().toShort()
                    eq.setBandLevel(i.toShort(), millibels)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("GeetPlayback", "Failed to apply equalizer settings", e)
        }
        */
    }"""

content = content.replace(old_eq, new_eq)

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
