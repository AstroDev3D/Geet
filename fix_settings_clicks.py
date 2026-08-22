import re

with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'r') as f:
    content = f.read()

def add_onclick(title):
    global content
    content = content.replace(f'SettingsRow(Icons.Default.Person, "{title}",', f'SettingsRow(Icons.Default.Person, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.Security, "{title}",', f'SettingsRow(Icons.Default.Security, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.Storage, "{title}",', f'SettingsRow(Icons.Default.Storage, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.Info, "{title}",', f'SettingsRow(Icons.Default.Info, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.Equalizer, "{title}",', f'SettingsRow(Icons.Default.Equalizer, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.Timer, "{title}",', f'SettingsRow(Icons.Default.Timer, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.LibraryMusic, "{title}",', f'SettingsRow(Icons.Default.LibraryMusic, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    content = content.replace(f'SettingsRow(Icons.Default.Lyrics, "{title}",', f'SettingsRow(Icons.Default.Lyrics, "{title}", onClick = {{ currentSubScreen = "{title}" }}, subtitle =')
    
add_onclick("Profile")
add_onclick("Privacy Settings")
add_onclick("Storage Management")
add_onclick("About Geet")
add_onclick("Equalizer")
add_onclick("Sleep timer")
add_onclick("Music folders")
add_onclick("Lyrics")

with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'w') as f:
    f.write(content)
