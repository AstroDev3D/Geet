import re

with open("app/src/main/java/com/example/ui/EqualizerDialog.kt", "r") as f:
    text = f.read()

target = """                    Switch(
                        checked = eqState.isEnabled,
                        onCheckedChange = {
                            triggerHaptic()
                            trackViewModel.toggleEqualizer(it)
                        }
                    )"""

replacement = """                    com.example.ui.components.LiquidGlassToggle(
                        checked = eqState.isEnabled,
                        onCheckedChange = {
                            triggerHaptic()
                            trackViewModel.toggleEqualizer(it)
                        }
                    )"""

text = text.replace(target, replacement)

with open("app/src/main/java/com/example/ui/EqualizerDialog.kt", "w") as f:
    f.write(text)
