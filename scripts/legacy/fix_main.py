with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    lines = f.readlines()

new_lines = []
imports_to_add = [
    "import androidx.compose.ui.graphics.rememberGraphicsLayer\n",
    "import androidx.compose.ui.graphics.layer.drawLayer\n",
    "import androidx.compose.runtime.CompositionLocalProvider\n",
    "import com.example.ui.components.LocalBackgroundLayer\n",
    "import androidx.compose.ui.draw.drawWithContent\n"
]

package_found = False
# We will collect everything except our added imports at the top, then put them right after package
for line in lines:
    if line in imports_to_add and not package_found:
        continue # skip them from the very top
    
    new_lines.append(line)
    if line.startswith("package com.example"):
        package_found = True
        new_lines.append("\n")
        new_lines.extend(imports_to_add)

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.writelines(new_lines)

print("Fixed MainActivity.kt imports")
