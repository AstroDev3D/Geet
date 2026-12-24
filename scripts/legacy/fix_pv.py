import re
with open("app/src/main/java/com/example/ui/PlayerViews.kt", "r") as f:
    text = f.read()

text = text.replace("@OptIn(ExperimentalMaterial3Api::class)\n@Composable\n\n@Composable\nfun QueueView", "@Composable\nfun QueueView")

text = text.replace("import androidx.compose.foundation.gestures.scrollBy", "import androidx.compose.foundation.gestures.scrollBy\nimport androidx.compose.ui.platform.LocalDensity")
text = text.replace("val density = LocalDensity.current", "val density = androidx.compose.ui.platform.LocalDensity.current")

# zIndex
text = text.replace("import androidx.compose.ui.zIndex", "")
text = text.replace(".zIndex(zIndex)", ".zIndex(zIndex)") # Needs import, so I'll add it properly
text = text.replace("import androidx.compose.ui.platform.LocalDensity", "import androidx.compose.ui.platform.LocalDensity\nimport androidx.compose.ui.zIndex.zIndex")

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "w") as f:
    f.write(text)
