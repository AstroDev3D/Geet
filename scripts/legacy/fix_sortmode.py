with open("app/src/main/java/com/example/ui/SortMode.kt", "r") as f:
    text = f.read()

text = text.replace("import androidx.compose.material.icons.rounded.Sort", "import androidx.compose.material.icons.automirrored.rounded.Sort\nimport androidx.compose.ui.platform.LocalFocusManager\nimport androidx.compose.ui.platform.LocalSoftwareKeyboardController")

text = text.replace("var expanded by remember { mutableStateOf(false) }\n    Box {", "var expanded by remember { mutableStateOf(false) }\n    val focusManager = LocalFocusManager.current\n    val keyboardController = LocalSoftwareKeyboardController.current\n    Box {")

text = text.replace(".clickable { expanded = true }", ".clickable { \n                    focusManager.clearFocus(force = true)\n                    keyboardController?.hide()\n                    expanded = true \n                }")

text = text.replace("Icons.Rounded.Sort", "Icons.AutoMirrored.Rounded.Sort")

with open("app/src/main/java/com/example/ui/SortMode.kt", "w") as f:
    f.write(text)
