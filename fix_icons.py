import os
import re

def fix_file(path):
    with open(path, 'r') as f:
        content = f.read()

    content = content.replace("Icons.Default.ArrowBack", "Icons.AutoMirrored.Filled.ArrowBack")
    content = content.replace("Icons.Default.PlaylistPlay", "Icons.AutoMirrored.Filled.PlaylistPlay")
    content = content.replace("Icons.Default.QueueMusic", "Icons.AutoMirrored.Filled.QueueMusic")
    content = content.replace("Icons.Default.PlaylistAdd", "Icons.AutoMirrored.Filled.PlaylistAdd")
    content = content.replace("Icons.Default.VolumeDown", "Icons.AutoMirrored.Filled.VolumeDown")
    content = content.replace("Icons.Default.VolumeUp", "Icons.AutoMirrored.Filled.VolumeUp")
    content = content.replace("Divider(", "HorizontalDivider(")

    with open(path, 'w') as f:
        f.write(content)

for root, _, files in os.walk('app/src/main/java'):
    for f in files:
        if f.endswith('.kt'):
            fix_file(os.path.join(root, f))

