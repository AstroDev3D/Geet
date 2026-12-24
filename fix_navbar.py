with open("app/src/main/java/com/example/MainActivity.kt", "r") as f:
    text = f.read()

# Change padding(bottom = 2.dp) to 8.dp, and remove windowInsetsPadding(WindowInsets.navigationBars)
text = text.replace(".windowInsetsPadding(WindowInsets.navigationBars)\n                                    .padding(horizontal = 16.dp)\n                                    .padding(bottom = 2.dp)", ".padding(horizontal = 16.dp)\n                                    .padding(bottom = 12.dp)")

# Update bottomInsetHeight to reflect the removed WindowInsets from navbar
text = text.replace("navbarHeight + fivePx + (if (showMiniPlayer) 56.dp else 0.dp) + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()", "navbarHeight + fivePx + (if (showMiniPlayer) 56.dp else 0.dp) + 12.dp")

text = text.replace("bottom = if (showBottomBar) navbarHeight + fivePx + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()", "bottom = if (showBottomBar) navbarHeight + fivePx + 12.dp else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()")

with open("app/src/main/java/com/example/MainActivity.kt", "w") as f:
    f.write(text)
