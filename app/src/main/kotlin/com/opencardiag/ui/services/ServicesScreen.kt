package com.opencardiag.ui.services

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.opencardiag.R
import com.opencardiag.garage.DueStatus
import com.opencardiag.garage.GarageData
import com.opencardiag.garage.OdometerReading
import com.opencardiag.garage.ServiceDue
import com.opencardiag.garage.ServicePlan
import com.opencardiag.garage.ServiceRecord
import com.opencardiag.garage.ServiceType
import com.opencardiag.garage.Vehicle
import com.opencardiag.ui.theme.OcdTheme
import com.opencardiag.ui.theme.Spacing
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun ServicesContent(
    state: ServicesUiState,
    onEvent: (ServicesEvent) -> Unit,
    modifier: Modifier = Modifier,
    /** Shown above the car, such as the offer to turn reminders on. */
    notice: (@Composable () -> Unit)? = null,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val selected = state.selected
        when {
            state.loading -> CircularProgressIndicator(modifier = Modifier.padding(Spacing.xl))
            selected == null -> EmptyGarage(onAdd = { onEvent(ServicesEvent.Open(Editor.VehicleForm(null))) })
            else -> GarageList(state, selected, onEvent, notice)
        }
        if (selected != null) {
            ExtendedFloatingActionButton(
                onClick = { onEvent(ServicesEvent.Open(Editor.RecordForm(newRecord(selected, state), isNew = true))) },
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text(stringResource(R.string.record_add)) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(Spacing.lg),
            )
        }
    }
    ServicesEditorHost(state, onEvent)
}

private fun newRecord(
    vehicle: Vehicle,
    state: ServicesUiState,
    plan: ServicePlan? = null,
) = ServiceRecord(
    id = "",
    vehicleId = vehicle.id,
    type = plan?.type ?: ServiceType.ENGINE_OIL,
    planId =
        plan?.id ?: state.dues
            .firstOrNull { it.plan.type == ServiceType.ENGINE_OIL }
            ?.plan
            ?.id,
    customName = plan?.customName,
    epochDay = state.today,
    odometerKm = state.currentKm,
)

@Composable
private fun GarageList(
    state: ServicesUiState,
    vehicle: Vehicle,
    onEvent: (ServicesEvent) -> Unit,
    notice: (@Composable () -> Unit)?,
) {
    LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
        contentPadding = PaddingValues(start = Spacing.lg, end = Spacing.lg, top = Spacing.lg, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "cars") { VehicleChips(state, onEvent) }
        if (notice != null) item(key = "notice") { notice() }
        if (state.critical.isNotEmpty()) item(key = "critical") { CriticalBanner(state, onEvent) }
        item(key = "car") { VehicleCard(state, vehicle, onEvent) }
        item(key = "plan_title") { SectionTitle(stringResource(R.string.plan_title)) }
        items(state.dues, key = { "due_" + it.plan.id }) { due ->
            DueRow(
                due = due,
                onOpen = { onEvent(ServicesEvent.Open(Editor.PlanForm(due.plan, isNew = false))) },
                onDone = {
                    onEvent(ServicesEvent.Open(Editor.RecordForm(newRecord(vehicle, state, due.plan), isNew = true)))
                },
            )
        }
        if (state.paused.isNotEmpty()) {
            item(key = "paused_title") { SectionTitle(stringResource(R.string.paused_title)) }
            items(state.paused, key = { "paused_" + it.id }) { plan ->
                PausedRow(plan, onOpen = { onEvent(ServicesEvent.Open(Editor.PlanForm(plan, isNew = false))) })
            }
        }
        item(key = "add_plan") {
            TextButton(onClick = {
                val plan = ServicePlan("", vehicle.id, ServiceType.CUSTOM, "", intervalKm = null, intervalMonths = 12)
                onEvent(ServicesEvent.Open(Editor.PlanForm(plan, isNew = true)))
            }) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                Text(stringResource(R.string.plan_add), modifier = Modifier.padding(start = Spacing.sm))
            }
        }
        item(key = "history_title") { SectionTitle(stringResource(R.string.history_title)) }
        if (state.history.isEmpty()) {
            item(key = "history_empty") { Text(stringResource(R.string.history_empty)) }
        } else {
            item(key = "total") { TotalCost(state) }
            items(state.history, key = { "rec_" + it.id }) { record ->
                RecordRow(
                    record = record,
                    name = recordName(record, state),
                    currency = state.currency,
                    onOpen = { onEvent(ServicesEvent.Open(Editor.RecordForm(record, isNew = false))) },
                )
            }
        }
    }
}

@Composable
private fun recordName(
    record: ServiceRecord,
    state: ServicesUiState,
): String =
    record.customName?.takeIf { it.isNotBlank() }
        ?: (state.dues.map { it.plan } + state.paused).find { it.id == record.planId }?.let { planName(it) }
        ?: stringResource(ServiceArt.name(record.type))

@Composable
private fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.padding(top = Spacing.sm).semantics { heading() },
    )
}

@Composable
private fun EmptyGarage(
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.widthIn(max = 560.dp).padding(Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            listOf(ServiceType.ENGINE_OIL, ServiceType.BRAKE_PADS, ServiceType.TIRES, ServiceType.INSURANCE).forEach {
                ServiceBadge(it, size = 56.dp)
            }
        }
        Text(stringResource(R.string.garage_empty_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.garage_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onAdd) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null)
            Text(stringResource(R.string.vehicle_add), modifier = Modifier.padding(start = Spacing.sm))
        }
    }
}

@Composable
private fun VehicleChips(
    state: ServicesUiState,
    onEvent: (ServicesEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        state.vehicles.forEach { vehicle ->
            FilterChip(
                selected = vehicle.id == state.selected?.id,
                onClick = { onEvent(ServicesEvent.SelectVehicle(vehicle.id)) },
                label = { Text(vehicle.name) },
                leadingIcon = { Icon(painterResource(R.drawable.ic_car), contentDescription = null) },
            )
        }
        TextButton(onClick = { onEvent(ServicesEvent.Open(Editor.VehicleForm(null))) }) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null)
            Text(stringResource(R.string.vehicle_add), modifier = Modifier.padding(start = Spacing.xs))
        }
    }
}

@PreviewLightDark
@Composable
private fun ServicesPreview() {
    val car = Vehicle("car", "Pride 131", "SE", 1398, "12 ب 345", readings = listOf(OdometerReading(20_000, 120_000)))
    val data =
        GarageData(
            vehicles = listOf(car),
            plans =
                listOf(
                    ServicePlan("oil", "car", ServiceType.ENGINE_OIL, intervalKm = 5_000, intervalMonths = 6),
                    ServicePlan("ins", "car", ServiceType.INSURANCE, intervalMonths = 12),
                    ServicePlan("pads", "car", ServiceType.BRAKE_PADS, intervalKm = 30_000),
                ),
            records =
                listOf(
                    ServiceRecord(
                        "r1",
                        "car",
                        ServiceType.ENGINE_OIL,
                        "oil",
                        epochDay = 19_900,
                        odometerKm = 115_500,
                        cost = 1_850_000,
                    ),
                ),
        )
    OcdTheme {
        ServicesContent(ServicesUiState.from(data, "car", null, null, today = 20_010), onEvent = {})
    }
}
