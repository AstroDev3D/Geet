import re

def fix_file(filepath):
    with open(filepath, 'r') as f:
        lines = f.readlines()
    
    # We will just remove duplicate imports
    seen_imports = set()
    new_lines = []
    
    for line in lines:
        if line.startswith("import "):
            if line in seen_imports:
                continue # skip duplicate
            seen_imports.add(line)
        new_lines.append(line)
        
    with open(filepath, 'w') as f:
        f.writelines(new_lines)

fix_file('app/src/main/java/com/example/ui/PlayerScreen.kt')
fix_file('app/src/main/java/com/example/ui/MiniPlayer.kt')
fix_file('app/src/main/java/com/example/ui/PlayerSheets.kt')
