import re

with open("app/src/main/java/com/example/ui/RecentScreen.kt", "r") as f:
    text = f.read()

text = text.replace("""            )
    ) { paddingValues ->""", """            )
        }
    ) { paddingValues ->""")

with open("app/src/main/java/com/example/ui/RecentScreen.kt", "w") as f:
    f.write(text)

