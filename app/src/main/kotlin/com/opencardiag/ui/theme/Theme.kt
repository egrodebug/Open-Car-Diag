package com.opencardiag.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColors =
    lightColorScheme(
        primary = Color(0xFF0B5E8E),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCDE5FF),
        onPrimaryContainer = Color(0xFF001D32),
        secondary = Color(0xFF51606F),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFD5E4F6),
        onSecondaryContainer = Color(0xFF0E1D2A),
        background = Color(0xFFF8F9FC),
        onBackground = Color(0xFF191C20),
        surface = Color(0xFFF8F9FC),
        onSurface = Color(0xFF191C20),
        surfaceVariant = Color(0xFFDEE3EB),
        onSurfaceVariant = Color(0xFF42474E),
        surfaceContainer = Color(0xFFECEEF2),
        surfaceContainerHigh = Color(0xFFE6E8EC),
        outline = Color(0xFF72777F),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
    )

/** Default for night driving: dark, high contrast, no large white surfaces. */
private val DarkColors =
    darkColorScheme(
        primary = Color(0xFF94CCFF),
        onPrimary = Color(0xFF003351),
        primaryContainer = Color(0xFF004B73),
        onPrimaryContainer = Color(0xFFCDE5FF),
        secondary = Color(0xFFB9C8DA),
        onSecondary = Color(0xFF233240),
        secondaryContainer = Color(0xFF3A4857),
        onSecondaryContainer = Color(0xFFD5E4F6),
        background = Color(0xFF101418),
        onBackground = Color(0xFFE1E2E8),
        surface = Color(0xFF101418),
        onSurface = Color(0xFFE1E2E8),
        surfaceVariant = Color(0xFF42474E),
        onSurfaceVariant = Color(0xFFC2C7CF),
        surfaceContainer = Color(0xFF1D2024),
        surfaceContainerHigh = Color(0xFF272A2F),
        outline = Color(0xFF8C9199),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
    )

/** Status colors that Material 3 has no role for. Always pair them with an icon and text, never color alone. */
@Immutable
data class StatusColors(
    val okContainer: Color,
    val onOkContainer: Color,
)

private val LightStatus = StatusColors(okContainer = Color(0xFFC4EED0), onOkContainer = Color(0xFF00210E))
private val DarkStatus = StatusColors(okContainer = Color(0xFF0F5228), onOkContainer = Color(0xFFC4EED0))

val LocalStatusColors = staticCompositionLocalOf { LightStatus }

/** 4 dp spacing grid. */
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val maxContentWidth = 640.dp
}

/** Tabular figures so live numbers don't jitter as digits change. */
val LiveValueStyle: TextStyle
    @Composable get() = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum")

@Composable
fun OcdTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // The UI is Persian-only, so it is laid out right-to-left even on phones set to English (common in Iran).
    // Remove this once other languages are added; the system locale will then choose the direction.
    CompositionLocalProvider(
        LocalStatusColors provides if (darkTheme) DarkStatus else LightStatus,
        LocalLayoutDirection provides LayoutDirection.Rtl,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography(),
            content = content,
        )
    }
}
