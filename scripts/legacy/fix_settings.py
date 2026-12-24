import re

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "r") as f:
    text = f.read()

# Remove System section from Hub
system_section = """                item {
                    SettingsSection(title = "System") {
                        SettingsCard {
                            SettingsHubRow(icon = Icons.Rounded.Notifications, title = "Notifications", value = "Playback notification", onClick = { currentSubScreen = "Notifications" })
                            SettingsDivider()
                            SettingsHubRow(icon = Icons.Rounded.Build, title = "Advanced", value = "Diagnostics, repair", onClick = { currentSubScreen = "Advanced" })
                        }
                    }
                }"""
text = text.replace(system_section, "")

# Modify Library section to just Storage & Cache
library_section = """                item {
                    SettingsSection(title = "Library") {
                        SettingsCard {
                            SettingsHubRow(icon = Icons.Rounded.LibraryMusic, title = "Local Library", value = "Scan, folders, sort", onClick = { currentSubScreen = "Local Library" })
                            SettingsDivider()
                            SettingsHubRow(icon = Icons.Rounded.SdStorage, title = "Storage & Cache", value = "Cache size, clear data", onClick = { currentSubScreen = "Storage & Cache" })
                        }
                    }
                }"""
new_library_section = """                item {
                    SettingsSection(title = "Storage") {
                        SettingsCard {
                            SettingsHubRow(icon = Icons.Rounded.SdStorage, title = "Storage & Cache", value = "Cache size, clear data", onClick = { currentSubScreen = "Storage & Cache" })
                        }
                    }
                }"""
text = text.replace(library_section, new_library_section)

# Remove unused screens
unused_screens = [
    '"Local Library" -> LocalLibrarySettingsScreen(onBack = { currentSubScreen = "Hub" })',
    '"Notifications" -> NotificationsSettingsScreen(onBack = { currentSubScreen = "Hub" })',
    '"Advanced" -> AdvancedSettingsScreen(onBack = { currentSubScreen = "Hub" })',
    '"PlayerStyle" -> PlayerStyleScreen(themeViewModel, onBack = { currentSubScreen = "Player" })'
]
for screen in unused_screens:
    text = text.replace(screen, "")

text = text.replace('onNavigateToStyle = { currentSubScreen = "PlayerStyle" }', 'onNavigateToStyle = {}')

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "w") as f:
    f.write(text)

