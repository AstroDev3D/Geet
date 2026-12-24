with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    text = f.read()

lines = text.split('\n')
depth = 0
for i, line in enumerate(lines):
    for char in line:
        if char == '{': depth += 1
        elif char == '}': depth -= 1
    
    if i == 224: # line 225
        print(f"Depth at init {{ is {depth}")
        break
