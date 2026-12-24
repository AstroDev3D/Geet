with open("app/src/main/java/com/example/ui/components/SongActionMenu.kt", "r") as f:
    text = f.read()

# It currently starts with imports before package
bad_prefix = "import androidx.compose.material.icons.filled.Lock\nimport androidx.compose.material.icons.filled.LockOpen\npackage com.example.ui.components"
good_prefix = "package com.example.ui.components\nimport androidx.compose.material.icons.filled.Lock\nimport androidx.compose.material.icons.filled.LockOpen"
text = text.replace(bad_prefix, good_prefix)

with open("app/src/main/java/com/example/ui/components/SongActionMenu.kt", "w") as f:
    f.write(text)
