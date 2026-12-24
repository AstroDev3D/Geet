import re

path = "app/src/main/java/com/example/ui/PlayerScreen.kt"
with open(path, "r") as f:
    content = f.read()

print("PlayerScreen onClick functions:")
for match in re.findall(r'onClick\s*=\s*\{([^}]+)\}', content):
    print(" - " + match.strip())

