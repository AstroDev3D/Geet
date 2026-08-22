import re

with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'r') as f:
    content = f.read()

target = """    val baseBgColor = Color(0xFF5A3E2B) // Warm dark ochre/brown
    
    // Dynamic color extraction
    val dominantColor = rememberDominantColor(
        context = context, 
        imageUrl = currentTrack?.coverUrl, 
        defaultColor = Color(0xFFC1CFA0) // Default pale muted sage green
    )
    
    // Derived colors based on dominant
    val playPauseBtnColor = dominantColor
    // Lighten the dominant color for the skip buttons to maintain the original palette's relationship
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(dominantColor.toArgb(), hsl)
    hsl[2] = (hsl[2] + 0.15f).coerceAtMost(0.9f) // Lighten
    val skipBtnColor = Color(ColorUtils.HSLToColor(hsl))
    
    val bgColor = baseBgColor
    val primaryTextColor = Color(0xFFFFF9EC) // Warm cream
    val secondaryTextColor = Color(0xFFDCCDBE) // Muted cream
    val secondaryControlBg = Color(0x3325150A) // Darker brown/transparent"""

new_colors = """    val fallbackBgColor = Color(0xFF5A3E2B) // Warm dark ochre/brown
    
    // Dynamic color extraction
    val dominantColor = rememberDominantColor(
        context = context, 
        imageUrl = currentTrack?.coverUrl, 
        defaultColor = fallbackBgColor
    )
    
    // Extract HSL from dominant
    val domHsl = FloatArray(3)
    ColorUtils.colorToHSL(dominantColor.toArgb(), domHsl)
    
    // Create darkened background color (very low lightness, moderate saturation)
    domHsl[1] = domHsl[1].coerceAtMost(0.4f) // Reduce saturation
    domHsl[2] = 0.12f // Very dark
    val bgTopColor = Color(ColorUtils.HSLToColor(domHsl))
    
    // Even darker for bottom of gradient
    domHsl[2] = 0.05f 
    val bgBottomColor = Color(ColorUtils.HSLToColor(domHsl))
    
    val bgBrush = Brush.verticalGradient(
        colors = listOf(bgTopColor, bgBottomColor)
    )
    
    // Secondary control bg - slightly lighter than bottom
    domHsl[2] = 0.15f
    val secondaryControlBg = Color(ColorUtils.HSLToColor(domHsl))
    
    // Accent colors
    val accentHsl = FloatArray(3)
    ColorUtils.colorToHSL(dominantColor.toArgb(), accentHsl)
    // Ensure play pause button is vibrant but readable
    accentHsl[1] = accentHsl[1].coerceAtLeast(0.4f)
    accentHsl[2] = accentHsl[2].coerceIn(0.4f, 0.7f)
    val playPauseBtnColor = Color(ColorUtils.HSLToColor(accentHsl))
    
    // Skip button color - slightly lighter or less saturated
    accentHsl[2] = (accentHsl[2] + 0.15f).coerceAtMost(0.85f)
    val skipBtnColor = Color(ColorUtils.HSLToColor(accentHsl))
    
    val primaryTextColor = Color(0xFFFFF9EC) // Warm cream
    val secondaryTextColor = Color(0xFFDCCDBE) // Muted cream
    val bgColor = fallbackBgColor
"""

# I need to use regex because spacing might differ slightly
start_idx = content.find("val baseBgColor = Color(0xFF5A3E2B)")
end_idx = content.find("val iconColorDark = Color(0xFF261910)")
if start_idx != -1 and end_idx != -1:
    content = content[:start_idx] + new_colors + "    " + content[end_idx:]
    
with open('app/src/main/java/com/example/ui/PlayerScreen.kt', 'w') as f:
    f.write(content)
