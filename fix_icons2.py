import os
import re

def fix_file(path):
    with open(path, 'r') as f:
        content = f.read()

    content = content.replace("Icons.AutoMirrored.Filled.ArrowBack", "Icons.Default.ArrowBack")
    content = content.replace("Icons.AutoMirrored.Filled.PlaylistPlay", "Icons.Default.PlaylistPlay")
    content = content.replace("Icons.AutoMirrored.Filled.QueueMusic", "Icons.Default.QueueMusic")
    content = content.replace("Icons.AutoMirrored.Filled.PlaylistAdd", "Icons.Default.PlaylistAdd")
    content = content.replace("Icons.AutoMirrored.Filled.VolumeDown", "Icons.Default.VolumeDown")
    content = content.replace("Icons.AutoMirrored.Filled.VolumeUp", "Icons.Default.VolumeUp")
    content = content.replace("HorizontalHorizontalDivider", "HorizontalDivider")

    with open(path, 'w') as f:
        f.write(content)

for root, _, files in os.walk('app/src/main/java'):
    for f in files:
        if f.endswith('.kt'):
            fix_file(os.path.join(root, f))

