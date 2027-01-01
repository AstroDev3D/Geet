package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.ColorScheme

data class AppPalette(
    val id: String,
    val name: String,
    val category: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color
)

val APP_PALETTES = listOf(
    AppPalette("electric", "Electric", "Vibrant", Color(0xFF2F6BFF), Color(0xFF00C2FF), Color(0xFF7A5CFF)),
    AppPalette("magenta", "Magenta Pop", "Vibrant", Color(0xFFFF2D95), Color(0xFFFF5CA8), Color(0xFFB14BFF)),
    AppPalette("citrus", "Citrus", "Vibrant", Color(0xFFFF7A00), Color(0xFFFFB400), Color(0xFFB6D400)),
    AppPalette("neon", "Neon Lime", "Vibrant", Color(0xFF00E676), Color(0xFF00E5C0), Color(0xFF3AD1FF)),
    AppPalette("lavender", "Lavender Haze", "Pastel", Color(0xFFB388FF), Color(0xFFCBA6FF), Color(0xFFFF9EE6)),
    AppPalette("mint", "Cotton Mint", "Pastel", Color(0xFF66E0C0), Color(0xFF7FE3D0), Color(0xFF66D9E8)),
    AppPalette("peach", "Peach Sorbet", "Pastel", Color(0xFFFFAB91), Color(0xFFFF8A80), Color(0xFFFFB2C0)),
    AppPalette("sky", "Baby Sky", "Pastel", Color(0xFF7EC8FF), Color(0xFF90A8FF), Color(0xFFA6E3FF)),
    AppPalette("vintagefilm", "Vintage Film", "Aesthetic", Color(0xFFC6A15B), Color(0xFF9CAF88), Color(0xFFB08968)),
    AppPalette("dustyrose", "Dusty Rose", "Aesthetic", Color(0xFFC58B96), Color(0xFFA99ABA), Color(0xFFCBA6A0)),
    AppPalette("sagesand", "Sage & Sand", "Aesthetic", Color(0xFF9CAF88), Color(0xFFD8C3A5), Color(0xFFCB9273)),
    AppPalette("fadeddenim", "Faded Denim", "Aesthetic", Color(0xFF7E9AAE), Color(0xFF94A7B2), Color(0xFF6E9B94)),
    AppPalette("oatlatte", "Oat Latte", "Aesthetic", Color(0xFFC2A386), Color(0xFFD6C6B0), Color(0xFFA07E64)),
    AppPalette("sunbleached", "Sun-bleached", "Aesthetic", Color(0xFFD79A87), Color(0xFF9CC0B3), Color(0xFFD9C4A3)),
    AppPalette("terracotta", "Terracotta", "Earthy", Color(0xFFE2725B), Color(0xFFC67B5C), Color(0xFFD9A066)),
    AppPalette("forest", "Forest", "Earthy", Color(0xFF4C9A5B), Color(0xFF7A8B3C), Color(0xFFA6B04A)),
    AppPalette("mocha", "Mocha", "Earthy", Color(0xFFA9745B), Color(0xFFC89B6E), Color(0xFF9E8B7D)),
    AppPalette("autumn", "Autumn", "Earthy", Color(0xFFC1440E), Color(0xFFE08E0B), Color(0xFFD4A017)),
    AppPalette("crimson", "Crimson Noir", "Moody", Color(0xFFE0114B), Color(0xFFFF3D57), Color(0xFF9C1B3E)),
    AppPalette("indigo", "Midnight Indigo", "Moody", Color(0xFF3D3DE0), Color(0xFF5C6BC0), Color(0xFF7E57C2)),
    AppPalette("deepteal", "Deep Teal", "Moody", Color(0xFF009688), Color(0xFF00BCD4), Color(0xFF4DB6AC)),
    AppPalette("plum", "Royal Plum", "Moody", Color(0xFF8E24AA), Color(0xFFAB47BC), Color(0xFFE040FB)),
    AppPalette("emerald", "Emerald", "Jewel & Mono", Color(0xFF10B981), Color(0xFF34D399), Color(0xFF6EE7B7)),
    AppPalette("ocean", "Ocean", "Jewel & Mono", Color(0xFF0077B6), Color(0xFF0096C7), Color(0xFF3A67C4)),
    AppPalette("rosegold", "Rose Gold", "Jewel & Mono", Color(0xFFE18C8C), Color(0xFFE0B0A0), Color(0xFFD4AF37)),
    AppPalette("graphite", "Graphite", "Jewel & Mono", Color(0xFF64748B), Color(0xFF94A3B8), Color(0xFF475569))
)

fun findPaletteInfo(id: String): AppPalette? = APP_PALETTES.find { it.id == id }

internal fun contrastOn(color: Color): Color =
    if (color.luminance() > 0.45f) Color.Black else Color.White

fun buildPaletteColorScheme(palette: AppPalette, darkTheme: Boolean, base: ColorScheme): ColorScheme {
    // Map on-colors by luminance so pastel/bright palettes stay legible.
    return base.copy(
        primary = palette.primary,
        onPrimary = contrastOn(palette.primary),
        secondary = palette.secondary,
        onSecondary = contrastOn(palette.secondary),
        tertiary = palette.tertiary,
        onTertiary = contrastOn(palette.tertiary),
    )
}
