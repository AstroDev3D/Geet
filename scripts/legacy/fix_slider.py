import re

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "r") as f:
    text = f.read()

target = """            Slider(value = currentVolume, onValueChange = onVolumeChange, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = primaryTextColor, activeTrackColor = primaryTextColor, inactiveTrackColor = controlBgColor))"""

replacement = """            com.example.ui.components.LiquidGlassVolumeSlider(
                value = currentVolume,
                onValueChange = onVolumeChange,
                modifier = Modifier.weight(1f)
            )"""

text = text.replace(target, replacement)

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "w") as f:
    f.write(text)
