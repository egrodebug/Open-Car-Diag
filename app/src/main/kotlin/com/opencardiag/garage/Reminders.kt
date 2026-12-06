package com.opencardiag.garage

/** A service that should be brought to the owner's attention now. */
data class Reminder(
    val vehicle: Vehicle,
    val due: ServiceDue,
)

object Reminders {
    /**
     * Services due soon or overdue that were not yet notified at that level: each service is announced once when it
     * becomes due soon and once more when it is overdue, however many days it stays that way.
     */
    fun pending(
        data: GarageData,
        today: Long,
    ): List<Reminder> =
        attention(data, today).filter { reminder ->
            val already = data.notified[reminder.due.plan.id]
            already == null || reminder.due.status > already
        }

    /** Every service due soon or overdue, most urgent first; critical services first within the same urgency. */
    fun attention(
        data: GarageData,
        today: Long,
    ): List<Reminder> =
        data.vehicles
            .flatMap { vehicle ->
                ServiceScheduler
                    .due(
                        data,
                        vehicle,
                        today,
                    ).filter { it.status != DueStatus.OK }
                    .map { Reminder(vehicle, it) }
            }.sortedWith(
                compareByDescending<Reminder> { it.due.status }
                    .thenByDescending { it.due.plan.type.critical }
                    .thenBy { it.due.daysLeft ?: Long.MAX_VALUE },
            )
}
