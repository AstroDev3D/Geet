import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

import_stmts = """import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.draw.alpha
import kotlinx.coroutines.launch
"""
content = content.replace("package com.example.ui", "package com.example.ui\n" + import_stmts)

# Find the start of the PlayerScreen function
root_start = content.find("fun PlayerScreen(")
if root_start != -1:
    body_start = content.find("{", root_start) + 1
    
    state_vars = """
    val coroutineScope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }
    val scale = 1f - (offsetY.value / 3000f).coerceIn(0f, 0.1f)
    val alpha = 1f - (offsetY.value / 2000f).coerceIn(0f, 0.5f)
"""
    content = content[:body_start] + state_vars + content[body_start:]

# Modify the root Column
old_column = """    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .systemBarsPadding()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
    ) {"""
new_column = """    Column(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .scale(scale)
            .alpha(alpha)
            .background(bgColor)
            .systemBarsPadding()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Drag Handle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            coroutineScope.launch {
                                if (offsetY.value > 250f) {
                                    onNavigateBack()
                                    offsetY.snapTo(0f)
                                } else {
                                    offsetY.animateTo(0f, tween(300))
                                }
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            if (dragAmount > 0 || offsetY.value > 0) {
                                coroutineScope.launch {
                                    offsetY.snapTo(offsetY.value + dragAmount)
                                }
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.width(48.dp).height(5.dp).background(secondaryTextColor, CircleShape))
        }
"""
content = content.replace(old_column, new_column)

# We should also replace Spacer(modifier = Modifier.height(32.dp)) // Reduced for bottom sheet
# with a smaller spacer since we added a 48dp handle
content = content.replace("Spacer(modifier = Modifier.height(32.dp)) // Reduced for bottom sheet", "Spacer(modifier = Modifier.height(8.dp))")

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)
