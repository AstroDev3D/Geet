import re

path = "app/src/main/java/com/example/MainActivity.kt"
with open(path, "r") as f:
    content = f.read()

# Replace the layout structure
old_layout = """                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f)) {
                                NavHost"""

# We'll just write a whole new block for the Scaffold to replace everything.
# Let's locate the start of the Surface block.
