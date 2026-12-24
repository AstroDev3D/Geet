with open("app/src/main/java/com/example/ui/PlayerViews.kt", "r") as f:
    text = f.read()

imports = """
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.zIndex.zIndex
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.platform.LocalDensity
"""

text = text.replace("package com.example.ui", "package com.example.ui\n" + imports)

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "w") as f:
    f.write(text)


with open("app/src/main/java/com/example/ui/components/SongActionMenu.kt", "r") as f:
    sam = f.read()

# Fix Unresolved reference 'Icons' because Icons was probably messed up
sam_imports = """
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
"""

sam = sam.replace("package com.example.ui.components\nimport androidx.compose.material.icons.filled.Lock\nimport androidx.compose.material.icons.filled.LockOpen", "package com.example.ui.components\n" + sam_imports)

with open("app/src/main/java/com/example/ui/components/SongActionMenu.kt", "w") as f:
    f.write(sam)

