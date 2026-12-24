import re

with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "r") as f:
    text = f.read()

text = text.replace("@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)\n@Composable\n@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)\n@Composable", "@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)\n@Composable")

text = text.replace("import androidx.activity.compose.BackHandlerpackage", "package")

with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "w") as f:
    f.write(text)

