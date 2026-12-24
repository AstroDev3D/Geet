with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "r") as f:
    text = f.read()

if text.startswith("import androidx.activity.compose.BackHandlerpackage com.example.ui"):
    text = text.replace("import androidx.activity.compose.BackHandlerpackage com.example.ui", "package com.example.ui\n\nimport androidx.activity.compose.BackHandler\n")
else:
    print("Not found at start!")

with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "w") as f:
    f.write(text)
