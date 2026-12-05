package com.opencardiag.core.obd.obd

/**
 * A standard SAE J1979 mode 01 parameter. Formulas use the data bytes A, B, ... that follow `41 <pid>`.
 *
 * Kept as data so the UI, the poller and the tests all read the same table.
 */
data class PidDefinition(
    val pid: Int,
    val key: String,
    val unit: String,
    val dataBytes: Int,
    val min: Double,
    val max: Double,
    val formula: (IntArray) -> Double,
) {
    val requestCommand: String get() = fmt("01%02X", pid)
}

object Pids {
    val ENGINE_LOAD = PidDefinition(0x04, "engine_load", "%", 1, 0.0, 100.0) { it[0] * 100.0 / 255 }
    val COOLANT_TEMP = PidDefinition(0x05, "coolant_temp", "°C", 1, -40.0, 215.0) { it[0] - 40.0 }
    val SHORT_FUEL_TRIM_1 = PidDefinition(0x06, "stft_b1", "%", 1, -100.0, 99.2) { (it[0] - 128) * 100.0 / 128 }
    val LONG_FUEL_TRIM_1 = PidDefinition(0x07, "ltft_b1", "%", 1, -100.0, 99.2) { (it[0] - 128) * 100.0 / 128 }
    val INTAKE_MAP = PidDefinition(0x0B, "intake_map", "kPa", 1, 0.0, 255.0) { it[0].toDouble() }
    val ENGINE_RPM = PidDefinition(0x0C, "engine_rpm", "rpm", 2, 0.0, 16383.75) { (it[0] * 256 + it[1]) / 4.0 }
    val VEHICLE_SPEED = PidDefinition(0x0D, "vehicle_speed", "km/h", 1, 0.0, 255.0) { it[0].toDouble() }
    val TIMING_ADVANCE = PidDefinition(0x0E, "timing_advance", "°", 1, -64.0, 63.5) { it[0] / 2.0 - 64 }
    val INTAKE_AIR_TEMP = PidDefinition(0x0F, "intake_air_temp", "°C", 1, -40.0, 215.0) { it[0] - 40.0 }
    val MAF = PidDefinition(0x10, "maf", "g/s", 2, 0.0, 655.35) { (it[0] * 256 + it[1]) / 100.0 }
    val THROTTLE = PidDefinition(0x11, "throttle", "%", 1, 0.0, 100.0) { it[0] * 100.0 / 255 }
    val O2_B1S1_VOLTAGE = PidDefinition(0x14, "o2_b1s1", "V", 2, 0.0, 1.275) { it[0] / 200.0 }
    val RUN_TIME = PidDefinition(0x1F, "run_time", "s", 2, 0.0, 65535.0) { (it[0] * 256 + it[1]).toDouble() }
    val FUEL_LEVEL = PidDefinition(0x2F, "fuel_level", "%", 1, 0.0, 100.0) { it[0] * 100.0 / 255 }
    val BAROMETRIC = PidDefinition(0x33, "barometric", "kPa", 1, 0.0, 255.0) { it[0].toDouble() }
    val MODULE_VOLTAGE = PidDefinition(0x42, "module_voltage", "V", 2, 0.0, 65.535) { (it[0] * 256 + it[1]) / 1000.0 }
    val AMBIENT_TEMP = PidDefinition(0x46, "ambient_temp", "°C", 1, -40.0, 215.0) { it[0] - 40.0 }
    val OIL_TEMP = PidDefinition(0x5C, "oil_temp", "°C", 1, -40.0, 210.0) { it[0] - 40.0 }

    val all: List<PidDefinition> =
        listOf(
            ENGINE_LOAD,
            COOLANT_TEMP,
            SHORT_FUEL_TRIM_1,
            LONG_FUEL_TRIM_1,
            INTAKE_MAP,
            ENGINE_RPM,
            VEHICLE_SPEED,
            TIMING_ADVANCE,
            INTAKE_AIR_TEMP,
            MAF,
            THROTTLE,
            O2_B1S1_VOLTAGE,
            RUN_TIME,
            FUEL_LEVEL,
            BAROMETRIC,
            MODULE_VOLTAGE,
            AMBIENT_TEMP,
            OIL_TEMP,
        )

    fun byPid(pid: Int): PidDefinition? = all.firstOrNull { it.pid == pid }

    /** `0100`, `0120`, `0140`, ... */
    fun supportedPidsCommand(base: Int): String = fmt("01%02X", base)

    /** Mode 02 request for [pid] of freeze frame [frame]: `020C00` is engine speed in frame 0. */
    fun freezeFrameCommand(
        pid: Int,
        frame: Int = 0,
    ): String = fmt("02%02X%02X", pid, frame)
}
