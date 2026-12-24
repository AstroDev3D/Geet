import re

path = "app/src/main/java/com/example/ui/PlayerScreen.kt"
with open(path, "r") as f:
    content = f.read()

lines = content.splitlines()
actions = []
for i, line in enumerate(lines):
    if "onClick" in line or "onValueChange" in line or "detectHorizontalDragGestures" in line:
        actions.append(f"{i+1}: {line.strip()}")

for action in actions:
    print(action)
