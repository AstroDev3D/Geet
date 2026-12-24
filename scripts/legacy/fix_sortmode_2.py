import re

with open("app/src/main/java/com/example/ui/SortMode.kt", "r") as f:
    text = f.read()

target = r'var expanded by remember \{ mutableStateOf\(false\) \}\s*Box \{'
replacement = r'''var expanded by remember { mutableStateOf(false) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    Box {'''
text = re.sub(target, replacement, text)

with open("app/src/main/java/com/example/ui/SortMode.kt", "w") as f:
    f.write(text)

