import re

with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    text = f.read()

lines = text.split('\n')
depth = 0
for i, line in enumerate(lines):
    for char in line:
        if char == '{':
            depth += 1
        elif char == '}':
            depth -= 1
            if depth == 0 and i > 75:  # Assuming class starts after line 75
                print(f"Class closed at line {i+1}: {line}")
