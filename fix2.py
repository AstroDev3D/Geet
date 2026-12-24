import re

with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "r") as f:
    text = f.read()

# Fix import
text = text.replace("@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)\n@Composable\nimport androidx.activity.compose.BackHandler\n@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)\n@Composable\nfun PlayerScreen(onNavigateBack: () -> Unit, trackViewModel: TrackViewModel? = null) {", """import androidx.activity.compose.BackHandler

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PlayerScreen(onNavigateBack: () -> Unit, trackViewModel: TrackViewModel? = null) {""")

# Add var currentTab
text = text.replace("    BackHandler {", """    var currentTab by remember { mutableStateOf(PlayerTab.NOW_PLAYING) }
    BackHandler {""")

# Fix suspend function call snapTo outside coroutine body
# Look at line 135: `offsetY.snapTo((offsetY.value + dragAmount).coerceAtLeast(0f))`
# It should be inside a coroutineScope.launch
text = text.replace("offsetY.snapTo((offsetY.value + dragAmount).coerceAtLeast(0f))", "coroutineScope.launch { offsetY.snapTo((offsetY.value + dragAmount).coerceAtLeast(0f)) }")

with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "w") as f:
    f.write(text)
