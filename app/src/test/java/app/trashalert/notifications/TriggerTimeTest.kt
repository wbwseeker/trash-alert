package app.trashalert.notifications

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class TriggerTimeTest {

    private val zone: ZoneId = ZoneId.of("Europe/Berlin")

    @Test
    fun `fires the evening before the pickup date`() {
        val pickupDate = LocalDate.of(2026, 3, 12)
        val notificationTime = LocalTime.of(19, 0)

        val actual = computeTriggerMillis(pickupDate, notificationTime, zone)

        val expected = ZonedDateTime.of(2026, 3, 11, 19, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, actual)
    }

    @Test
    fun `crosses a month boundary correctly`() {
        val pickupDate = LocalDate.of(2026, 3, 1)
        val notificationTime = LocalTime.of(20, 30)

        val actual = computeTriggerMillis(pickupDate, notificationTime, zone)

        val expected = ZonedDateTime.of(2026, 2, 28, 20, 30, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, actual)
    }

    @Test
    fun `crosses a year boundary correctly`() {
        val pickupDate = LocalDate.of(2027, 1, 1)
        val notificationTime = LocalTime.of(19, 0)

        val actual = computeTriggerMillis(pickupDate, notificationTime, zone)

        val expected = ZonedDateTime.of(2026, 12, 31, 19, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, actual)
    }

    @Test
    fun `respects the configured notification time`() {
        val pickupDate = LocalDate.of(2026, 6, 15)

        val earlier = computeTriggerMillis(pickupDate, LocalTime.of(7, 0), zone)
        val later = computeTriggerMillis(pickupDate, LocalTime.of(21, 0), zone)

        assert(earlier < later)
    }
}
