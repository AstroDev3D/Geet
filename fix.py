with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

# Fix PlayerScreen
# Remove the bad imports that were injected inside the file
# Find where the imports were injected
content = content.replace("import androidx.compose.material.icons.filled.VolumeUp\nimport androidx.compose.material.icons.filled.VolumeDown\nimport androidx.compose.material.icons.filled.KeyboardArrowDown\n@Composable\nfun PlayerScreen", "@Composable\nfun PlayerScreen")

# Add them to the top
content = "import androidx.compose.material.icons.filled.VolumeUp\nimport androidx.compose.material.icons.filled.VolumeDown\nimport androidx.compose.material.icons.filled.KeyboardArrowDown\n" + content

# Fix KeyboardArrowDown
content = content.replace("Icons.AutoMirrored.Filled.KeyboardArrowDown", "Icons.Default.KeyboardArrowDown")

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)

with open('app/src/main/java/com/example/ui/MiniPlayer.kt', 'r') as f:
    content = f.read()

content = "import androidx.compose.foundation.shape.CircleShape\nimport androidx.compose.material.icons.filled.SkipPrevious\n" + content

content = content.replace("androidx.compose.material.icons.Icons.Default.SkipPrevious", "Icons.Default.SkipPrevious")

with open('app/src/main/java/com/example/ui/MiniPlayer.kt', 'w') as f:
    f.write(content)
