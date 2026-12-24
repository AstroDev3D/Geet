import re

with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "r") as f:
    text = f.read()

replacement = """        Box(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(offsetX.roundToInt(), 0) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (offsetX < -100f) {
                            try {
                                view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                            } catch (e: Exception) {}
                            trackViewModel.playNext()
                        } else if (offsetX > 100f) {
                            try {
                                view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                            } catch (e: Exception) {}
                            trackViewModel.playPrevious()
                        }
                        offsetX = 0f
                    },
                    onDragCancel = {
                        offsetX = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        offsetX = (offsetX + dragAmount).coerceIn(-250f, 250f)
                    }
                )
            }
            .miniPlayerGlass(dynamicTintColor = dominantColorRaw, isReducedTransparency = false)
            .clickable { onNavigateToPlayer() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {"""

# Find the block and replace
pattern = re.compile(r'        Box\(\s*modifier = modifier\s*\.fillMaxWidth\(\)\s*\.height\(56\.dp\)\s*\.offset \{ IntOffset\(offsetX\.roundToInt\(\), 0\) \}.*?\.padding\(horizontal = 12\.dp, vertical = 8\.dp\)\s*\) \{', re.DOTALL)
new_text = pattern.sub(replacement, text)

with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "w") as f:
    f.write(new_text)

print("Replaced:", text != new_text)
