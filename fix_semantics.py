import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

import_str = "import androidx.compose.ui.semantics.Role\nimport androidx.compose.ui.semantics.role\nimport androidx.compose.ui.semantics.semantics\n"
if "import androidx.compose.ui.semantics.Role" not in content:
    content = content.replace("package com.example.ui", "package com.example.ui\n" + import_str)

old_animated_btn = """        modifier = modifier
            .scale(scale)
            .clickable("""

new_animated_btn = """        modifier = modifier
            .scale(scale)
            .semantics { role = Role.Button }
            .clickable("""

content = content.replace(old_animated_btn, new_animated_btn)

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)

