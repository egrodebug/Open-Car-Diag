package com.opencardiag.ui.services

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.opencardiag.R
import com.opencardiag.garage.ServicePlan
import com.opencardiag.garage.ServiceType
import com.opencardiag.ui.theme.OcdTheme
import com.opencardiag.ui.theme.Spacing

/** Illustration, name and colour family of each service type. */
object ServiceArt {
    private enum class Family { FLUID, PART, PAPERWORK }

    @DrawableRes
    fun image(type: ServiceType): Int =
        when (type) {
            ServiceType.ENGINE_OIL -> R.drawable.svc_engine_oil
            ServiceType.OIL_FILTER -> R.drawable.svc_oil_filter
            ServiceType.AIR_FILTER -> R.drawable.svc_air_filter
            ServiceType.CABIN_FILTER -> R.drawable.svc_cabin_filter
            ServiceType.FUEL_FILTER -> R.drawable.svc_fuel_filter
            ServiceType.BRAKE_PADS -> R.drawable.svc_brake_pads
            ServiceType.BRAKE_FLUID -> R.drawable.svc_brake_fluid
            ServiceType.COOLANT -> R.drawable.svc_coolant
            ServiceType.SPARK_PLUGS -> R.drawable.svc_spark_plugs
            ServiceType.TIMING_BELT -> R.drawable.svc_timing_belt
            ServiceType.TIRES -> R.drawable.svc_tires
            ServiceType.BATTERY -> R.drawable.svc_battery
            ServiceType.TRANSMISSION_OIL -> R.drawable.svc_transmission_oil
            ServiceType.WIPERS -> R.drawable.svc_wipers
            ServiceType.INSPECTION -> R.drawable.svc_inspection
            ServiceType.INSURANCE -> R.drawable.svc_insurance
            ServiceType.CUSTOM -> R.drawable.svc_custom
        }

    @StringRes
    fun name(type: ServiceType): Int =
        when (type) {
            ServiceType.ENGINE_OIL -> R.string.svc_engine_oil
            ServiceType.OIL_FILTER -> R.string.svc_oil_filter
            ServiceType.AIR_FILTER -> R.string.svc_air_filter
            ServiceType.CABIN_FILTER -> R.string.svc_cabin_filter
            ServiceType.FUEL_FILTER -> R.string.svc_fuel_filter
            ServiceType.BRAKE_PADS -> R.string.svc_brake_pads
            ServiceType.BRAKE_FLUID -> R.string.svc_brake_fluid
            ServiceType.COOLANT -> R.string.svc_coolant
            ServiceType.SPARK_PLUGS -> R.string.svc_spark_plugs
            ServiceType.TIMING_BELT -> R.string.svc_timing_belt
            ServiceType.TIRES -> R.string.svc_tires
            ServiceType.BATTERY -> R.string.svc_battery
            ServiceType.TRANSMISSION_OIL -> R.string.svc_transmission_oil
            ServiceType.WIPERS -> R.string.svc_wipers
            ServiceType.INSPECTION -> R.string.svc_inspection
            ServiceType.INSURANCE -> R.string.svc_insurance
            ServiceType.CUSTOM -> R.string.svc_custom
        }

    private fun family(type: ServiceType): Family =
        when (type) {
            ServiceType.ENGINE_OIL, ServiceType.BRAKE_FLUID, ServiceType.COOLANT, ServiceType.TRANSMISSION_OIL,
            ServiceType.FUEL_FILTER, ServiceType.OIL_FILTER,
            -> Family.FLUID

            ServiceType.INSPECTION, ServiceType.INSURANCE -> Family.PAPERWORK

            else -> Family.PART
        }

    @Composable
    fun colors(type: ServiceType): Pair<Color, Color> {
        val scheme = MaterialTheme.colorScheme
        return when (family(type)) {
            Family.FLUID -> scheme.primaryContainer to scheme.onPrimaryContainer
            Family.PART -> scheme.secondaryContainer to scheme.onSecondaryContainer
            Family.PAPERWORK -> scheme.tertiaryContainer to scheme.onTertiaryContainer
        }
    }
}

/** The plan's display name: the user's own for a custom service, otherwise the type's. */
@Composable
fun planName(plan: ServicePlan): String =
    plan.customName?.takeIf { plan.type == ServiceType.CUSTOM && it.isNotBlank() }
        ?: stringResource(ServiceArt.name(plan.type))

/** A service illustration on a round badge in its family colour. Decorative: the name is always shown next to it. */
@Composable
fun ServiceBadge(
    type: ServiceType,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val (container, content) = ServiceArt.colors(type)
    Box(
        modifier = modifier.size(size).background(container, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(ServiceArt.image(type)),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(size * 0.62f),
        )
    }
}

@PreviewLightDark
@Composable
private fun ServiceGalleryPreview() {
    OcdTheme {
        Surface {
            ServiceGallery(modifier = Modifier.padding(Spacing.lg))
        }
    }
}

/** Every illustration with its name; used for previews and the design check. */
@Composable
fun ServiceGallery(modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        ServiceType.entries.forEach { type ->
            Column(modifier = Modifier.width(88.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ServiceBadge(type, size = 64.dp)
                Text(
                    stringResource(ServiceArt.name(type)),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
        }
    }
}
