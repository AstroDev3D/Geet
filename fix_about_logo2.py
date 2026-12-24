import re

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "r") as f:
    text = f.read()

replacement = """
                Box(modifier = Modifier.size(96.dp).clip(RoundedCornerShape(32.dp)), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(com.example.R.drawable.ic_geet_logo_background),
                        tint = Color.Unspecified,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                    Icon(
                        painter = androidx.compose.ui.res.painterResource(com.example.R.drawable.ic_geet_logo_foreground),
                        tint = Color.Unspecified,
                        contentDescription = "Geet Logo",
                        modifier = Modifier.fillMaxSize()
                    )
                }
"""

text = re.sub(r'Icon\(\s*painter = androidx\.compose\.ui\.res\.painterResource\(com\.example\.R\.mipmap\.ic_launcher\),\s*tint = Color\.Unspecified,\s*contentDescription = "Geet Logo",\s*modifier = Modifier\.size\(96\.dp\)\.clip\(RoundedCornerShape\(32\.dp\)\)\s*\)', replacement.strip(), text, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "w") as f:
    f.write(text)
