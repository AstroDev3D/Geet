with open("app/src/main/java/com/example/ui/HomeScreen.kt", "r") as f:
    content = f.read()

idx = content.find("LazyColumn")
if idx != -1:
    print(content[max(0, idx - 200):idx + 1000])
