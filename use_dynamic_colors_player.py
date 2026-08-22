import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

# I need to find the rememberDominantColor and conditionally use it
target = """    // Dynamic color extraction
    val dominantColor = rememberDominantColor(
        context = context, 
        imageUrl = currentTrack?.coverUrl, 
        defaultColor = fallbackBgColor
    )"""
    
new_target = """    // Dynamic color extraction
    val useDynamicColors by trackViewModel?.useDynamicColors?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(true) }
    
    val dominantColorRaw = rememberDominantColor(
        context = context, 
        imageUrl = currentTrack?.coverUrl, 
        defaultColor = fallbackBgColor
    )
    
    val dominantColor = if (useDynamicColors) dominantColorRaw else fallbackBgColor"""
    
content = content.replace(target, new_target)

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)
