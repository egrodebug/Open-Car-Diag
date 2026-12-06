package com.opencardiag.reminders

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

class ReminderTimeTest {
    @Test
    fun `the daily check is set for the next 9 in the morning`() {
        val cases =
            mapOf(
                LocalDateTime.of(2026, 12, 6, 7, 30) to Duration.ofMinutes(90),
                LocalDateTime.of(2026, 12, 6, 9, 0) to Duration.ofHours(24),
                LocalDateTime.of(2026, 12, 6, 22, 15) to Duration.ofMinutes(10 * 60 + 45),
            )
        cases.forEach { (now, expected) ->
            assertThat(ServiceReminderWorker.untilNextCheck(now)).isEqualTo(expected)
        }
    }
}
