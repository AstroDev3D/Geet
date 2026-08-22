with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "r") as f:
    content = f.read()

content = content.replace("controller.addListener(", "controller?.addListener(")
content = content.replace("kotlinx.coroutines.isActive", "isActive")

with open("app/src/main/java/com/example/ui/TrackViewModel.kt", "w") as f:
    f.write(content)
