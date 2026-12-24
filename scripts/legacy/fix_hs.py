import re
with open("app/src/main/java/com/example/ui/HomeScreen.kt", "r") as f:
    text = f.read()

text = text.replace("    val queue by trackViewModel.queue.collectAsStateWithLifecycle(initialValue = emptyList())", "    val queue by trackViewModel.queue.collectAsStateWithLifecycle(initialValue = emptyList())\n    val pinnedTracks by trackViewModel.pinnedTracks.collectAsStateWithLifecycle(initialValue = emptyList())")

text = text.replace("        val pinnedTracks by trackViewModel.pinnedTracks.collectAsStateWithLifecycle(initialValue = emptyList())\n", "")

with open("app/src/main/java/com/example/ui/HomeScreen.kt", "w") as f:
    f.write(text)
