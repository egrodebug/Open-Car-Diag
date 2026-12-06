package com.opencardiag.ui

import androidx.annotation.StringRes
import com.opencardiag.R
import com.opencardiag.core.obd.obd.DtcSystem
import com.opencardiag.core.obd.obd.ReadinessMonitor
import java.text.NumberFormat
import java.util.Locale

/** Maps core identifiers (PID keys, units, ECU profile ids, monitors) to string resources. */
object Labels {
    @StringRes
    fun pid(key: String): Int =
        when (key) {
            "engine_load" -> R.string.pid_engine_load
            "coolant_temp" -> R.string.pid_coolant_temp
            "stft_b1" -> R.string.pid_stft_b1
            "ltft_b1" -> R.string.pid_ltft_b1
            "intake_map" -> R.string.pid_intake_map
            "engine_rpm" -> R.string.pid_engine_rpm
            "vehicle_speed" -> R.string.pid_vehicle_speed
            "timing_advance" -> R.string.pid_timing_advance
            "intake_air_temp" -> R.string.pid_intake_air_temp
            "maf" -> R.string.pid_maf
            "throttle" -> R.string.pid_throttle
            "o2_b1s1" -> R.string.pid_o2_b1s1
            "run_time" -> R.string.pid_run_time
            "fuel_level" -> R.string.pid_fuel_level
            "barometric" -> R.string.pid_barometric
            "module_voltage" -> R.string.pid_module_voltage
            "ambient_temp" -> R.string.pid_ambient_temp
            "oil_temp" -> R.string.pid_oil_temp
            else -> R.string.value_unknown
        }

    @StringRes
    fun unit(unit: String): Int =
        when (unit) {
            "rpm" -> R.string.unit_rpm
            "km/h" -> R.string.unit_kmh
            "°C" -> R.string.unit_celsius
            "%" -> R.string.unit_percent
            "kPa" -> R.string.unit_kpa
            "V" -> R.string.unit_volt
            "g/s" -> R.string.unit_gs
            "s" -> R.string.unit_seconds
            "°" -> R.string.unit_degree
            else -> R.string.value_unknown
        }

    @StringRes
    fun ecuVehicles(profileId: String): Int =
        when (profileId) {
            "bosch_m797" -> R.string.ecu_vehicles_bosch_m797
            "siemens_c1x" -> R.string.ecu_vehicles_siemens_c1x
            "siemens_cr3" -> R.string.ecu_vehicles_siemens_cr3
            "bosch_me744" -> R.string.ecu_vehicles_bosch_me744
            "bosch_me749" -> R.string.ecu_vehicles_bosch_me749
            "siemens_c1x_ef7" -> R.string.ecu_vehicles_siemens_c1x_ef7
            "sagem_s2000" -> R.string.ecu_vehicles_sagem_s2000
            "sagem_sl96" -> R.string.ecu_vehicles_sagem_sl96
            "bosch_me17" -> R.string.ecu_vehicles_bosch_me17
            "ezu" -> R.string.ecu_vehicles_ezu
            "valeo_j3x" -> R.string.ecu_vehicles_valeo_j3x
            else -> R.string.value_unknown
        }

    @StringRes
    fun dtcSystem(system: DtcSystem): Int =
        when (system) {
            DtcSystem.POWERTRAIN -> R.string.dtc_system_p
            DtcSystem.CHASSIS -> R.string.dtc_system_c
            DtcSystem.BODY -> R.string.dtc_system_b
            DtcSystem.NETWORK -> R.string.dtc_system_u
        }

    @StringRes
    fun monitor(monitor: ReadinessMonitor): Int =
        when (monitor) {
            ReadinessMonitor.MISFIRE -> R.string.monitor_misfire
            ReadinessMonitor.FUEL_SYSTEM -> R.string.monitor_fuel_system
            ReadinessMonitor.COMPONENTS -> R.string.monitor_components
            ReadinessMonitor.CATALYST -> R.string.monitor_catalyst
            ReadinessMonitor.HEATED_CATALYST -> R.string.monitor_heated_catalyst
            ReadinessMonitor.EVAPORATIVE_SYSTEM -> R.string.monitor_evaporative_system
            ReadinessMonitor.SECONDARY_AIR -> R.string.monitor_secondary_air
            ReadinessMonitor.AC_REFRIGERANT -> R.string.monitor_ac_refrigerant
            ReadinessMonitor.OXYGEN_SENSOR -> R.string.monitor_oxygen_sensor
            ReadinessMonitor.OXYGEN_SENSOR_HEATER -> R.string.monitor_oxygen_sensor_heater
            ReadinessMonitor.EGR_SYSTEM -> R.string.monitor_egr_system
            ReadinessMonitor.NMHC_CATALYST -> R.string.monitor_nmhc_catalyst
            ReadinessMonitor.NOX_SCR -> R.string.monitor_nox_scr
            ReadinessMonitor.BOOST_PRESSURE -> R.string.monitor_boost_pressure
            ReadinessMonitor.EXHAUST_GAS_SENSOR -> R.string.monitor_exhaust_gas_sensor
            ReadinessMonitor.PARTICULATE_FILTER -> R.string.monitor_particulate_filter
            ReadinessMonitor.EGR_VVT -> R.string.monitor_egr_vvt
        }

    /** Display formatting in the user's locale (Persian digits on a Persian phone). Never use for OBD commands. */
    fun formatValue(
        value: Double,
        unit: String,
        locale: Locale,
    ): String {
        val digits =
            when (unit) {
                "V", "g/s", "°" -> 1
                else -> 0
            }
        val number =
            NumberFormat
                .getNumberInstance(locale)
                .apply {
                    minimumFractionDigits = digits
                    maximumFractionDigits = digits
                }.format(value)
        // Isolate the number as left-to-right, or an RTL layout draws "-3" as "3-".
        return "$LTR_ISOLATE$number$POP_ISOLATE"
    }

    const val LTR_ISOLATE = '⁦'
    const val POP_ISOLATE = '⁩'

    /** Parses `CODE|description` items of `R.array.dtc_descriptions`. */
    fun parseDtcDescriptions(items: Array<String>): Map<String, String> =
        items
            .mapNotNull { item ->
                val parts = item.split('|', limit = 2)
                if (parts.size == 2) parts[0].trim() to parts[1].trim() else null
            }.toMap()
}
