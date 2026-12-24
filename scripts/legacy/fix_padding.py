import re

with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

# Fix bottomInsetHeight
text = text.replace('navbarHeight + fivePx + (if (showMiniPlayer) 56.dp else 0.dp)',
                    'navbarHeight + fivePx + (if (showMiniPlayer) 56.dp else 0.dp) + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()')

# Fix MiniPlayer padding
text = text.replace('bottom = if (showBottomBar) navbarHeight + fivePx else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()',
                    'bottom = if (showBottomBar) navbarHeight + fivePx + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()')


with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
