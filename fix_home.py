import re

with open("app/src/main/java/com/example/ui/HomeScreen.kt", "r") as f:
    text = f.read()

# Replace the outer Column + scrollState with LazyColumn
text = text.replace("import androidx.compose.foundation.rememberScrollState\n", "")
text = text.replace("import androidx.compose.foundation.verticalScroll\n", "import androidx.compose.foundation.lazy.LazyColumn\n")
text = text.replace("val scrollState = rememberScrollState()", "")

# We need to rewrite HomeScreen to use LazyColumn.
