package com.opencardiag.garage

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.UUID

sealed interface ImportResult {
    data class Imported(
        val vehicles: Int,
        val records: Int,
    ) : ImportResult

    /** Not a garage backup, or damaged. Nothing was changed. */
    data object Invalid : ImportResult

    /** Made by a newer version of the app. Nothing was changed. */
    data object TooNew : ImportResult
}

/**
 * The garage: vehicles, service plans and history, kept in one JSON file in app storage. Fully offline. Writes go to a
 * temporary file that replaces the real one in a single rename, so a crash mid-write never loses data, and a [Mutex]
 * serializes changes. There must be a single instance per file (the application holds it).
 */
class GarageRepository(
    private val file: File,
    private val ioDispatcher: CoroutineDispatcher,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    private val mutex = Mutex()
    private val state = MutableStateFlow(GarageData())
    private var loaded = false

    val data: StateFlow<GarageData> = state.asStateFlow()

    /** Reads the file once; later calls do nothing. A damaged file is kept aside, not overwritten. */
    suspend fun load() = mutex.withLock { loadLocked() }

    private suspend fun loadLocked() {
        if (loaded) return
        state.value =
            withContext(ioDispatcher) {
                if (!file.exists()) return@withContext GarageData()
                GarageJson.decode(file.readText())
                    ?: GarageData().also { file.copyTo(File(file.path + ".damaged"), overwrite = true) }
            }
        loaded = true
    }

    suspend fun addVehicle(
        name: String,
        odometerKm: Int,
        today: Long,
        model: String = "",
        year: Int? = null,
        plate: String = "",
        monthlyKmEstimate: Int = Vehicle.DEFAULT_MONTHLY_KM,
    ): String {
        val vehicle =
            Vehicle(
                id = newId(),
                name = name.trim(),
                model = model.trim(),
                year = year,
                plate = plate.trim(),
                monthlyKmEstimate = monthlyKmEstimate,
                readings = listOf(OdometerReading(today, odometerKm)),
            )
        val plans =
            ServiceType.standard.map {
                ServicePlan(newId(), vehicle.id, it, intervalKm = it.defaultKm, intervalMonths = it.defaultMonths)
            }
        update { it.copy(vehicles = it.vehicles + vehicle, plans = it.plans + plans) }
        return vehicle.id
    }

    suspend fun updateVehicle(vehicle: Vehicle) =
        update { data -> data.copy(vehicles = data.vehicles.map { if (it.id == vehicle.id) vehicle else it }) }

    suspend fun deleteVehicle(vehicleId: String) =
        update { data ->
            val planIds = data.plansOf(vehicleId).map { it.id }.toSet()
            data.copy(
                vehicles = data.vehicles.filterNot { it.id == vehicleId },
                plans = data.plans.filterNot { it.vehicleId == vehicleId },
                records = data.records.filterNot { it.vehicleId == vehicleId },
                notified = data.notified - planIds,
            )
        }

    /** Returns the problem instead of saving when the reading contradicts earlier ones. */
    suspend fun addReading(
        vehicleId: String,
        epochDay: Long,
        km: Int,
    ): ReadingProblem? {
        var problem: ReadingProblem? = null
        update { data ->
            val vehicle = data.vehicles.find { it.id == vehicleId } ?: return@update data
            problem = ServiceScheduler.checkReading(ServiceScheduler.readings(vehicle, data.records), epochDay, km)
            if (problem != null) return@update data
            val updated = vehicle.copy(readings = vehicle.readings + OdometerReading(epochDay, km))
            data.copy(vehicles = data.vehicles.map { if (it.id == vehicleId) updated else it })
        }
        return problem
    }

    /** Adds (empty id) or replaces a plan; returns it as saved. */
    suspend fun savePlan(plan: ServicePlan): ServicePlan {
        val saved = plan.copy(id = plan.id.ifEmpty { newId() }, customName = plan.customName?.trim())
        update { data ->
            val exists = data.plans.any { it.id == saved.id }
            val plans = if (exists) data.plans.map { if (it.id == saved.id) saved else it } else data.plans + saved
            // A changed interval gives a new due date, which deserves a new reminder.
            data.copy(plans = plans, notified = data.notified - saved.id)
        }
        return saved
    }

    suspend fun deletePlan(planId: String) =
        update { data ->
            data.copy(
                plans = data.plans.filterNot { it.id == planId },
                // History stays; it just no longer resets a plan.
                records = data.records.map { if (it.planId == planId) it.copy(planId = null) else it },
                notified = data.notified - planId,
            )
        }

    /**
     * Saves a service; a new record gets an id. Returns the reading problem instead of saving when its odometer value
     * contradicts the car's other readings.
     */
    suspend fun saveRecord(record: ServiceRecord): ReadingProblem? {
        var problem: ReadingProblem? = null
        update { data ->
            val vehicle = data.vehicles.find { it.id == record.vehicleId } ?: return@update data
            val others = data.records.filterNot { it.id == record.id }
            problem =
                record.odometerKm?.let {
                    ServiceScheduler.checkReading(ServiceScheduler.readings(vehicle, others), record.epochDay, it)
                }
            if (problem != null) return@update data
            val saved = if (record.id.isEmpty()) record.copy(id = newId()) else record
            data.copy(
                records = others + saved,
                notified = saved.planId?.let { data.notified - it } ?: data.notified,
            )
        }
        return problem
    }

    suspend fun deleteRecord(recordId: String) =
        update { data -> data.copy(records = data.records.filterNot { it.id == recordId }) }

    suspend fun setCurrency(currency: String?) = update { it.copy(currency = currency?.trim()?.ifEmpty { null }) }

    suspend fun markNotified(levels: Map<String, DueStatus>) = update { it.copy(notified = it.notified + levels) }

    /** The whole garage as a backup document. */
    fun export(): String = GarageJson.encode(state.value)

    /** Replaces the garage with a backup, after checking all of it; on any problem nothing changes. */
    suspend fun import(text: String): ImportResult {
        val version = GarageJson.schemaVersion(text) ?: return ImportResult.Invalid
        if (version > GarageData.SCHEMA_VERSION) return ImportResult.TooNew
        val data = GarageJson.decode(text)?.takeIf(GarageJson::isConsistent) ?: return ImportResult.Invalid
        update { data.copy(schemaVersion = GarageData.SCHEMA_VERSION) }
        return ImportResult.Imported(data.vehicles.size, data.records.size)
    }

    private suspend fun update(change: (GarageData) -> GarageData) =
        mutex.withLock {
            // Never write over a file that was not read yet.
            loadLocked()
            val before = state.value
            val after = change(before)
            if (after == before) return@withLock
            withContext(ioDispatcher) { write(after) }
            state.value = after
        }

    private fun write(data: GarageData) {
        file.parentFile?.let { if (!it.isDirectory && !it.mkdirs()) throw IOException("cannot create ${it.name}") }
        val temp = File(file.path + ".tmp")
        temp.writeText(GarageJson.encode(data))
        Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    }
}
