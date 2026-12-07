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

private val BrandCellWidth = 104.dp
private val ModelCellWidth = 150.dp

/**
 * Full-screen picker: brand logo, then the model with its photo, then the build year (foreign cars) or the engine
 * ECU (Iranian cars). Automatic detection stays the first choice everywhere.
 */
@Composable
fun CarPickerDialog(
    onDismiss: () -> Unit,
    onAuto: () -> Unit,
    onPick: (CarChoice) -> Unit,
) {
    var brandId by rememberSaveable { mutableStateOf<String?>(null) }
    var modelId by rememberSaveable { mutableStateOf<String?>(null) }
    val brand = brandId?.let(CarCatalog::brand)
    val model = brand?.models?.firstOrNull { it.id == modelId }
    val back = {
        when {
            model != null -> modelId = null
            brand != null -> brandId = null
            else -> onDismiss()
        }
    }
    Dialog(onDismissRequest = back, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Box(contentAlignment = Alignment.TopCenter) {
                Column(modifier = Modifier.widthIn(max = Spacing.maxContentWidth).fillMaxSize()) {
                    val title =
                        when {
                            brand != null && model != null -> {
                                stringResource(
                                    if (brand.market == Market.IRAN) R.string.car_pick_ecu else R.string.car_pick_year,
                                    stringResource(brand.name),
                                    stringResource(model.name),
                                )
                            }

                            brand != null -> {
                                stringResource(brand.name)
                            }

                            else -> {
                                stringResource(R.string.car_pick_title)
                            }
                        }
                    PickerBar(title, back)
                    when {
                        brand != null && model != null && brand.market == Market.IRAN -> {
                            EcuStep(model, onPick = { onPick(CarChoice(brand.id, model.id, ecuProfileId = it)) })
                        }

                        brand != null && model != null -> {
                            YearStep(brand, model, onPick = { onPick(CarChoice(brand.id, model.id, year = it)) })
                        }

                        brand != null -> {
                            ModelStep(brand, onPick = { modelId = it.id })
                        }

                        else -> {
                            BrandStep(onAuto = onAuto, onPick = { brandId = it.id })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerBar(
    title: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xs, vertical = Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
    }
}

@Composable
private fun BrandStep(
    onAuto: () -> Unit,
    onPick: (CarBrand) -> Unit,
) {
    val (iranian, standard) = CarCatalog.brands.partition { it.market == Market.IRAN }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(BrandCellWidth),
        contentPadding = PaddingValues(Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        fullLine { AutoTile(onAuto) }
        fullLine { SectionLabel(stringResource(R.string.car_section_iranian)) }
        brandTiles(iranian, onPick)
        fullLine { SectionLabel(stringResource(R.string.car_section_standard)) }
        brandTiles(standard, onPick)
    }
}

private fun LazyGridScope.brandTiles(
    brands: List<CarBrand>,
    onPick: (CarBrand) -> Unit,
) {
    items(brands, key = { it.id }) { brand ->
        OutlinedCard(onClick = { onPick(brand) }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.md, horizontal = Spacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                BrandLogo(brand.logo, LogoSize)
                Text(
                    stringResource(brand.name),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun LazyGridScope.fullLine(content: @Composable () -> Unit) {
    item(span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun AutoTile(onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(R.drawable.ic_car),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column {
                Text(stringResource(R.string.ecu_choice_auto), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.car_auto_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = Spacing.md).semantics { heading() },
    )
}

@Composable
private fun ModelStep(
    brand: CarBrand,
    onPick: (CarModel) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(ModelCellWidth),
        contentPadding = PaddingValues(Spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        fullLine {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrandLogo(brand.logo, SmallLogoSize)
                Text(
                    stringResource(R.string.car_pick_model),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(brand.models, key = { it.id }) { model ->
            OutlinedCard(onClick = { onPick(model) }) {
                Column(
                    modifier = Modifier.padding(Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    CarPhoto(model.photo)
                    Text(
                        stringResource(model.name),
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun YearStep(
    brand: CarBrand,
    model: CarModel,
    onPick: (YearBand) -> Unit,
) {
    var blocked by remember(model.id) { mutableStateOf<YearBand?>(null) }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        CarPhoto(model.photo)
        brand.market.years.forEach { option ->
            OutlinedCard(
                onClick = {
                    if (option.compatibility ==
                        Compatibility.UNSUPPORTED
                    ) {
                        blocked = option.band
                    } else {
                        onPick(option.band)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_schedule),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(option.band.label), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(option.note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    CompatibilityChip(option.compatibility)
                }
            }
            if (blocked == option.band) {
                Text(
                    stringResource(R.string.car_year_unsupported),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier =
                        Modifier
                            .padding(horizontal = Spacing.xs)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun CarPickerPreview() {
    OcdTheme {
        CarPickerDialog(onDismiss = {}, onAuto = {}, onPick = {})
    }
}
