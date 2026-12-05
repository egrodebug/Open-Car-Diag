package com.opencardiag.ui

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LiveHistoryTest {
    @Test
    fun `keeps only the last window of samples per key`() {
        val history = LiveHistory(windowMs = 10_000)
        for (t in 0L..20_000L step 1_000) history.add("rpm", t, t.toDouble())
        history.add("speed", 20_000, 0.0)

        val rpm = history.samples("rpm")
        assertThat(rpm.first().timeMs).isEqualTo(10_000)
        assertThat(rpm.last().timeMs).isEqualTo(20_000)
        assertThat(rpm).hasSize(11)
        assertThat(history.samples("speed")).containsExactly(Sample(20_000, 0.0))
    }

    @Test
    fun `missing answers are kept as gaps and clear empties everything`() {
        val history = LiveHistory()
        history.add("rpm", 0, 800.0)
        history.add("rpm", 1_000, null)
        assertThat(history.samples("rpm").map { it.value }).containsExactly(800.0, null).inOrder()

        history.clear()
        assertThat(history.samples("rpm")).isEmpty()
    }
}
