import re

with open('app/src/main/java/com/example/MainActivity.kt', 'r') as f:
    content = f.read()

# Replace the Scaffold setup
# We need to find the Box that wraps NavHost, and the old AnimatedVisibility

old_box_start = content.find('Box(modifier = Modifier.fillMaxSize()) {')

if old_box_start != -1:
    old_box_end = content.rfind('}')
    # actually it's easier to just use string replacement on known parts.

