package com.opencardiag.garage

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The garage file and backup format: JSON with a format tag and a schema version, tolerant of unknown fields. */
object GarageJson {
    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }

    @Serializable
    private data class Header(
        val format: String = "",
        val schemaVersion: Int = 0,
    )

    fun encode(data: GarageData): String = json.encodeToString(GarageData.serializer(), data)

    /** Null when the text is not a garage document or is damaged. */
    fun decode(text: String): GarageData? =
        parse { json.decodeFromString(GarageData.serializer(), text).takeIf { it.format == GarageData.FORMAT } }

    /** The schema version of a garage document, read before the rest so a newer one is recognized as such. */
    fun schemaVersion(text: String): Int? =
        parse { json.decodeFromString(Header.serializer(), text).takeIf { it.format == GarageData.FORMAT } }
            ?.schemaVersion

    /** Ids unique and non-empty, and every plan and record belongs to a vehicle in the same document. */
    fun isConsistent(data: GarageData): Boolean {
        val vehicleIds = data.vehicles.map { it.id }.toSet()
        val planIds = data.plans.map { it.id }.toSet()
        val recordIds = data.records.map { it.id }.toSet()
        val unique =
            vehicleIds.size == data.vehicles.size &&
                planIds.size == data.plans.size &&
                recordIds.size == data.records.size
        val linked =
            data.plans.all { it.vehicleId in vehicleIds } &&
                data.records.all { it.vehicleId in vehicleIds && (it.planId == null || it.planId in planIds) }
        return unique && linked && (vehicleIds + planIds + recordIds).none { it.isEmpty() }
    }

    private fun <T> parse(block: () -> T): T? =
        try {
            block()
        } catch (ignored: SerializationException) {
            null
        } catch (ignored: IllegalArgumentException) {
            null
        }
}
