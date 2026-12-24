with open('app/src/main/java/com/example/ui/TrackViewModel.kt', 'r') as f:
    text = f.read()

lines = text.split('\n')
depth = 0
class_started = False
for i, line in enumerate(lines):
    if "class TrackViewModel" in line:
        class_started = True
        
    old_depth = depth
    for char in line:
        if char == '{': depth += 1
        elif char == '}': depth -= 1
    
    if class_started and old_depth > 0 and depth <= 0:
        print(f"Depth became {depth} at line {i+1}: {line}")
        for j in range(max(0, i-5), i+1):
            print(f"{j+1}: {lines[j]}")
        break
