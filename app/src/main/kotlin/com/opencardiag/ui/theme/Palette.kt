package com.opencardiag.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Colour themes the user can pick. Each keeps the shared ink neutrals and saffron accent of Firouzeh & Saffron and
 * swaps the primary and secondary families. Every text/background pair meets WCAG AA (checked by a unit test).
 */
enum class Palette {
    /** Persian turquoise (the default). */
    FIROUZEH,

    /** Lapis lazuli blue. */
    LAPIS,

    /** Pomegranate red. */
    ANAR,

    /** Pistachio green. */
    PESTEH,

    /** The wallpaper's colours (Android 12 and later). */
    DYNAMIC,
}

private data class Family(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val inversePrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
)

private fun ColorScheme.with(f: Family) =
    copy(
        primary = f.primary,
        onPrimary = f.onPrimary,
        primaryContainer = f.primaryContainer,
        onPrimaryContainer = f.onPrimaryContainer,
        inversePrimary = f.inversePrimary,
        surfaceTint = f.primary,
        secondary = f.secondary,
        onSecondary = f.onSecondary,
        secondaryContainer = f.secondaryContainer,
        onSecondaryContainer = f.onSecondaryContainer,
    )

private val White = Color(0xFFFFFFFF)

private val LapisLight =
    Family(
        Color(0xFF0B57D0),
        White,
        Color(0xFFD3E3FD),
        Color(0xFF041E49),
        Color(0xFFA8C7FA),
        Color(0xFF555F71),
        White,
        Color(0xFFD9E3F8),
        Color(0xFF121C2B),
    )
private val LapisDark =
    Family(
        Color(0xFFA8C7FA),
        Color(0xFF062E6F),
        Color(0xFF0842A0),
        Color(0xFFD3E3FD),
        Color(0xFF0B57D0),
        Color(0xFFBDC7DC),
        Color(0xFF273141),
        Color(0xFF3D4758),
        Color(0xFFD9E3F8),
    )
private val AnarLight =
    Family(
        Color(0xFF9A404A),
        White,
        Color(0xFFFFD9DC),
        Color(0xFF3F0012),
        Color(0xFFFFB2B9),
        Color(0xFF765659),
        White,
        Color(0xFFFFD9DC),
        Color(0xFF2C1518),
    )
private val AnarDark =
    Family(
        Color(0xFFFFB2B9),
        Color(0xFF5F1121),
        Color(0xFF7D2935),
        Color(0xFFFFD9DC),
        Color(0xFF9A404A),
        Color(0xFFE5BDC0),
        Color(0xFF43292C),
        Color(0xFF5C3F42),
        Color(0xFFFFD9DC),
    )
private val PestehLight =
    Family(
        Color(0xFF386A20),
        White,
        Color(0xFFB8F397),
        Color(0xFF042100),
        Color(0xFF9DD67D),
        Color(0xFF55624C),
        White,
        Color(0xFFD9E7CB),
        Color(0xFF131F0D),
    )
private val PestehDark =
    Family(
        Color(0xFF9DD67D),
        Color(0xFF0C3900),
        Color(0xFF205107),
        Color(0xFFB8F397),
        Color(0xFF386A20),
        Color(0xFFBDCBB0),
        Color(0xFF283420),
        Color(0xFF3E4A35),
        Color(0xFFD9E7CB),
    )

/** The fixed scheme of [palette]; [Palette.DYNAMIC] falls back to Firouzeh where wallpaper colours aren't available. */
fun paletteScheme(
    palette: Palette,
    dark: Boolean,
): ColorScheme {
    val base = if (dark) DarkColors else LightColors
    return when (palette) {
        Palette.FIROUZEH, Palette.DYNAMIC -> base
        Palette.LAPIS -> base.with(if (dark) LapisDark else LapisLight)
        Palette.ANAR -> base.with(if (dark) AnarDark else AnarLight)
        Palette.PESTEH -> base.with(if (dark) PestehDark else PestehLight)
    }
}
