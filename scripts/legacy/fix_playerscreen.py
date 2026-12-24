import re

with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "r") as f:
    text = f.read()

# Add BackHandler handling inside PlayerScreen
if "BackHandler" not in text:
    text = text.replace("fun PlayerScreen(onNavigateBack: () -> Unit, trackViewModel: TrackViewModel? = null) {", "import androidx.activity.compose.BackHandler\n\n@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)\n@Composable\nfun PlayerScreen(onNavigateBack: () -> Unit, trackViewModel: TrackViewModel? = null) {\n    var currentTab by remember { mutableStateOf(PlayerTab.NOW_PLAYING) }\n    BackHandler {\n        if (currentTab != PlayerTab.NOW_PLAYING) currentTab = PlayerTab.NOW_PLAYING\n        else onNavigateBack()\n    }")
    
    # Remove the existing currentTab var inside
    text = re.sub(r'var currentTab by remember \{ mutableStateOf\(PlayerTab.NOW_PLAYING\) \}', '', text)

# Fix snapTo(0f) in drag end
text = text.replace("""                                if (offsetY.value > 250f) {
                                    onNavigateBack()
                                    offsetY.snapTo(0f)
                                } else {""", """                                if (offsetY.value > 250f) {
                                    onNavigateBack()
                                } else {""")
text = text.replace("""                    if (offsetY.value > 250f || velocity > 1000f) {
                        onNavigateBack()
                        offsetY.snapTo(0f)
                    } else {""", """                    if (offsetY.value > 250f || velocity > 1000f) {
                        onNavigateBack()
                    } else {""")

# We need to make sure detectVerticalDragGestures is not blocking Queue/Lyrics.
# Currently it is inside pointerInput(currentTab) { if (currentTab == PlayerTab.NOW_PLAYING) { ... } }
# This is already conditionally applied only when currentTab is NOW_PLAYING, which satisfies the requirement that it shouldn't steal scroll from Queue/Lyrics.
# Wait, "The parent player must NOT intercept normal scrolling gestures from child scroll containers." 
# Since it only intercepts when currentTab == NOW_PLAYING, it doesn't intercept when currentTab == QUEUE! 
# So the nested conflict is actually fine? Wait, the user said "If the parent player surface currently contains something like pointerInput(isExpanded) ... this can steal ... Do NOT allow the parent's collapse gesture to consume every vertical drag."
# By using pointerInput(currentTab) { if(currentTab == NOW_PLAYING) ... }, it already doesn't intercept QUEUE. 
# Let's fix the lag from offsetY.snapTo in onVerticalDrag.
text = re.sub(r'coroutineScope.launch \{\s*offsetY.snapTo\(\(offsetY.value \+ dragAmount\).coerceAtLeast\(0f\)\)\s*\}', 'offsetY.snapTo((offsetY.value + dragAmount).coerceAtLeast(0f))', text)

with open("app/src/main/java/com/example/ui/PlayerScreen.kt", "w") as f:
    f.write(text)

