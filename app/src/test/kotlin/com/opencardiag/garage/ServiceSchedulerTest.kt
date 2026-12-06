package com.opencardiag.garage

import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.time.LocalDate

private const val DAY0 = 20_000L

/** 1 520 km a month is exactly 50 km a day. */
private fun car(
    readings: List<OdometerReading> = listOf(OdometerReading(DAY0, 50_000)),
    monthlyKm: Int = 1_520,
) = Vehicle(id = "car", name = "Pride", monthlyKmEstimate = monthlyKm, readings = readings)

private fun plan(
    km: Int? = null,
    months: Int? = null,
    id: String = "plan",
    enabled: Boolean = true,
) = ServicePlan(id, "car", ServiceType.ENGINE_OIL, intervalKm = km, intervalMonths = months, enabled = enabled)

private fun done(
    day: Long,
    km: Int?,
    planId: String = "plan",
) = ServiceRecord("r$day", "car", ServiceType.ENGINE_OIL, planId = planId, epochDay = day, odometerKm = km)

class ServiceSchedulerTest {
    private data class Case(
        val name: String,
        val vehicle: Vehicle,
        val plan: ServicePlan,
        val records: List<ServiceRecord>,
        val today: Long,
        val status: DueStatus,
        val kmLeft: Int?,
        val daysLeft: Long?,
        val fromHistory: Boolean,
    )

    private fun yearAfter(day: Long) = LocalDate.ofEpochDay(day).plusMonths(12).toEpochDay()

    private val dueCases =
        listOf(
            // Counts from the first reading; 4 500 km left at 50 km/day is 90 days.
            Case("no history, km", car(), plan(km = 5_000), emptyList(), DAY0 + 10, DueStatus.OK, 4_500, 90, false),
            Case(
                "date limit comes first",
                car(),
                plan(km = 50_000, months = 12),
                listOf(done(DAY0 - 360, 49_000)),
                DAY0,
                DueStatus.SOON,
                49_000,
                yearAfter(DAY0 - 360) - DAY0,
                true,
            ),
            Case(
                "overdue by km",
                car(),
                plan(km = 5_000),
                listOf(done(DAY0 - 200, 44_000)),
                DAY0,
                DueStatus.OVERDUE,
                -1_000,
                0,
                true,
            ),
            Case(
                "overdue by date, km still fine",
                car(),
                plan(km = 10_000, months = 6),
                listOf(done(DAY0 - 200, 49_000)),
                DAY0,
                DueStatus.OVERDUE,
                9_000,
                LocalDate.ofEpochDay(DAY0 - 200).plusMonths(6).toEpochDay() - DAY0,
                true,
            ),
            // Car not driven (estimate 0, readings too close to measure): no date, but only 400 km left.
            Case(
                "soon by km alone",
                car(monthlyKm = 0),
                plan(km = 5_000),
                listOf(done(DAY0 - 10, 45_400)),
                DAY0,
                DueStatus.SOON,
                400,
                null,
                true,
            ),
            Case(
                "soon by days",
                car(),
                plan(km = 5_000),
                listOf(done(DAY0, 50_000)),
                DAY0 + 88,
                DueStatus.SOON,
                600,
                12,
                true,
            ),
            // A record without km: the odometer that day is extrapolated from the reading before it.
            Case(
                "record without km",
                car(),
                plan(km = 5_000),
                listOf(done(DAY0 + 20, null)),
                DAY0 + 20,
                DueStatus.OK,
                5_000,
                100,
                true,
            ),
        )

    @Test
    fun `next service is the earlier of the km and the date limit`() {
        dueCases.forEach { c ->
            val data = GarageData(vehicles = listOf(c.vehicle), plans = listOf(c.plan), records = c.records)
            val due = ServiceScheduler.due(data, c.vehicle, c.today).single()
            assertWithMessage(c.name).that(due.status).isEqualTo(c.status)
            assertWithMessage(c.name).that(due.kmLeft).isEqualTo(c.kmLeft)
            assertWithMessage(c.name).that(due.daysLeft).isEqualTo(c.daysLeft)
            assertWithMessage(c.name).that(due.fromHistory).isEqualTo(c.fromHistory)
        }
    }

    @Test
    fun `usage is the owner's estimate until readings span two weeks`() {
        val vehicle = car(monthlyKm = 1_520)
        val short = listOf(OdometerReading(DAY0, 50_000), OdometerReading(DAY0 + 5, 50_900))
        val estimated = ServiceScheduler.usage(vehicle, short)
        assertThat(estimated.measured).isFalse()
        assertThat(estimated.kmPerDay).isWithin(1e-9).of(50.0)

        val long = listOf(OdometerReading(DAY0, 50_000), OdometerReading(DAY0 + 30, 53_000))
        val measured = ServiceScheduler.usage(vehicle, long)
        assertThat(measured.measured).isTrue()
        assertThat(measured.kmPerDay).isWithin(1e-9).of(100.0)
        assertThat(ServiceScheduler.estimatedKm(long, UsageRate(100.0, true), DAY0 + 40)).isEqualTo(54_000)
    }

    @Test
    fun `service records count as odometer readings`() {
        val vehicle = car()
        val readings = ServiceScheduler.readings(vehicle, listOf(done(DAY0 - 30, 48_500), done(DAY0 - 5, null)))
        assertThat(readings)
            .containsExactly(OdometerReading(DAY0 - 30, 48_500), OdometerReading(DAY0, 50_000))
            .inOrder()
    }

    @Test
    fun `odometer readings must not go backwards`() {
        val readings = listOf(OdometerReading(DAY0, 50_000), OdometerReading(DAY0 + 30, 52_000))
        val cases =
            listOf(
                Triple(DAY0 + 10, 51_000, null),
                Triple(DAY0, 50_000, null),
                Triple(DAY0 + 40, 52_000, null),
                Triple(DAY0 + 10, 49_999, ReadingProblem.LOWER_THAN_BEFORE),
                Triple(DAY0 + 40, 51_000, ReadingProblem.LOWER_THAN_BEFORE),
                Triple(DAY0 - 10, 50_001, ReadingProblem.HIGHER_THAN_AFTER),
                Triple(DAY0 + 10, 52_001, ReadingProblem.HIGHER_THAN_AFTER),
                Triple(DAY0 + 10, -1, ReadingProblem.NEGATIVE),
            )
        cases.forEach { (day, km, expected) ->
            assertWithMessage("$day $km").that(ServiceScheduler.checkReading(readings, day, km)).isEqualTo(expected)
        }
    }

    @Test
    fun `disabled plans are left out and overdue ones come first`() {
        val plans =
            listOf(
                plan(km = 50_000, id = "ok"),
                plan(km = 1_000, id = "overdue"),
                plan(km = 1_000, id = "off", enabled = false),
                plan(id = "no interval"),
            )
        val records = listOf(done(DAY0 - 100, 45_000, "ok"), done(DAY0 - 100, 45_000, "overdue"))
        val data = GarageData(vehicles = listOf(car()), plans = plans, records = records)
        val due = ServiceScheduler.due(data, car(), DAY0)
        assertThat(due.map { it.plan.id }).containsExactly("overdue", "ok").inOrder()
    }

    /** Regression: backdating insurance a year made every never-recorded service overdue (found on the emulator). */
    @Test
    fun `an old record of one service does not move the start of the others`() {
        val plans = listOf(plan(months = 12, id = "insurance"), plan(months = 6, id = "never done"))
        val records = listOf(done(DAY0 - 400, 50_000, "insurance"))
        val data = GarageData(vehicles = listOf(car()), plans = plans, records = records)
        val due = ServiceScheduler.due(data, car(), DAY0).associateBy { it.plan.id }
        assertThat(due.getValue("insurance").status).isEqualTo(DueStatus.OVERDUE)
        val never = due.getValue("never done")
        assertThat(never.status).isEqualTo(DueStatus.OK)
        assertThat(never.dueDay).isEqualTo(LocalDate.ofEpochDay(DAY0).plusMonths(6).toEpochDay())
    }
}
