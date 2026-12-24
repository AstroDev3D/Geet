import os

files = ["app/src/main/java/com/example/ui/components/LiquidGlassModifiers.kt", "app/src/main/java/com/example/ui/components/LiquidGlassToggle.kt"]

for fpath in files:
    with open(fpath, "r") as f:
        text = f.read()
    
    # Remove package and import from the very top if mixed up
    lines = text.split("\n")
    pkg_line = "package com.example.ui.components"
    new_lines = [pkg_line]
    for line in lines:
        if line.strip() != pkg_line:
            new_lines.append(line)
            
    with open(fpath, "w") as f:
        f.write("\n".join(new_lines))
        
