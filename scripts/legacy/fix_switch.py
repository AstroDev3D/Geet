import re

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "r") as f:
    text = f.read()

target = """        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = tint,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                uncheckedBorderColor = Color.Transparent,
                checkedBorderColor = Color.Transparent
            )
        )"""

replacement = """        LiquidGlassToggle(
            checked = enabled,
            onCheckedChange = onToggle
        )"""

text = text.replace(target, replacement)

with open("app/src/main/java/com/example/ui/SettingsScreen.kt", "w") as f:
    f.write(text)

with open("app/src/main/java/com/example/ui/EqualizerDialog.kt", "r") as f:
    eq_text = f.read()

eq_target = """                    Switch(
                        checked = isEnabled,
                        onCheckedChange = onToggle
                    )"""

eq_replacement = """                    com.example.ui.components.LiquidGlassToggle(
                        checked = isEnabled,
                        onCheckedChange = onToggle
                    )"""

eq_text = eq_text.replace(eq_target, eq_replacement)

with open("app/src/main/java/com/example/ui/EqualizerDialog.kt", "w") as f:
    f.write(eq_text)
