import re

path = "app/src/main/java/com/example/ui/SettingsScreen.kt"
with open(path, "r") as f:
    content = f.read()

theme_row = """        SettingsRow("Theme", "System default", Icons.Default.BrightnessMedium, onClick = { /* TODO */ })"""

new_theme_row = """        Row(
            modifier = Modifier.fillMaxWidth().clickable { onToggleTheme() }.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.BrightnessMedium, contentDescription = "Theme", modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Dark theme", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("Use dark appearance", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = isDarkTheme,
                onCheckedChange = { onToggleTheme() }
            )
        }"""
content = content.replace(theme_row, new_theme_row)

with open(path, "w") as f:
    f.write(content)
