import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

start = content.find("val bgColor = Color(0xFF5A3E2B)")
if start != -1:
    print(content[start:start+1000])
