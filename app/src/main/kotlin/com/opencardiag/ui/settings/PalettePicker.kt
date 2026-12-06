package com.opencardiag.ui.settings

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.opencardiag.R
import com.opencardiag.ui.theme.Palette
import com.opencardiag.ui.theme.Spacing
import com.opencardiag.ui.theme.paletteScheme

private val SwatchSize = 48.dp
private val SelectedRing = 3.dp
private const val SWEEP = 120f

/** The colour themes as round swatches with their names; the chosen one has a ring and a check mark. */
@Composable
internal fun PalettePicker(
    selected: Palette,
    onPick: (Palette) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = MaterialTheme.colorScheme.surface.luminanceIsDark()
    val context = LocalContext.current
    val options =
        Palette.entries.filter { it != Palette.DYNAMIC || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
    FlowRow(
        modifier = modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        options.forEach { palette ->
            val scheme =
                if (palette == Palette.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                } else {
                    paletteScheme(palette, dark)
                }
            Swatch(palette, scheme, palette == selected, onClick = { onPick(palette) })
        }
    }
}

@Composable
private fun Swatch(
    palette: Palette,
    scheme: ColorScheme,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .widthIn(min = 72.dp)
                .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
                .padding(Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val ring = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
        Box(
            modifier = Modifier.size(SwatchSize + SelectedRing * 2).border(SelectedRing, ring, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(SwatchSize - SelectedRing)) {
                val colors = listOf(scheme.primary, scheme.primaryContainer, scheme.tertiary)
                colors.forEachIndexed { i, color ->
                    drawArc(color, startAngle = -90f + i * SWEEP, sweepAngle = SWEEP, useCenter = true)
                }
                drawCircle(
                    scheme.surface,
                    radius = size.minDimension / 2 * 0.42f,
                    center =
                        Offset(
                            size.width / 2,
                            size.height / 2,
                        ),
                )
            }
            if (selected) {
                Icon(
                    painterResource(R.drawable.ic_check_circle),
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            stringResource(paletteName(palette)),
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = Spacing.xs),
        )
    }
}

private fun paletteName(palette: Palette): Int =
    when (palette) {
        Palette.FIROUZEH -> R.string.palette_firouzeh
        Palette.LAPIS -> R.string.palette_lapis
        Palette.ANAR -> R.string.palette_anar
        Palette.PESTEH -> R.string.palette_pesteh
        Palette.DYNAMIC -> R.string.palette_dynamic
    }

private const val DARK_SURFACE = 0.2f

private fun Color.luminanceIsDark(): Boolean = luminance() < DARK_SURFACE
