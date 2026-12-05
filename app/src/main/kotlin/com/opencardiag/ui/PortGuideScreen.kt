package com.opencardiag.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.opencardiag.R
import com.opencardiag.ui.theme.OcdTheme
import com.opencardiag.ui.theme.Spacing

/** How sure we are about a location; shown with an icon and text, never by color alone. */
enum class PortConfidence { SOURCED, REPORTED, UNKNOWN }

data class PortLocation(
    @param:StringRes val vehicles: Int,
    @param:StringRes val location: Int,
    val confidence: PortConfidence,
)

/** From features/02-vehicles-ecus-protocols.md. Update the confidence there and here together. */
val PortLocations: List<PortLocation> =
    listOf(
        PortLocation(R.string.port_vehicles_samand, R.string.port_location_samand, PortConfidence.SOURCED),
        PortLocation(R.string.port_vehicles_dena_plus, R.string.port_location_dena_plus, PortConfidence.SOURCED),
        PortLocation(R.string.port_vehicles_206_rana, R.string.port_location_206_rana, PortConfidence.REPORTED),
        PortLocation(R.string.port_vehicles_pride_tiba, R.string.port_location_pride_tiba, PortConfidence.REPORTED),
        PortLocation(R.string.port_vehicles_405_pars, R.string.port_location_405_pars, PortConfidence.UNKNOWN),
    )

@Composable
fun PortGuideScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    PortGuideContent(onBack, modifier)
}

@Composable
fun PortGuideContent(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier =
                Modifier
                    .widthIn(max = Spacing.maxContentWidth)
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
                }
                Text(
                    stringResource(R.string.port_guide_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.port_guide_general),
                    modifier = Modifier.padding(Spacing.lg),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            PortLocations.forEach { PortRow(it) }
            Text(
                stringResource(R.string.port_guide_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PortRow(
    port: PortLocation,
    modifier: Modifier = Modifier,
) {
    val (icon, text, tint) =
        when (port.confidence) {
            PortConfidence.SOURCED -> {
                Triple(R.drawable.ic_check_circle, R.string.port_confidence_sourced, MaterialTheme.colorScheme.primary)
            }

            PortConfidence.REPORTED -> {
                Triple(
                    R.drawable.ic_info,
                    R.string.port_confidence_reported,
                    MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            PortConfidence.UNKNOWN -> {
                Triple(R.drawable.ic_warning, R.string.port_confidence_unknown, MaterialTheme.colorScheme.error)
            }
        }
    OutlinedCard(modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Column(modifier = Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(port.vehicles), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(port.location), style = MaterialTheme.typography.bodyLarge)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                Text(
                    stringResource(text),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PortGuidePreview() {
    OcdTheme { PortGuideContent(onBack = {}) }
}
