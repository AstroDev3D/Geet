import re

with open("app/src/main/java/com/example/ui/components/LiquidGlassVolumeSlider.kt", "r") as f:
    content = f.read()

# Add LocalBackgroundLayer import
if "import com.example.ui.components.LocalBackgroundLayer" not in content:
    content = content.replace("import androidx.compose.ui.unit.dp", "import androidx.compose.ui.unit.dp\nimport com.example.ui.components.LocalBackgroundLayer\nimport com.example.ui.components.liquidGlassBackground\nimport androidx.compose.ui.graphics.layer.rememberGraphicsLayer\nimport androidx.compose.runtime.CompositionLocalProvider")

replacement = """
        val backgroundLayer = rememberGraphicsLayer()
        CompositionLocalProvider(LocalBackgroundLayer provides backgroundLayer) {
            Box(
                modifier = modifier
                    .height(thumbHeight)
                    .fillMaxWidth()
                    .onSizeChanged { width = it.width.toFloat() }
                    .draggable(
                        orientation = Orientation.Horizontal,
                        state = rememberDraggableState { delta ->
                            if (width > thumbWidthPx) {
                                val trackScrollableWidth = width - thumbWidthPx
                                val newValue = (value + (delta / trackScrollableWidth)).coerceIn(0f, 1f)
                                onValueChange(newValue)
                            }
                        }
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                // Background Layer for Glass Refraction
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .androidx.compose.ui.draw.drawWithContent {
                            backgroundLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawContent()
                        }
                ) {
                    // Track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(trackHeight)
                            .clip(CircleShape)
                            .background(trackColor)
                            .align(Alignment.CenterStart)
                    )
                    
                    // Active Track
                    if (width > 0f) {
                        val trackScrollableWidth = width - thumbWidthPx
                        val activeWidth = (value * trackScrollableWidth) + thumbWidthPx
                        Box(
                            modifier = Modifier
                                .width(with(density) { activeWidth.toDp() })
                                .height(trackHeight)
                                .clip(CircleShape)
                                .background(activeTrackColor)
                                .align(Alignment.CenterStart)
                        )
                    }
                }
                
                // Thumb
                if (width > 0f) {
                    val trackScrollableWidth = width - thumbWidthPx
                    val thumbOffsetX = value * trackScrollableWidth
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(thumbOffsetX.roundToInt(), 0) }
                            .size(width = thumbWidth, height = thumbHeight)
                            .liquidGlassBackground(isDark = true, shape = CircleShape)
                    )
                }
            }
        }
"""

content = re.sub(r'Box\(\s*modifier\s*=\s*modifier.*?\}\s*\}\s*\}', replacement, content, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/components/LiquidGlassVolumeSlider.kt", "w") as f:
    f.write(content)
