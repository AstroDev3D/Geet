import re

with open("app/build.gradle.kts", "r") as f:
    text = f.read()

# Current is versionCode = 9, versionName = "1.0.3"
text = re.sub(r'versionCode\s*=\s*\d+', 'versionCode = 10', text)
text = re.sub(r'versionName\s*=\s*".*?"', 'versionName = "1.0.4"', text)

with open("app/build.gradle.kts", "w") as f:
    f.write(text)

