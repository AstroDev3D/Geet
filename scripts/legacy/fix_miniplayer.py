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
            .com.example.ui.components.miniPlayerGlass(dynamicTintColor = dominantColorRaw, isReducedTransparency = false)
            .clickable { onNavigateToPlayer() }
            .padding(horizontal = 12.dp)
    ) {"""

text = re.sub(r'        Box\(\n        modifier = modifier.*?\.padding\(horizontal = 12\.dp, vertical = 8\.dp\)\n    \) \{', replacement, text, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "w") as f:
    f.write(text)
