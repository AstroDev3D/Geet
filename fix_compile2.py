with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

content = content.replace("controller.currentMediaItem", "controller?.currentMediaItem")
content = content.replace("package com.example.ui", "package com.example.ui\n\nimport kotlinx.coroutines.isActive")

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
