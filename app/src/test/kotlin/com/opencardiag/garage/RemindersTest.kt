package com.opencardiag.garage

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RemindersTest {
    private val car =
        Vehicle("car", "Pride", monthlyKmEstimate = 1_520, readings = listOf(OdometerReading(100, 50_000)))

    private fun garage(
        intervalKm: Int,
        doneAtKm: Int,
        notified: Map<String, DueStatus> = emptyMap(),
    ) = GarageData(
        vehicles = listOf(car),
        plans = listOf(ServicePlan("oil", "car", ServiceType.ENGINE_OIL, intervalKm = intervalKm)),
        records =
            listOf(
                ServiceRecord("r", "car", ServiceType.ENGINE_OIL, "oil", epochDay = 50, odometerKm = doneAtKm),
            ),
        notified = notified,
    )

    @Test
    fun `an overdue service is announced once, not every day`() {
        // Overdue by km: its due day is "today" on every day it stays overdue.
        val data = garage(intervalKm = 5_000, doneAtKm = 40_000)
        val first = Reminders.pending(data, today = 100)
        assertThat(first.map { it.due.status }).containsExactly(DueStatus.OVERDUE)

        val afterNotifying = data.copy(notified = mapOf("oil" to DueStatus.OVERDUE))
        assertThat(Reminders.pending(afterNotifying, today = 100)).isEmpty()
        assertThat(Reminders.pending(afterNotifying, today = 101)).isEmpty()
    }

    @Test
    fun `due soon then overdue gives two reminders`() {
        // 300 km left at 50 km/day: due soon now, overdue a week later.
        val soon = garage(intervalKm = 5_000, doneAtKm = 45_300)
        assertThat(Reminders.pending(soon, today = 100).map { it.due.status }).containsExactly(DueStatus.SOON)

        val notifiedSoon = soon.copy(notified = mapOf("oil" to DueStatus.SOON))
        assertThat(Reminders.pending(notifiedSoon, today = 101)).isEmpty()
        assertThat(Reminders.pending(notifiedSoon, today = 107).map { it.due.status })
            .containsExactly(DueStatus.OVERDUE)
    }

    @Test
    fun `nothing to say about services that are fine`() {
        assertThat(Reminders.pending(garage(intervalKm = 50_000, doneAtKm = 49_000), today = 100)).isEmpty()
    }
}
