import re

with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "r") as f:
    text = f.read()

target = r'''            onDragEnd = \{ velocity ->
                coroutineScope.launch \{
                    if \(offsetY.value > 250f \|\| velocity > 1000f\) \{
                        onNavigateBack\(\)
                    \} else \{
                        offsetY.animateTo\(0f, tween\(300\)\)
                    \}
                \}
            \}'''

replacement = r'''            onDragEnd = { velocity ->
                coroutineScope.launch {
                    if (offsetY.value > 250f || velocity > 1000f) {
                        if (currentTab != PlayerTab.NOW_PLAYING) {
                            currentTab = PlayerTab.NOW_PLAYING
                            offsetY.animateTo(0f, tween(300))
                        } else {
                            onNavigateBack()
                        }
                    } else {
                        offsetY.animateTo(0f, tween(300))
                    }
                }
            }'''

text = re.sub(target, replacement, text)

with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "w") as f:
    f.write(text)

