package com.opencardiag.ui

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NormalRangesTest {
    @Test
    fun `values are classified against their range`() {
        val table =
            listOf(
                Triple("coolant_temp", 90.0, RangeStatus.NORMAL),
                Triple("coolant_temp", 105.0, RangeStatus.NORMAL),
                Triple("coolant_temp", 112.0, RangeStatus.HIGH),
                // A cold engine is not a fault.
                Triple("coolant_temp", 15.0, RangeStatus.NORMAL),
                Triple("module_voltage", 12.5, RangeStatus.NORMAL),
                Triple("module_voltage", 14.4, RangeStatus.NORMAL),
                Triple("module_voltage", 11.2, RangeStatus.LOW),
                Triple("module_voltage", 15.6, RangeStatus.HIGH),
                Triple("ltft_b1", -9.0, RangeStatus.NORMAL),
                Triple("ltft_b1", 12.5, RangeStatus.HIGH),
                Triple("ltft_b1", -14.0, RangeStatus.LOW),
                Triple("stft_b1", 20.0, RangeStatus.NORMAL),
                Triple("stft_b1", 30.0, RangeStatus.HIGH),
                Triple("fuel_level", 6.0, RangeStatus.LOW),
                Triple("oil_temp", 135.0, RangeStatus.HIGH),
                Triple("intake_air_temp", 80.0, RangeStatus.HIGH),
            )
        for ((key, value, expected) in table) {
            assertThat(NormalRanges.status(key, value)).isEqualTo(expected)
        }
    }

    @Test
    fun `driving-dependent values and missing values are never flagged`() {
        assertThat(NormalRanges.status("engine_rpm", 7000.0)).isEqualTo(RangeStatus.NORMAL)
        assertThat(NormalRanges.status("vehicle_speed", 180.0)).isEqualTo(RangeStatus.NORMAL)
        assertThat(NormalRanges.status("coolant_temp", null)).isEqualTo(RangeStatus.NORMAL)
    }
}
