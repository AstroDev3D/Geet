with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    if line.startswith("import android.media.MediaExtractor") or line.startswith("import android.media.MediaFormat") or line.startswith("import android.widget.Toast"): continue
    new_lines.append(line)

final_content = "package com.example.ui\n" + \
    "import android.media.MediaExtractor\n" + \
    "import android.media.MediaFormat\n" + \
    "import android.widget.Toast\n" + \
    "".join(new_lines[1:]) # Skip the first line which is probably package com.example.ui

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'w') as f:
    f.write(final_content)
