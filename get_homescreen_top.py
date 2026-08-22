with open("app/src/main/java/com/example/ui/HomeScreen.kt", "r") as f:
    lines = f.readlines()
for i, line in enumerate(lines[:350]):
    print(f"{i+1:3d}: {line}", end="")
