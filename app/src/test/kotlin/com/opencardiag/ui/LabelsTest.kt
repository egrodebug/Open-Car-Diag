package com.opencardiag.ui

import com.google.common.truth.Truth.assertThat
import com.opencardiag.R
import com.opencardiag.core.obd.obd.Pids
import com.opencardiag.core.obd.vehicle.IranianEcuCatalog
import org.junit.Test
import java.util.Locale

class LabelsTest {
    @Test
    fun `every dashboard pid and unit has a Persian label`() {
        for (pid in MainViewModel.DASHBOARD_PIDS + Pids.all) {
            assertThat(Labels.pid(pid.key)).isNotEqualTo(R.string.value_unknown)
            assertThat(Labels.unit(pid.unit)).isNotEqualTo(R.string.value_unknown)
        }
    }

    @Test
    fun `every ECU profile has a vehicles label`() {
        for (profile in IranianEcuCatalog.profiles) {
            assertThat(Labels.ecuVehicles(profile.id)).isNotEqualTo(R.string.value_unknown)
        }
    }

    @Test
    fun `values use the display locale and unit precision`() {
        assertThat(Labels.formatValue(820.4, "rpm", Locale.US)).isEqualTo(ltr("820"))
        assertThat(Labels.formatValue(14.19, "V", Locale.US)).isEqualTo(ltr("14.2"))
        assertThat(Labels.formatValue(820.0, "rpm", Locale.forLanguageTag("fa-IR"))).isEqualTo(ltr("۸۲۰"))
    }

    /** Regression: in the right-to-left layout "-3" was drawn as "3-". */
    @Test
    fun `negative values are isolated left-to-right so the minus sign stays in front`() {
        assertThat(Labels.formatValue(-3.1, "%", Locale.US)).isEqualTo(ltr("-3"))
    }

    private fun ltr(text: String) = "${Labels.LTR_ISOLATE}$text${Labels.POP_ISOLATE}"

    @Test
    fun `dtc description items are parsed`() {
        val parsed = Labels.parseDtcDescriptions(arrayOf("P0133|slow O2", "broken", " P0301 | misfire 1 "))
        assertThat(parsed).containsExactly("P0133", "slow O2", "P0301", "misfire 1")
    }
}
