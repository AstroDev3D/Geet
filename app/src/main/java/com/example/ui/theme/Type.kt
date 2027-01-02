package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Typography = typographyForFontFamily(FontFamily.Default)

/**
 * SF Pro / Mornye v5.6.7 Inter typographic hierarchy with `-0.02 * fontSize` tracking
 * and balanced weights suited for iOS-style Android music browsing.
 */
fun typographyForFontFamily(fontFamily: FontFamily): Typography {
    val base = Typography()
    fun TextStyle.interTracked(): TextStyle = copy(
        fontFamily = fontFamily,
        letterSpacing = (-(fontSize.value * 0.02f)).sp,
    )
    return Typography(
        displayLarge = base.displayLarge.interTracked().copy(fontWeight = FontWeight.Bold),
        displayMedium = base.displayMedium.interTracked().copy(fontWeight = FontWeight.Bold),
        displaySmall = base.displaySmall.interTracked().copy(fontWeight = FontWeight.Bold),
        headlineLarge = base.headlineLarge.interTracked().copy(fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.interTracked().copy(fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.interTracked().copy(fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.interTracked().copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.interTracked().copy(fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.interTracked().copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = (-0.32).sp,
        ),
        bodyMedium = base.bodyMedium.interTracked(),
        bodySmall = base.bodySmall.interTracked(),
        labelLarge = base.labelLarge.interTracked().copy(fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.interTracked().copy(fontWeight = FontWeight.Medium),
        labelSmall = base.labelSmall.interTracked().copy(fontWeight = FontWeight.Medium),
    )
}
