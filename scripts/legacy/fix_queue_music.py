with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

if "Icons.Default.QueueMusic" in text:
    text = text.replace("Icons.Default.QueueMusic", "Icons.AutoMirrored.Filled.QueueMusic")
    
if "Icons.Filled.QueueMusic" in text:
    text = text.replace("Icons.Filled.QueueMusic", "Icons.AutoMirrored.Filled.QueueMusic")

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
