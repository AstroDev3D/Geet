import re

with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'r') as f:
    content = f.read()

target = "SettingsRow(Icons.Default.SpeakerGroup, \"Crossfade\", \"Blend tracks together seamlessly\")"
new_target = "SettingsRow(Icons.Default.SpeakerGroup, \"Crossfade\", \"Blend tracks together seamlessly\", onClick = { trackViewModel?.toggleCrossfade() })"

content = content.replace(target, new_target)

with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'w') as f:
    f.write(content)
