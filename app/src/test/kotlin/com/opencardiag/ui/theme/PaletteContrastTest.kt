package com.opencardiag.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

class PaletteContrastTest {
    private fun contrast(
        a: Color,
        b: Color,
    ): Double {
        val (light, dark) = listOf(a.luminance() + 0.05, b.luminance() + 0.05).sortedDescending()
        return light / dark
    }

    private fun pairs(s: ColorScheme) =
        mapOf(
            "onPrimary/primary" to (s.onPrimary to s.primary),
            "onPrimaryContainer/primaryContainer" to (s.onPrimaryContainer to s.primaryContainer),
            "onSecondary/secondary" to (s.onSecondary to s.secondary),
            "onSecondaryContainer/secondaryContainer" to (s.onSecondaryContainer to s.secondaryContainer),
            "onTertiaryContainer/tertiaryContainer" to (s.onTertiaryContainer to s.tertiaryContainer),
            "onErrorContainer/errorContainer" to (s.onErrorContainer to s.errorContainer),
            "onSurface/surface" to (s.onSurface to s.surface),
            "onSurfaceVariant/surface" to (s.onSurfaceVariant to s.surface),
            "primary/surface" to (s.primary to s.surface),
            "primary/surfaceContainerHigh" to (s.primary to s.surfaceContainerHigh),
            "tertiary/surface" to (s.tertiary to s.surface),
            "error/surface" to (s.error to s.surface),
        )

    @Test
    fun `every palette meets WCAG AA in light and dark`() {
        Palette.entries.filter { it != Palette.DYNAMIC }.forEach { palette ->
            listOf(false, true).forEach { dark ->
                pairs(paletteScheme(palette, dark)).forEach { (name, colors) ->
                    val ratio = contrast(colors.first, colors.second)
                    assertWithMessage("$palette dark=$dark $name = %.2f".format(ratio)).that(ratio).isAtLeast(4.5)
                }
            }
        }
    }
}
