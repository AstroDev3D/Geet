import re

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "r") as f:
    text = f.read()

if "val reduceAnimations by themeViewModel.reduceAnimations" not in text:
    text = text.replace("val amoledTheme by themeViewModel.amoledTheme.collectAsStateWithLifecycle()", "val amoledTheme by themeViewModel.amoledTheme.collectAsStateWithLifecycle()\n    val reduceAnimations by themeViewModel.reduceAnimations.collectAsStateWithLifecycle()\n    val reduceBlur by themeViewModel.reduceBlur.collectAsStateWithLifecycle()")
    
    appearance_toggles = """                    SettingsToggleRow(
                        icon = Icons.Rounded.Contrast,
                        title = "AMOLED Black",
                        subtitle = if (amoledTheme) "Pure black backgrounds in dark theme" else "Standard dark backgrounds",
                        enabled = amoledTheme,
                        onToggle = { themeViewModel.setAmoledTheme(it) }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.Animation,
                        title = "Reduce Animations",
                        subtitle = "Minimize UI motion for accessibility/performance",
                        enabled = reduceAnimations,
                        onToggle = { themeViewModel.setReduceAnimations(it) }
                    )
                    SettingsDivider()
                    SettingsToggleRow(
                        icon = Icons.Rounded.BlurOn,
                        title = "Reduce Dynamic Blur",
                        subtitle = "Disable frosted glass for performance",
                        enabled = reduceBlur,
                        onToggle = { themeViewModel.setReduceBlur(it) }
                    )"""
    
    text = re.sub(r'                    SettingsToggleRow\(\s*icon = Icons\.Rounded\.Contrast.*?onToggle = \{ themeViewModel\.setAmoledTheme\(it\) \}\s*\)', appearance_toggles, text, flags=re.DOTALL)
    
    if "import androidx.compose.material.icons.rounded.Animation" not in text:
        text = text.replace("import androidx.compose.material.icons.rounded.*", "import androidx.compose.material.icons.rounded.*\nimport androidx.compose.material.icons.rounded.Animation\nimport androidx.compose.material.icons.rounded.BlurOn")

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "w") as f:
    f.write(text)

