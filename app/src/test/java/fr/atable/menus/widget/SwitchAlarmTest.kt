package fr.atable.menus.widget

import fr.atable.menus.domain.SwitchTimes
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class SwitchAlarmTest {
    private val paris = ZoneId.of("Europe/Paris")

    private fun paris(day: Int, hour: Int, minute: Int, second: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, second, 0, paris)

    @Test
    fun `the alarm rings five seconds after the next change of meal`() {
        assertEquals(paris(19, 11, 0, 5).toInstant().toEpochMilli(), nextAlarmAt(paris(19, 10, 0), SwitchTimes()))
    }

    @Test
    fun `late in the evening the alarm is for midnight`() {
        assertEquals(paris(20, 0, 0, 5).toInstant().toEpochMilli(), nextAlarmAt(paris(19, 23, 59), SwitchTimes()))
    }

    @Test
    fun `the alarm follows the times chosen in the settings`() {
        val times = SwitchTimes(LocalTime.of(12, 0), LocalTime.of(19, 30))
        assertEquals(paris(19, 19, 30, 5).toInstant().toEpochMilli(), nextAlarmAt(paris(19, 12, 0), times))
    }

    @Test
    fun `an alarm that rings a little early still aims at the following change`() {
        // Ringing at 11:00:05 must schedule 18:00:05, not 11:00:05 again.
        assertEquals(paris(19, 18, 0, 5).toInstant().toEpochMilli(), nextAlarmAt(paris(19, 11, 0, 5), SwitchTimes()))
    }
}
