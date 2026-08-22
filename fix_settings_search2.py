import re

with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'r') as f:
    content = f.read()

# Replace the entire LazyColumn
start_lazy = content.find("            item {\n                SettingsSection(\"Account\")")
end_lazy = content.find("        }\n    }\n}\n\n@Composable\nfun SettingsSection(")
if start_lazy != -1 and end_lazy != -1:
    before = content[:start_lazy]
    after = content[end_lazy:]
    
    new_lazy = """            val q = searchQuery.lowercase()
            val match = { text: String, subtitle: String -> q.isEmpty() || text.lowercase().contains(q) || subtitle.lowercase().contains(q) }
            val matchSection = { text: String -> q.isEmpty() || text.lowercase().contains(q) }

            if (matchSection("Account") || match("Profile", "Manage your personal information")) {
                item {
                    SettingsSection("Account") {
                        if (match("Profile", "Manage your personal information"))
                            SettingsRow(Icons.Default.Person, "Profile", onClick = { currentSubScreen = "Profile" }, subtitle = "Manage your personal information")
                    }
                }
            }
            if (matchSection("Appearance") || match("Theme", "System Default / Light / Dark") || match("Dynamic Player Colors", "Use album art for player theme")) {
                item {
                    SettingsSection("Appearance") {
                        if (match("Theme", "System Default / Light / Dark"))
                            SettingsRow(Icons.Default.Palette, "Theme", "System Default / Light / Dark", onClick = onToggleTheme)
                        if (match("Dynamic Player Colors", "Use album art for player theme"))
                            SettingsRow(Icons.Default.ColorLens, "Dynamic Player Colors", "Use album art for player theme", onClick = { trackViewModel?.toggleDynamicColors() })
                    }
                }
            }
            if (matchSection("Player and audio") || match("Equalizer", "Adjust audio frequencies") || match("Sleep timer", "Stop playback automatically") || match("Crossfade", "Blend tracks together seamlessly")) {
                item {
                    SettingsSection("Player and audio") {
                        if (match("Equalizer", "Adjust audio frequencies"))
                            SettingsRow(Icons.Default.Equalizer, "Equalizer", onClick = { currentSubScreen = "Equalizer" }, subtitle = "Adjust audio frequencies")
                        if (match("Sleep timer", "Stop playback automatically"))
                            SettingsRow(Icons.Default.Timer, "Sleep timer", onClick = { currentSubScreen = "Sleep timer" }, subtitle = "Stop playback automatically")
                        if (match("Crossfade", "Blend tracks together seamlessly"))
                            SettingsRow(Icons.Default.SpeakerGroup, "Crossfade", "Blend tracks together seamlessly", onClick = { trackViewModel?.toggleCrossfade() })
                    }
                }
            }
            if (matchSection("Content") || match("Music folders", "Manage where to scan for music") || match("Rescan library", "Update library with new files") || match("Lyrics", "Configure lyrics display and sources")) {
                item {
                    SettingsSection("Content") {
                        if (match("Music folders", "Manage where to scan for music"))
                            SettingsRow(Icons.Default.LibraryMusic, "Music folders", onClick = { currentSubScreen = "Music folders" }, subtitle = "Manage where to scan for music")
                        if (match("Rescan library", "Update library with new files"))
                            SettingsRow(Icons.Default.Sync, "Rescan library", onClick = { /* noop */ }, subtitle = "Update library with new files")
                        if (match("Lyrics", "Configure lyrics display and sources"))
                            SettingsRow(Icons.Default.Lyrics, "Lyrics", onClick = { currentSubScreen = "Lyrics" }, subtitle = "Configure lyrics display and sources")
                    }
                }
            }
            if (matchSection("Privacy") || match("Privacy Settings", "Analytics and metadata access")) {
                item {
                    SettingsSection("Privacy") {
                        if (match("Privacy Settings", "Analytics and metadata access"))
                            SettingsRow(Icons.Default.Security, "Privacy Settings", onClick = { currentSubScreen = "Privacy Settings" }, subtitle = "Analytics and metadata access")
                    }
                }
            }
            if (matchSection("Storage") || match("Storage Management", "Clear cache and manage downloaded content")) {
                item {
                    SettingsSection("Storage") {
                        if (match("Storage Management", "Clear cache and manage downloaded content"))
                            SettingsRow(Icons.Default.Storage, "Storage Management", onClick = { currentSubScreen = "Storage Management" }, subtitle = "Clear cache and manage downloaded content")
                    }
                }
            }
            if (matchSection("About") || match("About Geet", "Version, Build, and Open-Source Licenses")) {
                item {
                    SettingsSection("About") {
                        if (match("About Geet", "Version, Build, and Open-Source Licenses"))
                            SettingsRow(Icons.Default.Info, "About Geet", onClick = { currentSubScreen = "About Geet" }, subtitle = "Version, Build, and Open-Source Licenses")
                    }
                }
            }
"""
    
    content = before + new_lazy + after
    with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'w') as f:
        f.write(content)

