package com.opencardiag.ui.services

import com.opencardiag.garage.GarageData
import com.opencardiag.garage.Reminder
import com.opencardiag.garage.Reminders
import com.opencardiag.garage.ServiceDue
import com.opencardiag.garage.ServicePlan
import com.opencardiag.garage.ServiceRecord
import com.opencardiag.garage.ServiceScheduler
import com.opencardiag.garage.UsageRate
import com.opencardiag.garage.Vehicle

/** The one dialog open on the Services screen, if any. */
sealed interface Editor {
    /** [vehicle] null adds a new car. */
    data class VehicleForm(
        val vehicle: Vehicle?,
    ) : Editor

    data class RecordForm(
        val record: ServiceRecord,
        val isNew: Boolean,
    ) : Editor

    data class PlanForm(
        val plan: ServicePlan,
        val isNew: Boolean,
    ) : Editor

    data class ReadingForm(
        val vehicleId: String,
        val suggestedKm: Int?,
    ) : Editor

    data class ConfirmDeleteVehicle(
        val vehicle: Vehicle,
    ) : Editor

    data class ConfirmDeleteRecord(
        val record: ServiceRecord,
    ) : Editor
}

enum class ServicesMessage { SAVED, READING_TOO_LOW, READING_TOO_HIGH, SAVE_FAILED }

/** What the user typed in the car form. Odometer only matters for a new car. */
data class VehicleInput(
    val name: String,
    val model: String,
    val year: Int?,
    val plate: String,
    val monthlyKm: Int,
    val odometerKm: Int,
)

data class ServicesUiState(
    val loading: Boolean = true,
    val today: Long = 0,
    val vehicles: List<Vehicle> = emptyList(),
    val selected: Vehicle? = null,
    /** Enabled plans of the selected car, most urgent first. */
    val dues: List<ServiceDue> = emptyList(),
    /** Plans of the selected car that are switched off or have no interval. */
    val paused: List<ServicePlan> = emptyList(),
    /** Selected car's services, newest first. */
    val history: List<ServiceRecord> = emptyList(),
    val totalCost: Long = 0,
    val currentKm: Int? = null,
    val usage: UsageRate? = null,
    /** Critical services due soon or overdue, across all cars. */
    val critical: List<Reminder> = emptyList(),
    val currency: String? = null,
    val editor: Editor? = null,
    val message: ServicesMessage? = null,
) {
    companion object {
        fun from(
            data: GarageData,
            selectedId: String?,
            editor: Editor?,
            message: ServicesMessage?,
            today: Long,
        ): ServicesUiState {
            val selected = data.vehicles.find { it.id == selectedId } ?: data.vehicles.firstOrNull()
            val base =
                ServicesUiState(
                    loading = false,
                    today = today,
                    vehicles = data.vehicles,
                    selected = selected,
                    critical = Reminders.attention(data, today).filter { it.due.plan.type.critical },
                    currency = data.currency,
                    editor = editor,
                    message = message,
                )
            if (selected == null) return base
            val records = data.recordsOf(selected.id)
            val readings = ServiceScheduler.readings(selected, records)
            val usage = ServiceScheduler.usage(selected, readings)
            val dues = ServiceScheduler.due(data, selected, today)
            val tracked = dues.map { it.plan.id }.toSet()
            return base.copy(
                dues = dues,
                paused = data.plansOf(selected.id).filterNot { it.id in tracked },
                history =
                    records.sortedWith(
                        compareByDescending<ServiceRecord> { it.epochDay }.thenByDescending { it.odometerKm },
                    ),
                totalCost = records.sumOf { it.cost ?: 0L },
                currentKm = ServiceScheduler.estimatedKm(readings, usage, today),
                usage = usage,
            )
        }
    }
}

sealed interface ServicesEvent {
    data class SelectVehicle(
        val vehicleId: String,
    ) : ServicesEvent

    data class Open(
        val editor: Editor,
    ) : ServicesEvent

    data object CloseEditor : ServicesEvent

    data class SaveVehicle(
        val vehicleId: String?,
        val input: VehicleInput,
    ) : ServicesEvent

    data class DeleteVehicle(
        val vehicleId: String,
    ) : ServicesEvent

    data class SaveRecord(
        val record: ServiceRecord,
    ) : ServicesEvent

    data class DeleteRecord(
        val recordId: String,
    ) : ServicesEvent

    data class SavePlan(
        val plan: ServicePlan,
    ) : ServicesEvent

    data class DeletePlan(
        val planId: String,
    ) : ServicesEvent

    data class AddReading(
        val vehicleId: String,
        val epochDay: Long,
        val km: Int,
    ) : ServicesEvent

    data object MessageShown : ServicesEvent
}
