import os

app_file = "app/src/main/java/com/example/MyApplication.kt"
with open(app_file, "r") as f:
    content = f.read()

content = content.replace("com.example.util.AppDiagnostics.setupGlobalExceptionHandlers()", "com.example.util.GlobalExceptionHandler.initialize(this)")

with open(app_file, "w") as f:
    f.write(content)
