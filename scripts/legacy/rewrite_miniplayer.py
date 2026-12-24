import re
with open("app/src/main/java/com/example/ui/components/MiniPlayer.kt", "r") as f:
    text = f.read()

replacement = """
    // Use liquidGlassBackground
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (offsetX < -100f) trackViewModel.playNext()
                        else if (offsetX > 100f) trackViewModel.playPrevious()
                        offsetX = 0f
                    },
                    onDragCancel = { offsetX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        offsetX = (offsetX + dragAmount).coerceIn(-200f, 200f)
                    }
                )
            }
            .offset { IntOffset(offsetX.roundToInt(), 0) }
            .clip(RoundedCornerShape(16.dp))
            .liquidGlassBackground(isDark = isDark, shape = RoundedCornerShape(16.dp))
            .clickable(onClick = onNavigateToPlayer)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
"""

text = re.sub(r'Surface\(\s*color\s*=\s*MaterialTheme.*?Modifier\s*\.fillMaxSize\(\)\)\s*\{', replacement, text, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/components/MiniPlayer.kt", "w") as f:
    f.write(text)
