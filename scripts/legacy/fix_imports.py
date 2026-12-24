import re

def add_import(filename, import_stmt):
    with open(filename, "r") as f:
        text = f.read()
    if import_stmt not in text:
        text = text.replace("import com.example.ui.*", "import com.example.ui.*\n" + import_stmt)
    with open(filename, "w") as f:
        f.write(text)

add_import("app/src/main/java/com/example/MainActivity.kt", "import com.example.ui.components.bottomNavGlass")
add_import("app/src/main/java/com/example/ui/MiniPlayer.kt", "import com.example.ui.components.miniPlayerGlass")
