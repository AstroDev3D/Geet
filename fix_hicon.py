import re

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "r") as f:
    text = f.read()

text = text.replace("Icons.Rounded.QueueMusic", "Icons.AutoMirrored.Rounded.QueueMusic")
text = text.replace("Icons.Rounded.Sort", "Icons.AutoMirrored.Rounded.Sort")

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "w") as f:
    f.write(text)
