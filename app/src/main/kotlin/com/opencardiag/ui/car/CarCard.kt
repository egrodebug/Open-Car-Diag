package com.opencardiag.ui.car

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.opencardiag.R
import com.opencardiag.core.obd.vehicle.Confidence
import com.opencardiag.core.obd.vehicle.EcuProfile
import com.opencardiag.core.obd.vehicle.IranianEcuCatalog
import com.opencardiag.ui.Labels
import com.opencardiag.ui.theme.LocalStatusColors
import com.opencardiag.ui.theme.LogoBackground
import com.opencardiag.ui.theme.OcdTheme
import com.opencardiag.ui.theme.Spacing

internal val LogoSize = 48.dp
internal val SmallLogoSize = 40.dp
private const val PHOTO_RATIO = 16f / 10f

/** The connect screen's summary of the chosen car, with a button that opens [CarPickerDialog]. */
@Composable
fun CarCard(
    car: CarChoice?,
    ecuProfileId: String?,
    enabled: Boolean,
    onChange: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = car?.let { CarCatalog.brand(it.brandId) }
    val model = car?.let(CarCatalog::model)
    val profile = ecuProfileId?.let(IranianEcuCatalog::byId)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            stringResource(R.string.car_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                if (model != null) CarPhoto(model.photo)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (brand != null) {
                        BrandLogo(brand.logo, SmallLogoSize)
                    } else {
                        Icon(painterResource(R.drawable.ic_car), contentDescription = null)
                    }
                    CarSummary(car, brand, model, profile, Modifier.weight(1f))
                    TextButton(onClick = onChange, enabled = enabled) { Text(stringResource(R.string.car_change)) }
                }
                val year = car?.year
                if (brand != null && year != null && CarCatalog.compatibility(brand, year) == Compatibility.LIKELY) {
                    CompatibilityChip(Compatibility.LIKELY)
                }
                if (profile != null) ConfidenceChip(profile.confidence)
            }
        }
    }
}

@Composable
private fun CarSummary(
    car: CarChoice?,
    brand: CarBrand?,
    model: CarModel?,
    profile: EcuProfile?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        val title =
            when {
                brand != null && model != null -> {
                    stringResource(
                        R.string.car_brand_model,
                        stringResource(brand.name),
                        stringResource(model.name),
                    )
                }

                profile != null -> {
                    profile.ecuName
                }

                else -> {
                    stringResource(R.string.ecu_choice_auto)
                }
            }
        val subtitle =
            when {
                car?.year != null -> {
                    stringResource(R.string.car_year_generic, stringResource(car.year.label))
                }

                car != null && profile != null -> {
                    stringResource(R.string.car_ecu_named, profile.ecuName)
                }

                car != null -> {
                    stringResource(R.string.ecu_choice_auto)
                }

                profile != null -> {
                    stringResource(Labels.ecuVehicles(profile.id))
                }

                else -> {
                    stringResource(R.string.car_auto_desc)
                }
            }
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A labelled badge: the words carry the meaning, the color only repeats it. */
@Composable
internal fun CompatibilityChip(compatibility: Compatibility) {
    val status = LocalStatusColors.current
    val (label, container, content) =
        when (compatibility) {
            Compatibility.STANDARD -> {
                Triple(R.string.compat_standard, status.okContainer, status.onOkContainer)
            }

            Compatibility.LIKELY -> {
                Triple(
                    R.string.compat_likely,
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }

            Compatibility.UNSUPPORTED -> {
                Triple(
                    R.string.compat_unsupported,
                    MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
        )
    }
}

@Composable
internal fun BrandLogo(
    @DrawableRes logo: Int,
    size: Dp,
) {
    Surface(shape = CircleShape, color = LogoBackground, modifier = Modifier.size(size)) {
        Image(
            painterResource(logo),
            contentDescription = null,
            modifier = Modifier.padding(size / LOGO_PADDING_DIVISOR),
        )
    }
}

private const val LOGO_PADDING_DIVISOR = 5

@Composable
internal fun CarPhoto(
    @DrawableRes photo: Int,
) {
    Image(
        painterResource(photo),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
            Modifier
                .fillMaxWidth()
                .aspectRatio(PHOTO_RATIO)
                .clip(MaterialTheme.shapes.small),
    )
}

@PreviewLightDark
@Composable
private fun CarCardPreview() {
    OcdTheme {
        Surface {
            CarCard(
                car = CarChoice("toyota", "corolla", YearBand.FROM_2001_TO_2007),
                ecuProfileId = null,
                enabled = true,
                onChange = {},
                modifier = Modifier.padding(Spacing.lg),
            )
        }
    }
}
