import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

target = """    Column(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .scale(scale)
            .alpha(alpha)
            .background(bgBrush)
            .systemBarsPadding()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
    ) {"""

new_target = """    val scrollState = rememberScrollState()
    
    // We can use a nested scroll connection to intercept scroll events for dismiss
    val nestedScrollConnection = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                if (available.y < 0 && offsetY.value > 0) { // scrolling up while dismissed down
                    val newOffset = (offsetY.value + available.y).coerceAtLeast(0f)
                    val consumed = offsetY.value - newOffset
                    coroutineScope.launch { offsetY.snapTo(newOffset) }
                    return androidx.compose.ui.geometry.Offset(0f, consumed)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                if (available.y > 0) { // scrolling down at top
                    coroutineScope.launch { offsetY.snapTo(offsetY.value + available.y) }
                    return androidx.compose.ui.geometry.Offset(0f, available.y)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
            
            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                if (offsetY.value > 250f || available.y > 1000f && offsetY.value > 50f) {
                    onNavigateBack()
                    offsetY.snapTo(0f)
                } else if (offsetY.value > 0) {
                    offsetY.animateTo(0f, androidx.compose.animation.core.tween(300))
                }
                return super.onPreFling(available)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .offset { androidx.compose.ui.unit.IntOffset(0, offsetY.value.roundToInt()) }
            .scale(scale)
            .alpha(alpha)
            .background(bgBrush)
            .systemBarsPadding()
            .nestedScroll(nestedScrollConnection)
            .padding(horizontal = 24.dp)
            .verticalScroll(scrollState)
    ) {"""
content = content.replace(target, new_target)
content = content.replace("import androidx.compose.ui.input.pointer.pointerInput", "import androidx.compose.ui.input.pointer.pointerInput\nimport androidx.compose.ui.input.nestedscroll.nestedScroll")

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)
