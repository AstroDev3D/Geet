with open("app/src/main/AndroidManifest.xml", "r") as f:
    content = f.read()

content = content.replace('<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />\n', '')
content = content.replace('<uses-permission android:name="android.permission.READ_MEDIA_AUDIO" />\n', '')

with open("app/src/main/AndroidManifest.xml", "w") as f:
    f.write(content)
