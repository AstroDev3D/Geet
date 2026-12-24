with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    text = f.read()

lines = text.split('\n')
depth = 0
for i, line in enumerate(lines):
    for char in line:
        if char == '{': depth += 1
        elif char == '}': depth -= 1
    
    if 224 <= i <= 330:
        print(f"Line {i+1} depth {depth}: {line}")
