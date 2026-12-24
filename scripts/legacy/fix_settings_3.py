import re

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "r") as f:
    text = f.read()

# Remove fake appearance settings
text = re.sub(r'val ambientBackground.*?$', '', text, flags=re.MULTILINE)
text = re.sub(r'val nonExpressiveNavigation.*?$', '', text, flags=re.MULTILINE)
text = re.sub(r'val spotlightHome.*?$', '', text, flags=re.MULTILINE)

# Remove Backgrounds section
backgrounds_section = r'SettingsSection\(title = "Backgrounds"\).*?SettingsSection\(title = "Navigation"\)'
text = re.sub(backgrounds_section, 'SettingsSection(title = "Navigation")', text, flags=re.DOTALL)

# Remove Navigation section
navigation_section = r'SettingsSection\(title = "Navigation"\).*?SettingsSection\(title = "Home"\)'
text = re.sub(navigation_section, 'SettingsSection(title = "Home")', text, flags=re.DOTALL)

# Remove Home section
home_section = r'SettingsSection\(title = "Home"\).*?^        }'
text = re.sub(home_section, '        }', text, count=1, flags=re.MULTILINE | re.DOTALL)

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "w") as f:
    f.write(text)

