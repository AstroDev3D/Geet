import re

with open('app/src/main/java/com/example/ui/PlayerSheets.kt', 'r') as f:
    content = f.read()

# Replace itemsIndexed(queue, key = { _, track -> track.id }) { index, track ->
# with itemsIndexed(queue) { index, track ->
content = re.sub(r'itemsIndexed\(queue,\s*key\s*=\s*\{.*\}\)\s*\{\s*index,\s*track\s*->', 'itemsIndexed(queue) { index, track ->', content)

with open('app/src/main/java/com/example/ui/PlayerSheets.kt', 'w') as f:
    f.write(content)

