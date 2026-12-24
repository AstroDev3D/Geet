import re

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "r") as f:
    text = f.read()

# Make the lyric text rendering more BitChord-like (linear gradient fill per word, instead of just lerping the base color)
# Compose doesn't have an easy linear-gradient text out-of-the-box that clips exactly per word time without a custom ShaderBrush based on width.
# But lerping the color based on progress is acceptable for a "word-by-word" look if done well.

# However, wait, BitChord uses `Brush.linearGradient` to fill the word left-to-right!
# Let's see if I can implement a smooth linear gradient wipe for the word based on progress.

gradient_wipe = """                val brush = if (progress <= 0f) {
                    androidx.compose.ui.graphics.SolidColor(baseColor)
                } else if (progress >= 1f) {
                    androidx.compose.ui.graphics.SolidColor(targetColor)
                } else {
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        0f to targetColor,
                        progress to targetColor,
                        progress to baseColor,
                        1f to baseColor
                    )
                }

                val fontSize = if (isCurrentLine) 24.sp else 18.sp
                val fontWeight = if (isCurrentLine) FontWeight.ExtraBold else FontWeight.Normal

                Text(
                    text = word.text,
                    style = androidx.compose.ui.text.TextStyle(
                        brush = brush,
                        fontSize = fontSize,
                        fontWeight = fontWeight
                    ),
                    modifier = Modifier.padding(end = 4.dp)
                )"""

text = re.sub(r'val color = androidx\.compose\.ui\.graphics\.lerp\(baseColor, targetColor, progress\).*?Text\(\s*text = word\.text,\s*color = color,\s*fontSize = fontSize,\s*fontWeight = fontWeight\s*\)', gradient_wipe, text, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/PlayerViews.kt", "w") as f:
    f.write(text)

