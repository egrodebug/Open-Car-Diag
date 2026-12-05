package com.opencardiag.ui

/** One polled value. [value] is null when the car did not answer, so the chart shows a gap instead of a zero. */
data class Sample(
    val timeMs: Long,
    val value: Double?,
)

/**
 * The last [windowMs] of samples for each PID key, kept for the live chart. Only touched from the main thread.
 */
class LiveHistory(
    val windowMs: Long = DEFAULT_WINDOW_MS,
) {
    private val byKey = mutableMapOf<String, ArrayDeque<Sample>>()

    fun add(
        key: String,
        timeMs: Long,
        value: Double?,
    ) {
        val samples = byKey.getOrPut(key) { ArrayDeque() }
        samples.addLast(Sample(timeMs, value))
        while (samples.first().timeMs < timeMs - windowMs) samples.removeFirst()
    }

    fun samples(key: String): List<Sample> = byKey[key]?.toList().orEmpty()

    /** The chart for the dashboard tile [key], or null if it isn't on the dashboard. */
    fun chart(
        live: List<LiveItem>,
        key: String,
    ): LiveChartUi? = live.find { it.key == key }?.let { LiveChartUi(key, it.unit, windowMs, samples(key)) }

    fun clear() = byKey.clear()

    companion object {
        const val DEFAULT_WINDOW_MS = 60_000L
    }
}
