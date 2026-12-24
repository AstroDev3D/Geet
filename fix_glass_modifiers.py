import re

with open("app/src/main/java/com/example/ui/components/GlassModifiers.kt", "r") as f:
    text = f.read()

# We want to remove the fun Modifier.bottomNavGlass(...) block.
# Since it might be complex to parse perfectly with regex, we can just split by "fun Modifier.miniPlayerGlass" and keep only the top imports and miniPlayerGlass.

top_part, mini_part = text.split("fun Modifier.miniPlayerGlass", 1)

new_text = ""
for line in top_part.splitlines():
    if "fun Modifier.bottomNavGlass" in line:
        break
    new_text += line + "\n"

new_text += "fun Modifier.miniPlayerGlass" + mini_part

with open("app/src/main/java/com/example/ui/components/GlassModifiers.kt", "w") as f:
    f.write(new_text)

