import re

with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'r') as f:
    content = f.read()

target = "SettingsRow(Icons.Default.ColorLens, \"Dynamic Player Colors\", \"Use album art for player theme\")"
new_target = "SettingsRow(Icons.Default.ColorLens, \"Dynamic Player Colors\", \"Use album art for player theme\", onClick = { trackViewModel?.toggleDynamicColors() })"

content = content.replace(target, new_target)

with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'w') as f:
    f.write(content)
