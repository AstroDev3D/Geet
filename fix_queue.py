import re

path = "app/src/main/java/com/example/ui/PlayerSheets.kt"
with open(path, "r") as f:
    content = f.read()

old_modal = """    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        modifier = Modifier.fillMaxHeight(0.85f)
    ) {"""

new_modal = """    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        modifier = Modifier.fillMaxHeight(0.85f),
        windowInsets = WindowInsets(0, 0, 0, 0)
    ) {"""
content = content.replace(old_modal, new_modal)

with open(path, "w") as f:
    f.write(content)
