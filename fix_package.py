import os
for filename in ['app/src/main/java/com/example/ui/PlayerScreen.kt', 'app/src/main/java/com/example/ui/MiniPlayer.kt']:
    with open(filename, 'r') as f:
        lines = f.readlines()
    new_lines = []
    package_line = ""
    for line in lines:
        if line.startswith("package com.example.ui"):
            package_line = line
        else:
            new_lines.append(line)
    
    final_content = package_line + "".join(new_lines)
    with open(filename, 'w') as f:
        f.write(final_content)
