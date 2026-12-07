package com.opencardiag.ui.car

import com.google.common.truth.Truth.assertThat
import com.opencardiag.core.obd.vehicle.IranianEcuCatalog
import org.junit.Test

class CarCatalogTest {
    private val brands = CarCatalog.brands

    @Test
    fun `brand ids and model ids within a brand are unique`() {
        assertThat(brands.map { it.id }).containsNoDuplicates()
        for (brand in brands) {
            assertThat(brand.models).isNotEmpty()
            assertThat(brand.models.map { it.id }).containsNoDuplicates()
        }
    }

    @Test
    fun `a choice finds its brand and model`() {
        val choice = CarChoice("kia", "sportage", YearBand.FROM_2008)
        assertThat(CarCatalog.model(choice)?.id).isEqualTo("sportage")
        assertThat(CarCatalog.model(choice.copy(modelId = "nope"))).isNull()
        assertThat(CarCatalog.model(choice.copy(brandId = "nope"))).isNull()
    }

    @Test
    fun `year compatibility follows each market's OBD-II mandate`() {
        val vw = checkNotNull(CarCatalog.brand("volkswagen"))
        val toyota = checkNotNull(CarCatalog.brand("toyota"))
        val table =
            listOf(
                Triple(vw, YearBand.FROM_2001, Compatibility.STANDARD),
                Triple(vw, YearBand.BEFORE_2001, Compatibility.UNSUPPORTED),
                Triple(vw, YearBand.FROM_2008, null),
                Triple(toyota, YearBand.FROM_2008, Compatibility.STANDARD),
                Triple(toyota, YearBand.FROM_2001_TO_2007, Compatibility.LIKELY),
                Triple(toyota, YearBand.BEFORE_2001, Compatibility.UNSUPPORTED),
                Triple(toyota, YearBand.FROM_2001, null),
            )
        for ((brand, year, expected) in table) {
            assertThat(CarCatalog.compatibility(brand, year)).isEqualTo(expected)
        }
    }

    @Test
    fun `every market offers at least one supported year and one too old to support`() {
        for (market in Market.entries - Market.IRAN) {
            val kinds = market.years.map { it.compatibility }
            assertThat(kinds).contains(Compatibility.STANDARD)
            assertThat(kinds).contains(Compatibility.UNSUPPORTED)
            assertThat(market.years.map { it.band }).containsNoDuplicates()
        }
    }

    @Test
    fun `every photo credits an author, a free licence and its Commons page`() {
        val free = setOf("CC0", "CC BY 4.0", "CC BY-SA 3.0", "CC BY-SA 3.0 DE", "CC BY-SA 4.0", "Attribution")
        for (model in brands.flatMap { it.models }) {
            assertThat(model.credit.author).isNotEmpty()
            assertThat(model.credit.license).isIn(free)
            assertThat(model.credit.source).startsWith("https://commons.wikimedia.org/wiki/File:")
        }
    }

    @Test
    fun `Iranian models name existing ECU profiles and foreign models name none`() {
        val known = IranianEcuCatalog.profiles.map { it.id }.toSet()
        for (brand in brands) {
            for (model in brand.models) {
                if (brand.market == Market.IRAN) {
                    assertThat(model.ecuIds).isNotEmpty()
                    assertThat(model.ecuIds).containsNoDuplicates()
                    assertThat(known).containsAtLeastElementsIn(model.ecuIds)
                } else {
                    assertThat(model.ecuIds).isEmpty()
                }
            }
        }
    }

    @Test
    fun `every ECU profile is reachable from at least one Iranian model`() {
        val offered = brands.flatMap { brand -> brand.models.flatMap { it.ecuIds } }.toSet()
        val unreachable = IranianEcuCatalog.profiles.map { it.id }.filterNot { it in offered }
        // Zamyad (bosch_m797) is not in the picker, but the profile is shared with Pride and Tiba.
        assertThat(unreachable).isEmpty()
    }
}
