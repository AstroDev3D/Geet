import sys

with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "r") as f:
    text = f.read()

target = """        Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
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
            .clip(RoundedCornerShape(percent = 50))
            .background(baseBgColor)
            .clickable { onNavigateToPlayer() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {"""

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

if target in text:
    text = text.replace(target, replacement)
    with open("app/src/main/java/com/example/ui/MiniPlayer.kt", "w") as f:
        f.write(text)
    print("Replaced!")
else:
    print("Target not found.")

