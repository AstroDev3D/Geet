with open("app/src/main/java/com/example/ui/components/SongActionMenu.kt", "r") as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    if line.startswith("import Icons."):
        continue
    new_lines.append(line)

text = "".join(new_lines)
text = text.replace("package com.example.ui.components", "package com.example.ui.components\nimport androidx.compose.material.icons.filled.Lock\nimport androidx.compose.material.icons.filled.LockOpen\n")

with open("app/src/main/java/com/example/ui/components/SongActionMenu.kt", "w") as f:
    f.write(text)
