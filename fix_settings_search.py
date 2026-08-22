import re

with open('app/src/main/java/com/example/ui/SettingsScreen.kt', 'r') as f:
    content = f.read()

target = """            item {
                SettingsSection("Account") {
                    SettingsRow(Icons.Default.Person, "Profile", onClick = { currentSubScreen = "Profile" }, subtitle = "Manage your personal information")
                }
            }"""

new_target = """
            val q = searchQuery.lowercase()
            val match = { text: String -> text.lowercase().contains(q) }
            
            if (q.isEmpty() || match("Account") || match("Profile")) {
                item {
                    SettingsSection("Account") {
                        if (q.isEmpty() || match("Profile")) {
                            SettingsRow(Icons.Default.Person, "Profile", onClick = { currentSubScreen = "Profile" }, subtitle = "Manage your personal information")
                        }
                    }
                }
            }
"""

content = content.replace(target, new_target)

# I can just do this manually for each section, but it's faster to replace all occurrences.
# Let's replace the whole lazy column content:
