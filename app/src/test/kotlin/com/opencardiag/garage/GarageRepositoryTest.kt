package com.opencardiag.garage

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class GarageRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file: File by lazy { File(folder.root, "garage/garage.json") }

    private fun TestScope.repository(): GarageRepository {
        var next = 0
        return GarageRepository(file, StandardTestDispatcher(testScheduler), newId = { "id${next++}" })
    }

    @Test
    fun `a new car gets every standard service and survives a restart`() =
        runTest {
            val repo = repository()
            val id = repo.addVehicle("Pride", odometerKm = 120_000, today = 20_000)

            val data = repo.data.value
            assertThat(data.vehicles.single().readings).containsExactly(OdometerReading(20_000, 120_000))
            assertThat(data.plansOf(id).map { it.type }).containsExactlyElementsIn(ServiceType.standard)
            val oil = data.plansOf(id).first { it.type == ServiceType.ENGINE_OIL }
            assertThat(oil.intervalKm).isEqualTo(ServiceType.ENGINE_OIL.defaultKm)

            val reopened = repository().apply { load() }
            assertThat(reopened.data.value).isEqualTo(data)
            assertThat(File(file.path + ".tmp").exists()).isFalse()
        }

    @Test
    fun `odometer readings that go backwards are refused`() =
        runTest {
            val repo = repository()
            val id = repo.addVehicle("Pride", odometerKm = 120_000, today = 20_000)

            assertThat(repo.addReading(id, 20_010, 119_000)).isEqualTo(ReadingProblem.LOWER_THAN_BEFORE)
            assertThat(repo.addReading(id, 20_010, 120_500)).isNull()
            assertThat(
                repo.data.value.vehicles
                    .single()
                    .readings
                    .map { it.km },
            ).containsExactly(120_000, 120_500)

            val record = ServiceRecord("", id, ServiceType.ENGINE_OIL, epochDay = 20_005, odometerKm = 121_000)
            assertThat(repo.saveRecord(record)).isEqualTo(ReadingProblem.HIGHER_THAN_AFTER)
            assertThat(repo.data.value.records).isEmpty()
        }

    @Test
    fun `recording a service clears its reminder and deleting a car removes all of it`() =
        runTest {
            val repo = repository()
            val id = repo.addVehicle("Pride", odometerKm = 120_000, today = 20_000)
            val oil =
                repo.data.value
                    .plansOf(id)
                    .first { it.type == ServiceType.ENGINE_OIL }
            repo.markNotified(mapOf(oil.id to DueStatus.OVERDUE))

            repo.saveRecord(ServiceRecord("", id, ServiceType.ENGINE_OIL, oil.id, epochDay = 20_050, cost = 1_200_000))
            val saved =
                repo.data.value.records
                    .single()
            assertThat(saved.id).isNotEmpty()
            assertThat(repo.data.value.notified).doesNotContainKey(oil.id)

            repo.addVehicle("Peugeot 405", odometerKm = 80_000, today = 20_000)
            repo.deleteVehicle(id)
            val left = repo.data.value
            assertThat(left.vehicles.map { it.name }).containsExactly("Peugeot 405")
            assertThat(left.plans.all { it.vehicleId == left.vehicles.single().id }).isTrue()
            assertThat(left.records).isEmpty()
        }

    @Test
    fun `deleting a plan keeps its history`() =
        runTest {
            val repo = repository()
            val id = repo.addVehicle("Pride", odometerKm = 120_000, today = 20_000)
            val plan = repo.savePlan(ServicePlan("", id, ServiceType.CUSTOM, " Clutch ", intervalKm = 80_000))
            assertThat(plan.customName).isEqualTo("Clutch")
            repo.saveRecord(ServiceRecord("", id, ServiceType.CUSTOM, plan.id, "Clutch", epochDay = 20_001))

            repo.deletePlan(plan.id)
            assertThat(
                repo.data.value.records
                    .single()
                    .planId,
            ).isNull()
            assertThat(GarageJson.isConsistent(repo.data.value)).isTrue()
        }

    @Test
    fun `backup moves the whole garage to another device`() =
        runTest {
            val source = repository()
            val id = source.addVehicle("Pride", odometerKm = 120_000, today = 20_000)
            source.saveRecord(ServiceRecord("", id, ServiceType.BATTERY, epochDay = 20_001, cost = 3_500_000))
            source.setCurrency("تومان")
            val backup = source.export()

            file.delete()
            val target = repository()
            target.addVehicle("Old car", odometerKm = 1, today = 1)
            assertThat(target.import(backup)).isEqualTo(ImportResult.Imported(vehicles = 1, records = 1))
            assertThat(target.data.value).isEqualTo(source.data.value)
        }

    @Test
    fun `a bad backup changes nothing`() =
        runTest {
            val repo = repository()
            repo.addVehicle("Pride", odometerKm = 120_000, today = 20_000)
            val before = repo.data.value
            val orphanRecord =
                """{"format":"open-car-diag-garage","schemaVersion":1,"vehicles":[],""" +
                    """"records":[{"id":"r","vehicleId":"gone","type":"BATTERY","epochDay":1}]}"""
            val cases =
                listOf(
                    "" to ImportResult.Invalid,
                    "not json" to ImportResult.Invalid,
                    """{"vehicles":[]}""" to ImportResult.Invalid,
                    """{"format":"something-else","schemaVersion":1}""" to ImportResult.Invalid,
                    """{"format":"open-car-diag-garage","schemaVersion":1,"vehicles":[{"name":"x"}]}""" to
                        ImportResult.Invalid,
                    orphanRecord to ImportResult.Invalid,
                    """{"format":"open-car-diag-garage","schemaVersion":99}""" to ImportResult.TooNew,
                )
            cases.forEach { (text, expected) ->
                assertThat(repo.import(text)).isEqualTo(expected)
                assertThat(repo.data.value).isEqualTo(before)
            }
        }

    @Test
    fun `unknown fields from a newer minor version are ignored`() =
        runTest {
            val repo = repository()
            val text =
                """{"format":"open-car-diag-garage","schemaVersion":1,"color":"red",""" +
                    """"vehicles":[{"id":"v","name":"Pride","fuel":"CNG"}]}"""
            assertThat(repo.import(text)).isEqualTo(ImportResult.Imported(vehicles = 1, records = 0))
        }

    @Test
    fun `a damaged file is kept aside instead of being overwritten`() =
        runTest {
            file.parentFile?.mkdirs()
            file.writeText("{ broken")
            val repo = repository()
            repo.load()
            assertThat(repo.data.value).isEqualTo(GarageData())
            assertThat(File(file.path + ".damaged").readText()).isEqualTo("{ broken")
        }
}
